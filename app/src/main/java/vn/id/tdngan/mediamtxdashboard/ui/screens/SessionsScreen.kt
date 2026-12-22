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
import androidx.compose.material.icons.rounded.Link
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
import vn.id.tdngan.mediamtxdashboard.data.model.ConnItem
import vn.id.tdngan.mediamtxdashboard.data.model.FormatUtils
import vn.id.tdngan.mediamtxdashboard.data.model.SessionItem
import vn.id.tdngan.mediamtxdashboard.data.model.SessionProtocol
import vn.id.tdngan.mediamtxdashboard.ui.components.ProtocolTag
import vn.id.tdngan.mediamtxdashboard.ui.state.MainUiState
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxTheme
import java.util.Locale

@Composable
fun SessionsScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onKickSession: (SessionItem) -> Unit,
    onKickConn: (ConnItem) -> Unit,
    onOpenServerSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedProto by remember { mutableStateOf<SessionProtocol?>(null) }
    var sessionToKick by remember { mutableStateOf<SessionItem?>(null) }
    // Chế độ 'Kết nối' (#10/#5): xem conns RTSP/RTMP/SRT — kể cả conn chưa SETUP —
    // kèm thông số chất lượng link SRT (RTT, mất gói, băng thông).
    var connMode by remember { mutableStateOf(false) }
    var selectedConnProto by remember { mutableStateOf<SessionProtocol?>(null) }
    var connToKick by remember { mutableStateOf<ConnItem?>(null) }

    val filtered = remember(state.sessions, selectedProto) {
        if (selectedProto == null) state.sessions
        else state.sessions.filter { it.protocol == selectedProto }
    }
    val filteredConns = remember(state.conns, selectedConnProto) {
        if (selectedConnProto == null) state.conns
        else state.conns.filter { it.protocol == selectedConnProto }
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
                item(key = "mode_tabs") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !connMode,
                            onClick = { connMode = false },
                            label = { Text("Phiên (${state.sessions.size})", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.PeopleOutline, null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("tab_sessions"),
                        )
                        FilterChip(
                            selected = connMode,
                            onClick = { connMode = true },
                            label = { Text("Kết nối (${state.conns.size})", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Link, null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("tab_conns"),
                        )
                    }
                }
            }

            if (state.activeProfile != null) {
                item(key = "filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (connMode) {
                            item {
                                FilterChip(
                                    selected = selectedConnProto == null,
                                    onClick = { selectedConnProto = null },
                                    label = { Text("Tất cả (${state.conns.size})", style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                            items(SessionProtocol.entries.filter { it.hasConns }) { proto ->
                                val count = state.conns.count { it.protocol == proto }
                                FilterChip(
                                    selected = selectedConnProto == proto,
                                    onClick = { selectedConnProto = if (selectedConnProto == proto) null else proto },
                                    label = { Text("${proto.label} ($count)", style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        } else {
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
            } else if (connMode) {
                if (filteredConns.isEmpty()) {
                    item(key = "empty_conns") {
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
                                Icon(Icons.Rounded.Link, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                                Text("Không có kết nối nào", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Kết nối RTSP/RTMP/SRT đang hoạt động — kể cả kết nối chưa phát sinh phiên — sẽ hiện tại đây. Link SRT kèm thông số chất lượng (RTT, mất gói, băng thông).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(filteredConns, key = { "conn-${it.protocol.name}-${it.id}" }) { conn ->
                        ConnCard(conn = conn, onKick = { connToKick = conn })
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

                            // #6: chẩn đoán WebRTC — trạng thái peerConnection, ICE candidates
                            // và thống kê RTP (chỉ hiện khi server trả các trường này).
                            session.webrtcDiagnostics?.let { w ->
                                val estColor = when (w.peerConnectionEstablished) {
                                    true -> mtx.live
                                    false -> mtx.danger
                                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                val jitterText = w.inboundRtpJitter?.let {
                                    String.format(Locale.US, "%.1f", it)
                                } ?: "—"
                                val lossColor = if ((w.inboundRtpPacketsLost ?: 0) > 0) {
                                    mtx.warning
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "PeerConnection: " + when (w.peerConnectionEstablished) {
                                            true -> "đã thiết lập ✓"
                                            false -> "CHƯA thiết lập ✗"
                                            null -> "—"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = estColor,
                                    )
                                    if (w.localCandidate != null || w.remoteCandidate != null) {
                                        Text(
                                            text = "ICE: ${w.localCandidate ?: "—"} → ${w.remoteCandidate ?: "—"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = "Gói vào: ${w.inboundRtpPackets ?: 0} (mất ${w.inboundRtpPacketsLost ?: 0}, jitter $jitterText) • gói ra: ${w.outboundRtpPackets ?: 0}" +
                                            (w.outboundFramesDiscarded?.takeIf { it > 0 }?.let { " • khung loại: $it" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = lossColor,
                                    )
                                }
                            }

                            // #9: MoQ (transport, version) + HLS (isCDN) + client userAgent —
                            // chỉ hiện khi server trả trường tương ứng (đã test thực tế v1.22.1:
                            // MoQ session có transport="quic"/version="moqt-22", HLS có userAgent).
                            if (session.protocol == SessionProtocol.MOQ &&
                                (session.transport != null || session.version != null)
                            ) {
                                Text(
                                    text = "Transport: ${session.transport ?: "—"}" +
                                        (session.version?.let { " • $it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                            if (session.isCdn == true) {
                                Text(
                                    text = "⚡ Yêu cầu từ CDN (khớp hlsCDNSecret)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mtx.accentAlt,
                                )
                            }
                            session.userAgent?.let { ua ->
                                Text(
                                    text = "Client: $ua",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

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

    connToKick?.let { target ->
        AlertDialog(
            onDismissRequest = { connToKick = null },
            title = { Text("Ngắt kết nối?") },
            text = {
                Text(
                    "Ngắt kết nối ${target.protocol.label} từ ${target.remoteAddr}" +
                        (if (target.path != "—") " trên path '${target.path}'" else "") + "?",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        connToKick = null
                        onKickConn(target)
                    },
                ) {
                    Text("Ngắt ngay", color = MtxTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { connToKick = null }) { Text("Hủy") }
            },
        )
    }
}

@Composable
private fun ConnCard(conn: ConnItem, onKick: () -> Unit) {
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
                        label = conn.protocol.label,
                        accent = when (conn.protocol) {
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
                        text = conn.path,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = conn.state,
                    style = MaterialTheme.typography.labelSmall,
                    color = when (conn.state) {
                        "publish" -> mtx.live
                        "read" -> mtx.accentAlt
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            Text(
                text = buildString {
                    append("Địa chỉ: ${conn.remoteAddr}")
                    conn.user?.let { append(" • user: $it") }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            // RTSP conn: hiện trạng thái phiên — conn chưa SETUP là giá trị riêng của
            // chế độ 'Kết nối' (danh sách sessions không thấy các conn này).
            if (conn.protocol == SessionProtocol.RTSP || conn.protocol == SessionProtocol.RTSPS) {
                Text(
                    text = if (conn.sessionId != null) {
                        "Phiên RTSP: ${conn.sessionId.take(8)}…" +
                            (conn.tunnel?.takeIf { it.isNotBlank() && it != "none" }?.let { " • tunnel: $it" } ?: "")
                    } else {
                        "Chưa có phiên (kết nối mới mở, chưa SETUP/PLAY)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // SRT: thông số chất lượng link (#5 SRT monitor)
            conn.srtStats?.let { s ->
                val rttText = s.rttMs?.let {
                    if (it < 0.01) "<0.01" else String.format(Locale.US, "%.1f", it)
                } ?: "—"
                val rttColor = when {
                    s.rttMs == null -> MaterialTheme.colorScheme.onSurfaceVariant
                    s.rttMs < 50 -> mtx.live
                    s.rttMs < 150 -> mtx.warning
                    else -> mtx.danger
                }
                val lossMax = maxOf(s.receiveLossRate ?: 0.0, s.sendLossRate ?: 0.0)
                val lossColor = when {
                    lossMax <= 0.0 -> mtx.live
                    lossMax < 1.0 -> mtx.warning
                    else -> mtx.danger
                }
                fun pct(v: Double?) = v?.let { String.format(Locale.US, "%.2f", it) } ?: "—"
                fun mbps(v: Double?) = v?.let { String.format(Locale.US, "%.2f", it) } ?: "—"
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "RTT: $rttText ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = rttColor,
                    )
                    Text(
                        text = "Mất gói: Rx ${pct(s.receiveLossRate)}% • Tx ${pct(s.sendLossRate)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = lossColor,
                    )
                    Text(
                        text = "Băng thông: Tx ${mbps(s.sendMbps)} Mbps • Rx ${mbps(s.receiveMbps)} Mbps" +
                            (s.linkCapacityMbps?.takeIf { it > 0 }?.let { " • dung lượng ước tính ${mbps(it)} Mbps" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Gói: gửi ${s.packetsSent ?: 0} • nhận ${s.packetsReceived ?: 0} • truyền lại ${s.retransmits ?: 0}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "RX ${FormatUtils.formatBytes(conn.inboundBytes)} • TX ${FormatUtils.formatBytes(conn.outboundBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (conn.canKick) {
                    OutlinedButton(
                        onClick = onKick,
                        border = BorderStroke(1.dp, mtx.danger.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("kick_conn_${conn.id}"),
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
