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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.id.tdngan.mediamtxdashboard.data.model.FormatUtils
import vn.id.tdngan.mediamtxdashboard.data.model.SessionItem
import vn.id.tdngan.mediamtxdashboard.data.model.SessionProtocol
import vn.id.tdngan.mediamtxdashboard.ui.components.ProtocolTag
import vn.id.tdngan.mediamtxdashboard.ui.state.MainUiState
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxTheme

@Composable
fun SessionsScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onKickSession: (SessionItem) -> Unit,
    onOpenServerSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedProto by remember { mutableStateOf<SessionProtocol?>(null) }
    var sessionToKick by remember { mutableStateOf<SessionItem?>(null) }

    val filtered = remember(state.sessions, selectedProto) {
        if (selectedProto == null) state.sessions
        else state.sessions.filter { it.protocol == selectedProto }
    }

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
                        Text("Phiên kết nối", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Giám sát & ngắt kết nối RTSP, RTMP, WebRTC, SRT, HLS, MoQ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.activeProfile != null) {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Làm mới phiên")
                        }
                    }
                }
            }

            if (state.activeProfile != null) {
                item(key = "filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedProto == null,
                                onClick = { selectedProto = null },
                                label = { Text("Tất cả (${state.sessions.size})", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                        items(SessionProtocol.entries) { proto ->
                            val count = state.sessions.count { it.protocol == proto }
                            FilterChip(
                                selected = selectedProto == proto,
                                onClick = { selectedProto = if (selectedProto == proto) null else proto },
                                label = { Text("${proto.label} ($count)", style = MaterialTheme.typography.labelSmall) },
                            )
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
                            Icon(Icons.Rounded.PeopleOutline, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Text("Chưa kết nối máy chủ MediaMTX", style = MaterialTheme.typography.titleMedium)
                            Button(onClick = onOpenServerSheet) {
                                Text("Kết nối ngay")
                            }
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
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
                            Text("Không có phiên hoạt động", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Các kết nối đọc/phát stream hiện tại sẽ hiển thị tại đây.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { "${it.protocol.name}-${it.id}" }) { session ->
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    ProtocolTag(
                                        label = session.protocol.label,
                                        accent = when (session.protocol) {
                                            SessionProtocol.RTSP, SessionProtocol.RTSPS -> MaterialTheme.colorScheme.primary
                                            SessionProtocol.RTMP, SessionProtocol.RTMPS -> mtx.warning
                                            SessionProtocol.WEBRTC -> mtx.live
                                            SessionProtocol.SRT -> mtx.accentAlt
                                            SessionProtocol.HLS -> MaterialTheme.colorScheme.onSurfaceVariant
                                            SessionProtocol.MOQ -> MaterialTheme.colorScheme.tertiary
                                        },
                                        container = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    )
                                    Text(
                                        text = session.path,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = session.state,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mtx.live,
                                )
                            }

                            Text(
                                text = "Địa chỉ: ${session.remoteAddr}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "RX ${FormatUtils.formatBytes(session.bytesReceived)} • TX ${FormatUtils.formatBytes(session.bytesSent)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (session.canKick) {
                                    OutlinedButton(
                                        onClick = { sessionToKick = session },
                                        border = BorderStroke(1.dp, mtx.danger.copy(alpha = 0.5f)),
                                        modifier = Modifier.testTag("kick_session_${session.id}"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.LinkOff,
                                            contentDescription = null,
                                            tint = mtx.danger,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Ngắt", color = mtx.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    sessionToKick?.let { target ->
        AlertDialog(
            onDismissRequest = { sessionToKick = null },
            title = { Text("Ngắt kết nối phiên?") },
            text = {
                Text("Ngắt kết nối ${target.protocol.label} từ ${target.remoteAddr} trên path '${target.path}'?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        sessionToKick = null
                        onKickSession(target)
                    },
                ) {
                    Text("Ngắt ngay", color = MtxTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToKick = null }) { Text("Hủy") }
            },
        )
    }
}
