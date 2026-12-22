package vn.id.tdngan.mediamtxdashboard.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class PathSource(
    val type: String,
    val id: String,
)

data class PathReader(
    val type: String,
    val id: String,
)

data class PathRuntimeItem(
    val name: String,
    val confName: String,
    val source: PathSource?,
    val ready: Boolean,
    val readyTime: String?,
    val tracks: List<String>,
    val videoCodec: String? = null,
    val bytesReceived: Long,
    val bytesSent: Long,
    val readers: List<PathReader>,
    val rxBitrateBps: Double = 0.0,
    val txBitrateBps: Double = 0.0,
    val bitrateHistory: List<Float> = emptyList(),
) {
    val viewerCount: Int get() = readers.size
    val totalBitrateBps: Double get() = rxBitrateBps + txBitrateBps
}

data class PathConfigItem(
    val name: String,
    val source: String = "publisher",
    val sourceOnDemand: Boolean = false,
    val record: Boolean = false,
    val recordFormat: String = "fmp4",
    val runOnInit: String = "",
    val runOnReady: String = "",
    val maxReaders: Int = 0,
    val rawJson: String = "{}",
)

enum class SessionProtocol(
    val label: String,
    val listEndpoint: String,
    val legacyListEndpoint: String?,
    val kickEndpoint: String,
    val legacyKickEndpoint: String?,
    // MediaMTX >= 1.22 tách 'conns' (kết nối tầng vận chuyển) khỏi 'sessions' cho RTSP;
    // RTMP/RTMPS/SRT vốn đã dùng conns làm đơn vị nên connList trùng với listEndpoint.
    // Server cũ trả 404 -> lùi về endpoint cũ; protocol không có conns (WebRTC/HLS/MoQ) -> null.
    val connListEndpoint: String? = null,
    val connLegacyListEndpoint: String? = null,
    val connKickEndpoint: String? = null,
    val connLegacyKickEndpoint: String? = null,
) {
    // MediaMTX >= 1.22: /v3/<proto>/sessions|conns/... (OpenAPI 60 operations).
    // Endpoint 'legacy' chỉ được dùng khi server cũ trả 404 về endpoint mới.
    RTSP(
        "RTSP",
        "/v3/rtsp/sessions/list",
        "/v3/rtspsessions/list",
        "/v3/rtsp/sessions/kick/",
        "/v3/rtspsessions/kick/",
        "/v3/rtsp/conns/list",
        null,
        "/v3/rtsp/conns/kick/",
        null,
    ),
    RTSPS(
        "RTSPS",
        "/v3/rtsps/sessions/list",
        "/v3/rtspssessions/list",
        "/v3/rtsps/sessions/kick/",
        "/v3/rtspssessions/kick/",
        "/v3/rtsps/conns/list",
        null,
        "/v3/rtsps/conns/kick/",
        null,
    ),
    RTMP(
        "RTMP",
        "/v3/rtmp/conns/list",
        "/v3/rtmpconns/list",
        "/v3/rtmp/conns/kick/",
        "/v3/rtmpconns/kick/",
        "/v3/rtmp/conns/list",
        "/v3/rtmpconns/list",
        "/v3/rtmp/conns/kick/",
        "/v3/rtmpconns/kick/",
    ),
    RTMPS(
        "RTMPS",
        "/v3/rtmps/conns/list",
        "/v3/rtmpsconns/list",
        "/v3/rtmps/conns/kick/",
        "/v3/rtmpsconns/kick/",
        "/v3/rtmps/conns/list",
        "/v3/rtmpsconns/list",
        "/v3/rtmps/conns/kick/",
        "/v3/rtmpsconns/kick/",
    ),
    WEBRTC(
        "WebRTC",
        "/v3/webrtc/sessions/list",
        "/v3/webrtcsessions/list",
        "/v3/webrtc/sessions/kick/",
        "/v3/webrtcsessions/kick/",
    ),
    SRT(
        "SRT",
        "/v3/srt/conns/list",
        "/v3/srtconns/list",
        "/v3/srt/conns/kick/",
        "/v3/srtconns/kick/",
        "/v3/srt/conns/list",
        "/v3/srtconns/list",
        "/v3/srt/conns/kick/",
        "/v3/srtconns/kick/",
    ),
    HLS(
        "HLS",
        "/v3/hls/sessions/list",
        "/v3/hlsmuxers/list",
        "/v3/hls/sessions/kick/",
        null,
    ),
    MOQ(
        "MoQ",
        "/v3/moq/sessions/list",
        null,
        "/v3/moq/sessions/kick/",
        null,
    ),
    ;

    val hasConns: Boolean get() = connListEndpoint != null
}

