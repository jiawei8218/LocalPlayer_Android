package com.li.localplayer.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.media3.session.MediaController
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.li.localplayer.ui.theme.LocalPlayerTheme
import com.li.localplayer.util.formatDuration
import com.li.localplayer.util.formatSpeed
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// 小宇宙风格播放页配色：深色时为纯黑底、白色主文字、琥珀金强调色。
private val PlayerBg = Color(0xFF060607)
private val Amber = Color(0xFFE2A63A)
private val AmberBright = Color(0xFFF2C21A)
private val CardBg = Color(0xFF1C1C1F)
private val CardBg2 = Color(0xFF26262A)
private val DimText = Color(0xFF8E8E93)
private val FaintText = Color(0xFF55555A)
private val OnlineDot = Color(0xFF4ADE80)

/**
 * 播放页语义配色。深色保持原「小宇宙」琥珀金风格；浅色跟随整个软件的浅色主题，
 * 强调色改用软件统一的蓝，避免白底琥珀金对比不足。
 */
private data class PlayerPalette(
    val isDark: Boolean,
    val bg: Color,
    val textStrong: Color,
    val textBody: Color,
    val textDim: Color,
    val textFaint: Color,
    val accent: Color,
    val online: Color,
    val pillBg: Color,
    val pillBorder: Color,
    val card: Color,
    val cardAlt: Color,
    val sheet: Color,
    val sheetAlt: Color,
    val hairline: Color,
    val waveIdle: Color,
    val wavePlayed: Color,
    val wavePlayhead: Color
)

private val DarkPlayerPalette = PlayerPalette(
    isDark = true,
    bg = PlayerBg,
    textStrong = Color.White,
    textBody = Color.White.copy(alpha = 0.82f),
    textDim = DimText,
    textFaint = FaintText,
    accent = Amber,
    online = OnlineDot,
    pillBg = Color(0xFF1B1E1D).copy(alpha = 0.92f),
    pillBorder = Color.White.copy(alpha = 0.08f),
    card = CardBg,
    cardAlt = CardBg2,
    sheet = Color(0xFF17171A),
    sheetAlt = Color(0xFF121214),
    hairline = Color.White.copy(alpha = 0.10f),
    waveIdle = Color(0xFF3B3C40),
    wavePlayed = Amber,
    wavePlayhead = Color.White.copy(alpha = 0.92f)
)

private val LightPlayerPalette = PlayerPalette(
    isDark = false,
    bg = Color(0xFFF6F7F9),
    textStrong = Color(0xFF18181B),
    textBody = Color(0xFF3F3F46),
    textDim = Color(0xFF71717A),
    textFaint = Color(0xFFA1A1AA),
    accent = Color(0xFF2563EB),
    online = Color(0xFF16A34A),
    pillBg = Color.White,
    pillBorder = Color(0xFFE4E4E7),
    card = Color.White,
    cardAlt = Color(0xFFF4F4F5),
    sheet = Color.White,
    sheetAlt = Color(0xFFF7F7F8),
    hairline = Color(0xFFE4E4E7),
    waveIdle = Color(0xFFD4D4D8),
    wavePlayed = Color(0xFF2563EB),
    wavePlayhead = Color(0xFF18181B).copy(alpha = 0.85f)
)

