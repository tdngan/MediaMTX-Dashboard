package vn.id.tdngan.mediamtxdashboard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.id.tdngan.mediamtxdashboard.data.model.InternalUser
import vn.id.tdngan.mediamtxdashboard.data.model.InternalUserInput
import vn.id.tdngan.mediamtxdashboard.data.model.InternalUserPermission
import vn.id.tdngan.mediamtxdashboard.ui.components.ProtocolTag
import vn.id.tdngan.mediamtxdashboard.ui.state.MainUiState
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxTheme

// 6 action hợp lệ của MediaMTX (AuthAction trong spec) — action lạ bị server từ chối 400.
private val AUTH_ACTIONS = listOf(
    "publish",
    "read",
    "playback",
    "api",
    "metrics",
    "pprof",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    state: MainUiState,
    onLoad: () -> Unit,
    onSaveUser: (InternalUser?, InternalUserInput) -> Unit,
    onDeleteUser: (InternalUser) -> Unit,
    onOpenServerSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Nạp lại danh sách khi mở màn / đổi máy chủ.
    LaunchedEffect(state.activeProfile?.id) { onLoad() }

    var showEditor by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<InternalUser?>(null) }
    var userToDelete by remember { mutableStateOf<InternalUser?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Người dùng & phân quyền", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Quản lý authInternalUsers trực tiếp qua Management API",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.activeProfile != null) {
                        IconButton(
                            onClick = {
                                editingUser = null
                                showEditor = true
                            },
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Thêm user",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = onLoad) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Tải lại danh sách user")
                        }
                    }
                }
            }

            if (state.activeProfile == null) {
                item(key = "disconnected") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MtxTheme.colors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Text("Chưa kết nối máy chủ MediaMTX", style = MaterialTheme.typography.titleMedium)
                            Button(onClick = onOpenServerSheet) {
                                Text("Kết nối ngay")
                            }
                        }
                    }
                }
            } else {
                item(key = "warning") {
                    val mtx = MtxTheme.colors
                    Surface(
                        color = mtx.warning.copy(alpha = 0.12f),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, mtx.warning.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                Icons.Rounded.Warning,
                                null,
                                tint = mtx.warning,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                "Thay đổi áp dụng NGAY vào server nhưng KHÔNG lưu vào mediamtx.yml — " +
                                    "restart server sẽ về cấu hình cũ. Cẩn thận khi sửa/xóa chính user " +
                                    "mà app đang dùng để kết nối (có thể mất truy cập 401).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                if (state.authUsersUnsupported) {
                    item(key = "unsupported") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MtxTheme.colors.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("Server không hỗ trợ quản lý user qua API", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Cần MediaMTX có endpoint /v3/config/internal-users (bản mới). " +
                                        "Xem version server ở tab Trang chủ.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else if (state.internalUsers.isEmpty()) {
                    item(key = "empty") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MtxTheme.colors.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("Chưa có user auth nào", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Server không có authInternalUsers nào — thêm user đầu tiên bên trên.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(state.internalUsers, key = { it.id }) { user ->
                        val mtx = MtxTheme.colors
                        var showPass by remember(user.id) { mutableStateOf(false) }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, mtx.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "#${user.pos}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = user.user.ifBlank { "(trống)" },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingUser = user
                                            showEditor = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Sửa user '${user.user}'")
                                        }
                                        IconButton(onClick = { userToDelete = user }) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Xóa user '${user.user}'",
                                                tint = mtx.danger,
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Mật khẩu:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = when {
                                            user.pass.isEmpty() -> "không đặt"
                                            showPass -> user.pass
                                            else -> "••••••"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (user.pass.isEmpty()) mtx.warning else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (user.pass.isEmpty()) null else FontWeight.Bold,
                                    )
                                    if (user.pass.isNotEmpty()) {
                                        IconButton(
                                            onClick = { showPass = !showPass },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (showPass) "Ẩn mật khẩu" else "Hiện mật khẩu",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "IP: " + if (user.ips.isEmpty()) "mọi IP" else user.ips.joinToString(", "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                if (user.permissions.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(user.permissions) { p ->
                                            ProtocolTag(
                                                label = if (p.path.isNotBlank()) "${p.action}: ${p.path}" else p.action,
                                                accent = when (p.action) {
                                                    "publish" -> MaterialTheme.colorScheme.primary
                                                    "read" -> mtx.live
                                                    "playback" -> mtx.accentAlt
                                                    "api" -> mtx.warning
                                                    "metrics" -> MaterialTheme.colorScheme.tertiary
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        UserEditorDialog(
            existing = editingUser,
            onDismiss = { showEditor = false },
            onSave = { existing, input ->
                showEditor = false
                onSaveUser(existing, input)
            },
        )
    }

    userToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            title = { Text("Xóa user auth?") },
            text = {
                Text(
                    "Xóa user '${target.user}' (pos ${target.pos})? Thay đổi áp dụng ngay vào server " +
                        "nhưng không lưu vào mediamtx.yml.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        userToDelete = null
                        onDeleteUser(target)
                    },
                ) {
                    Text("Xóa ngay", color = MtxTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { userToDelete = null }) { Text("Hủy") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserEditorDialog(
    existing: InternalUser?,
    onDismiss: () -> Unit,
    onSave: (InternalUser?, InternalUserInput) -> Unit,
) {
    var userName by remember(existing) { mutableStateOf(existing?.user ?: "any") }
    var userPass by remember(existing) { mutableStateOf(existing?.pass ?: "") }
    var ipsText by remember(existing) { mutableStateOf(existing?.ips?.joinToString(", ").orEmpty()) }
    var perms by remember(existing) {
        mutableStateOf(existing?.permissions?.associate { it.action to it.path } ?: emptyMap())
    }
    var showPass by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Thêm user auth" else "Sửa user '${existing.user}'") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("User (\"any\" = mọi người dùng)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = userPass,
                    onValueChange = { userPass = it },
                    label = { Text("Mật khẩu (trống = không cần)") },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPass) "Ẩn mật khẩu" else "Hiện mật khẩu",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ipsText,
                    onValueChange = { ipsText = it },
                    label = { Text("IP được phép (phân cách bằng dấu phẩy)") },
                    supportingText = { Text("Trống = mọi IP. Ví dụ: 10.0.0.0/24, 192.168.1.5") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Quyền:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AUTH_ACTIONS.forEach { action ->
                        FilterChip(
                            selected = action in perms,
                            onClick = {
                                perms = if (action in perms) perms - action else perms + (action to "")
                            },
                            label = { Text(action) },
                        )
                    }
                }
                Text(
                    text = "read = xem stream, playback = xem lại bản ghi, api = quản trị, " +
                        "metrics = Prometheus, pprof = debug",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AUTH_ACTIONS.filter { it in perms }.forEach { action ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = action,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.width(64.dp),
                        )
                        OutlinedTextField(
                            value = perms[action].orEmpty(),
                            onValueChange = { perms = perms + (action to it) },
                            label = { Text("path regex (trống = tất cả)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        existing,
                        InternalUserInput(
                            user = userName.trim(),
                            pass = userPass,
                            ips = ipsText.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                            permissions = AUTH_ACTIONS
                                .filter { it in perms }
                                .map { InternalUserPermission(action = it, path = perms[it].orEmpty()) },
                        ),
                    )
                },
                enabled = userName.isNotBlank(),
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        },
    )
}