data class SessionItem(
    val id: String,
    val protocol: SessionProtocol,
    val remoteAddr: String,
    val state: String,
    val path: String,
    val created: String?,
    val bytesReceived: Long,
    val bytesSent: Long,
    // Chỉ có khi protocol == WEBRTC (#6) — server cũ không có các trường này thì null.
    val webrtcDiagnostics: WebRTCDiagnostics? = null,
    // #9: trường bổ sung MoQ + HLS + userAgent chung — null khi server không trả.
    // Đã test thực tế v1.22.1: MoQ session có transport="quic", version="moqt-22";
    // HLS session có isCDN + userAgent (vd "Lavf/62.3.100").
    val transport: String? = null,   // MoQ: quic / websocket…
    val version: String? = null,     // MoQ: moqt-16…moqt-22
    val isCdn: Boolean? = null,      // HLS: true khi request khớp hlsCDNSecret
    val userAgent: String? = null,
) {
    val canKick: Boolean get() = protocol.kickEndpoint.isNotBlank()
}

// Chẩn đoán WebRTC (#6) — từ /v3/webrtc/sessions/list (MediaMTX >= 1.22).
// Đã test thực tế với WHIP/WHEP từ trình duyệt thật (session publish + read đều đủ trường):
// localCandidate/remoteCandidate dạng 'type/proto/ip/port' (vd: host/udp/10.0.0.9/8189).
data class WebRTCDiagnostics(
    val peerConnectionEstablished: Boolean?,
    val localCandidate: String?,
    val remoteCandidate: String?,
    val inboundRtpPackets: Long?,
    val inboundRtpPacketsLost: Long?,
    val inboundRtpJitter: Double?,
    val outboundRtpPackets: Long?,
    val outboundFramesDiscarded: Long?,
)

// Chỉ số chất lượng link SRT (#5 SRT monitor) — từ /v3/srt/conns/list (MediaMTX >= 1.22).
// Lưu ý: mbpsMaxBW = -1 nghĩa là không giới hạn (không đưa vào model); msRTT có thể cực nhỏ
// (loopback ~1e-6 ms) — UI làm tròn và hiển thị "<0.01" khi quá nhỏ.
data class SrtConnStats(
    val rttMs: Double?,
    val receiveLossRate: Double?,
    val sendLossRate: Double?,
    val sendMbps: Double?,
    val receiveMbps: Double?,
    val linkCapacityMbps: Double?,
    val packetsSent: Long?,
    val packetsReceived: Long?,
    val retransmits: Long?,
    val bytesSent: Long?,
    val bytesReceived: Long?,
)

// 'Conn' = kết nối tầng vận chuyển mà MediaMTX >= 1.22 tách riêng khỏi 'session'.
// - RTSP conn: không có path/state/user; có sessionId (uuid — null nếu chưa SETUP) và tunnel.
// - RTMP conn: đầy đủ path/state(publish|read)/user.
// - SRT conn: đầy đủ + stats chi tiết (SrtConnStats); publish và read là 2 conn riêng biệt.
// Đã test thực tế trên MediaMTX v1.22.1 (conns-phase1.sh / srt-stats.sh / authfail-kick-test.sh).
data class ConnItem(
    val id: String,
    val protocol: SessionProtocol,
    val remoteAddr: String,
    val path: String,
    val state: String,
    val created: String?,
    val user: String?,
    val sessionId: String?,
    val tunnel: String?,
    val inboundBytes: Long,
    val outboundBytes: Long,
    val srtStats: SrtConnStats?,
) {
    val canKick: Boolean get() = protocol.connKickEndpoint != null
    val isSrt: Boolean get() = protocol == SessionProtocol.SRT
}

data class GlobalConfigSnapshot(
    val logLevel: String = "info",
    val api: Boolean = true,
    val apiAddress: String = ":9997",
    val metrics: Boolean = false,
    val pprof: Boolean = false,
    val rtsp: Boolean = true,
    val rtspAddress: String = ":8554",
    val rtmp: Boolean = true,
    val rtmpAddress: String = ":1935",
    val hls: Boolean = true,
    val hlsAddress: String = ":8888",
    val hlsVariant: String = "lowLatency",
    val webrtc: Boolean = true,
    val webrtcAddress: String = ":8889",
    val srt: Boolean = true,
    val srtAddress: String = ":8890",
    val readTimeout: String = "10s",
    val writeTimeout: String = "10s",
    val rawJson: String = "{}",
)

