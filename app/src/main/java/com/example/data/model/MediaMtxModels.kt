package com.example.data.model

import java.util.Locale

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

enum class SessionProtocol(val label: String, val kickEndpoint: String?) {
    RTSP("RTSP", "rtspsessions"),
    RTSPS("RTSPS", "rtspssessions"),
    RTMP("RTMP", "rtmpconns"),
    RTMPS("RTMPS", "rtmpsconns"),
    WEBRTC("WebRTC", "webrtcsessions"),
    SRT("SRT", "srtconns"),
    HLS("HLS", null),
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
) {
    val canKick: Boolean get() = protocol.kickEndpoint != null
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
        null, "" -> "Chờ nguồn"
        else -> raw
    }

    fun readerTypeLabel(raw: String): String = when (raw) {
        "rtspSession" -> "RTSP"
        "rtspsSession" -> "RTSPS"
        "rtmpConn" -> "RTMP"
        "rtmpsConn" -> "RTMPS"
        "hlsMuxer" -> "HLS"
        "webRTCSession" -> "WebRTC"
        "srtConn" -> "SRT"
        else -> raw
    }

    fun shortReadyTime(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        return iso.substringAfter('T', iso).substringBefore('.').substringBefore('Z')
    }
}
