package vn.id.tdngan.mediamtxdashboard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import vn.id.tdngan.mediamtxdashboard.data.local.ServerProfileEntity
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerProfileSheet(
    editing: ServerProfileEntity?,
    isTesting: Boolean,
    testMessage: String?,
    onDismiss: () -> Unit,
    onTest: (ServerProfileEntity) -> Unit,
    onSave: (ServerProfileEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Fix jitter/bounce khi cuộn nội dung sheet (issuetracker 486562294): hoist
    // scrollState + nested scroll connection nuốt delta thừa trước khi sheet nhận.
    val scrollState = rememberScrollState()
    val sheetScrollConnection = rememberBottomSheetScrollConnection(scrollState)

    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var apiBaseUrl by remember(editing) { mutableStateOf(editing?.apiBaseUrl ?: "") }
    var hlsPort by remember(editing) { mutableStateOf((editing?.hlsPort ?: 8888).toString()) }
    var rtspPort by remember(editing) { mutableStateOf((editing?.rtspPort ?: 8554).toString()) }
    var webrtcPort by remember(editing) { mutableStateOf((editing?.webrtcPort ?: 8889).toString()) }
    var pollSeconds by remember(editing) { mutableStateOf((editing?.pollIntervalSeconds ?: 2).toString()) }
    var username by remember(editing) { mutableStateOf(editing?.username ?: "") }
    var password by remember(editing) { mutableStateOf(editing?.password ?: "") }
    var useHttpsStreams by remember(editing) { mutableStateOf(editing?.useHttpsForStreams ?: false) }
    var visibilityRules by remember(editing) { mutableStateOf(editing?.pathVisibilityRules ?: "") }
    var passwordVisible by remember { mutableStateOf(false) }

    fun buildCandidate(): ServerProfileEntity {
        return ServerProfileEntity(
            id = editing?.id ?: 0L,
            name = name.trim().ifBlank { "MediaMTX Server" },
            apiBaseUrl = apiBaseUrl.trim(),
            hlsPort = hlsPort.toIntOrNull()?.coerceIn(1, 65535) ?: 8888,
            rtspPort = rtspPort.toIntOrNull()?.coerceIn(1, 65535) ?: 8554,
            webrtcPort = webrtcPort.toIntOrNull()?.coerceIn(1, 65535) ?: 8889,
            pollIntervalSeconds = pollSeconds.toIntOrNull()?.coerceIn(1, 30) ?: 2,
            username = username.trim(),
            password = password,
            useHttpsForStreams = useHttpsStreams,
            pathVisibilityRules = visibilityRules.trim(),
            isActive = true,
            lastConnectedAt = System.currentTimeMillis(),
        )
    }

    val isValid = apiBaseUrl.trim().isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(sheetScrollConnection) // bắt buộc TRƯỚC verticalScroll
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Dns,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (editing == null) "Kết nối máy chủ MediaMTX" else "Sửa thông tin máy chủ",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }

            Text(
                text = "Đảm bảo mục `api: yes` đã được bật trong mediamtx.yml (mặc định cổng 9997). " +
                    "Nếu máy chủ giới hạn IP: thêm IP của thiết bị này vào danh sách `ips` " +
                    "của user có quyền `api` trong `authInternalUsers`.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tên hiển thị") },
                placeholder = { Text("Studio LAN / Camera Kho") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_name_input"),
            )

            OutlinedTextField(
                value = apiBaseUrl,
                onValueChange = { apiBaseUrl = it },
                label = { Text("Địa chỉ Control API *") },
                placeholder = { Text("http://192.168.1.100:9997") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_url_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = hlsPort,
                    onValueChange = { hlsPort = it.filter(Char::isDigit) },
                    label = { Text("Cổng HLS") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = rtspPort,
                    onValueChange = { rtspPort = it.filter(Char::isDigit) },
                    label = { Text("Cổng RTSP") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = webrtcPort,
                    onValueChange = { webrtcPort = it.filter(Char::isDigit) },
                    label = { Text("WebRTC") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Tài khoản (tùy chọn)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pollSeconds,
                    onValueChange = { pollSeconds = it.filter(Char::isDigit) },
                    label = { Text("Chu kỳ (giây)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f),
                )
            }

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Mật khẩu (tùy chọn)") },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) "Ẩn mật khẩu" else "Hiện mật khẩu",
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Dùng HTTPS cho stream", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Áp dụng cho URL phát HLS và WebRTC",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = useHttpsStreams,
                    onCheckedChange = { useHttpsStreams = it },
                )
            }

            OutlinedTextField(
                value = visibilityRules,
                onValueChange = { visibilityRules = it },
                label = { Text("Path hiển thị (tùy chọn)") },
                placeholder = {
                    Text(
                        "Mỗi dòng một quy tắc:\n" +
                            "~^114cam\\w+$   (regex, khớp một phần)\n" +
                            "114camtruoc        (tiền tố)\n" +
                            "!114camsau          (loại trừ)"
                    )
                },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("path_visibility_input"),
            )
            Text(
                text = "Để trống = hiện tất cả path. Quy tắc chỉ lọc giao diện trong app " +
                    "(path ẩn không xuất hiện ở mọi danh sách); phân quyền phía server giữ nguyên.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (testMessage != null) {
                val isOk = testMessage.startsWith("Kết nối thành công")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    if (isOk) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MtxTheme.colors.live,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = testMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOk) MtxTheme.colors.live else MtxTheme.colors.danger,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onTest(buildCandidate()) },
                    enabled = isValid && !isTesting,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("test_connection_button"),
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("Kiểm tra")
                }
                Button(
                    onClick = { onSave(buildCandidate()) },
                    enabled = isValid,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("save_server_button"),
                ) {
                    Text("Lưu & Kết nối")
                }
            }
        }
    }
}

// Workaround lỗi Material3 ModalBottomSheet jitter/bounce khi nội dung có phần cuộn
// được (Google issuetracker 486562294 — còn mở tính đến 2026-12): delta cuộn mà list
// bên trong không hấp thụ hết sẽ "loạt" sang drag anchored của sheet khiến sheet nảy
// lên xuống, vuốt đóng phải mất nhiều lần.
//
// Chiến lược ( đối chiếu theo báo cáo bug + mở rộng cho chiều xuống ):
//  - Delta thừa hướng lên (available.y < 0 — cuộn/fling về phía cuối list): luôn nuốt
//    → sheet không bao giờ nhận → hết nảy tại biên.
//  - Delta thừa hướng xuống (available.y > 0 — hướng đóng): chỉ truyền cho sheet khi
//    list đã lên đỉnh; list còn cuộn được thì nuốt để cuộn và drag sheet không đánh
//    nhau. Kết quả: một vuốt từ trên xuống sẽ cuộn list về đỉnh, xong sheet bám theo
//    ngón tay và đóng ngay — không còn nhảy tưng tưng.
private class BottomSheetScrollConnection(
    private val scrollState: ScrollState,
) : NestedScrollConnection {
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = when {
        available.y < 0f -> available // hướng lên: nuốt (fix chính của issuetracker)
        scrollState.value <= 0 -> Offset.Zero // hướng xuống + list đỉnh: nhường sheet đóng
        else -> available // hướng xuống + list còn cuộn được: nuốt, tránh đánh nhau
    }

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
    ): Velocity = when {
        available.y < 0f -> available
        scrollState.value <= 0 -> Velocity.Zero
        else -> available
    }
}

@Composable
private fun rememberBottomSheetScrollConnection(scrollState: ScrollState): NestedScrollConnection =
    remember(scrollState) { BottomSheetScrollConnection(scrollState) }
