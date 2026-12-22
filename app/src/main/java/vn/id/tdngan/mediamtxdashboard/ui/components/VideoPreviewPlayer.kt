package vn.id.tdngan.mediamtxdashboard.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import vn.id.tdngan.mediamtxdashboard.data.local.ServerProfileEntity
import vn.id.tdngan.mediamtxdashboard.data.model.StreamProtocol
import vn.id.tdngan.mediamtxdashboard.ui.state.PreviewState
import vn.id.tdngan.mediamtxdashboard.ui.theme.MtxTheme

@OptIn(UnstableApi::class)
@Composable
fun VideoPreviewCard(
    profile: ServerProfileEntity?,
    preview: PreviewState,
    pathCodec: String? = null,
    onSelectProtocol: (StreamProtocol) -> Unit,
    onCustomUrlSubmit: (String) -> Unit,
    onReload: () -> Unit,
    onToggleExpanded: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resolvedUrl = preview.resolveStreamUrl(profile)
    // Không gửi header Authorization của profile cho URL CUSTOM (host bất kỳ —
    // nguy cơ lộ credential sang server khác). URL HLS/RTSP luôn build từ profile
    // nên an toàn khi gửi.
    val authHeader =
        if (preview.protocol == StreamProtocol.CUSTOM) null else profile?.basicAuthHeader()
    // Cảnh báo H265/HEVC qua RTSP: media3 (ExoPlayer) chỉ đảm bảo H264/AAC/AC3 cho
    // RTSP; H265 qua RTSP thường bị client tự ngắt ngay sau khi bắt đầu phát, trong
    // khi HLS xem H265 bình thường (giải mã HEVC bằng phần cứng).
    val hevcRtspWarning = preview.protocol == StreamProtocol.RTSP &&
        !pathCodec.isNullOrBlank() &&
        (pathCodec.contains("265", ignoreCase = true) ||
            pathCodec.contains("hevc", ignoreCase = true))
    var isFullscreen by remember { mutableStateOf(false) }
    var showCustomUrlDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("video_preview_card"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MtxTheme.colors.cardBorder),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.LiveTv,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Xem trước trực tiếp",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            preview.protocol == StreamProtocol.CUSTOM && preview.customUrl.isNotBlank() -> preview.customUrl
                            preview.pathName != null -> "Path: ${preview.pathName}"
                            else -> "Chọn một path để phát thử"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { showCustomUrlDialog = true },
                    modifier = Modifier.testTag("preview_custom_url_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Nhập URL tùy chỉnh",
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.testTag("preview_toggle_expand_button"),
                ) {
                    Icon(
                        imageVector = if (preview.isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (preview.isExpanded) "Thu gọn trình phát" else "Mở rộng trình phát",
                    )
                }
            }

            AnimatedVisibility(visible = preview.isExpanded) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    // Protocol chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StreamProtocol.entries.forEach { proto ->
                            FilterChip(
                                selected = preview.protocol == proto,
                                onClick = {
                                    if (proto == StreamProtocol.CUSTOM && preview.customUrl.isBlank()) {
                                        showCustomUrlDialog = true
                                    } else {
                                        onSelectProtocol(proto)
                                    }
                                },
                                label = {
                                    Text(
                                        text = proto.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("preview_proto_${proto.name.lowercase()}"),
                            )
                        }
                    }

                    AnimatedVisibility(visible = hevcRtspWarning) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MtxTheme.colors.warning,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Path này dùng H265/HEVC — RTSP không ổn định với H265 trên trình phát của app; HLS vẫn xem bình thường.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { onSelectProtocol(StreamProtocol.HLS) }) {
                                Text("Chuyển HLS", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Video surface area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(MaterialTheme.shapes.medium)
                            .background(Color(0xFF05080E)),
                    ) {
                        when {
                            resolvedUrl.isNullOrBlank() -> {
                                EmptyPlayerOverlay(
                                    title = "Chưa có nguồn phát được chọn",
                                    subtitle = "Kết nối MediaMTX và chạm nút \"Xem\" trên bất kỳ path đang phát nào, hoặc nhập URL HLS/RTSP tùy chỉnh.",
                                    onCustomUrlClick = { showCustomUrlDialog = true },
                                )
                            }
                            preview.protocol == StreamProtocol.WEBRTC -> {
                                WebRtcFallbackOverlay(
                                    url = resolvedUrl,
                                    onCopy = {
                                        copyToClipboard(context, "WebRTC URL", resolvedUrl)
                                        onNotify("Đã sao chép URL WebRTC")
                                    },
                                    onOpenBrowser = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(resolvedUrl)))
                                        }.onFailure {
                                            onNotify("Không mở được trình duyệt: ${it.message}")
                                        }
                                    },
                                )
                            }
                            !isFullscreen -> {
                                ExoPlayerSurface(
                                    streamUrl = resolvedUrl,
                                    isRtsp = resolvedUrl.startsWith("rtsp://", ignoreCase = true) ||
                                        resolvedUrl.startsWith("rtsps://", ignoreCase = true),
                                    authHeader = authHeader,
                                    reloadNonce = preview.reloadNonce,
                                    isFullscreen = false,
                                    onToggleFullscreen = { isFullscreen = true },
                                    onReload = onReload,
                                    onSwitchFallback = {
                                        val next = if (preview.protocol == StreamProtocol.HLS) {
                                            StreamProtocol.RTSP
                                        } else {
                                            StreamProtocol.HLS
                                        }
                                        onSelectProtocol(next)
                                    },
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Đang phát toàn màn hình…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        }
                    }

                    if (!resolvedUrl.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = resolvedUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, "Stream URL", resolvedUrl)
                                    onNotify("Đã sao chép URL stream")
                                },
                                modifier = Modifier.testTag("copy_stream_url_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Sao chép URL stream",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }

    if (isFullscreen && !resolvedUrl.isNullOrBlank() && preview.protocol != StreamProtocol.WEBRTC) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                ExoPlayerSurface(
                    streamUrl = resolvedUrl,
                    isRtsp = resolvedUrl.startsWith("rtsp://", ignoreCase = true) ||
                        resolvedUrl.startsWith("rtsps://", ignoreCase = true),
                    authHeader = authHeader,
                    reloadNonce = preview.reloadNonce,
                    isFullscreen = true,
                    onToggleFullscreen = { isFullscreen = false },
                    onReload = onReload,
                    onSwitchFallback = {
                        isFullscreen = false
                        val next = if (preview.protocol == StreamProtocol.HLS) {
                            StreamProtocol.RTSP
                        } else {
                            StreamProtocol.HLS
                        }
                        onSelectProtocol(next)
                    },
                )
            }
        }
    }

    if (showCustomUrlDialog) {
        CustomUrlDialog(
            initialUrl = preview.customUrl.ifBlank { resolvedUrl.orEmpty() },
            onDismiss = { showCustomUrlDialog = false },
            onConfirm = { url ->
                showCustomUrlDialog = false
                onCustomUrlSubmit(url)
            },
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ExoPlayerSurface(
    streamUrl: String,
    isRtsp: Boolean,
    authHeader: String?,
    reloadNonce: Int,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onReload: () -> Unit,
    onSwitchFallback: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
            volume = 0f
        }
    }

    LaunchedEffect(streamUrl, isRtsp, reloadNonce) {
        playbackError = null
        isBuffering = true
        val mediaItem = MediaItem.fromUri(streamUrl)
        val source = if (isRtsp) {
            RtspMediaSource.Factory()
                .setForceUseRtpTcp(true)
                .createMediaSource(mediaItem)
        } else {
            val httpFactory = DefaultHttpDataSource.Factory()
                .setConnectTimeoutMs(8000)
                .setReadTimeoutMs(10000)
                .setAllowCrossProtocolRedirects(true)
                .apply {
                    // MediaMTX với authMethod: internal đòi Basic auth cho MỌI
                    // request HLS — cả playlist lẫn segment (segment không cred
                    // vẫn 401). Đã verify trên MediaMTX v1.22.1.
                    // Lưu ý: Factory của media3 1.6.1 KHÔNG có addRequestProperty;
                    // API đúng là setDefaultRequestProperties (thay cả map header,
                    // áp dụng cho mọi request của các DataSource do factory tạo ra).
                    authHeader?.let { setDefaultRequestProperties(mapOf("Authorization" to it)) }
                }
            HlsMediaSource.Factory(httpFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(mediaItem)
        }
        exoPlayer.setMediaSource(source)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = error.localizedMessage ?: "Không thể giải mã hoặc kết nối luồng video (${error.errorCodeName})"
            }
        }
        exoPlayer.addListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> if (isPlaying) exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    keepScreenOn = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { view ->
                view.player = exoPlayer
            },
        )

        // Subtle top live badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent))
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                color = if (playbackError != null) MtxTheme.colors.danger else Color(0xCC0A1624),
                shape = RoundedCornerShape(999.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    LivePulseDot(
                        color = if (playbackError != null) Color.White else MtxTheme.colors.live,
                        isActive = playbackError == null && isPlaying,
                    )
                    Text(
                        text = if (isRtsp) "RTSP/TCP" else "HLS LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }

        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp,
            )
        }

        if (playbackError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE0070C14))
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MtxTheme.colors.danger,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        text = "Không phát được stream",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Text(
                        text = playbackError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = onReload) {
                            Text("Thử lại")
                        }
                        OutlinedButton(onClick = onSwitchFallback) {
                            Text(if (isRtsp) "Thử HLS" else "Thử RTSP", color = Color.White)
                        }
                    }
                }
            }
        }

        // Bottom control bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC05080E)))
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                        } else {
                            exoPlayer.play()
                        }
                    },
                    modifier = Modifier.testTag("player_play_pause_button"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Tạm dừng" else "Phát",
                        tint = Color.White,
                    )
                }
                IconButton(
                    onClick = {
                        val nextMuted = !isMuted
                        isMuted = nextMuted
                        exoPlayer.volume = if (nextMuted) 0f else 1f
                    },
                    modifier = Modifier.testTag("player_mute_button"),
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMuted) "Bật âm thanh" else "Tắt âm thanh",
                        tint = Color.White,
                    )
                }
                IconButton(
                    onClick = onReload,
                    modifier = Modifier.testTag("player_reload_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Tải lại stream",
                        tint = Color.White,
                    )
                }
            }
            IconButton(
                onClick = onToggleFullscreen,
                modifier = Modifier.testTag("player_fullscreen_button"),
            ) {
                Icon(
                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    contentDescription = if (isFullscreen) "Thoát toàn màn hình" else "Toàn màn hình",
                    tint = Color.White,
                )
            }
        }
    }
}

