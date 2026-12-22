package com.example.data.remote

import com.example.data.local.ServerProfileEntity
import com.example.data.model.GlobalConfigSnapshot
import com.example.data.model.PathConfigItem
import com.example.data.model.PathReader
import com.example.data.model.PathRuntimeItem
import com.example.data.model.PathSource
import com.example.data.model.SessionItem
import com.example.data.model.SessionProtocol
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

    suspend fun addPathConfig(profile: ServerProfileEntity, item: PathConfigItem) {
        val payload = JSONObject().apply {
            if (item.source.isNotBlank()) put("source", item.source.trim())
            put("sourceOnDemand", item.sourceOnDemand)
            put("record", item.record)
            if (item.recordFormat.isNotBlank()) put("recordFormat", item.recordFormat)
            put("runOnInit", item.runOnInit.trim())
            put("runOnReady", item.runOnReady.trim())
            put("maxReaders", item.maxReaders.coerceAtLeast(0))
        }
        execute(
            profile = profile,
            endpoint = "/v3/config/paths/add/${encodePathName(item.name.trim())}",
            method = "POST",
            jsonBody = payload.toString(),
        )
    }

    suspend fun patchPathConfig(profile: ServerProfileEntity, item: PathConfigItem) {
        val payload = JSONObject().apply {
            put("source", item.source.trim().ifBlank { "publisher" })
            put("sourceOnDemand", item.sourceOnDemand)
            put("record", item.record)
            if (item.recordFormat.isNotBlank()) put("recordFormat", item.recordFormat)
            put("runOnInit", item.runOnInit.trim())
            put("runOnReady", item.runOnReady.trim())
            put("maxReaders", item.maxReaders.coerceAtLeast(0))
        }
        execute(
            profile = profile,
            endpoint = "/v3/config/paths/patch/${encodePathName(item.name.trim())}",
            method = "PATCH",
            jsonBody = payload.toString(),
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
        val endpoints = listOf(
            "/v3/rtspsessions/list?page=0&itemsPerPage=200" to SessionProtocol.RTSP,
            "/v3/rtspssessions/list?page=0&itemsPerPage=200" to SessionProtocol.RTSPS,
            "/v3/rtmpconns/list?page=0&itemsPerPage=200" to SessionProtocol.RTMP,
            "/v3/rtmpsconns/list?page=0&itemsPerPage=200" to SessionProtocol.RTMPS,
            "/v3/webrtcsessions/list?page=0&itemsPerPage=200" to SessionProtocol.WEBRTC,
            "/v3/srtconns/list?page=0&itemsPerPage=200" to SessionProtocol.SRT,
            "/v3/hlsmuxers/list?page=0&itemsPerPage=200" to SessionProtocol.HLS,
        )
        for ((endpoint, protocol) in endpoints) {
            val text = runCatching {
                execute(profile, endpoint, allow404 = true)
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
                        bytesReceived = obj.optLong("bytesReceived", 0L),
                        bytesSent = obj.optLong("bytesSent", 0L),
                    )
                )
            }
        }
        return sessions
    }

    suspend fun kickSession(profile: ServerProfileEntity, session: SessionItem) {
        val segment = session.protocol.kickEndpoint
            ?: throw MediaMtxApiException("HLS Muxer không hỗ trợ ngắt kết nối trực tiếp")
        execute(
            profile = profile,
            endpoint = "/v3/$segment/kick/${encodePathName(session.id)}",
            method = "POST",
        )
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

    suspend fun patchGlobalConfig(profile: ServerProfileEntity, patchJson: JSONObject) {
        execute(
            profile = profile,
            endpoint = "/v3/config/global/patch",
            method = "PATCH",
            jsonBody = patchJson.toString(),
        )
    }
}