data class ServerInfo(
    val version: String,
    val started: String?,
) {
    val uptimeLabel: String?
        get() = FormatUtils.formatUptime(FormatUtils.parseIsoOffsetToEpochMs(started))
}

data class InternalUserPermission(
    val action: String,
    val path: String = "",
)

data class InternalUser(
    val id: String,
    val pos: Int,
    val user: String,
    val pass: String,
    val ips: List<String>,
    val permissions: List<InternalUserPermission>,
)

data class InternalUserInput(
    val user: String,
    val pass: String,
    val ips: List<String>,
    val permissions: List<InternalUserPermission>,
)

data class RecordingSegment(
    val start: String,
    val durationSeconds: Double?,
)

data class Recording(
    val name: String,
    val segments: List<RecordingSegment>,
)

data class PathTrackInfo(
    val codec: String,
    val codecProps: Map<String, String>,
)

data class PathDetail(
    val name: String,
    val confName: String,
    val online: Boolean,
    val onlineTime: String?,
    val available: Boolean,
    val availableTime: String?,
    val recording: Boolean,
    val source: PathSource?,
    val tracks: List<PathTrackInfo>,
    val readerCount: Long,
    val inboundBytes: Long,
    val outboundBytes: Long,
    val inboundFramesInError: Long,
    val forwardDestCount: Long,
)

// #8: một đích chuyển tiếp (forward) của path — /v3/paths/forward-dests/list?path=X.
// Đã test thực tế v1.22.1: dest tồn tại ngay từ lúc cấu hình (state idle), forwarding
// khi có stream, error + lastError khi đích không tới được; typeSpecific có thể null.
data class ForwardDestItem(
    val id: String,
    val state: String,      // idle | forwarding | error
    val type: String,       // rtmp | rtsp | srt | moq | webRTC
    val dest: String,       // conf.dest — URL đích
    val lastError: String,
    val outboundBytes: Long,
    val remoteAddr: String, // typeSpecific.remoteAddr — rỗng khi chưa kết nối
)

enum class StreamProtocol(val label: String) {
    HLS("HLS"),
    RTSP("RTSP"),
    WEBRTC("WebRTC"),
    CUSTOM("URL"),
}

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data object Connecting : ConnectionState
    data class Connected(
        val lastUpdatedEpochMs: Long,
        val latencyMs: Long,
    ) : ConnectionState
    data class Error(
        val message: String,
        val statusCode: Int? = null,
    ) : ConnectionState
}

data class TelemetryAggregate(
    val totalPaths: Int = 0,
    val activePaths: Int = 0,
    val totalViewers: Int = 0,
    val totalRxBitrateBps: Double = 0.0,
    val totalTxBitrateBps: Double = 0.0,
    val totalBytesReceived: Long = 0L,
    val totalBytesSent: Long = 0L,
    val rxHistory: List<Float> = emptyList(),
    val txHistory: List<Float> = emptyList(),
)

