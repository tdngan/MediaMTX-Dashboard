package vn.id.tdngan.mediamtxdashboard.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.net.URI

@Entity(tableName = "server_profiles")
data class ServerProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val apiBaseUrl: String,
    val hlsPort: Int = 8888,
    val rtspPort: Int = 8554,
    val webrtcPort: Int = 8889,
    val username: String = "",
    val password: String = "",
    val pollIntervalSeconds: Int = 2,
    val useHttpsForStreams: Boolean = false,
    val isActive: Boolean = false,
    val lastConnectedAt: Long = 0L,
) {
    fun normalizedApiBaseUrl(): String {
        val trimmed = apiBaseUrl.trim().trimEnd('/')
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    fun hostName(): String {
        return try {
            val uri = URI(normalizedApiBaseUrl())
            uri.host ?: normalizedApiBaseUrl()
                .removePrefix("http://")
                .removePrefix("https://")
                .substringBefore(':')
                .substringBefore('/')
        } catch (_: Exception) {
            normalizedApiBaseUrl()
                .removePrefix("http://")
                .removePrefix("https://")
                .substringBefore(':')
                .substringBefore('/')
        }
    }

    fun buildHlsUrl(pathName: String): String {
        val scheme = if (useHttpsForStreams) "https" else "http"
        val cleanPath = pathName.trimStart('/')
        return "$scheme://${hostName()}:$hlsPort/$cleanPath/index.m3u8"
    }

    fun buildRtspUrl(pathName: String): String {
        val cleanPath = pathName.trimStart('/')
        val authPrefix = if (username.isNotBlank() && password.isNotBlank()) {
            "$username:$password@"
        } else {
            ""
        }
        return "rtsp://$authPrefix${hostName()}:$rtspPort/$cleanPath"
    }

    fun buildWebRtcUrl(pathName: String): String {
        val scheme = if (useHttpsForStreams) "https" else "http"
        val cleanPath = pathName.trimStart('/')
        return "$scheme://${hostName()}:$webrtcPort/$cleanPath/"
    }
}
