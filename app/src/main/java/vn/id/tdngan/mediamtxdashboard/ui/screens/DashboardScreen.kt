package vn.id.tdngan.mediamtxdashboard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.id.tdngan.mediamtxdashboard.R
import vn.id.tdngan.mediamtxdashboard.data.model.ConnectionState
import vn.id.tdngan.mediamtxdashboard.data.model.FormatUtils
import vn.id.tdngan.mediamtxdashboard.data.model.PathRuntimeItem
import vn.id.tdngan.mediamtxdashboard.data.model.StreamProtocol
import vn.id.tdngan.mediamtxdashboard.ui.components.ConnectionStatusBadge
import vn.id.tdngan.mediamtxdashboard.ui.components.KpiMetricCard
import vn.id.tdngan.mediamtxdashboard.ui.components.LivePulseDot
import vn.id.tdngan.mediamtxdashboard.ui.components.ProtocolTag
import vn.id.tdngan.mediamtxdashboard.ui.components.SparklineChart
import vn.id.tdngan.mediamtxdashboard.ui.components.VideoPreviewCard
import vn.id.tdngan.mediamtxdashboard.ui.state.MainUiState
import vn.id.tdngan.mediamtxdashboard.ui.state.PathFilter
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxTheme
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    state: MainUiState,
    onOpenServerSheet: () -> Unit,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (PathFilter) -> Unit,
    onSelectPreviewPath: (String) -> Unit,
    onSelectPreviewProtocol: (StreamProtocol) -> Unit,
    onCustomPreviewUrl: (String) -> Unit,
    onReloadPreview: () -> Unit,
    onTogglePreviewExpanded: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val mtx = MtxTheme.colors

    val filteredPaths by remember(state.runtimePaths, state.searchQuery, state.pathFilter) {
        derivedStateOf {
            state.runtimePaths
                .filter { path ->
                    val matchesQuery = state.searchQuery.isBlank() ||
                        path.name.contains(state.searchQuery, ignoreCase = true) ||
                        path.source?.type?.contains(state.searchQuery, ignoreCase = true) == true
                    val matchesFilter = when (state.pathFilter) {
                        PathFilter.ALL -> true
                        PathFilter.READY -> path.ready
                        PathFilter.WITH_VIEWERS -> path.viewerCount > 0
                        PathFilter.WAITING -> !path.ready
                    }
                    matchesQuery && matchesFilter
                }
                .sortedWith(
                    compareByDescending<PathRuntimeItem> { it.ready }
                        .thenByDescending { it.viewerCount }
                        .thenByDescending { it.totalBitrateBps }
                        .thenBy { it.name }
                )
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero Studio Banner
            item(key = "hero") {
                StudioHeroBanner(
                    state = state,
                    onConnectClick = onOpenServerSheet,
                    onRefreshClick = onRefresh,
                )
            }

            // Error banner if API fails
            if (state.connectionState is ConnectionState.Error) {
                item(key = "error_banner") {
                    Surface(
                        color = mtx.dangerContainer,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, mtx.danger.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = mtx.danger,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mất kết nối API",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = mtx.danger,
                                )
                                Text(
                                    text = state.connectionState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "Sửa",
                                style = MaterialTheme.typography.labelLarge,
                                color = mtx.danger,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenServerSheet)
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }

            // KPI 2x2 Grid
            item(key = "kpi_grid") {
                val isConnected = state.connectionState is ConnectionState.Connected
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiMetricCard(
                            title = "Path đang phát",
                            value = if (isConnected) "${state.telemetry.activePaths}/${state.telemetry.totalPaths}" else "—",
                            subtitle = if (isConnected) "Sẵn sàng phát sóng" else "Chưa có dữ liệu",
                            icon = Icons.Rounded.Sensors,
                            accent = mtx.live,
                            modifier = Modifier.weight(1f),
                        )
                        KpiMetricCard(
                            title = "Tổng viewer",
                            value = if (isConnected) state.telemetry.totalViewers.toString() else "—",
                            subtitle = if (isConnected) "${state.sessions.size} phiên giao thức" else "Chưa có dữ liệu",
                            icon = Icons.Rounded.People,
                            accent = mtx.accentAlt,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiMetricCard(
                            title = "Bitrate vào (RX)",
                            value = if (isConnected) FormatUtils.formatBitrate(state.telemetry.totalRxBitrateBps) else "—",
                            subtitle = if (isConnected) "Tổng: ${FormatUtils.formatBytes(state.telemetry.totalBytesReceived)}" else "0 B",
                            icon = Icons.Rounded.ArrowDownward,
                            accent = mtx.rxColor,
                            sparkline = state.telemetry.rxHistory,
                            modifier = Modifier.weight(1f),
                        )
                        KpiMetricCard(
                            title = "Bitrate ra (TX)",
                            value = if (isConnected) FormatUtils.formatBitrate(state.telemetry.totalTxBitrateBps) else "—",
                            subtitle = if (isConnected) "Tổng: ${FormatUtils.formatBytes(state.telemetry.totalBytesSent)}" else "0 B",
                            icon = Icons.Rounded.ArrowUpward,
                            accent = mtx.txColor,
                            sparkline = state.telemetry.txHistory,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Embedded Live Video Preview Player
            item(key = "video_player") {
                VideoPreviewCard(
                    profile = state.activeProfile,
                    preview = state.preview,
                    pathCodec = state.runtimePaths.find { it.name == state.preview.pathName }?.videoCodec,
                    onSelectProtocol = onSelectPreviewProtocol,
                    onCustomUrlSubmit = onCustomPreviewUrl,
                    onReload = onReloadPreview,
                    onToggleExpanded = onTogglePreviewExpanded,
                    onNotify = onNotify,
                )
            }

            // Section header + search + filter chips
            item(key = "paths_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Danh sách Path đang phát",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Bitrate và số viewer cập nhật theo thời gian thực",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "${filteredPaths.size} path",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Tìm tên path hoặc nguồn (RTSP, RTMP…)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xóa tìm kiếm")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_search_input"),
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val chips = listOf(
                            PathFilter.ALL to "Tất cả (${state.runtimePaths.size})",
                            PathFilter.READY to "Đang phát (${state.runtimePaths.count { it.ready }})",
                            PathFilter.WITH_VIEWERS to "Có viewer (${state.runtimePaths.count { it.viewerCount > 0 }})",
                            PathFilter.WAITING to "Chờ nguồn (${state.runtimePaths.count { !it.ready }})",
                        )
                        items(chips) { (filter, label) ->
                            FilterChip(
                                selected = state.pathFilter == filter,
                                onClick = { onFilterChange(filter) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Empty / Disconnected states or real active paths list
            if (state.activeProfile == null) {
                item(key = "empty_no_server") {
                    DashboardEmptyCard(
                        title = "Chưa cấu hình máy chủ MediaMTX",
                        description = "Thêm địa chỉ Control API (mặc định cổng 9997) để bắt đầu giám sát các path đang phát, bitrate RX/TX, số lượng viewer và xem trước luồng video trực tiếp.",
                        buttonText = "Kết nối máy chủ",
                        onClick = onOpenServerSheet,
                    )
                }
            } else if (filteredPaths.isEmpty()) {
                item(key = "empty_no_paths") {
                    val title = if (state.runtimePaths.isEmpty()) {
                        "Chưa có path nào trên máy chủ"
                    } else {
                        "Không tìm thấy path phù hợp bộ lọc"
                    }
                    val desc = if (state.runtimePaths.isEmpty()) {
                        "Khi có thiết bị đẩy luồng RTSP/RTMP/WebRTC/SRT vào MediaMTX, path sẽ tự động xuất hiện tại đây."
                    } else {
                        "Thử xóa từ khóa tìm kiếm hoặc chọn bộ lọc 'Tất cả'."
                    }
                    DashboardEmptyCard(
                        title = title,
                        description = desc,
                        buttonText = if (state.runtimePaths.isEmpty()) "Làm mới ngay" else "Hiện tất cả",
                        onClick = {
                            if (state.runtimePaths.isEmpty()) onRefresh()
                            else {
                                onSearchChange("")
                                onFilterChange(PathFilter.ALL)
                            }
                        },
                    )
                }
            } else {
                items(
                    items = filteredPaths,
                    key = { it.name },
                ) { pathItem ->
                    ActivePathCard(
                        item = pathItem,
                        isSelectedPreview = state.preview.pathName == pathItem.name &&
                            state.preview.protocol != StreamProtocol.CUSTOM,
                        onPreviewClick = {
                            onSelectPreviewPath(pathItem.name)
                            val playerIndex = if (state.connectionState is ConnectionState.Error) 3 else 2
                            scope.launch {
                                listState.animateScrollToItem(index = playerIndex)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioHeroBanner(
    state: MainUiState,
    onConnectClick: () -> Unit,
    onRefreshClick: () -> Unit,
) {
    val mtx = MtxTheme.colors
    Surface(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, mtx.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_studio_hero_1797893453012),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(mtx.heroScrimStart, mtx.heroScrimEnd)
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Dns,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = "MediaMTX Dashboard",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                    }
                    ConnectionStatusBadge(state = state.connectionState)
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = state.activeProfile?.name ?: "Điều khiển MediaMTX",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.activeProfile?.normalizedApiBaseUrl()
                            ?: "API v3 • Giám sát luồng, bitrate & trình phát trực tiếp",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    state.serverInfo?.let { info ->
                        Text(
                            text = buildString {
                                append("Server ${info.version}")
                                info.uptimeLabel?.let { append(" • chạy $it") }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onConnectClick,
                        modifier = Modifier.testTag("hero_connect_button"),
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.activeProfile == null) "Kết nối server" else "Đổi / Sửa server")
                    }
                    if (state.activeProfile != null) {
                        OutlinedButton(
                            onClick = onRefreshClick,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("hero_refresh_button"),
                        ) {
                            if (state.isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Làm mới", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivePathCard(
    item: PathRuntimeItem,
    isSelectedPreview: Boolean,
    onPreviewClick: () -> Unit,
) {
    val mtx = MtxTheme.colors
    val borderColor = when {
        isSelectedPreview -> MaterialTheme.colorScheme.primary
        item.ready -> mtx.live.copy(alpha = 0.35f)
        else -> mtx.cardBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("path_card_${item.name}"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(if (isSelectedPreview) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    LivePulseDot(
                        color = if (item.ready) mtx.live else mtx.warning,
                        isActive = item.ready,
                    )
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                ProtocolTag(
                    label = if (item.ready) "PHÁT SÓNG" else "CHỜ NGUỒN",
                    accent = if (item.ready) mtx.live else mtx.warning,
                    container = if (item.ready) mtx.liveContainer else mtx.warningContainer,
                )
            }

            // Source + tracks chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProtocolTag(
                    label = "Nguồn: ${FormatUtils.sourceTypeLabel(item.source?.type)}",
                    accent = MaterialTheme.colorScheme.primary,
                    container = MaterialTheme.colorScheme.primaryContainer,
                )
                ProtocolTag(
                    label = "${item.viewerCount} viewer",
                    accent = mtx.accentAlt,
                    container = mtx.accentAltContainer,
                )
                item.tracks.take(4).forEach { track ->
                    ProtocolTag(
                        label = track,
                        accent = MaterialTheme.colorScheme.onSurfaceVariant,
                        container = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
            }

            // Bitrate RX / TX + mini sparkline
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bitrate RX",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = FormatUtils.formatBitrate(item.rxBitrateBps),
                        style = MaterialTheme.typography.titleSmall,
                        color = mtx.rxColor,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bitrate TX",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = FormatUtils.formatBitrate(item.txBitrateBps),
                        style = MaterialTheme.typography.titleSmall,
                        color = mtx.txColor,
                    )
                }
                SparklineChart(
                    values = item.bitrateHistory,
                    lineColor = if (item.ready) mtx.rxColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .width(90.dp)
                        .height(30.dp),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Bottom meta + Preview CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RX ${FormatUtils.formatBytes(item.bytesReceived)} • TX ${FormatUtils.formatBytes(item.bytesSent)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.readyTime != null) {
                        Text(
                            text = "Phát từ ${FormatUtils.shortReadyTime(item.readyTime)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onPreviewClick,
                    modifier = Modifier.testTag("preview_path_button_${item.name}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isSelectedPreview) "Đang xem" else "Xem")
                }
            }
        }
    }
}

@Composable
private fun DashboardEmptyCard(
    title: String,
    description: String,
    buttonText: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MtxTheme.colors.cardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SettingsEthernet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onClick,
                modifier = Modifier.testTag("empty_state_action_button"),
            ) {
                Text(buttonText)
            }
        }
    }
}