object FormatUtils {
    fun formatBitrate(bps: Double): String {
        if (bps <= 0.0 || bps.isNaN() || bps.isInfinite()) return "0 kbps"
        return when {
            bps >= 1_000_000_000.0 -> String.format(Locale.US, "%.2f Gbps", bps / 1_000_000_000.0)
            bps >= 1_000_000.0 -> String.format(Locale.US, "%.2f Mbps", bps / 1_000_000.0)
            bps >= 1_000.0 -> String.format(Locale.US, "%.0f kbps", bps / 1_000.0)
            else -> String.format(Locale.US, "%.0f bps", bps)
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        val tb = gb * 1024.0
        return when {
            bytes >= tb -> String.format(Locale.US, "%.2f TB", bytes / tb)
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun sourceTypeLabel(raw: String?): String = when (raw) {
        "rtspSession" -> "RTSP"
        "rtspsSession" -> "RTSPS"
        "rtspSource" -> "RTSP Source"
        "rtmpConn" -> "RTMP"
        "rtmpsConn" -> "RTMPS"
        "rtmpSource" -> "RTMP Source"
        "hlsSource" -> "HLS Source"
        "webRTCSession" -> "WebRTC"
        "webRTCSource" -> "WebRTC Source"
        "srtConn" -> "SRT"
        "srtSource" -> "SRT Source"
        "udpSource" -> "UDP"
        "rpiCameraSource" -> "RPi Cam"
        "moqSession" -> "MoQ"
        "moqSource" -> "MoQ Source"
        "mpegtsSource" -> "MPEG-TS"
        "rtpSource" -> "RTP"
        "redirect" -> "Redirect"
        null, "" -> "Chờ nguồn"
        else -> raw
    }

    fun readerTypeLabel(raw: String): String = when (raw) {
        "rtspSession" -> "RTSP"
        "rtspsSession" -> "RTSPS"
        "rtmpConn" -> "RTMP"
        "rtmpsConn" -> "RTMPS"
        "hlsSession" -> "HLS"
        "hlsMuxer" -> "HLS" // server cu
        "webRTCSession" -> "WebRTC"
        "srtConn" -> "SRT"
        "rtspConn" -> "RTSP"
        "rtspsConn" -> "RTSPS"
        "moqSession" -> "MoQ"
        "hidden" -> "Ẩn"
        else -> raw
    }

    fun shortReadyTime(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        return iso.substringAfter('T', iso).substringBefore('.').substringBefore('Z')
    }

    /**
     * Parse ISO-8601 kiểu Go ("2026-12-22T12:54:02.98399+07:00") sang epoch millis
     * mà không dùng java.time (minSdk 24, chưa bật desugaring).
     */
    fun parseIsoOffsetToEpochMs(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val tIdx = raw.indexOf('T')
            if (tIdx <= 0) return@runCatching null
            var rest = raw.substring(tIdx + 1)
            var offsetSec = 0
            when {
                rest.endsWith("Z") -> rest = rest.dropLast(1)
                rest.length >= 6 && (rest[rest.length - 6] == '+' || rest[rest.length - 6] == '-') -> {
                    val sign = if (rest[rest.length - 6] == '+') 1 else -1
                    val oh = rest.substring(rest.length - 5, rest.length - 3).toInt()
                    val om = rest.substring(rest.length - 2).toInt()
                    offsetSec = sign * (oh * 3600 + om * 60)
                    rest = rest.substring(0, rest.length - 6)
                }
                else -> return@runCatching null
            }
            val dot = rest.indexOf('.')
            if (dot >= 0) rest = rest.substring(0, dot)
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            val wallUtc = sdf.parse(raw.substring(0, tIdx) + "T" + rest)?.time ?: return@runCatching null
            wallUtc - offsetSec * 1000L
        }.getOrNull()
    }

    /** Uptime từ thời điểm start (epoch millis) → "3h 24m", "2d 5h", "5m", "<1m". */
    fun formatUptime(startedEpochMs: Long?, nowMs: Long = System.currentTimeMillis()): String? {
        if (startedEpochMs == null) return null
        var sec = (nowMs - startedEpochMs) / 1000
        if (sec < 0) return null // lệch đồng hồ máy điện thoại vs server — ẩn cho đỡ nhiễu
        val d = sec / 86400
        sec %= 86400
        val h = sec / 3600
        sec %= 3600
        val m = sec / 60
        return when {
            d > 0 -> "${d}d ${h}h"
            h > 0 -> "${h}h ${m}m"
            m > 0 -> "${m}m"
            else -> "<1m"
        }
    }

    /** "2026-12-22T14:58:51+07:00" → "22/12 14:58:51" theo giờ máy người dùng. */
    fun formatSegmentStart(iso: String?): String {
        val ms = parseIsoOffsetToEpochMs(iso) ?: return iso?.takeIf { it.isNotBlank() } ?: "—"
        return SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()).format(Date(ms))
    }

    /** Duration (giây, double) → "5.9s" / "3m 12s" / "1h 05m"; null (MPEG-TS) → "—". */
    fun formatDurationSeconds(sec: Double?): String {
        if (sec == null) return "—"
        val s = sec.toLong()
        return when {
            sec < 60 -> String.format(Locale.US, "%.1fs", sec)
            s < 3600 -> "${s / 60}m ${(s % 60).toString().padStart(2, '0')}s"
            else -> "${s / 3600}h ${((s % 3600) / 60).toString().padStart(2, '0')}m"
        }
    }
}
