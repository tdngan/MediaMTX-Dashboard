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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.id.tdngan.mediamtxdashboard.data.model.PathConfigItem
import vn.id.tdngan.mediamtxdashboard.ui.components.PathDetailDialog
import vn.id.tdngan.mediamtxdashboard.ui.components.ProtocolTag
import vn.id.tdngan.mediamtxdashboard.ui.state.MainUiState
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxTheme

@Composable
fun PathsScreen(
    state: MainUiState,
    onAddPath: (PathConfigItem) -> Unit,
    onUpdatePath: (PathConfigItem) -> Unit,
    onDeletePath: (String) -> Unit,
    onPreviewPath: (String) -> Unit,
    onOpenDetail: (String) -> Unit,
    onCloseDetail: () -> Unit,
    onRefreshDetail: () -> Unit,
    onOpenServerSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<PathConfigItem?>(null) }
    var confirmDeleteName by remember { mutableStateOf<String?>(null) }

    val runtimeByName = remember(state.runtimePaths) {
        state.runtimePaths.associateBy { it.name }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Quản lý cấu hình Paths",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "Thêm, sửa hoặc xóa path qua /v3/config/paths/*",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (state.activeProfile == null) {
                item(key = "no_server") {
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
                            Icon(Icons.Rounded.Route, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Text("Chưa kết nối máy chủ MediaMTX", style = MaterialTheme.typography.titleMedium)
                            Button(onClick = onOpenServerSheet) {
                                Text("Kết nối ngay")
                            }
                        }
                    }
                }
            } else if (state.pathConfigs.isEmpty()) {
                item(key = "empty_cfg") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MtxTheme.colors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Chưa có cấu hình path riêng", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Nhấn nút + để thêm path nguồn kéo RTSP/RTMP/HLS hoặc cấu hình ghi hình.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(state.pathConfigs, key = { it.name }) { cfg ->
                    val runtime = runtimeByName[cfg.name]
                    val mtx = MtxTheme.colors
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, mtx.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("path_config_card_${cfg.name}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = cfg.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (runtime?.ready == true) {
                                    ProtocolTag("LIVE", mtx.live, mtx.liveContainer)
                                } else {
                                    ProtocolTag("CONFIG", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceContainerHigh)
                                }
                            }

                            Text(
                                text = "Nguồn: ${cfg.source.ifBlank { "publisher" }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (cfg.sourceOnDemand) {
                                    ProtocolTag("On-Demand", mtx.warning, mtx.warningContainer)
                                }
                                if (cfg.record) {
                                    Surface(
                                        color = mtx.dangerContainer,
                                        shape = MaterialTheme.shapes.extraSmall,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(Icons.Rounded.FiberManualRecord, null, tint = mtx.danger, modifier = Modifier.size(10.dp))
                                            Text("REC (${cfg.recordFormat})", style = MaterialTheme.typography.labelSmall, color = mtx.danger)
                                        }
                                    }
                                }
                                if (cfg.maxReaders > 0) {
                                    ProtocolTag("Max ${cfg.maxReaders} viewer", mtx.accentAlt, mtx.accentAltContainer)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { onOpenDetail(cfg.name) },
                                    modifier = Modifier.testTag("path_cfg_detail_${cfg.name}"),
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = "Chi tiết path")
                                }
                                IconButton(
                                    onClick = { onPreviewPath(cfg.name) },
                                    modifier = Modifier.testTag("path_cfg_preview_${cfg.name}"),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Xem trước path")
                                }
                                IconButton(
                                    onClick = {
                                        editingItem = cfg
                                        showEditorDialog = true
                                    },
                                    modifier = Modifier.testTag("path_cfg_edit_${cfg.name}"),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Sửa path")
                                }
                                if (cfg.name != "all_others" && cfg.name != "all") {
                                    IconButton(
                                        onClick = { confirmDeleteName = cfg.name },
                                        modifier = Modifier.testTag("path_cfg_delete_${cfg.name}"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Xóa path",
                                            tint = mtx.danger,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.activeProfile != null) {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    showEditorDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("add_path_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Thêm path mới")
            }
        }
    }

    if (showEditorDialog) {
        PathConfigDialog(
            editing = editingItem,
            onDismiss = { showEditorDialog = false },
            onSave = { item ->
                showEditorDialog = false
                if (editingItem == null) onAddPath(item) else onUpdatePath(item)
            },
        )
    }

    state.pathDetailName?.let { detailName ->
        PathDetailDialog(
            state = state,
            pathName = detailName,
            onRefresh = onRefreshDetail,
            onClose = onCloseDetail,
            onPreview = {
                onCloseDetail()
                onPreviewPath(detailName)
            },
        )
    }

    confirmDeleteName?.let { nameToDelete ->
        AlertDialog(
            onDismissRequest = { confirmDeleteName = null },
            title = { Text("Xóa cấu hình path?") },
            text = { Text("Bạn có chắc muốn xóa cấu hình '$nameToDelete' khỏi MediaMTX không?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteName = null
                        onDeletePath(nameToDelete)
                    },
                ) {
                    Text("Xóa", color = MtxTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteName = null }) { Text("Hủy") }
            },
        )
    }
}

@Composable
private fun PathConfigDialog(
    editing: PathConfigItem?,
    onDismiss: () -> Unit,
    onSave: (PathConfigItem) -> Unit,
) {
    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var source by remember(editing) { mutableStateOf(editing?.source ?: "publisher") }
    var sourceOnDemand by remember(editing) { mutableStateOf(editing?.sourceOnDemand ?: false) }
    var record by remember(editing) { mutableStateOf(editing?.record ?: false) }
    var maxReaders by remember(editing) { mutableStateOf((editing?.maxReaders ?: 0).toString()) }
    var runOnReady by remember(editing) { mutableStateOf(editing?.runOnReady ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Thêm Path mới" else "Sửa Path '${editing.name}'") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    enabled = editing == null,
                    label = { Text("Tên path *") },
                    placeholder = { Text("cam1 hoặc live/studio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    label = { Text("Nguồn (source)") },
                    placeholder = { Text("publisher hoặc rtsp://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = maxReaders,
                    onValueChange = { maxReaders = it.filter(Char::isDigit) },
                    label = { Text("Giới hạn viewer (0 = không giới hạn)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = runOnReady,
                    onValueChange = { runOnReady = it },
                    label = { Text("Lệnh runOnReady (tùy chọn)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // MediaMTX >= 1.22 tu choi sourceOnDemand=true khi source la 'publisher' (400).
                    val onDemandApplicable = source.trim().isNotBlank() && source.trim() != "publisher"
                    Text(
                        text = if (onDemandApplicable) "Kéo nguồn khi có người xem (On-Demand)"
                        else "Kéo nguồn khi có người xem (chỉ áp dụng khi source là URL ngoài)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = sourceOnDemand && onDemandApplicable,
                        enabled = onDemandApplicable,
                        onCheckedChange = { sourceOnDemand = it },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Ghi hình tự động (Record fMP4)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = record, onCheckedChange = { record = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        PathConfigItem(
                            name = name.trim(),
                            source = source.trim().ifBlank { "publisher" },
                            sourceOnDemand = sourceOnDemand,
                            record = record,
                            recordFormat = editing?.recordFormat ?: "fmp4",
                            runOnInit = editing?.runOnInit ?: "",
                            runOnReady = runOnReady.trim(),
                            maxReaders = maxReaders.toIntOrNull() ?: 0,
                        )
                    )
                },
                enabled = name.isNotBlank(),
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        },
    )
}
