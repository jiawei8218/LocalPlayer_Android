package com.li.localplayer.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.session.MediaController
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.li.localplayer.ui.theme.AppTheme
import com.li.localplayer.ui.theme.LocalPlayerTheme
import com.li.localplayer.util.formatDuration
import com.li.localplayer.util.formatSpeed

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
    onFetchCover: () -> Unit,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSetVideoMode: (Boolean) -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleLoopMode: () -> Unit,
    onSelectQueueItem: (Int) -> Unit,
    onSetSleepMinutes: (Int) -> Unit,
    onSleepEndOfTrack: () -> Unit,
    onClearSleep: () -> Unit
) {
    val colors = AppTheme.colors
    var showQueue by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }

    val duration = state.durationMs.coerceAtLeast(1L)
    val fraction = if (dragging) {
        dragFraction
    } else {
        (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    }
    val showVideoSurface = state.videoMode && state.hasVideo

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        // 背景层：音乐符号水印或自定义图片。
        when (background.mode) {
            PlayerBackground.Notes -> MusicNoteWatermark(
                alpha = (100 - background.transparency) / 100f,
                modifier = Modifier.fillMaxSize()
            )
            PlayerBackground.Custom -> {
                val bitmap = background.custom
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha((100 - background.transparency) / 100f)
                    )
                }
            }
            PlayerBackground.Plain -> Unit
        }

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
        // 两侧预留相同宽度，让标题始终位于视觉中心。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(112.dp)
                    .height(48.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = colors.ink.copy(alpha = 0.78f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "正在播放",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        !state.hasVideo -> "本地音频"
                        state.videoMode -> "视频画面"
                        else -> "音频模式"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentText,
                    letterSpacing = 0.5.sp,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier
                    .width(112.dp)
                    .height(48.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCycleLoopMode, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = when (state.loopMode) {
                            LoopMode.All -> Icons.Filled.Repeat
                            LoopMode.One -> Icons.Filled.RepeatOne
                            LoopMode.Shuffle -> Icons.Filled.Shuffle
                        },
                        contentDescription = state.loopMode.label,
                        tint = if (state.loopMode == LoopMode.All) {
                            colors.ink.copy(alpha = 0.65f)
                        } else {
                            colors.accentText
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = { showQueue = true },
                    enabled = state.queue.isNotEmpty(),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "播放队列",
                        tint = if (state.queue.isEmpty()) {
                            colors.muted.copy(alpha = 0.35f)
                        } else {
                            colors.ink.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (showVideoSurface) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(android.graphics.Color.BLACK)
                        }
                    },
                    update = { view -> view.player = controller },
                    onRelease = { view -> view.player = null },
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                )
            } else {
                val side = minOf(maxWidth * 0.72f, maxHeight * 0.86f)
                ArtworkPanel(
                    cover = cover,
                    coverStatus = coverStatus,
                    onFetchCover = onFetchCover,
                    modifier = Modifier.size(side)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .padding(top = 2.dp, bottom = 12.dp)
        ) {
            // 第一行歌名：字号自动缩小，尽量保证整名一行显示。
            AutoSizeTitle(
                text = state.title.ifBlank { "未选择曲目" },
                color = colors.ink
            )
            Spacer(Modifier.height(8.dp))
            // 第二行演唱者。
            Text(
                text = details.artist.ifBlank { if (state.hasItem) "未知演唱者" else "" },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // 第三行专辑 · 年代，缺失时不占位。
            val albumLine = listOf(details.album, details.year)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (albumLine.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = albumLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 保留拖动手势，仅用留白和轨道色弱化控件的 Material 感。
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Slider(
                value = fraction,
                onValueChange = {
                    dragging = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    onSeekFraction(dragFraction)
                    dragging = false
                },
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = colors.accentText,
                    activeTrackColor = colors.accentText,
                    inactiveTrackColor = colors.tile
                )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = formatDuration(
                        if (dragging) (dragFraction * duration).toLong() else state.positionMs
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.ink.copy(alpha = 0.65f)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatDuration(state.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onSeekBy(-10_000L) }, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Filled.Replay10,
                    contentDescription = "后退 10 秒",
                    tint = colors.muted,
                    modifier = Modifier.size(25.dp)
                )
            }
            IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = "上一首",
                    tint = colors.ink,
                    modifier = Modifier.size(30.dp)
                )
            }
            FilledIconButton(
                onClick = onToggle,
                modifier = Modifier
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.12f),
                        spotColor = Color.Black.copy(alpha = 0.16f)
                    )
                    .size(72.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Crossfade(
                    targetState = state.isBuffering to state.isPlaying,
                    animationSpec = tween(durationMillis = 180),
                    label = "播放按钮状态"
                ) { (buffering, playing) ->
                    if (buffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = colors.onAccent,
                            trackColor = colors.onAccent.copy(alpha = 0.22f),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "播放/暂停",
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = "下一首",
                    tint = colors.ink,
                    modifier = Modifier.size(30.dp)
                )
            }
            IconButton(onClick = { onSeekBy(10_000L) }, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Filled.Forward10,
                    contentDescription = "前进 10 秒",
                    tint = colors.muted,
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        if (state.hasVideo) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                ModeSegmentedControl(
                    videoMode = state.videoMode,
                    onSetVideoMode = onSetVideoMode
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 睡眠模式胶囊，与右侧倍速左右对称
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(
                        if (sleep.mode == SleepMode.Off) {
                            colors.raised.copy(alpha = 0.55f)
                        } else {
                            colors.accentSoft.copy(alpha = 0.8f)
                        }
                    )
                    .border(
                        1.dp,
                        colors.hairline.copy(alpha = 0.6f),
                        RoundedCornerShape(percent = 50)
                    )
                    .clickable { showSleep = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Bedtime,
                    contentDescription = "睡眠模式",
                    tint = if (sleep.mode == SleepMode.Off) colors.muted else colors.accentText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when (sleep.mode) {
                        SleepMode.Off -> "睡眠"
                        SleepMode.Countdown -> formatDuration(sleep.remainingMs)
                        SleepMode.EndOfTrack -> "播完停"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (sleep.mode == SleepMode.Off) colors.muted else colors.accentText,
                    maxLines = 1
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(colors.raised.copy(alpha = 0.55f))
                    .border(
                        1.dp,
                        colors.hairline.copy(alpha = 0.6f),
                        RoundedCornerShape(percent = 50)
                    )
                    .clickable(onClick = onCycleSpeed)
                    .padding(horizontal = 15.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formatSpeed(state.speed),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentText,
                    maxLines = 1
                )
            }
        }
        }
    }

    if (showQueue) {
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            containerColor = colors.raised,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { BottomSheetDefaults.DragHandle(color = colors.hairline) }
        ) {
            Text(
                text = "播放队列",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Spacer(Modifier.height(4.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
            ) {
                items(items = state.queue, key = { it.index }) { entry ->
                    val current = entry.index == state.currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (current) colors.accentSoft else Color.Transparent)
                            .clickable {
                                onSelectQueueItem(entry.index)
                                showQueue = false
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${entry.index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (current) colors.accentText else colors.muted,
                            modifier = Modifier.width(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = entry.title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (current) FontWeight.Medium else FontWeight.Normal,
                            color = if (current) colors.accentText else colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (current) {
                            Spacer(Modifier.width(12.dp))
                            Icon(
                                imageVector = Icons.Filled.Equalizer,
                                contentDescription = "当前播放",
                                tint = colors.accentText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSleep) {
        SleepSheet(
            sleep = sleep,
            onSelectMinutes = { minutes ->
                onSetSleepMinutes(minutes)
                showSleep = false
            },
            onEndOfTrack = {
                onSleepEndOfTrack()
                showSleep = false
            },
            onClear = {
                onClearSleep()
                showSleep = false
            },
            onDismiss = { showSleep = false }
        )
    }
}

@Composable
private fun ModeSegmentedControl(
    videoMode: Boolean,
    onSetVideoMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.raised.copy(alpha = 0.5f))
            .border(
                1.dp,
                colors.hairline.copy(alpha = 0.6f),
                RoundedCornerShape(12.dp)
            )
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
    val colors = AppTheme.colors
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.control else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "分段背景"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.ink else colors.muted,
        animationSpec = tween(durationMillis = 180),
        label = "分段文字"
    )
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = if (selected) 1.dp else 0.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            )
            .clip(shape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepSheet(
    sleep: SleepUiState,
    onSelectMinutes: (Int) -> Unit,
    onEndOfTrack: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.raised,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.hairline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = "睡眠模式",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Text(
                text = when (sleep.mode) {
                    SleepMode.Off -> "到点后自动暂停播放"
                    SleepMode.Countdown -> "还剩 ${formatDuration(sleep.remainingMs)} 自动暂停"
                    SleepMode.EndOfTrack -> "当前文件播放完后暂停"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(16.dp))

            listOf(10, 15, 20, 30, 45, 60).forEach { minutes ->
                SleepOptionRow(
                    label = "$minutes 分钟后暂停",
                    selected = sleep.mode == SleepMode.Countdown && sleep.minutes == minutes,
                    onClick = { onSelectMinutes(minutes) }
                )
            }
            SleepOptionRow(
                label = "播完当前文件后暂停",
                selected = sleep.mode == SleepMode.EndOfTrack,
                onClick = onEndOfTrack
            )
            SleepOptionRow(
                label = "关闭睡眠模式",
                selected = sleep.mode == SleepMode.Off,
                onClick = onClear
            )
        }
    }
}

@Composable
private fun SleepOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) colors.accentText else colors.ink
        )
        Spacer(Modifier.width(16.dp))
        if (selected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "已选择",
                    tint = colors.onAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(1.5.dp, colors.hairline, CircleShape)
            )
        }
    }
}

@Composable
private fun AutoSizeTitle(text: String, color: Color) {
    val measurer = rememberTextMeasurer()
    val baseStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        // 从 27sp 起逐步缩小，找到能在一行内放下的最大字号。
        val fontSize = remember(text, maxWidthPx) {
            var size = 27f
            while (size > 15f) {
                val layout = measurer.measure(
                    text = AnnotatedString(text),
                    style = baseStyle.copy(fontSize = size.sp),
                    maxLines = 1,
                    softWrap = false
                )
                if (layout.size.width <= maxWidthPx) break
                size -= 0.5f
            }
            size.sp
        }
        Text(
            text = text,
            style = baseStyle.copy(fontSize = fontSize),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ArtworkPanel(
    cover: android.graphics.Bitmap?,
    coverStatus: PlayerViewModel.CoverStatus,
    onFetchCover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.10f),
                spotColor = Color.Black.copy(alpha = 0.14f)
            )
            .clip(shape)
            .border(1.dp, colors.hairline.copy(alpha = 0.5f), shape),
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
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverEnd)))
                )
            } else {
                // 没有封面时使用黑胶唱片默认图。
                VinylArtwork(Modifier.fillMaxSize())
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (cover == null) {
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
}

@Composable
private fun FetchArtworkButton(text: String, loading: Boolean, onClick: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(Color.White.copy(alpha = 0.22f))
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

@Preview(showBackground = true, backgroundColor = 0xFFF5F5F7, heightDp = 780, name = "亮色")
@Composable
private fun PreviewNowPlayingLight() {
    LocalPlayerTheme(darkTheme = false) {
        PreviewPlayer()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, heightDp = 780, name = "暗色")
@Composable
private fun PreviewNowPlayingDark() {
    LocalPlayerTheme(darkTheme = true) {
        PreviewPlayer()
    }
}

@Composable
private fun PreviewPlayer() {
    NowPlayingScreen(
        state = PlayerUiState(
            hasItem = true,
            title = "夜航西飞",
            subtitle = "离线纪录片",
            isPlaying = true,
            positionMs = 72_000L,
            durationMs = 1_800_000L
        ),
        controller = null,
        sleep = SleepUiState(),
        cover = null,
        coverStatus = PlayerViewModel.CoverStatus.Missing,
        details = TrackDetails(artist = "示例演唱者", album = "示例专辑", year = "2024"),
        background = BackgroundUiState(),
        onFetchCover = {},
        onBack = {},
        onToggle = {},
        onNext = {},
        onPrevious = {},
        onSeekFraction = {},
        onSeekBy = {},
        onSetVideoMode = {},
        onCycleSpeed = {},
        onCycleLoopMode = {},
        onSelectQueueItem = {},
        onSetSleepMinutes = {},
        onSleepEndOfTrack = {},
        onClearSleep = {}
    )
}