private val LocalPlayerPalette = staticCompositionLocalOf { DarkPlayerPalette }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    controller: MediaController?,
    sleep: SleepUiState,
    cover: android.graphics.Bitmap?,
    coverStatus: PlayerViewModel.CoverStatus,
    details: TrackDetails,
    background: BackgroundUiState,
    displayMode: PlayerDisplayMode,
    lyrics: LyricsUiState,
    onFetchCover: () -> Unit,
    onSetDisplayMode: (PlayerDisplayMode) -> Unit,
    onFetchLyrics: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSetVideoMode: (Boolean) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSpeedOnlyCurrent: (Boolean) -> Unit,
    onCycleLoopMode: () -> Unit,
    onSelectQueueItem: (Int) -> Unit,
    onSetSleepMinutes: (Int) -> Unit,
    onSleepEndOfTrack: () -> Unit,
    onClearSleep: () -> Unit,
    /** 跟随整个软件的浅/深色设置；磁带模式自身始终保持暖黑场景。 */
    darkTheme: Boolean = true
) {
    // 状态栏图标外观跟随播放页主题：浅色背景用深色图标，深色背景用浅色图标。
    val view = LocalView.current
    DisposableEffect(darkTheme) {
        val window = view.context.findActivity()?.window
        val insets = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevStatus = insets?.isAppearanceLightStatusBars
        val prevNav = insets?.isAppearanceLightNavigationBars
        insets?.isAppearanceLightStatusBars = !darkTheme
        insets?.isAppearanceLightNavigationBars = !darkTheme
        onDispose {
            insets?.isAppearanceLightStatusBars = prevStatus ?: false
            insets?.isAppearanceLightNavigationBars = prevNav ?: false
        }
    }

    LocalPlayerTheme(darkTheme = darkTheme) {
        val palette = if (darkTheme) DarkPlayerPalette else LightPlayerPalette
        // 在本函数作用域内用语义配色覆盖文件顶部的深色常量，函数体原有引用自动跟随主题。
        val PlayerBg = palette.bg
        val Amber = palette.accent
        val CardBg = palette.card
        val CardBg2 = palette.cardAlt
        val DimText = palette.textDim
        val FaintText = palette.textFaint
        val OnlineDot = palette.online
        CompositionLocalProvider(LocalPlayerPalette provides palette) {
        var showQueue by remember { mutableStateOf(false) }
        var showSettings by remember { mutableStateOf(false) }
        var showInfo by remember { mutableStateOf(false) }
        var dragging by remember { mutableStateOf(false) }
        var dragFraction by remember { mutableStateOf(0f) }

        val duration = state.durationMs.coerceAtLeast(1L)
        val fraction = if (dragging) {
            dragFraction
        } else {
            (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
        }
        val showVideoSurface = state.videoMode && state.hasVideo
        BackHandler(enabled = displayMode == PlayerDisplayMode.Cassette && !showVideoSurface) {
            onSetDisplayMode(PlayerDisplayMode.Artwork)
        }
        val positionMs = if (dragging) (dragFraction * duration).toLong() else state.positionMs

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PlayerBg)
        ) {
            if (displayMode == PlayerDisplayMode.Cassette && !showVideoSurface) {
                // 磁带模式整屏接管。
                CassetteScreen(
                    state = state,
                    artist = details.artist.ifBlank { state.subtitle },
                    onBack = onBack,
                    onToggle = onToggle,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onSeekFraction = onSeekFraction,
                    onSeekBy = onSeekBy,
                    onSetDisplayMode = onSetDisplayMode
                )
            } else {
                AmbientBackdrop(cover = cover, background = background)

                Column(modifier = Modifier.fillMaxSize()) {
                    // ===== 顶栏：收起、在线状态胶囊、循环模式 =====
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .safeStatusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "收起播放页",
                                tint = palette.textStrong.copy(alpha = 0.86f),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(palette.pillBg)
                                .border(
                                    1.dp,
                                    palette.pillBorder,
                                    RoundedCornerShape(percent = 50)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(OnlineDot)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.queue.isNotEmpty()) {
                                    "${state.queue.size} 首 · 本地音频"
                                } else {
                                    "本地音频"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = palette.textBody,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onCycleLoopMode, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = when (state.loopMode) {
                                    LoopMode.All -> Icons.Filled.Repeat
                                    LoopMode.One -> Icons.Filled.RepeatOne
                                    LoopMode.Shuffle -> Icons.Filled.Shuffle
                                },
                                contentDescription = state.loopMode.label,
                                tint = if (state.loopMode == LoopMode.All) {
                                    palette.textBody
                                } else {
                                    Amber
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // ===== 主视觉：封面 / 歌词 / 视频 =====
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            showVideoSurface -> {
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            useController = false
                                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            setShutterBackgroundColor(android.graphics.Color.BLACK)
                                        }
                                    },
                                    update = { v -> v.player = controller },
                                    onRelease = { v -> v.player = null },
                                    modifier = Modifier
                                        .fillMaxWidth(0.94f)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.Black)
                                )
                            }

                            displayMode == PlayerDisplayMode.Lyrics -> LyricsPanel(
                                state = lyrics,
                                positionMs = positionMs,
                                onFetch = onFetchLyrics,
                                onSeekTo = onSeekTo,
                                accentColor = Amber,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp)
                            )

                            else -> {
                                val side = minOf(maxWidth * 0.70f, maxHeight * 0.92f)
                                ArtworkPanel(
                                    cover = cover,
                                    coverStatus = coverStatus,
                                    onFetchCover = onFetchCover,
                                    modifier = Modifier.size(side)
                                )
                            }
                        }
                    }

                    // ===== 标题 / 演唱者 / 显示模式 =====
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.title.ifBlank { "未选择曲目" },
                            color = palette.textStrong,
                            fontSize = 21.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = details.artist.ifBlank { state.subtitle }.ifBlank {
                                if (state.hasItem) "未知演唱者" else ""
                            },
                            color = Amber,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!showVideoSurface) {
                            Spacer(Modifier.height(10.dp))
                            DisplayModeSwitch(
                                mode = displayMode,
                                onSelect = onSetDisplayMode,
                                dark = darkTheme
                            )
                        }
                        if (state.hasVideo) {
                            Spacer(Modifier.height(8.dp))
                            ModeSegmentedControl(
                                videoMode = state.videoMode,
                                onSetVideoMode = onSetVideoMode
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // ===== 时间 / 歌词或专辑片段 / 剩余时间 =====
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatDuration(positionMs),
                            color = palette.textStrong,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.width(10.dp))
                        val snippet = lyricSnippet(lyrics, positionMs).ifBlank {
                            listOf(details.album, details.year)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                                .ifBlank { if (state.hasItem) "本地音频" else "" }
                        }
                        Text(
                            text = snippet,
                            modifier = Modifier.weight(1f),
                            color = DimText.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "-" + formatDuration((duration - positionMs).coerceAtLeast(0L)),
                            color = palette.textStrong,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // ===== 波形进度条 =====
                    WaveformSeekBar(
                        fraction = fraction,
                        seed = state.mediaId.ifBlank { state.title },
                        onSeekStart = { dragging = true },
                        onSeekPreview = { dragFraction = it },
                        onSeekFinished = { value ->
                            onSeekFraction(value)
                            dragging = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(52.dp)
                    )

                    Spacer(Modifier.height(6.dp))

                    // ===== 运输键：设置 / 上一首 / -15 / 播放 / +30 / 下一首 =====
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.size(42.dp)
                        ) {
                            SettingsHexIcon(
                                tint = palette.textBody,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        IconButton(
                            onClick = onPrevious,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "上一首",
                                tint = palette.textStrong,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        IconButton(
                            onClick = { onSeekBy(-15_000L) },
                            modifier = Modifier.size(46.dp)
                        ) {
                            SkipCircleIcon(
                                label = "15",
                                backward = true,
                                tint = palette.textStrong.copy(alpha = 0.94f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggle,
                            modifier = Modifier.size(68.dp)
                        ) {
                            Crossfade(
                                targetState = state.isBuffering to state.isPlaying,
                                animationSpec = tween(durationMillis = 160),
                                label = "播放按钮状态"
                            ) { (buffering, playing) ->
                                if (buffering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(34.dp),
                                        color = palette.textStrong,
                                        trackColor = palette.textStrong.copy(alpha = 0.2f),
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "播放/暂停",
                                        tint = palette.textStrong,
                                        modifier = Modifier.size(if (playing) 48.dp else 56.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { onSeekBy(30_000L) },
                            modifier = Modifier.size(46.dp)
                        ) {
                            SkipCircleIcon(
                                label = "30",
                                backward = false,
                                tint = palette.textStrong.copy(alpha = 0.94f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        IconButton(
                            onClick = onNext,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "下一首",
                                tint = palette.textStrong,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // ===== 底部：曲目信息 / 播放列表 / 睡眠定时 =====
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 22.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showInfo = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "曲目信息",
                                tint = palette.textBody,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardBg2)
                                .clickable(enabled = state.queue.isNotEmpty()) { showQueue = true }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                contentDescription = null,
                                tint = palette.textBody,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "播放列表",
                                color = palette.textStrong.copy(alpha = 0.88f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .clickable { showSettings = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bedtime,
                                contentDescription = "睡眠定时",
                                tint = if (sleep.mode == SleepMode.Off) {
                                    palette.textBody
                                } else {
                                    Amber
                                },
                                modifier = Modifier.size(21.dp)
                            )
                            if (sleep.mode != SleepMode.Off) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = when (sleep.mode) {
                                        SleepMode.Countdown -> formatDuration(sleep.remainingMs)
                                        SleepMode.EndOfTrack -> "播完停"
                                        else -> ""
                                    },
                                    color = Amber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (showQueue) {
                PlayerQueueSheet(
                    state = state,
                    onSelect = { index ->
                        onSelectQueueItem(index)
                        showQueue = false
                    },
                    onDismiss = { showQueue = false }
                )
            }

            if (showSettings) {
                PlayerSettingsSheet(
                    speed = state.speed,
                    speedOnlyCurrent = state.speedOnlyCurrent,
                    sleep = sleep,
                    onSetSpeed = onSetSpeed,
                    onSetSpeedOnlyCurrent = onSetSpeedOnlyCurrent,
                    onSetSleepMinutes = { minutes ->
                        if (minutes <= 0) onClearSleep() else onSetSleepMinutes(minutes)
                    },
                    onSleepEndOfTrack = onSleepEndOfTrack,
                    onClearSleep = onClearSleep,
                    onDismiss = { showSettings = false }
                )
            }

            if (showInfo) {
                TrackInfoSheet(
                    state = state,
                    details = details,
                    onSetVideoMode = onSetVideoMode,
                    onDismiss = { showInfo = false }
                )
            }
        }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** 小宇宙式的环境光背景：从封面取平均色，在顶部晕开，其余压成纯黑。 */
@Composable
private fun AmbientBackdrop(
    cover: android.graphics.Bitmap?,
    background: BackgroundUiState
) {
    val palette = LocalPlayerPalette.current
    val ambient = remember(cover) {
        cover?.let { averageColor(it) } ?: Color(0xFF274036)
    }
    // 浅色主题下把封面环境色与浅纸色混合，深色主题保持原来压向纯黑的氛围。
    val topAnchor = if (palette.isDark) Color(0xFF0A120E) else Color(0xFFE9F1EC)
    val midAnchor = if (palette.isDark) Color(0xFF070908) else Color(0xFFF3F5F4)
    val topMix = if (palette.isDark) 0.55f else 0.20f
    val midMix = if (palette.isDark) 0.16f else 0.06f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to lerp(topAnchor, ambient, topMix),
                    0.32f to lerp(midAnchor, ambient, midMix),
                    0.62f to palette.bg,
                    1f to palette.bg
                )
            )
    )
    if (background.mode == PlayerBackground.Custom) {
        val bitmap = background.custom
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha((100 - background.transparency) / 100f * 0.55f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (palette.isDark) {
                            Color.Black.copy(alpha = 0.35f)
                        } else {
                            Color.White.copy(alpha = 0.55f)
                        }
                    )
            )
        }
    } else if (background.mode == PlayerBackground.Notes) {
        MusicNoteWatermark(
            alpha = (100 - background.transparency) / 100f * 0.35f,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun averageColor(bitmap: android.graphics.Bitmap): Color {
    return runCatching {
        val small = android.graphics.Bitmap.createScaledBitmap(bitmap, 12, 12, false)
        var r = 0L
        var g = 0L
        var b = 0L
        var count = 0
        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                val pixel = small.getPixel(x, y)
                r += (pixel shr 16) and 0xFF
                g += (pixel shr 8) and 0xFF
                b += pixel and 0xFF
                count++
            }
        }
        if (small !== bitmap) small.recycle()
        if (count == 0) {
            Color(0xFF274036)
        } else {
            Color(
                red = (r / count).toInt().coerceIn(0, 255) / 255f,
                green = (g / count).toInt().coerceIn(0, 255) / 255f,
                blue = (b / count).toInt().coerceIn(0, 255) / 255f
            )
        }
    }.getOrDefault(Color(0xFF274036))
}

private fun lyricSnippet(lyrics: LyricsUiState, positionMs: Long): String {
    val data = lyrics.lyrics ?: return ""
    if (lyrics.status != LyricsStatus.Ready || !data.synced) return ""
    val active = data.lines.lastOrNull { it.timeMs >= 0L && it.timeMs <= positionMs } ?: return ""
    return active.text
}

// ===== 波形进度条 =====

private fun waveformBars(seed: String): List<Float> {
    val random = kotlin.random.Random(seed.hashCode())
    return List(68) { index ->
        val base = 0.22f + random.nextFloat() * 0.78f
        val envelope = 0.52f + 0.48f * kotlin.math.abs(sin(index * 0.31f + 0.8f))
        (base * envelope).coerceIn(0.16f, 1f)
    }
}

@Composable
private fun WaveformSeekBar(
    fraction: Float,
    seed: String,
    onSeekStart: () -> Unit,
    onSeekPreview: (Float) -> Unit,
    onSeekFinished: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val bars = remember(seed) { waveformBars(seed) }
    val palette = LocalPlayerPalette.current
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableStateOf(0) }
    val shown = if (dragging) dragFraction else fraction

    Canvas(
        modifier = modifier
            .onSizeChanged { widthPx = it.width }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onSeekFinished((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (size.width > 0) {
                            dragging = true
                            onSeekStart()
                            dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                            onSeekPreview(dragFraction)
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        if (size.width > 0) {
                            dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                            onSeekPreview(dragFraction)
                        }
                    },
                    onDragEnd = {
                        if (dragging) {
                            dragging = false
                            onSeekFinished(dragFraction)
                        }
                    },
                    onDragCancel = { dragging = false }
                )
            }
    ) {
        val padTop = 4.dp.toPx()
        val containerH = size.height - 8.dp.toPx()
        val corner = 10.dp.toPx()
        drawRoundRect(
            color = if (palette.isDark) Color(0xFF131315) else palette.cardAlt,
            topLeft = Offset(0f, padTop),
            size = Size(size.width, containerH),
            cornerRadius = CornerRadius(corner)
        )
        drawRoundRect(
            color = palette.hairline,
            topLeft = Offset(0f, padTop),
            size = Size(size.width, containerH),
            cornerRadius = CornerRadius(corner),
            style = Stroke(width = 1.dp.toPx())
        )
        val inset = 9.dp.toPx()
        val gap = 2.1.dp.toPx()
        val usable = size.width - inset * 2
        val barW = ((usable - gap * (bars.size - 1)) / bars.size).coerceAtLeast(1.2f)
        val maxBarH = containerH - 16.dp.toPx()
        val baseline = padTop + containerH - 7.dp.toPx()
        val playX = inset + usable * shown
        bars.forEachIndexed { index, value ->
            val x = inset + index * (barW + gap)
            val h = (value * maxBarH).coerceAtLeast(3.dp.toPx())
            val color = if (x + barW * 0.5f <= playX) palette.wavePlayed else palette.waveIdle
            drawRoundRect(
                color = color,
                topLeft = Offset(x, baseline - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f)
            )
        }
        // 播放头：一根白色竖线，上下略微超出容器。
        drawLine(
            color = palette.wavePlayhead,
            start = Offset(playX, 0f),
            end = Offset(playX, size.height),
            strokeWidth = 1.5.dp.toPx()
        )
    }
}

// ===== 图标 =====

/** 六边形螺母设置图标（小宇宙播放页左下角样式）。 */
@Composable
private fun SettingsHexIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f - 1.6.dp.toPx()
        val path = Path()
        for (i in 0 until 6) {
            val angle = Math.toRadians((-90 + i * 60).toDouble())
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = tint, style = Stroke(width = 1.7.dp.toPx()))
        drawCircle(
            color = tint,
            radius = r * 0.30f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
}

/** 圆形箭头 + 数字（15 / 30 秒快退快进）。 */
@Composable
private fun SkipCircleIcon(
    label: String,
    backward: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val stroke = 1.7.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f - stroke
        scale(scaleX = if (backward) -1f else 1f, scaleY = 1f, pivot = Offset(cx, cy)) {
            // 从右上缺口处顺时针绕一圈。
            drawArc(
                color = tint,
                startAngle = -58f,
                sweepAngle = 300f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
            // 箭头（位于缺口右上侧，指向顺时针方向）。
            val angle = Math.toRadians(-58.0)
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            val tx = (-sin(angle)).toFloat()
            val ty = cos(angle).toFloat()
            val nx = -ty
            val ny = tx
            val head = 4.2.dp.toPx()
            val wing = 3.4.dp.toPx()
            val arrow = Path().apply {
                moveTo(px + tx * head, py + ty * head)
                lineTo(px - tx * head * 0.2f + nx * wing, py - ty * head * 0.2f + ny * wing)
                lineTo(px - tx * head * 0.2f - nx * wing, py - ty * head * 0.2f - ny * wing)
                close()
            }
            drawPath(arrow, color = tint)
        }
        // 数字不镜像。
        val layout = measurer.measure(
            text = label,
            style = TextStyle(
                color = tint,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
        )
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(
                (size.width - layout.size.width) / 2f,
                (size.height - layout.size.height) / 2f - 0.5.dp.toPx()
            )
        )
    }
}

// ===== 封面 =====

@Composable
private fun ArtworkPanel(
    cover: android.graphics.Bitmap?,
    coverStatus: PlayerViewModel.CoverStatus,
    onFetchCover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 16.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.5f),
                    spotColor = Color.Black.copy(alpha = 0.6f)
                )
                .clip(shape)
                .background(Color(0xFF141416))
                .border(1.dp, Color.White.copy(alpha = 0.07f), shape),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(
                targetState = cover,
                animationSpec = tween(durationMillis = 260),
                label = "封面切换"
            ) { bitmap ->
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "专辑封面",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    VinylArtwork(Modifier.fillMaxSize())
                }
            }

            if (cover == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (coverStatus) {
                        PlayerViewModel.CoverStatus.Missing -> FetchArtworkButton(
                            text = "获取封面",
                            loading = false,
                            onClick = onFetchCover
                        )
                        PlayerViewModel.CoverStatus.NotFound -> FetchArtworkButton(
                            text = "未找到 · 重试",
                            loading = false,
                            onClick = onFetchCover
                        )
                        PlayerViewModel.CoverStatus.Fetching -> FetchArtworkButton(
                            text = "获取中…",
                            loading = true,
                            onClick = null
                        )
                        else -> Unit
                    }
                }
            }
        }

        if (cover != null && coverStatus != PlayerViewModel.CoverStatus.Fetching) {
            IconButton(
                onClick = onFetchCover,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "重新获取封面",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // 右下角叠放的小缩略图（小宇宙播放页的层次细节）。
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 14.dp, y = 14.dp)
                .size(58.dp)
                .shadow(8.dp, RoundedCornerShape(11.dp))
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0xFF151517))
                .border(3.dp, Color(0xFF08080A), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (cover != null) {
                Image(
                    bitmap = cover.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                VinylArtwork(Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun FetchArtworkButton(text: String, loading: Boolean, onClick: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(Color.Black.copy(alpha = 0.58f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(percent = 50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 1.6.dp,
                color = Color.White
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.95f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}

// ===== 分段控件 =====

@Composable
private fun ModeSegmentedControl(
    videoMode: Boolean,
    onSetVideoMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPlayerPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.cardAlt)
            .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ModeSegment(
            label = "仅音频",
            selected = !videoMode,
            onClick = { onSetVideoMode(false) },
            modifier = Modifier.weight(1f)
        )
        ModeSegment(
            label = "视频画面",
            selected = videoMode,
            onClick = { onSetVideoMode(true) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPlayerPalette.current
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            if (palette.isDark) Color.White.copy(alpha = 0.14f) else palette.card
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 180),
        label = "分段背景"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.textDim,
        animationSpec = tween(durationMillis = 180),
        label = "分段文字"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
internal fun DisplayModeSwitch(
    mode: PlayerDisplayMode,
    onSelect: (PlayerDisplayMode) -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = false
) {
    val trackColor = if (dark) Color.White.copy(alpha = 0.06f) else Color(0xFFF4F4F5)
    val edgeColor = if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFFE4E4E7)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(trackColor)
            .border(1.dp, edgeColor, RoundedCornerShape(percent = 50))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerDisplayMode.entries.forEach { entry ->
            val selected = entry == mode
            val containerColor by animateColorAsState(
                targetValue = when {
                    selected && dark -> Amber.copy(alpha = 0.18f)
                    selected -> Color(0xFFEFF6FF)
                    else -> Color.Transparent
                },
                animationSpec = tween(durationMillis = 180),
                label = "显示模式背景"
            )
            val contentColor by animateColorAsState(
                targetValue = when {
                    selected && dark -> Amber
                    selected -> Color(0xFF2563EB)
                    dark -> Color.White.copy(alpha = 0.48f)
                    else -> Color(0xFF71717A)
                },
                animationSpec = tween(durationMillis = 180),
                label = "显示模式文字"
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(containerColor)
                    .clickable { onSelect(entry) }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (entry) {
                        PlayerDisplayMode.Artwork -> Icons.Filled.Image
                        PlayerDisplayMode.Lyrics -> Icons.Filled.Subtitles
                        PlayerDisplayMode.Cassette -> Icons.Filled.Radio
                    },
                    contentDescription = entry.label,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}

// ===== 底部弹层：播放列表 / 设置 / 曲目信息 =====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerQueueSheet(
    state: PlayerUiState,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalPlayerPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.sheet,
        scrimColor = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.textFaint) }
    ) {
        Text(
            text = "播放列表",
            style = MaterialTheme.typography.titleLarge,
            color = palette.textStrong,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
        )
        Spacer(Modifier.height(4.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            items(items = state.queue, key = { it.index }) { entry ->
                val current = entry.index == state.currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (current) palette.accent.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelect(entry.index) }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${entry.index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (current) palette.accent else palette.textFaint,
                        modifier = Modifier.width(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = entry.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (current) FontWeight.Medium else FontWeight.Normal,
                        color = if (current) palette.accent else palette.textStrong.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (current) {
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.Filled.Equalizer,
                            contentDescription = "当前播放",
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackInfoSheet(
    state: PlayerUiState,
    details: TrackDetails,
    onSetVideoMode: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalPlayerPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.sheet,
        scrimColor = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.textFaint) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "曲目信息",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textStrong,
                modifier = Modifier.padding(vertical = 6.dp)
            )
            Spacer(Modifier.height(8.dp))
            InfoRow("歌名", state.title.ifBlank { "未选择曲目" })
            InfoRow("演唱者", details.artist.ifBlank { state.subtitle }.ifBlank { "未知演唱者" })
            if (details.album.isNotBlank()) InfoRow("专辑", details.album)
            if (details.year.isNotBlank()) InfoRow("年代", details.year)
            InfoRow(
                "循环方式",
                state.loopMode.label
            )
            if (state.hasVideo) {
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    label = "视频画面",
                    checked = state.videoMode,
                    onCheckedChange = onSetVideoMode
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val palette = LocalPlayerPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = palette.textDim,
            fontSize = 13.sp,
            modifier = Modifier.width(74.dp)
        )
        Text(
            text = value,
            color = palette.textStrong.copy(alpha = 0.9f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSettingsSheet(
    speed: Float,
    speedOnlyCurrent: Boolean,
    sleep: SleepUiState,
    onSetSpeed: (Float) -> Unit,
    onSetSpeedOnlyCurrent: (Boolean) -> Unit,
    onSetSleepMinutes: (Int) -> Unit,
    onSleepEndOfTrack: () -> Unit,
    onClearSleep: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalPlayerPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.sheetAlt,
        scrimColor = Color.Black.copy(alpha = 0.58f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 18.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 左上角圆形倍速快捷按钮：点一下回到 1.0x。
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.cardAlt)
                    .clickable { onSetSpeed(1f) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formatSpeed(speed),
                    color = palette.textStrong.copy(alpha = 0.88f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // 倍速播放卡片。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.card)
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "倍速播放",
                        color = palette.textStrong,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = formatSpeed(speed),
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(12.dp))
                SpeedRuler(
                    speed = speed,
                    onSetSpeed = onSetSpeed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                )
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    label = "只应用到当前节目",
                    checked = speedOnlyCurrent,
                    onCheckedChange = onSetSpeedOnlyCurrent
                )
            }

            // 睡眠定时卡片。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.card)
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "睡眠定时",
                        color = palette.textStrong,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = when (sleep.mode) {
                            SleepMode.Off -> "OFF"
                            SleepMode.Countdown -> "${sleep.minutes} 分钟"
                            SleepMode.EndOfTrack -> "本集结束"
                        },
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(14.dp))
                SleepSegmented(
                    sleep = sleep,
                    onSelectMinutes = { minutes ->
                        if (minutes <= 0) onClearSleep() else onSetSleepMinutes(minutes)
                    }
                )
                Spacer(Modifier.height(14.dp))
                ToggleRow(
                    label = "定时到本集结束",
                    checked = sleep.mode == SleepMode.EndOfTrack,
                    onCheckedChange = { enabled ->
                        if (enabled) onSleepEndOfTrack() else onClearSleep()
                    }
                )
            }
        }
    }
}

/** 0.5x–3.0x 刻度尺：0.1 一格，0.5 一个标签，琥珀色高亮当前倍速，可点按或拖动。 */
@Composable
private fun SpeedRuler(
    speed: Float,
    onSetSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPlayerPalette.current
    val measurer = rememberTextMeasurer()
    var dragging by remember { mutableStateOf(false) }
    var localSpeed by remember { mutableFloatStateOf(speed) }
    val shown = if (dragging) localSpeed else speed
    val minSpeed = 0.5f
    val maxSpeed = 3.0f
    val density = androidx.compose.ui.platform.LocalDensity.current
    val insetPx = with(density) { 14.dp.toPx() }

    fun speedAt(x: Float, width: Float): Float {
        val usable = (width - insetPx * 2).coerceAtLeast(1f)
        val fraction = ((x - insetPx) / usable).coerceIn(0f, 1f)
        val raw = minSpeed + fraction * (maxSpeed - minSpeed)
        return (raw * 10f).roundToInt() / 10f
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onSetSpeed(speedAt(offset.x, size.width.toFloat()))
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (size.width > 0) {
                            dragging = true
                            localSpeed = speedAt(offset.x, size.width.toFloat())
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        if (size.width > 0) {
                            localSpeed = speedAt(change.position.x, size.width.toFloat())
                            onSetSpeed(localSpeed)
                        }
                    },
                    onDragEnd = {
                        if (dragging) {
                            dragging = false
                            onSetSpeed(localSpeed)
                        }
                    },
                    onDragCancel = { dragging = false }
                )
            }
    ) {
        val inset = 14.dp.toPx()
        val usable = size.width - inset * 2
        val baseline = size.height - 6.dp.toPx()
        val labelStyleNormal = TextStyle(
            color = palette.textDim,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
        val labelStyleActive = TextStyle(
            color = palette.accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        val steps = ((maxSpeed - minSpeed) / 0.1f).roundToInt()
        for (i in 0..steps) {
            val value = minSpeed + i * 0.1f
            val x = inset + usable * ((value - minSpeed) / (maxSpeed - minSpeed))
            val major = i % 5 == 0
            val tickH = if (major) 12.dp.toPx() else 6.dp.toPx()
            val active = kotlin.math.abs(value - shown) < 0.05f
            drawLine(
                color = if (active) palette.accent else palette.textDim.copy(alpha = if (major) 0.55f else 0.32f),
                start = Offset(x, baseline - tickH),
                end = Offset(x, baseline),
                strokeWidth = if (active) 2.dp.toPx() else 1.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            if (major && !active) {
                val text = String.format(java.util.Locale.US, "%.1f", value)
                val layout = measurer.measure(text = text, style = labelStyleNormal)
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(x - layout.size.width / 2f, 2.dp.toPx())
                )
            }
        }
        // 当前倍速的高亮刻度与标签（最后画，避免被其他刻度压住）。
        val activeX = inset + usable * ((shown - minSpeed) / (maxSpeed - minSpeed))
        drawLine(
            color = palette.accent,
            start = Offset(activeX, baseline - 20.dp.toPx()),
            end = Offset(activeX, baseline),
            strokeWidth = 2.2.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        val activeLabel = formatSpeed(shown)
        val activeLayout = measurer.measure(text = activeLabel, style = labelStyleActive)
        val labelX = (activeX - activeLayout.size.width / 2f)
            .coerceIn(0f, (size.width - activeLayout.size.width).coerceAtLeast(0f))
        drawText(
            textLayoutResult = activeLayout,
            topLeft = Offset(labelX, 0f)
        )
    }
}

@Composable
private fun SleepSegmented(
    sleep: SleepUiState,
    onSelectMinutes: (Int) -> Unit
) {
    val palette = LocalPlayerPalette.current
    val options = listOf(0 to "关", 30 to "30", 60 to "60", 90 to "90")
    val selected = when (sleep.mode) {
        SleepMode.Off -> 0
        SleepMode.Countdown -> sleep.minutes
        SleepMode.EndOfTrack -> -1
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.cardAlt)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, (minutes, label) ->
            val active = selected == minutes
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) palette.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSelectMinutes(minutes) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) palette.accent else palette.textDim,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            if (index < options.lastIndex) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(12.dp)
                        .background(palette.hairline)
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalPlayerPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.cardAlt.copy(alpha = if (palette.isDark) 0.72f else 1f))
            .clickable { onCheckedChange(!checked) }
            .padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = palette.textBody,
            fontSize = 13.sp
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accent,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color(0xFFB9B9BE),
                uncheckedTrackColor = if (palette.isDark) Color(0xFF3A3A3F) else Color(0xFFD4D4D8),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, heightDp = 844, widthDp = 390, name = "小宇宙风格播放页")
@Composable
private fun PreviewNowPlaying() {
    LocalPlayerTheme(darkTheme = true) {
        NowPlayingScreen(
            state = PlayerUiState(
                hasItem = true,
                title = "388-2026年美国政治呈现出什么总体大趋势？",
                subtitle = "独树不成林",
                isPlaying = true,
                positionMs = 1_645_000L,
                durationMs = 2_291_000L,
                speed = 1f,
                queue = List(8) { index ->
                    QueueItem(index, "示例节目 ${index + 1}", "本地音频", "id$index")
                }
            ),
            controller = null,
            sleep = SleepUiState(),
            cover = null,
            coverStatus = PlayerViewModel.CoverStatus.Missing,
            details = TrackDetails(artist = "独树不成林", album = "示例专辑", year = "2024"),
            background = BackgroundUiState(),
            displayMode = PlayerDisplayMode.Artwork,
            lyrics = LyricsUiState(),
            onFetchCover = {},
            onSetDisplayMode = {},
            onFetchLyrics = {},
            onSeekTo = {},
            onBack = {},
            onToggle = {},
            onNext = {},
            onPrevious = {},
            onSeekFraction = {},
            onSeekBy = {},
            onSetVideoMode = {},
            onSetSpeed = {},
            onSetSpeedOnlyCurrent = {},
            onCycleLoopMode = {},
            onSelectQueueItem = {},
            onSetSleepMinutes = {},
            onSleepEndOfTrack = {},
            onClearSleep = {}
        )
    }
}
