package vn.id.tdngan.mediamtxdashboard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.id.tdngan.mediamtxdashboard.data.model.FormatUtils
import vn.id.tdngan.mediamtxdashboard.data.model.ForwardDestItem
import vn.id.tdngan.mediamtxdashboard.data.model.PathTrackInfo
import vn.id.tdngan.mediamtxdashboard.ui.state.MainUiState
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PathDetailDialog(
    state: MainUiState,
    pathName: String,
    onRefresh: () -> Unit,
    onClose: () -> Unit,
    onPreview: () -> Unit,
) {
    val detail = state.pathDetail
    val readers = state.pathDetailReaders
    val forwardDests = state.pathDetailForwardDests
    val runtime = state.runtimePaths.find { it.name == pathName }
    val mtx = MtxTheme.colors

    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Chi tiết '$pathName'",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Tải lại chi tiết")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    state.isLoadingPathDetail && detail == null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Đang tải chi tiết…", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    state.pathDetailNotFound && detail == null -> {
                        Text(
                            text = "Path chưa hoạt động trên server",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Chưa có publisher đẩy stream vào (hoặc path không tồn tại). " +
                                "Path cấu hình chờ nguồn sẽ chỉ xuất hiện ở đây khi có stream chạy.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (runtime != null) {
                            Text(
                                text = "App vẫn thấy path này trong danh sách runtime — nhấn tải lại để lấy snapshot mới.",
                                style = MaterialTheme.typography.labelSmall,
                                color = mtx.warning,
                            )
                        }
                    }

                    detail != null -> {
                        // Trạng thái
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (detail.online) {
                                ProtocolTag("ONLINE", mtx.live, mtx.liveContainer)
                            } else {
                                ProtocolTag(
                                    "OFFLINE",
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                )
                            }
                            if (detail.recording) {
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
                                        Text("ĐANG GHI", style = MaterialTheme.typography.labelSmall, color = mtx.danger)
                                    }
                                }
                            }
                        }
                        detail.onlineTime?.let {
                            Text(
                                text = "Online từ ${FormatUtils.formatSegmentStart(it)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (detail.confName.isNotBlank() && detail.confName != detail.name) {
                            Text(
                                text = "Khớp block cấu hình: ${detail.confName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // Nguồn
                        SectionLabel("Nguồn")
                        val src = detail.source
                        Text(
                            text = if (src == null) {
                                "Chờ nguồn (chưa có publisher)"
                            } else {
                                "${FormatUtils.sourceTypeLabel(src.type)}${src.id.takeIf { it.isNotBlank() }?.let { " · ${it.take(8)}…" } ?: ""}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )

                        // Track
                        SectionLabel("Track")
                        if (detail.tracks.isEmpty()) {
                            Text(
                                text = "Chưa có track (chưa nhận được stream)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            detail.tracks.forEach { track ->
                                Text(
                                    text = formatTrack(track),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }

                        // Luồng dữ liệu
                        SectionLabel("Luồng dữ liệu")
                        Text(
                            text = "RX ${FormatUtils.formatBytes(detail.inboundBytes)} • TX ${FormatUtils.formatBytes(detail.outboundBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (runtime != null && (runtime.rxBitrateBps > 0.0 || runtime.txBitrateBps > 0.0)) {
                            Text(
                                text = "Bitrate: RX ${FormatUtils.formatBitrate(runtime.rxBitrateBps)} • TX ${FormatUtils.formatBitrate(runtime.txBitrateBps)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (detail.inboundFramesInError > 0) {
                            Text(
                                text = "⚠ Frames lỗi đầu vào: ${detail.inboundFramesInError} (nguồn đẩy stream kém chất lượng)",
                                style = MaterialTheme.typography.labelSmall,
                                color = mtx.warning,
                            )
                        }
                        // Chuyển tiếp (forward) — #8: /v3/paths/forward-dests/list?path=X
                        if (forwardDests.isNotEmpty()) {
                            SectionLabel("Chuyển tiếp (${forwardDests.size} đích)")
                            forwardDests.forEach { fd -> ForwardDestRow(fd) }
                        } else if (detail.forwardDestCount > 0) {
                            Text(
                                text = "Đang forward tới ${detail.forwardDestCount} đích (server cũ — chưa xem được chi tiết)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // Ai đang xem
                        SectionLabel("Ai đang xem (${readers.size})")
                        if (readers.isEmpty()) {
                            Text(
                                text = "Chưa có ai xem path này",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            val grouped = readers.groupingBy { it.type }.eachCount()
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                grouped.forEach { (type, count) ->
                                    ProtocolTag(
                                        label = if (count > 1) "${FormatUtils.readerTypeLabel(type)} ×$count" else FormatUtils.readerTypeLabel(type),
                                        accent = readerAccent(type),
                                        container = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    )
                                }
                            }
                            readers.take(8).forEach { r ->
                                Text(
                                    text = "• ${FormatUtils.readerTypeLabel(r.type)} · ${r.id.take(8)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (readers.size > 8) {
                                Text(
                                    text = "… còn ${readers.size - 8} reader nữa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = "Không tải được chi tiết path — thử nhấn tải lại.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (detail?.online == true) {
                TextButton(onClick = onPreview) {
                    Text("Xem preview")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("Đóng") }
        },
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
}

// #8: một đích chuyển tiếp — badge trạng thái + URL đích + loại/remoteAddr/TX + lastError.
@Composable
private fun ForwardDestRow(fd: ForwardDestItem) {
    val mtx = MtxTheme.colors
    val (label, accent, container) = when (fd.state) {
        "forwarding" -> Triple("ĐANG GỬI", mtx.live, mtx.liveContainer)
        "error" -> Triple("LỖI", mtx.danger, mtx.dangerContainer)
        else -> Triple("CHỜ", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceContainerHigh)
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProtocolTag(label, accent, container)
            Text(
                text = fd.dest.ifBlank { "(không có URL đích)" },
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        val meta = buildString {
            append(fd.type.uppercase())
            if (fd.remoteAddr.isNotBlank()) append(" · ${fd.remoteAddr}")
            if (fd.outboundBytes > 0) append(" · TX ${FormatUtils.formatBytes(fd.outboundBytes)}")
        }
        Text(
            text = meta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (fd.state == "error" && fd.lastError.isNotBlank()) {
            Text(
                text = "⚠ ${fd.lastError}",
                style = MaterialTheme.typography.labelSmall,
                color = mtx.danger,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun readerAccent(type: String): Color = when (type) {
    "hlsSession", "hlsMuxer" -> MtxTheme.colors.accentAlt
    "rtmpConn", "rtmpsConn" -> MtxTheme.colors.warning
    "webRTCSession" -> MtxTheme.colors.live
    "srtConn" -> MaterialTheme.colorScheme.tertiary
    "moqSession" -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}

// "H264 — 320×240, High 4:4:4 Predictive, level 1.2" / "MPEG-4 Audio — 44.1 kHz, 1 kênh"
private fun formatTrack(track: PathTrackInfo): String {
    val p = track.codecProps
    return when {
        p["width"] != null && p["height"] != null -> {
            val extra = listOfNotNull(p["profile"], p["level"]?.let { "level $it" }).joinToString(", ")
            val res = "${p["width"]}×${p["height"]}"
            if (extra.isEmpty()) "${track.codec} — $res" else "${track.codec} — $res, $extra"
        }
        p["sampleRate"] != null -> {
            val khz = p["sampleRate"]?.toDoubleOrNull()?.div(1000.0)
            val rateStr = when {
                khz == null -> "${p["sampleRate"]} Hz"
                khz == khz.toLong().toDouble() -> "${khz.toLong()} kHz"
                else -> "$khz kHz"
            }
            val ch = p["channelCount"]?.let { ", $it kênh" } ?: ""
            "${track.codec} — $rateStr$ch"
        }
        p.isNotEmpty() -> "${track.codec} — " + p.entries.joinToString(", ") { "${it.key}: ${it.value}" }
        else -> track.codec
    }
}