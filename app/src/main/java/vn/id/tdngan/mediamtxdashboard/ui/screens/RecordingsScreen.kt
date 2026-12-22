package vn.id.tdngan.mediamtxdashboard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.id.tdngan.mediamtxdashboard.data.model.FormatUtils
import vn.id.tdngan.mediamtxdashboard.data.model.Recording
import vn.id.tdngan.mediamtxdashboard.data.model.RecordingSegment
import vn.id.tdngan.mediamtxdashboard.ui.state.MainUiState
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxTheme

// Tránh render hàng trăm dòng trong một thẻ khi recordPartDuration nhỏ.
private const val MAX_SHOWN_SEGMENTS = 100

@Composable
fun RecordingsScreen(
    state: MainUiState,
    onLoad: () -> Unit,
    onDeleteSegment: (recordingName: String, segmentStart: String) -> Unit,
    onOpenServerSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Nạp lại danh sách khi mở màn / đổi máy chủ.
    LaunchedEffect(state.activeProfile?.id) { onLoad() }

    var segmentToDelete by remember { mutableStateOf<Pair<String, String>?>(null) } // (tên path, start ISO)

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
                        Text("Bản ghi hình", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "File MediaMTX ghi vào thư mục recordPath trên server",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.activeProfile != null) {
                        IconButton(onClick = onLoad) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Tải lại danh sách bản ghi")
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
                            Icon(Icons.Rounded.Videocam, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Text("Chưa kết nối máy chủ MediaMTX", style = MaterialTheme.typography.titleMedium)
                            Button(onClick = onOpenServerSheet) {
                                Text("Kết nối ngay")
                            }
                        }
                    }
                }
            } else if (state.recordingsUnsupported) {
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
                            Text("Server không hỗ trợ API bản ghi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Cần MediaMTX có endpoint /v3/recordings (bản mới). " +
                                    "Xem version server ở tab Tổng quan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (state.recordings.isEmpty()) {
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
                            Text("Chưa có bản ghi nào", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Bật record trong mediamtx.yml (record: yes ở toàn cục hoặc từng path) — " +
                                    "MediaMTX sẽ tự ghi mỗi khi có publisher đẩy stream vào.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(state.recordings, key = { it.name }) { rec ->
                    RecordingCard(
                        recording = rec,
                        onDeleteSegment = { start -> segmentToDelete = rec.name to start },
                    )
                }
            }
        }
    }

    segmentToDelete?.let { (name, start) ->
        AlertDialog(
            onDismissRequest = { segmentToDelete = null },
            title = { Text("Xóa segment?") },
            text = {
                Text(
                    "Xóa segment ${FormatUtils.formatSegmentStart(start)} của path '$name'? " +
                        "File trên server sẽ bị xóa và KHÔNG THỂ hoàn tác.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        segmentToDelete = null
                        onDeleteSegment(name, start)
                    },
                ) {
                    Text("Xóa ngay", color = MtxTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { segmentToDelete = null }) { Text("Hủy") }
            },
        )
    }
}

@Composable
private fun RecordingCard(
    recording: Recording,
    onDeleteSegment: (String) -> Unit,
) {
    val mtx = MtxTheme.colors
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
                Text(
                    text = recording.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${recording.segments.size} segment",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (recording.segments.isEmpty()) {
                Text(
                    text = "(không còn segment nào)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                // Mới nhất lên đầu; ISO-8601 cùng timezone sắp xếp đúng theo chuỗi,
                // nhưng parse về epoch vẫn an toàn hơn khi server trộn offset.
                val sorted = remember(recording.segments) {
                    recording.segments.sortedByDescending { FormatUtils.parseIsoOffsetToEpochMs(it.start) ?: 0L }
                }
                val shown = sorted.take(MAX_SHOWN_SEGMENTS)
                shown.forEach { seg ->
                    SegmentRow(segment = seg, onDelete = { onDeleteSegment(seg.start) })
                }
                if (sorted.size > shown.size) {
                    Text(
                        text = "… còn ${sorted.size - shown.size} segment cũ hơn (bấm tải lại sau khi xóa)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentRow(
    segment: RecordingSegment,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = FormatUtils.formatSegmentStart(segment.start),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = if (segment.durationSeconds == null) {
                    "MPEG-TS (không có duration)"
                } else {
                    "Dur ${FormatUtils.formatDurationSeconds(segment.durationSeconds)}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Rounded.Delete,
                contentDescription = "Xóa segment ${FormatUtils.formatSegmentStart(segment.start)}",
                tint = MtxTheme.colors.danger,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}