package com.li.localplayer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.li.localplayer.data.LyricLine
import com.li.localplayer.ui.theme.AppTheme
import kotlinx.coroutines.delay

/**
 * 播放页的歌词视图：没有歌词时只显示一个获取按钮，
 * 拿到歌词后按播放进度滚动并高亮当前行。
 */
@Composable
fun LyricsPanel(
    state: LyricsUiState,
    positionMs: Long,
    onFetch: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = AppTheme.colors.accentText
) {
    val lyrics = state.lyrics
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        when {
            state.status == LyricsStatus.Loading -> LyricsPlaceholder(
                title = "正在搜索歌词…",
                hint = "正在按歌名与演唱者匹配",
                loading = true,
                onClick = null,
                accentColor = accentColor
            )

            state.status == LyricsStatus.NotFound -> LyricsPlaceholder(
                title = "未找到 · 重试",
                hint = "换一首歌，或稍后再试",
                loading = false,
                onClick = onFetch,
                accentColor = accentColor
            )

            state.status == LyricsStatus.Ready && lyrics != null -> Box(Modifier.fillMaxSize()) {
                LyricList(
                    lines = lyrics.lines,
                    synced = lyrics.synced,
                    positionMs = positionMs,
                    onSeekTo = onSeekTo,
                    accentColor = accentColor,
                    modifier = Modifier.fillMaxSize()
                )
                if (!lyrics.synced) {
                    Text(
                        text = "纯文本歌词 · 不随播放进度滚动",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppTheme.colors.muted,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                    )
                }
                IconButton(
                    onClick = onFetch,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "重新搜索歌词",
                        tint = AppTheme.colors.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            else -> LyricsPlaceholder(
                title = "获取歌词",
                hint = "点击后才会联网搜索，结果会缓存到本机",
                loading = false,
                onClick = onFetch,
                accentColor = accentColor
            )
        }
    }
}

@Composable
private fun LyricsPlaceholder(
    title: String,
    hint: String,
    loading: Boolean,
    onClick: (() -> Unit)?,
    accentColor: Color
) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(colors.raised.copy(alpha = 0.55f))
            .border(1.dp, colors.hairline.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            .padding(horizontal = 26.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.Subtitles,
            contentDescription = null,
            tint = colors.muted.copy(alpha = 0.7f),
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(12.dp))
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                strokeWidth = 1.6.dp,
                color = accentColor
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colors.ink
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor)
                    .clickable(enabled = onClick != null) { onClick?.invoke() }
                    .padding(horizontal = 20.dp, vertical = 9.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF151207)
                )
            }
        }
        if (hint.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LyricList(
    lines: List<LyricLine>,
    synced: Boolean,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val listState = rememberLazyListState()
    val activeIndex = remember(lines, synced, positionMs) {
        if (!synced) {
            -1
        } else {
            lines.indexOfLast { it.timeMs >= 0L && it.timeMs <= positionMs }
        }
    }

    // 用户手动滑动后暂停跟随 3 秒，松手不会被立刻拉回当前行。
    var following by remember { mutableStateOf(true) }
    var autoScrolling by remember { mutableStateOf(false) }
    LaunchedEffect(listState) {
        var userScrolling = false
        var hold = 0
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            when {
                scrolling && !autoScrolling -> {
                    userScrolling = true
                    following = false
                    hold++
                }
                !scrolling && userScrolling -> {
                    userScrolling = false
                    val token = ++hold
                    delay(3_000L)
                    if (token == hold) following = true
                }
            }
        }
    }

    // 当前行变化时把它滚到视线中央。
    val halfLine = with(LocalDensity.current) { 24.dp.roundToPx() }
    LaunchedEffect(activeIndex, following) {
        if (activeIndex < 0 || !following || listState.isScrollInProgress) return@LaunchedEffect
        val viewport = listState.layoutInfo.viewportSize.height
        if (viewport <= 0) return@LaunchedEffect
        autoScrolling = true
        try {
            listState.animateScrollToItem(activeIndex, -(viewport / 2 - halfLine))
        } finally {
            autoScrolling = false
        }
    }

    // 上下留出半屏空白，第一句和最后一句也能停在屏幕中央。
    BoxWithConstraints(modifier) {
        val halfScreen = maxHeight / 2
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = halfScreen, bottom = halfScreen),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            itemsIndexed(
                items = lines,
                key = { index, _ -> index }
            ) { index, line ->
                val active = index == activeIndex
                val color by animateColorAsState(
                    targetValue = when {
                        active -> accentColor
                        synced && index < activeIndex -> colors.ink.copy(alpha = 0.42f)
                        else -> colors.ink.copy(alpha = 0.66f)
                    },
                    animationSpec = tween(durationMillis = 220),
                    label = "歌词颜色"
                )
                val fontSize by animateFloatAsState(
                    targetValue = if (active) 19f else 15f,
                    animationSpec = tween(durationMillis = 220),
                    label = "歌词字号"
                )
                Text(
                    text = line.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize * 1.42f).sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = color,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            enabled = synced && line.timeMs >= 0,
                            onClick = { if (line.timeMs >= 0) onSeekTo(line.timeMs) }
                        )
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                )
            }
        }
    }
}
