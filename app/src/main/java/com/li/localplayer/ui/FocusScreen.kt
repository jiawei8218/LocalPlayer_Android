package com.li.localplayer.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.li.localplayer.data.CustomSound
import com.li.localplayer.data.FocusSource
import com.li.localplayer.data.WhiteNoiseSound
import com.li.localplayer.ui.theme.AppTheme

/** 当前专注声音在界面上的展示信息。 */
private data class FocusSourceInfo(
    val label: String,
    val subtitle: String,
    val icon: ImageVector
)

private fun focusSourceInfo(sourceId: String, customSounds: List<CustomSound>): FocusSourceInfo =
    if (sourceId.startsWith(FocusSource.CUSTOM)) {
        val uri = sourceId.removePrefix(FocusSource.CUSTOM)
        val custom = customSounds.firstOrNull { it.uri == uri }
        FocusSourceInfo(
            label = custom?.displayName ?: "自定义声音",
            subtitle = "本机导入",
            icon = Icons.Filled.LibraryMusic
        )
    } else {
        val sound = WhiteNoiseSound.fromKey(sourceId.removePrefix(FocusSource.NOISE))
            ?: WhiteNoiseSound.RAIN
        FocusSourceInfo(sound.label, sound.subtitle, sound.icon())
    }

/** 专注模式：自然白噪音 / 自定义声音 + 专注时长，与本地媒体、冥想模式平行的栏目。 */
@Composable
fun FocusScreen(
    mode: HomeMode,
    onModeChange: (HomeMode) -> Unit,
    state: PlayerUiState,
    focus: FocusUiState,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectSound: (WhiteNoiseSound) -> Unit,
    onSelectCustom: (CustomSound) -> Unit,
    onImportSound: (Uri) -> Unit,
    onRemoveCustom: (CustomSound) -> Unit,
    onToggle: () -> Unit,
    onSetVolume: (Float) -> Unit,
    onSetDuration: (Int) -> Unit
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val headerTopPadding = with(density) { headerHeightPx.toDp() }
    val headerInteraction = remember { MutableInteractionSource() }
    val glassLayer = rememberGraphicsLayer()
    var showCustomDialog by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportSound(uri)
            Toast.makeText(context, "已导入自定义声音", Toast.LENGTH_SHORT).show()
        }
    }

    val source = focusSourceInfo(focus.sourceId, focus.customSounds)
    val playing = state.isPlaying && state.mediaId == focus.sourceId

    Box(Modifier.fillMaxSize().background(colors.paper)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .captureGlass(glassLayer)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = headerTopPadding + 12.dp,
                    bottom = 28.dp,
                    start = 20.dp,
                    end = 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "now") {
                    FocusNowCard(
                        source = source,
                        active = state.mediaId == focus.sourceId,
                        playing = playing,
                        preparing = focus.preparing,
                        running = focus.running,
                        remainingMs = focus.remainingMs,
                        durationMin = focus.durationMin,
                        volume = focus.volume,
                        onToggle = onToggle,
                        onVolume = onSetVolume
                    )
                }
                item(key = "duration") {
                    Column {
                        SectionTitle("专注时长", "到点自动暂停")
                        Spacer(Modifier.height(10.dp))
                        DurationPicker(
                            durationMin = focus.durationMin,
                            running = focus.running,
                            onPreset = onSetDuration,
                            onCustom = {
                                customText =
                                    if (focus.durationMin > 0) focus.durationMin.toString() else ""
                                showCustomDialog = true
                            }
                        )
                    }
                }
                item(key = "noise-title") {
                    SectionTitle("自然白噪音", "本机实时合成 · 完全离线")
                }
                val noiseRows = WhiteNoiseSound.entries.chunked(2)
                items(noiseRows.size, key = { "noise-row-$it" }) { index ->
                    val row = noiseRows[index]
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { sound ->
                            val id = FocusSource.NOISE + sound.key
                            val selected = focus.sourceId == id
                            SoundTile(
                                label = sound.label,
                                subtitle = sound.subtitle,
                                icon = sound.icon(),
                                selected = selected,
                                playing = playing && selected,
                                preparing = focus.preparing && selected,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectSound(sound) }
                            )
                        }
                        if (row.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                item(key = "custom-title") {
                    SectionTitle("自定义声音", "导入本机音频")
                }
                item(key = "custom-import") {
                    ImportTile(
                        onClick = { importLauncher.launch(arrayOf("audio/*")) }
                    )
                }
                if (focus.customSounds.isEmpty()) {
                    item(key = "custom-empty") {
                        Text(
                            text = "还没有导入音频。点上方按钮，从手机里选一首歌或一段录音，导入后就能像内置声音一样循环播放。",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                    }
                }
                items(
                    count = focus.customSounds.size,
                    key = { "custom-${focus.customSounds[it].uri}" }
                ) { index ->
                    val sound = focus.customSounds[index]
                    val selected = focus.sourceId == sound.sourceId
                    CustomSoundRow(
                        sound = sound,
                        selected = selected,
                        playing = playing && selected,
                        preparing = focus.preparing && selected,
                        onClick = { onSelectCustom(sound) },
                        onRemove = { onRemoveCustom(sound) }
                    )
                }
                item(key = "hint") {
                    Text(
                        text = "同一时间只播放一个声音：开启专注声音时会自动暂停正在播放的音乐。冥想、助眠与背景音乐在「冥想模式」里。",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        if (headerHeightPx > 0) {
            GlassBlurLayer(
                layer = glassLayer,
                heightPx = headerHeightPx,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }

        // 顶部固定毛玻璃层
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                .clickable(
                    interactionSource = headerInteraction,
                    indication = null,
                    onClick = {}
                )
                .background(glassHeaderBackground(darkTheme))
                .drawBehind {
                    val y = size.height - 0.5.dp.toPx()
                    drawLine(
                        color = colors.hairline.copy(alpha = if (darkTheme) 0.85f else 0.55f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.5.dp.toPx()
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "专注",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.ink
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "白噪音 · 专注计时与深度工作",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }
                IconButton(onClick = onToggleTheme, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = if (darkTheme) "切换到亮色模式" else "切换到暗色模式",
                        tint = colors.ink.copy(alpha = 0.7f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            HomeModeSwitch(
                mode = mode,
                onModeChange = onModeChange,
                modifier = Modifier.padding(start = 20.dp, bottom = 12.dp)
            )
        }
    }

    if (showCustomDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = colors.raised,
            title = { Text("自定义专注时长") },
            text = {
                Column {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { input ->
                            customText = input.filter { it.isDigit() }.take(3)
                        },
                        singleLine = true,
                        label = { Text("分钟（1 - 240）") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "到点后自动暂停当前声音，适合午休、番茄钟或睡前使用。",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minutes = customText.toIntOrNull()?.coerceIn(1, 240)
                        if (minutes != null) {
                            onSetDuration(minutes)
                            showCustomDialog = false
                        }
                    }
                ) {
                    Text("开始")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun FocusNowCard(
    source: FocusSourceInfo,
    active: Boolean,
    playing: Boolean,
    preparing: Boolean,
    running: Boolean,
    remainingMs: Long,
    durationMin: Int,
    volume: Float,
    onToggle: () -> Unit,
    onVolume: (Float) -> Unit
) {
    val colors = AppTheme.colors
    val timerText = when {
        running -> formatClock(remainingMs)
        remainingMs > 0L -> formatClock(remainingMs)
        durationMin > 0 -> "$durationMin 分钟"
        else -> "不限时"
    }
    val timerCaption = when {
        running -> "剩余专注时间"
        remainingMs > 0L && remainingMs != durationMin * 60_000L -> "计时已暂停 · 播放后继续"
        durationMin > 0 -> "点开始后按此时长计时"
        else -> "不限时，随时手动停止"
    }

    Surface(
        color = colors.raised.copy(alpha = 0.66f),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            colors.hairline.copy(alpha = 0.7f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = source.icon,
                        contentDescription = null,
                        tint = colors.accentText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = source.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            preparing -> "正在准备声音…"
                            playing -> "播放中 · 自动循环"
                            active -> "已暂停"
                            else -> source.subtitle
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable(onClick = onToggle),
                    contentAlignment = Alignment.Center
                ) {
                    if (preparing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = colors.onAccent,
                            strokeWidth = 2.4.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playing) "暂停" else "播放",
                            tint = colors.onAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.ink,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = timerCaption,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Slider(
                    value = volume,
                    onValueChange = onVolume,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.hairline
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${(volume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted,
                    modifier = Modifier.width(36.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationPicker(
    durationMin: Int,
    running: Boolean,
    onPreset: (Int) -> Unit,
    onCustom: () -> Unit
) {
    val presets = listOf(15, 30, 45, 60, 90)
    val customActive = durationMin > 0 && durationMin !in presets
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DurationChip(
            label = "不限时",
            active = durationMin == 0,
            onClick = { onPreset(0) }
        )
        presets.forEach { minutes ->
            DurationChip(
                label = "$minutes 分钟",
                active = durationMin == minutes,
                onClick = { onPreset(minutes) }
            )
        }
        DurationChip(
            label = if (customActive) "${durationMin} 分钟" else "自定义",
            active = customActive,
            onClick = onCustom
        )
        if (running) {
            DurationChip(
                label = "重置计时",
                active = false,
                onClick = { onPreset(durationMin) }
            )
        }
    }
}

@Composable
private fun DurationChip(label: String, active: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val background by animateColorAsState(
        targetValue = if (active) colors.accent else colors.tile.copy(alpha = 0.7f),
        animationSpec = tween(160),
        label = "durationChip"
    )
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (active) colors.onAccent else colors.muted,
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun SoundTile(
    label: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    playing: Boolean,
    preparing: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val background by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else colors.raised.copy(alpha = 0.62f),
        animationSpec = tween(180),
        label = "soundTile"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(
                1.dp,
                if (selected) colors.accent.copy(alpha = 0.5f) else colors.hairline.copy(alpha = 0.6f),
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.accent else colors.tile),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.onAccent else colors.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            if (preparing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = colors.accentText,
                    strokeWidth = 2.dp
                )
            } else if (playing) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = "正在播放",
                    tint = colors.accentText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) colors.accentText else colors.ink,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ImportTile(onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.raised.copy(alpha = 0.62f))
            .border(1.dp, colors.hairline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = colors.accentText,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "导入本地音频",
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "支持 mp3 / m4a / flac / wav 等格式",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun CustomSoundRow(
    sound: CustomSound,
    selected: Boolean,
    playing: Boolean,
    preparing: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = AppTheme.colors
    val background by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else colors.raised.copy(alpha = 0.62f),
        animationSpec = tween(180),
        label = "customRow"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .border(
                1.dp,
                if (selected) colors.accent.copy(alpha = 0.5f) else colors.hairline.copy(alpha = 0.6f),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (selected) colors.accent else colors.tile),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.LibraryMusic,
                contentDescription = null,
                tint = if (selected) colors.onAccent else colors.muted,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = sound.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.accentText else colors.ink,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    preparing && selected -> "正在准备…"
                    playing -> "播放中 · 自动循环"
                    selected -> "已暂停"
                    else -> "本机导入"
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted
            )
        }
        if (preparing) {
            CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                color = colors.accentText,
                strokeWidth = 2.dp
            )
        } else if (playing) {
            Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = "正在播放",
                tint = colors.accentText,
                modifier = Modifier.size(17.dp)
            )
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "移除",
                tint = colors.muted,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    val colors = AppTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun WhiteNoiseSound.icon(): ImageVector = when (this) {
    WhiteNoiseSound.RAIN -> Icons.Filled.WaterDrop
    WhiteNoiseSound.THUNDER -> Icons.Filled.Thunderstorm
    WhiteNoiseSound.OCEAN -> Icons.Filled.Waves
    WhiteNoiseSound.FOREST -> Icons.Filled.Park
    WhiteNoiseSound.FIRE -> Icons.Filled.LocalFireDepartment
    WhiteNoiseSound.CAFE -> Icons.Filled.LocalCafe
    WhiteNoiseSound.FAN -> Icons.Filled.Air
    WhiteNoiseSound.WHITE -> Icons.Filled.GraphicEq
    WhiteNoiseSound.PINK -> Icons.Filled.Equalizer
    WhiteNoiseSound.BROWN -> Icons.Filled.Grain
    WhiteNoiseSound.NIGHT -> Icons.Filled.NightsStay
}

private fun formatClock(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
