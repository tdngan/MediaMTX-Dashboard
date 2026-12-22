package vn.id.tdngan.mediamtxdashboard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.id.tdngan.mediamtxdashboard.data.local.ServerProfileEntity
import vn.id.tdngan.mediamtxdashboard.data.model.PathConfigItem
import vn.id.tdngan.mediamtxdashboard.ui.components.ProtocolTag
import vn.id.tdngan.mediamtxdashboard.ui.state.MainUiState
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxTheme
import org.json.JSONObject

@Composable
fun ConfigScreen(
    state: MainUiState,
    onAddServer: () -> Unit,
    onEditServer: (ServerProfileEntity) -> Unit,
    onSelectServer: (ServerProfileEntity) -> Unit,
    onDeleteServer: (ServerProfileEntity) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleAutoPoll: (Boolean) -> Unit,
    onReloadGlobalConfig: () -> Unit,
    onPatchGlobalConfig: (JSONObject) -> Unit,
    onPatchPathDefaults: (PathConfigItem) -> Unit,
    onReloadPathDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mtx = MtxTheme.colors
    val cfg = state.globalConfig

    var rtspEnabled by remember(cfg) { mutableStateOf(cfg?.rtsp ?: true) }
    var rtmpEnabled by remember(cfg) { mutableStateOf(cfg?.rtmp ?: true) }
    var hlsEnabled by remember(cfg) { mutableStateOf(cfg?.hls ?: true) }
    var webrtcEnabled by remember(cfg) { mutableStateOf(cfg?.webrtc ?: true) }
    var srtEnabled by remember(cfg) { mutableStateOf(cfg?.srt ?: true) }
    var metricsEnabled by remember(cfg) { mutableStateOf(cfg?.metrics ?: false) }
    var pprofEnabled by remember(cfg) { mutableStateOf(cfg?.pprof ?: false) }
    var logLevel by remember(cfg) { mutableStateOf(cfg?.logLevel ?: "info") }

    // #7: form 'Mặc định cho path mới' — remember(pd) tự đồng bộ lại khi server trả dữ liệu mới.
    val pd = state.pathDefaults
    var pdSource by remember(pd) { mutableStateOf(pd?.source ?: "publisher") }
    var pdOnDemand by remember(pd) { mutableStateOf(pd?.sourceOnDemand ?: false) }
    var pdRecord by remember(pd) { mutableStateOf(pd?.record ?: false) }
    var pdFormat by remember(pd) { mutableStateOf(pd?.recordFormat ?: "fmp4") }
    var pdMaxReaders by remember(pd) { mutableStateOf((pd?.maxReaders ?: 0).toString()) }
    var pdRunInit by remember(pd) { mutableStateOf(pd?.runOnInit ?: "") }
    var pdRunReady by remember(pd) { mutableStateOf(pd?.runOnReady ?: "") }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Cấu hình & Máy chủ", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Quản lý hồ sơ kết nối API và tùy chỉnh cấu hình toàn cục MediaMTX",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Saved server profiles
            item(key = "servers_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Máy chủ MediaMTX đã lưu", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = onAddServer,
                        modifier = Modifier.testTag("config_add_server_button"),
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Thêm")
                    }
                }
            }

            if (state.profiles.isEmpty()) {
                item(key = "no_profiles") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, mtx.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Chưa có máy chủ nào được lưu", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Nhấn 'Thêm' để lưu thông tin Control API, cổng HLS, RTSP, WebRTC và xác thực Basic Auth.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(state.profiles, key = { it.id }) { profile ->
                    val isActive = state.activeProfile?.id == profile.id
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary else mtx.cardBorder,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        profile.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isActive) {
                                        ProtocolTag("Đang chọn", mtx.live, mtx.liveContainer)
                                    }
                                }
                                Text(
                                    profile.normalizedApiBaseUrl(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "HLS:${profile.hlsPort}  RTSP:${profile.rtspPort}  WebRTC:${profile.webrtcPort}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (!isActive) {
                                IconButton(onClick = { onSelectServer(profile) }) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Chọn máy chủ", tint = mtx.live)
                                }
                            }
                            IconButton(onClick = { onEditServer(profile) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Sửa máy chủ")
                            }
                            IconButton(onClick = { onDeleteServer(profile) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa máy chủ", tint = mtx.danger)
                            }
                        }
                    }
                }
            }

            // Global MediaMTX Config Editor
            if (cfg != null) {
                item(key = "global_config") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, mtx.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Cấu hình toàn cục MediaMTX", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "/v3/config/global/patch",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(onClick = onReloadGlobalConfig) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Tải lại cấu hình")
                                }
                            }

                            ConfigSwitchRow("RTSP Server", cfg.rtspAddress, rtspEnabled) { rtspEnabled = it }
                            ConfigSwitchRow("RTMP Server", cfg.rtmpAddress, rtmpEnabled) { rtmpEnabled = it }
                            ConfigSwitchRow("HLS Server (${cfg.hlsVariant})", cfg.hlsAddress, hlsEnabled) { hlsEnabled = it }
                            ConfigSwitchRow("WebRTC Server", cfg.webrtcAddress, webrtcEnabled) { webrtcEnabled = it }
                            ConfigSwitchRow("SRT Server", cfg.srtAddress, srtEnabled) { srtEnabled = it }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ConfigSwitchRow("Prometheus Metrics", "Endpoint /metrics", metricsEnabled) { metricsEnabled = it }
                            ConfigSwitchRow("Go Pprof Diagnostics", "Endpoint /debug/pprof", pprofEnabled) { pprofEnabled = it }

                            OutlinedTextField(
                                value = logLevel,
                                onValueChange = { logLevel = it },
                                label = { Text("Mức log (error / warn / info / debug)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    val patch = JSONObject().apply {
                                        put("rtsp", rtspEnabled)
                                        put("rtmp", rtmpEnabled)
                                        put("hls", hlsEnabled)
                                        put("webrtc", webrtcEnabled)
                                        put("srt", srtEnabled)
                                        put("metrics", metricsEnabled)
                                        put("pprof", pprofEnabled)
                                        if (logLevel.isNotBlank()) put("logLevel", logLevel.trim())
                                    }
                                    onPatchGlobalConfig(patch)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_global_config_button"),
                            ) {
                                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Áp dụng cấu hình lên MediaMTX")
                            }
                        }
                    }
                }
            }

            // #7: Mặc định cho path mới — GET/PATCH /v3/config/path-defaults.
            // Đã test thực tế v1.22.1: PATCH merge từng phần; mặc định record=true được
            // path MỚI kế thừa ngay (recording=True + segment xuất hiện trong recordings).
            if (state.activeProfile != null) {
                item(key = "path_defaults") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, mtx.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Mặc định cho path mới", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "/v3/config/path-defaults — áp dụng cho mọi path thêm sau này",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = onReloadPathDefaults) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Tải lại mặc định path")
                                }
                            }
                            if (pd == null) {
                                Text(
                                    "Chưa đọc được mặc định path — server cũ không có endpoint này, hoặc chưa tải (thử nút làm mới).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                OutlinedTextField(
                                    value = pdSource,
                                    onValueChange = { pdSource = it },
                                    label = { Text("Nguồn (source): publisher / rtsp://… / wheel://…") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pd_source"),
                                )
                                ConfigSwitchRow(
                                    "Phát theo yêu cầu (sourceOnDemand)",
                                    "Server chỉ kéo nguồn khi có người xem — bị ép tắt khi source là publisher",
                                    pdOnDemand,
                                ) { pdOnDemand = it }
                                ConfigSwitchRow(
                                    "Tự động ghi hình (record)",
                                    "Path mới tự ghi theo recordPath mặc định của server",
                                    pdRecord,
                                ) { pdRecord = it }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = pdFormat,
                                        onValueChange = { pdFormat = it },
                                        label = { Text("Định dạng ghi (fmp4 / mpegts)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = pdMaxReaders,
                                        onValueChange = { pdMaxReaders = it.filter { c -> c.isDigit() } },
                                        label = { Text("Max readers (0 = không giới hạn)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                OutlinedTextField(
                                    value = pdRunInit,
                                    onValueChange = { pdRunInit = it },
                                    label = { Text("runOnInit — lệnh chạy khi path khởi động") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = pdRunReady,
                                    onValueChange = { pdRunReady = it },
                                    label = { Text("runOnReady — lệnh chạy khi path sẵn sàng") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        onPatchPathDefaults(
                                            pd.copy(
                                                source = pdSource,
                                                sourceOnDemand = pdOnDemand,
                                                record = pdRecord,
                                                recordFormat = pdFormat,
                                                maxReaders = pdMaxReaders.toIntOrNull() ?: 0,
                                                runOnInit = pdRunInit,
                                                runOnReady = pdRunReady,
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("apply_path_defaults_button"),
                                ) {
                                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Áp dụng mặc định path")
                                }
                            }
                        }
                    }
                }
            }

            // App preferences
            item(key = "app_prefs") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, mtx.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Tùy chọn ứng dụng", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.DarkMode, null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Giao diện tối (Studio Dark)", style = MaterialTheme.typography.titleSmall)
                                    Text("Khuyến nghị cho phòng điều khiển phát sóng", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = state.darkTheme,
                                onCheckedChange = onToggleDarkTheme,
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Sync, null, tint = mtx.live)
                                Column {
                                    Text("Tự động làm mới API", style = MaterialTheme.typography.titleSmall)
                                    Text("Tính toán bitrate & viewer liên tục", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = state.autoPollEnabled,
                                onCheckedChange = onToggleAutoPoll,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
