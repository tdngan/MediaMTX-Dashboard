package vn.id.tdngan.mediamtxdashboard.data.model

/**
 * Show/hide path theo từng profile máy chủ — lọc thuần trong app, server không tham gia.
 * Cú pháp mỗi dòng của quy tắc:
 *  - "~regex" : khớp một phần (Regex.find) — cùng kiểu regex với permission path của MediaMTX
 *  - "chuỗi"  : khớp tiền tố (path bắt đầu bằng chuỗi)
 *  - "!quy tắc" : loại trừ — ưu tiên trên mọi dòng nhập
 * Quy tắc trống = hiện tất cả (hành vi cũ). Regex hỏng = dòng đó bị bỏ qua, không crash.
 * Unit test: app/src/test/.../PathVisibilityTest.kt (chạy trong CI bằng testDebugUnitTest).
 */
object PathVisibility {
    fun isVisible(path: String, rulesText: String): Boolean {
        val rules = rulesText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (rules.isEmpty()) return true
        // Dòng loại trừ (!...) ưu tiên trên cùng — path khớp thì ẩn bất kể dòng nhập.
        val excludes = rules.filter { it.startsWith("!") }
        if (excludes.any { matches(it.removePrefix("!"), path) }) return false
        val includes = rules.filter { !it.startsWith("!") }
        if (includes.isEmpty()) return true
        return includes.any { matches(it, path) }
    }

    private fun matches(pattern: String, path: String): Boolean {
        val p = pattern.trim()
        if (p.isEmpty()) return false
        return if (p.startsWith("~")) {
            runCatching { Regex(p.removePrefix("~")).find(path) != null }.getOrDefault(false)
        } else {
            path.startsWith(p)
        }
    }
}