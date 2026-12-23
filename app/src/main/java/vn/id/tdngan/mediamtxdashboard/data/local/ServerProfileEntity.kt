package vn.id.tdngan.mediamtxdashboard.data.local

import android.util.Base64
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
    // Show/hide path theo profile — lọc thuần trong app (xem PathVisibility).
    // Trống = hiện tất cả; mỗi dòng: ~regex | tiền tố | !loại trừ.
    val pathVisibilityRules: String = "",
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
        val base = "$scheme://${hostName()}:$hlsPort/$cleanPath/index.m3u8"
        // Nếu profile có user/pass thì phụ thêm cookieCheck=1: MediaMTX HLS trả 302
        // redirect sang ?cookieCheck=1 cho request đầu tiên chưa có cookie. Tự xin
        // thẳng URL đó sẽ không có redirect (khi redirect, HttpURLConnection của
        // Android có thể làm rơi header Authorization — đã verify trên MediaMTX
        // v1.22.1: không cred = 401, có Basic cred + cookieCheck=1 = 200 không redirect).
        val suffix = if (username.isNotBlank() && password.isNotBlank()) "?cookieCheck=1" else ""
        return base + suffix
    }

    /**
     * Header "Authorization: Basic <base64(user:pass)>" cho các giao thức gửi
     * credential bằng header HTTP (HLS: bắt buộc cho cả playlist lẫn request
     * segment). Trả về null nếu profile không có user/pass.
     */
    fun basicAuthHeader(): String? {
        if (username.isBlank() || password.isBlank()) return null
        val token = Base64.encodeToString(
            "$username:$password".toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP,
        )
        return "Basic $token"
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
