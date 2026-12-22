package vn.id.tdngan.mediamtxdashboard.data.remote

import vn.id.tdngan.mediamtxdashboard.data.local.ServerProfileEntity
import vn.id.tdngan.mediamtxdashboard.data.model.ConnItem
import vn.id.tdngan.mediamtxdashboard.data.model.ForwardDestItem
import vn.id.tdngan.mediamtxdashboard.data.model.GlobalConfigSnapshot
import vn.id.tdngan.mediamtxdashboard.data.model.InternalUser
import vn.id.tdngan.mediamtxdashboard.data.model.InternalUserInput
import vn.id.tdngan.mediamtxdashboard.data.model.InternalUserPermission
import vn.id.tdngan.mediamtxdashboard.data.model.PathConfigItem
import vn.id.tdngan.mediamtxdashboard.data.model.PathDetail
import vn.id.tdngan.mediamtxdashboard.data.model.PathReader
import vn.id.tdngan.mediamtxdashboard.data.model.PathTrackInfo
import vn.id.tdngan.mediamtxdashboard.data.model.PathRuntimeItem
import vn.id.tdngan.mediamtxdashboard.data.model.PathSource
import vn.id.tdngan.mediamtxdashboard.data.model.Recording
import vn.id.tdngan.mediamtxdashboard.data.model.RecordingSegment
import vn.id.tdngan.mediamtxdashboard.data.model.ServerInfo
import vn.id.tdngan.mediamtxdashboard.data.model.SessionItem
import vn.id.tdngan.mediamtxdashboard.data.model.SessionProtocol
import vn.id.tdngan.mediamtxdashboard.data.model.SrtConnStats
import vn.id.tdngan.mediamtxdashboard.data.model.WebRTCDiagnostics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class MediaMtxApiException(
    override val message: String,
    val statusCode: Int? = null,
) : IOException(message)

class MediaMtxApiClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private fun buildRequest(
        profile: ServerProfileEntity,
        endpoint: String,
        method: String = "GET",
        jsonBody: String? = null,
    ): Request {
        val url = "${profile.normalizedApiBaseUrl()}$endpoint"
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")

        if (profile.username.isNotBlank() || profile.password.isNotBlank()) {
            builder.header("Authorization", Credentials.basic(profile.username, profile.password))
        }

        val body = jsonBody?.toRequestBody(jsonMediaType)
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post(body ?: "".toRequestBody(null))
            "PATCH" -> builder.patch(body ?: "{}".toRequestBody(jsonMediaType))
            "DELETE" -> builder.delete(body)
        }
        return builder.build()
    }

    private fun encodePathName(name: String): String {
        return name.split("/").joinToString("/") { segment ->
            URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
        }
    }

    private suspend fun execute(
        profile: ServerProfileEntity,
        endpoint: String,
        method: String = "GET",
        jsonBody: String? = null,
        allow404: Boolean = false,
    ): String? = withContext(Dispatchers.IO) {
        val request = buildRequest(profile, endpoint, method, jsonBody)
        try {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    return@withContext text
                }
                if (allow404 && response.code == 404) {
                    return@withContext null
                }
                val serverErr = runCatching {
                    JSONObject(text).optString("error").takeIf { it.isNotBlank() }
                }.getOrNull()
                val errMsg = when (response.code) {
                    401 -> if (serverErr != null) {
                        // MediaMTX trả "authentication error" khi sai IP hoặc thiếu
                        // quyền 'api', không chỉ khi sai mật khẩu -> báo rõ nguyên nhân.
                        "MediaMTX từ chối xác thực (401): $serverErr. Thường do IP thiết bị " +
                            "không nằm trong 'ips' của user có quyền 'api' (mặc định MediaMTX " +
                            "chỉ mở API cho 127.0.0.1/::1). Kiểm tra 'authInternalUsers' trong mediamtx.yml."
                    } else {
                        "Sai tài khoản hoặc mật khẩu API (401)"
                    }
                    403 -> "Không có quyền truy cập API (403)"
                    404 -> "Không tìm thấy endpoint $endpoint (404)"
                    else -> serverErr ?: "Máy chủ trả về lỗi HTTP ${response.code}"
                }
                throw MediaMtxApiException(errMsg, response.code)
            }
        } catch (e: MediaMtxApiException) {
            throw e
        } catch (e: IllegalArgumentException) {
            throw MediaMtxApiException("URL máy chủ không hợp lệ: ${e.message}")
        } catch (e: Exception) {
            val readable = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            throw MediaMtxApiException("Không thể kết nối MediaMTX: $readable")
        }
    }

    suspend fun testConnection(profile: ServerProfileEntity): Long {
        val start = System.currentTimeMillis()
        execute(profile, "/v3/config/global/get")
        return (System.currentTimeMillis() - start).coerceAtLeast(1L)
    }

    suspend fun listRuntimePaths(profile: ServerProfileEntity): List<PathRuntimeItem> {
        val text = execute(profile, "/v3/paths/list?page=0&itemsPerPage=200") ?: return emptyList()
        val root = JSONObject(text)
        val items = root.optJSONArray("items") ?: JSONArray()
        val result = ArrayList<PathRuntimeItem>(items.length())
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val srcObj = obj.optJSONObject("source")
            val source = if (srcObj != null) {
                PathSource(
                    type = srcObj.optString("type", ""),
                    id = srcObj.optString("id", ""),
                )
            } else {
                null
            }
            val tracksArr = obj.optJSONArray("tracks") ?: JSONArray()
            val tracks = List(tracksArr.length()) { idx -> tracksArr.optString(idx) }
                .filter { it.isNotBlank() }
            // Codec video: ưu tiên tracks2 (API v1.22+, object có codec), fallback tracks (mảng string)
            val videoCodec = obj.optJSONArray("tracks2")?.optJSONObject(0)
                ?.optString("codec")
                ?.takeIf { it.isNotBlank() }
                ?: tracks.firstOrNull()

            val readersArr = obj.optJSONArray("readers") ?: JSONArray()
            val readers = ArrayList<PathReader>(readersArr.length())
            for (r in 0 until readersArr.length()) {
                val rObj = readersArr.optJSONObject(r) ?: continue
                readers.add(
                    PathReader(
                        type = rObj.optString("type", ""),
                        id = rObj.optString("id", ""),
                    )
                )
            }

            result.add(
                PathRuntimeItem(
                    name = obj.optString("name", ""),
                    confName = obj.optString("confName", ""),
                    source = source,
                    ready = obj.optBoolean("ready", false),
                    readyTime = obj.optString("readyTime").takeIf { !obj.isNull("readyTime") && it.isNotBlank() },
                    tracks = tracks,
                    videoCodec = videoCodec,
                    bytesReceived = obj.optLong("bytesReceived", 0L),
                    bytesSent = obj.optLong("bytesSent", 0L),
                    readers = readers,
                )
            )
        }
        return result
    }

    suspend fun listPathConfigs(profile: ServerProfileEntity): List<PathConfigItem> {
        val text = execute(profile, "/v3/config/paths/list?page=0&itemsPerPage=200") ?: return emptyList()
        val root = JSONObject(text)
        val items = root.optJSONArray("items") ?: JSONArray()
        val result = ArrayList<PathConfigItem>(items.length())
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            result.add(
                PathConfigItem(
                    name = obj.optString("name", ""),
                    source = obj.optString("source", "publisher"),
                    sourceOnDemand = obj.optBoolean("sourceOnDemand", false),
                    record = obj.optBoolean("record", false),
                    recordFormat = obj.optString("recordFormat", "fmp4"),
                    runOnInit = obj.optString("runOnInit", ""),
                    runOnReady = obj.optString("runOnReady", ""),
                    maxReaders = obj.optInt("maxReaders", 0),
                    rawJson = obj.toString(2),
                )
            )
        }
        return result
    }

    // Payload chung cho paths/add, paths/patch và path-defaults/patch (MediaMTX >= 1.22).
    private fun pathConfPayload(item: PathConfigItem): JSONObject {
        val source = item.source.trim().ifBlank { "publisher" }
        return JSONObject().apply {
            put("source", source)
            // MediaMTX >= 1.22 trả 400 ('sourceOnDemand' is useless) khi source là 'publisher'.
            put("sourceOnDemand", if (source == "publisher") false else item.sourceOnDemand)
            put("record", item.record)
            if (item.recordFormat.isNotBlank()) put("recordFormat", item.recordFormat)
            put("runOnInit", item.runOnInit.trim())
            put("runOnReady", item.runOnReady.trim())
            put("maxReaders", item.maxReaders.coerceAtLeast(0))
        }
    }

    suspend fun addPathConfig(profile: ServerProfileEntity, item: PathConfigItem) {
        execute(
            profile = profile,
            endpoint = "/v3/config/paths/add/${encodePathName(item.name.trim())}",
            method = "POST",
            jsonBody = pathConfPayload(item).toString(),
        )
    }

    suspend fun patchPathConfig(profile: ServerProfileEntity, item: PathConfigItem) {
        execute(
            profile = profile,
            endpoint = "/v3/config/paths/patch/${encodePathName(item.name.trim())}",
            method = "PATCH",
            jsonBody = pathConfPayload(item).toString(),
        )
    }

    // #7: cấu hình mặc định cho các path MỚI trên server.
    // GET: trả PathConf đầy đủ (name=""); server cũ không có endpoint -> null (UI ẩn form).
    // PATCH: merge từng phần (đã test: chỉ gửi maxReaders thì record giữ nguyên);
    // giá trị sai -> 400 {"status":"error","error":"invalid record format 'xyz'"} —
    // MediaMtxApiException mang thông báo này hiện qua snackbar là đủ.
    suspend fun getPathDefaults(profile: ServerProfileEntity): PathConfigItem? {
        val text = runCatching {
            execute(profile, "/v3/config/path-defaults/get", allow404 = true)
        }.getOrNull() ?: return null
        val obj = runCatching { JSONObject(text) }.getOrNull() ?: return null
        return PathConfigItem(
            name = obj.optString("name", ""),
            source = obj.optString("source", "publisher"),
            sourceOnDemand = obj.optBoolean("sourceOnDemand", false),
            record = obj.optBoolean("record", false),
            recordFormat = obj.optString("recordFormat", "fmp4"),
            runOnInit = obj.optString("runOnInit", ""),
            runOnReady = obj.optString("runOnReady", ""),
            maxReaders = obj.optInt("maxReaders", 0),
            rawJson = obj.toString(2),
        )
    }

    suspend fun patchPathDefaults(profile: ServerProfileEntity, item: PathConfigItem) {
        execute(
            profile = profile,
            endpoint = "/v3/config/path-defaults/patch",
            method = "PATCH",
            jsonBody = pathConfPayload(item).toString(),
        )
    }

    suspend fun deletePathConfig(profile: ServerProfileEntity, name: String) {
        execute(
            profile = profile,
            endpoint = "/v3/config/paths/delete/${encodePathName(name.trim())}",
            method = "DELETE",
        )
    }

    suspend fun listAllSessions(profile: ServerProfileEntity): List<SessionItem> {
        val sessions = mutableListOf<SessionItem>()
        for (protocol in SessionProtocol.entries) {
            // MediaMTX >= 1.22 dung endpoint /v3/<proto>/...; server cu (404) thi lu lui endpoint cu.
            val text = runCatching {
                val fresh = execute(profile, "${protocol.listEndpoint}?page=0&itemsPerPage=200", allow404 = true)
                if (fresh != null) {
                    fresh
                } else {
                    protocol.legacyListEndpoint
                        ?.let { execute(profile, "$it?page=0&itemsPerPage=200", allow404 = true) }
                }
            }.getOrNull() ?: continue
            val root = runCatching { JSONObject(text) }.getOrNull() ?: continue
            val items = root.optJSONArray("items") ?: continue
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { obj.optString("path", "hls-$i") }
                sessions.add(
                    SessionItem(
                        id = id,
                        protocol = protocol,
                        remoteAddr = obj.optString("remoteAddr", if (protocol == SessionProtocol.HLS) "HLS Muxer" else "—"),
                        state = obj.optString("state", "active"),
                        path = obj.optString("path", "—"),
                        created = obj.optString("created").takeIf { !obj.isNull("created") && it.isNotBlank() }
                            ?: obj.optString("lastRequest").takeIf { !obj.isNull("lastRequest") && it.isNotBlank() },
                        // HLS session chi co outboundBytes; phan con lai dung bytesReceived/bytesSent.
                        bytesReceived = obj.optLong("bytesReceived", obj.optLong("inboundBytes", 0L)),
                        bytesSent = obj.optLong("bytesSent", obj.optLong("outboundBytes", 0L)),
                        webrtcDiagnostics = if (protocol == SessionProtocol.WEBRTC) parseWebRtcDiagnostics(obj) else null,
                        // #9: MoQ (transport/version) + HLS (isCDN) + userAgent —
                        // optString trả "" khi thiếu -> null để UI không hiển thị.
                        transport = obj.optString("transport").ifBlank { null },
                        version = obj.optString("version").ifBlank { null },
                        isCdn = if (obj.has("isCDN")) obj.optBoolean("isCDN", false) else null,
                        userAgent = obj.optString("userAgent").ifBlank { null },
                    )
                )
            }
        }
        return sessions
    }

    suspend fun kickSession(profile: ServerProfileEntity, session: SessionItem) {
        val protocol = session.protocol
        val id = encodePathName(session.id)
        val freshError = runCatching {
            execute(profile, "${protocol.kickEndpoint}$id", method = "POST")
        }.exceptionOrNull()
        if (freshError == null) return
        // Server cu khong co endpoint moi (404) -> thu lai voi endpoint cu neu con ton tai.
        val legacy = protocol.legacyKickEndpoint
        if (legacy != null && freshError is MediaMtxApiException && freshError.statusCode == 404) {
            execute(profile, "$legacy$id", method = "POST")
            return
        }
        throw freshError
    }

    // #10: liệt kê 'conns' (kết nối tầng vận chuyển) của RTSP/RTMP/SRT — MediaMTX >= 1.22
    // tách conns khỏi sessions; conn chưa SETUP (kể cả kết nối TCP thô) vẫn được liệt kê.
    // Protocol bị tắt trên server (vd rtsps/rtmps) -> 404 -> allow404 trả null -> bỏ qua.
    suspend fun listAllConns(profile: ServerProfileEntity): List<ConnItem> {
        val conns = mutableListOf<ConnItem>()
        for (protocol in SessionProtocol.entries) {
            val connList = protocol.connListEndpoint ?: continue
            val text = runCatching {
                val fresh = execute(profile, "$connList?page=0&itemsPerPage=200", allow404 = true)
                if (fresh != null) {
                    fresh
                } else {
                    protocol.connLegacyListEndpoint
                        ?.let { execute(profile, "$it?page=0&itemsPerPage=200", allow404 = true) }
                }
            }.getOrNull() ?: continue
            val root = runCatching { JSONObject(text) }.getOrNull() ?: continue
            val items = root.optJSONArray("items") ?: continue
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                conns.add(
                    ConnItem(
                        id = obj.optString("id").ifBlank { "${protocol.name.lowercase()}-$i" },
                        protocol = protocol,
                        remoteAddr = obj.optString("remoteAddr", "—"),
                        path = obj.optString("path", "").ifBlank { "—" },
                        state = obj.optString("state", "").ifBlank { "active" },
                        created = obj.optString("created").takeIf { !obj.isNull("created") && it.isNotBlank() },
                        user = obj.optString("user").takeIf { !obj.isNull("user") && it.isNotBlank() },
                        sessionId = obj.optString("session").takeIf { !obj.isNull("session") && it.isNotBlank() },
                        tunnel = obj.optString("tunnel").takeIf { !obj.isNull("tunnel") && it.isNotBlank() },
                        inboundBytes = obj.optLong("inboundBytes", obj.optLong("bytesReceived", 0L)),
                        outboundBytes = obj.optLong("outboundBytes", obj.optLong("bytesSent", 0L)),
                        srtStats = if (protocol == SessionProtocol.SRT) parseSrtStats(obj) else null,
                    )
                )
            }
        }
        return conns
    }

    // Stats SRT: chỉ lấy các trường thiết yếu cho giám sát chất lượng link.
    private fun parseSrtStats(obj: JSONObject): SrtConnStats? {
        fun d(key: String) = (obj.opt(key) as? Number)?.toDouble()
        fun l(key: String) = (obj.opt(key) as? Number)?.toLong()
        return SrtConnStats(
            rttMs = d("msRTT"),
            receiveLossRate = d("packetsReceivedLossRate"),
            sendLossRate = d("packetsSendLossRate"),
            sendMbps = d("mbpsSendRate"),
            receiveMbps = d("mbpsReceiveRate"),
            linkCapacityMbps = d("mbpsLinkCapacity"),
            packetsSent = l("packetsSent"),
            packetsReceived = l("packetsReceived"),
            retransmits = l("packetsReceivedRetrans"),
            bytesSent = l("bytesSent"),
            bytesReceived = l("bytesReceived"),
        )
    }

    // Chẩn đoán WebRTC (#6): chỉ lấy trường thiết yếu; server cũ không có -> trả null.
    private fun parseWebRtcDiagnostics(obj: JSONObject): WebRTCDiagnostics? {
        if (!obj.has("peerConnectionEstablished") && !obj.has("localCandidate")) return null
        fun d(key: String) = (obj.opt(key) as? Number)?.toDouble()
        fun l(key: String) = (obj.opt(key) as? Number)?.toLong()
        return WebRTCDiagnostics(
            peerConnectionEstablished = obj.opt("peerConnectionEstablished") as? Boolean,
            localCandidate = obj.optString("localCandidate").takeIf { it.isNotBlank() },
            remoteCandidate = obj.optString("remoteCandidate").takeIf { it.isNotBlank() },
            inboundRtpPackets = l("inboundRTPPackets"),
            inboundRtpPacketsLost = l("inboundRTPPacketsLost"),
            inboundRtpJitter = d("inboundRTPPacketsJitter"),
            outboundRtpPackets = l("outboundRTPPackets"),
            outboundFramesDiscarded = l("outboundFramesDiscarded"),
        )
    }

    suspend fun kickConn(profile: ServerProfileEntity, conn: ConnItem) {
        val protocol = conn.protocol
        val endpoint = protocol.connKickEndpoint
            ?: throw MediaMtxApiException("Không hỗ trợ ngắt kết nối ${protocol.label}")
        val id = encodePathName(conn.id)
        val freshError = runCatching {
            execute(profile, "$endpoint$id", method = "POST")
        }.exceptionOrNull()
        if (freshError == null) return
        val legacy = protocol.connLegacyKickEndpoint
        if (legacy != null && freshError is MediaMtxApiException && freshError.statusCode == 404) {
            execute(profile, "$legacy$id", method = "POST")
            return
        }
        throw freshError
    }

    suspend fun getGlobalConfig(profile: ServerProfileEntity): GlobalConfigSnapshot {
        val text = execute(profile, "/v3/config/global/get")
            ?: throw MediaMtxApiException("Không nhận được cấu hình toàn cục")
        val obj = JSONObject(text)
        return GlobalConfigSnapshot(
            logLevel = obj.optString("logLevel", "info"),
            api = obj.optBoolean("api", true),
            apiAddress = obj.optString("apiAddress", ":9997"),
            metrics = obj.optBoolean("metrics", false),
            pprof = obj.optBoolean("pprof", false),
            rtsp = obj.optBoolean("rtsp", true),
            rtspAddress = obj.optString("rtspAddress", ":8554"),
            rtmp = obj.optBoolean("rtmp", true),
            rtmpAddress = obj.optString("rtmpAddress", ":1935"),
            hls = obj.optBoolean("hls", true),
            hlsAddress = obj.optString("hlsAddress", ":8888"),
            hlsVariant = obj.optString("hlsVariant", "lowLatency"),
            webrtc = obj.optBoolean("webrtc", true),
            webrtcAddress = obj.optString("webrtcAddress", ":8889"),
            srt = obj.optBoolean("srt", true),
            srtAddress = obj.optString("srtAddress", ":8890"),
            readTimeout = obj.optString("readTimeout", "10s"),
            writeTimeout = obj.optString("writeTimeout", "10s"),
            rawJson = obj.toString(2),
        )
    }

    suspend fun getServerInfo(profile: ServerProfileEntity): ServerInfo {
        val text = execute(profile, "/v3/info")
            ?: throw MediaMtxApiException("Không nhận được thông tin máy chủ")
        val obj = JSONObject(text)
        return ServerInfo(
            version = obj.optString("version", "?"),
            started = obj.optString("started").takeIf { it.isNotBlank() },
        )
    }

    suspend fun getPathDetail(profile: ServerProfileEntity, name: String): PathDetail {
        val enc = URLEncoder.encode(name, "UTF-8")
        val text = execute(profile, "/v3/paths/get/$enc")
            ?: throw MediaMtxApiException("Không nhận được thông tin path")
        val obj = JSONObject(text)
        val srcObj = obj.optJSONObject("source")
        val source = if (srcObj != null) {
            PathSource(type = srcObj.optString("type", ""), id = srcObj.optString("id", ""))
        } else {
            null
        }
        // tracks2 (schema mới, kèm codecProps) ưu tiên; server cũ → fallback tracks (mảng string).
        val tracks2 = obj.optJSONArray("tracks2")
        val tracks = if (tracks2 != null) {
            (0 until tracks2.length()).mapNotNull { i ->
                tracks2.optJSONObject(i)?.let { t ->
                    val propsObj = t.optJSONObject("codecProps")
                    val props = LinkedHashMap<String, String>()
                    if (propsObj != null) {
                        val it = propsObj.keys()
                        while (it.hasNext()) {
                            val k = it.next()
                            props[k] = propsObj.optString(k)
                        }
                    }
                    PathTrackInfo(codec = t.optString("codec", "?"), codecProps = props)
                }
            }
        } else {
            val old = obj.optJSONArray("tracks") ?: JSONArray()
            (0 until old.length()).mapNotNull { i ->
                old.optString(i).takeIf { it.isNotBlank() }?.let { PathTrackInfo(it, emptyMap()) }
            }
        }
        return PathDetail(
            name = obj.optString("name", name),
            confName = obj.optString("confName", ""),
            online = obj.optBoolean("online", false),
            onlineTime = obj.optString("onlineTime").takeIf { !obj.isNull("onlineTime") && it.isNotBlank() },
            available = obj.optBoolean("available", false),
            availableTime = obj.optString("availableTime").takeIf { !obj.isNull("availableTime") && it.isNotBlank() },
            recording = obj.optBoolean("recording", false),
            source = source,
            tracks = tracks,
            readerCount = obj.optLong("readerCount", 0L),
            inboundBytes = obj.optLong("inboundBytes", obj.optLong("bytesReceived", 0L)),
            outboundBytes = obj.optLong("outboundBytes", obj.optLong("bytesSent", 0L)),
            inboundFramesInError = obj.optLong("inboundFramesInError", 0L),
            forwardDestCount = obj.optLong("forwardDestCount", 0L),
        )
    }

    // #8: trạng thái chuyển tiếp (forward) của một path.
    // Server cũ không có endpoint -> danh sách rỗng (dialog chỉ hiện số đếm từ path detail).
    suspend fun fetchForwardDests(profile: ServerProfileEntity, path: String): List<ForwardDestItem> {
        val text = runCatching {
            execute(profile, "/v3/paths/forward-dests/list?path=${encodePathName(path)}", allow404 = true)
        }.getOrNull() ?: return emptyList()
        val obj = runCatching { JSONObject(text) }.getOrNull() ?: return emptyList()
        val items = obj.optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).mapNotNull { i ->
            val o = items.optJSONObject(i) ?: return@mapNotNull null
            ForwardDestItem(
                id = o.optString("id"),
                state = o.optString("state"),
                type = o.optString("type"),
                dest = o.optJSONObject("conf")?.optString("dest") ?: "",
                lastError = o.optString("lastError"),
                outboundBytes = o.optLong("outboundBytes", 0L),
                remoteAddr = o.optJSONObject("typeSpecific")?.optString("remoteAddr") ?: "",
            )
        }
    }

    suspend fun listPathReaders(profile: ServerProfileEntity, path: String): List<PathReader> {
        val enc = URLEncoder.encode(path, "UTF-8")
        val text = execute(profile, "/v3/paths/readers/list?path=$enc&page=0&itemsPerPage=200")
            ?: return emptyList()
        val items = JSONObject(text).optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).mapNotNull { i ->
            items.optJSONObject(i)?.let { r ->
                PathReader(type = r.optString("type", ""), id = r.optString("id", ""))
            }
        }
    }

    private fun internalUserBodyJson(input: InternalUserInput): String {
        val perms = JSONArray()
        input.permissions.forEach { p ->
            perms.put(JSONObject().put("action", p.action).put("path", p.path))
        }
        val ips = JSONArray()
        input.ips.forEach { ips.put(it) }
        return JSONObject()
            .put("user", input.user)
            .put("pass", input.pass)
            .put("ips", ips)
            .put("permissions", perms)
            .toString()
    }

    suspend fun listInternalUsers(profile: ServerProfileEntity): List<InternalUser> {
        val text = execute(profile, "/v3/config/internal-users/list?page=0&itemsPerPage=200")
            ?: throw MediaMtxApiException("Không nhận được danh sách user")
        val items = JSONObject(text).optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).mapNotNull { i ->
            val obj = items.optJSONObject(i) ?: return@mapNotNull null
            val ipsArr = obj.optJSONArray("ips")
            val permsArr = obj.optJSONArray("permissions")
            InternalUser(
                id = obj.optString("id"),
                pos = obj.optInt("pos", i + 1),
                user = obj.optString("user"),
                pass = obj.optString("pass"),
                ips = if (ipsArr == null) emptyList() else (0 until ipsArr.length()).mapNotNull { k ->
                    ipsArr.optString(k).takeIf { it.isNotBlank() }
                },
                permissions = if (permsArr == null) emptyList() else (0 until permsArr.length()).mapNotNull { j ->
                    permsArr.optJSONObject(j)?.let { p ->
                        InternalUserPermission(action = p.optString("action"), path = p.optString("path"))
                    }
                },
            )
        }
    }

    suspend fun addInternalUser(profile: ServerProfileEntity, input: InternalUserInput): String {
        val text = execute(
            profile,
            "/v3/config/internal-users/add",
            method = "POST",
            jsonBody = internalUserBodyJson(input),
        )
        return JSONObject(text).optString("id")
    }

    // MediaMTX dùng POST cho replace (không phải PUT) — đã verify thực tế.
    suspend fun replaceInternalUser(profile: ServerProfileEntity, id: String, input: InternalUserInput) {
        execute(
            profile,
            "/v3/config/internal-users/replace/$id",
            method = "POST",
            jsonBody = internalUserBodyJson(input),
        )
    }

    suspend fun deleteInternalUser(profile: ServerProfileEntity, id: String) {
        execute(profile, "/v3/config/internal-users/delete/$id", method = "DELETE")
    }

    suspend fun listRecordings(profile: ServerProfileEntity): List<Recording> {
        val text = execute(profile, "/v3/recordings/list?page=0&itemsPerPage=200")
            ?: throw MediaMtxApiException("Không nhận được danh sách bản ghi")
        val items = JSONObject(text).optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).mapNotNull { i ->
            val obj = items.optJSONObject(i) ?: return@mapNotNull null
            val segs = obj.optJSONArray("segments")
            Recording(
                name = obj.optString("name"),
                segments = if (segs == null) emptyList() else (0 until segs.length()).mapNotNull { j ->
                    segs.optJSONObject(j)?.let { s ->
                        RecordingSegment(
                            start = s.optString("start"),
                            durationSeconds = if (s.isNull("duration")) null else s.optDouble("duration"),
                        )
                    }
                },
            )
        }
    }

    // 'start' phải là đúng chuỗi ISO-8601 server trả về (vd 2026-12-22T14:58:51+07:00),
    // URL-encode vào query — server từ chối format khác với 400 (đã verify).
    suspend fun deleteRecordingSegment(profile: ServerProfileEntity, path: String, start: String) {
        val encPath = URLEncoder.encode(path, "UTF-8")
        val encStart = URLEncoder.encode(start, "UTF-8")
        execute(profile, "/v3/recordings/segments/delete?path=$encPath&start=$encStart", method = "DELETE")
    }

    suspend fun patchGlobalConfig(profile: ServerProfileEntity, patchJson: JSONObject) {
        execute(
            profile = profile,
            endpoint = "/v3/config/global/patch",
            method = "PATCH",
            jsonBody = patchJson.toString(),
        )
    }
}