@Composable
private fun EmptyPlayerOverlay(
    title: String,
    subtitle: String,
    onCustomUrlClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.VideocamOff,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(34.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.65f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        FilledTonalButton(
            onClick = onCustomUrlClick,
            modifier = Modifier.testTag("player_empty_custom_url_button"),
        ) {
            Text("Phát URL HLS/RTSP")
        }
    }
}

@Composable
private fun WebRtcFallbackOverlay(
    url: String,
    onCopy: () -> Unit,
    onOpenBrowser: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Xem trước WebRTC (WHEP)",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Trình phát tích hợp hỗ trợ HLS và RTSP trực tiếp. Để xem WebRTC độ trễ siêu thấp, hãy mở trang WebRTC của MediaMTX.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.7f),
            maxLines = 3,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onOpenBrowser) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mở trình duyệt")
            }
            OutlinedButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp), tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text("Sao chép", color = Color.White)
            }
        }
    }
}

@Composable
private fun CustomUrlDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initialUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Phát URL stream tùy chỉnh") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Hỗ trợ HLS (.m3u8) và RTSP (rtsp://...).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("URL stream") },
                    placeholder = { Text("http://192.168.1.10:8888/cam1/index.m3u8") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_stream_url_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text.trim()) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("custom_stream_url_confirm"),
            ) {
                Text("Phát ngay")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        },
    )
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, value))
}
