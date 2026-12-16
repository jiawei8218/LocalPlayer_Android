package com.li.localplayer.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.li.localplayer.data.AmbientLibrary
import com.li.localplayer.data.AmbientTrack
import com.li.localplayer.data.LessonKind
import com.li.localplayer.data.MeditationLesson
import com.li.localplayer.data.MeditationProgram
import com.li.localplayer.data.MeditationStage
import com.li.localplayer.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.isActive

/**
 * 冥想模式：由易到难的四个阶段（阅读 + 引导练习），完整练完或学完一节即可打卡，
 * 前一阶段全部完成才解锁下一阶段。底部是永远可用的「自由聆听」。
 */
@Composable
fun MeditationScreen(
    mode: HomeMode,
    onModeChange: (HomeMode) -> Unit,
    state: PlayerUiState,
    meditation: MeditationUiState,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onStartGuide: (String, String?) -> Unit,
    onToggleGuidePause: () -> Unit,
    onAbandonGuide: () -> Unit,
    onCompleteReading: (String) -> Unit,
    onSelectAmbient: (AmbientTrack) -> Unit,
    onToggleAmbient: () -> Unit,
    onSetVolume: (Float) -> Unit,
    onDismissCelebration: () -> Unit
) {
    val colors = AppTheme.colors
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val headerTopPadding = with(density) { headerHeightPx.toDp() }
    val headerInteraction = remember { MutableInteractionSource() }
    val glassLayer = rememberGraphicsLayer()

    val completed = meditation.completed
    val totalLessons = MeditationProgram.lessons.size
    val currentStage = MeditationProgram.stages.firstOrNull { stage ->
        stageUnlocked(stage.index, completed) && !stage.lessons.all { it.id in completed }
    } ?: MeditationProgram.stages.last()
    var expandedStageId by remember { mutableStateOf(currentStage.id) }
    var practiceLesson by remember { mutableStateOf<MeditationLesson?>(null) }
    var readingLesson by remember { mutableStateOf<MeditationLesson?>(null) }

    val session = meditation.session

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
                item(key = "progress") {
                    ProgressCard(
                        completedCount = completed.size,
                        totalCount = totalLessons,
                        totalMinutes = meditation.totalMinutes,
                        streak = streakDays(meditation.checkinDates),
                        checkinDates = meditation.checkinDates,
                        stageTitle = currentStage.title
                    )
                }
                item(key = "stages-title") {
                    SectionHeader("练习路径", "前一阶段全部完成才能解锁下一阶段")
                }
                items(
                    count = MeditationProgram.stages.size,
                    key = { "stage-${MeditationProgram.stages[it].id}" }
                ) { index ->
                    val stage = MeditationProgram.stages[index]
                    val unlocked = stageUnlocked(stage.index, completed)
                    val expanded = unlocked && expandedStageId == stage.id
                    StageCard(
                        stage = stage,
                        unlocked = unlocked,
                        expanded = expanded,
                        isCurrent = unlocked && stage.id == currentStage.id,
                        completed = completed,
                        onToggleExpand = {
                            if (unlocked) {
                                expandedStageId = if (expanded) "" else stage.id
                            }
                        },
                        onOpenPractice = { practiceLesson = it },
                        onOpenReading = { readingLesson = it }
                    )
                }
                item(key = "ambient-title") {
                    SectionHeader("自由聆听", "随时可用 · 循环播放")
                }
                val ambientRows = AmbientLibrary.tracks.chunked(2)
                items(count = ambientRows.size, key = { "ambient-row-$it" }) { index ->
                    val row = ambientRows[index]
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { track ->
                            AmbientTile(
                                track = track,
                                selected = meditation.ambientKey == track.key,
                                playing = state.mediaId == track.mediaId && state.isPlaying,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectAmbient(track) }
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                item(key = "volume") {
                    VolumeRow(
                        volume = meditation.volume,
                        playing = AmbientLibrary.fromMediaId(state.mediaId) != null && state.isPlaying,
                        onToggle = onToggleAmbient,
                        onVolume = onSetVolume
                    )
                }
                item(key = "credits") {
                    Text(
                        text = "背景音乐全部为 Wikimedia Commons 与 incompetech.com 的免费素材：" +
                            "Kevin MacLeod（CC BY 3.0 / 4.0）、MusicLFiles、Wayne Kinos（CC BY 4.0）。" +
                            "课程结构参考 Headspace Basics 与 MBSR 八周训练的进阶顺序。",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted.copy(alpha = 0.8f),
                        lineHeight = 16.sp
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
                        text = "冥想",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.ink
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "从 10 分钟开始，一天一节慢慢来",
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

        // 引导练习全屏层：盖住顶栏，只留倒计时、呼吸圆与提示语。
        if (session != null) {
            GuideOverlay(
                session = session,
                onTogglePause = onToggleGuidePause,
                onClose = onAbandonGuide
            )
        }
    }

    practiceLesson?.let { lesson ->
        PracticeDialog(
            lesson = lesson,
            defaultAmbientKey = meditation.ambientKey,
            onDismiss = { practiceLesson = null },
            onStart = { ambientKey ->
                practiceLesson = null
                onStartGuide(lesson.id, ambientKey)
            }
        )
    }

    readingLesson?.let { lesson ->
        ReadingDialog(
            lesson = lesson,
            done = lesson.id in completed,
            onDismiss = { readingLesson = null },
            onComplete = {
                readingLesson = null
                onCompleteReading(lesson.id)
            }
        )
    }

    meditation.celebration?.let { message ->
        AlertDialog(
            onDismissRequest = onDismissCelebration,
            containerColor = colors.raised,
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = colors.accentText
                )
            },
            title = { Text("已打卡", color = colors.ink) },
            text = {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissCelebration) { Text("好的") }
            }
        )
    }
}

/** 阶段是否已解锁：第一阶段默认解锁，之后要求上一阶段全部完成。 */
private fun stageUnlocked(index: Int, completed: Set<String>): Boolean {
    if (index <= 1) return true
    val previous = MeditationProgram.stages.firstOrNull { it.index == index - 1 } ?: return true
    return previous.lessons.all { it.id in completed }
}

private fun formatClock(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

/** 连续打卡天数：从今天（今天没打卡则从昨天）往前数。 */
private fun streakDays(dates: List<String>): Int {
    if (dates.isEmpty()) return 0
    val set = dates.toSet()
    val calendar = Calendar.getInstance()
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    if (format.format(calendar.time) !in set) {
        calendar.add(Calendar.DAY_OF_YEAR, -1)
    }
    var streak = 0
    while (format.format(calendar.time) in set) {
        streak++
        calendar.add(Calendar.DAY_OF_YEAR, -1)
    }
    return streak
}

/** 最近 7 天的打卡状态，最后一个是今天。 */
private fun lastWeekCheckins(dates: List<String>): List<Pair<String, Boolean>> {
    val set = dates.toSet()
    val calendar = Calendar.getInstance()
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val labels = listOf("日", "一", "二", "三", "四", "五", "六")
    val result = ArrayList<Pair<String, Boolean>>(7)
    calendar.add(Calendar.DAY_OF_YEAR, -6)
    repeat(7) {
        val label = labels[calendar.get(Calendar.DAY_OF_WEEK) - 1]
        result += label to (format.format(calendar.time) in set)
        calendar.add(Calendar.DAY_OF_YEAR, 1)
    }
    return result
}

@Composable
private fun ProgressCard(
    completedCount: Int,
    totalCount: Int,
    totalMinutes: Int,
    streak: Int,
    checkinDates: List<String>,
    stageTitle: String
) {
    val colors = AppTheme.colors
    Surface(
        color = colors.raised.copy(alpha = 0.66f),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.hairline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "当前阶段",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stageTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "$completedCount / $totalCount",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.accentText,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBlock("累计练习", "$totalMinutes 分钟", Modifier.weight(1f))
                StatBlock("连续打卡", if (streak > 0) "$streak 天" else "还没开始", Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                lastWeekCheckins(checkinDates).forEach { (label, done) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (done) colors.accent else colors.tile)
                                .border(
                                    1.dp,
                                    if (done) colors.accent else colors.hairline,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = colors.onAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted.copy(alpha = 0.85f),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBlock(title: String, value: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.tile.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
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

@Composable
private fun StageCard(
    stage: MeditationStage,
    unlocked: Boolean,
    expanded: Boolean,
    isCurrent: Boolean,
    completed: Set<String>,
    onToggleExpand: () -> Unit,
    onOpenPractice: (MeditationLesson) -> Unit,
    onOpenReading: (MeditationLesson) -> Unit
) {
    val colors = AppTheme.colors
    val doneCount = stage.lessons.count { it.id in completed }
    Surface(
        color = if (isCurrent) colors.accentSoft.copy(alpha = 0.55f) else colors.raised.copy(alpha = 0.6f),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isCurrent) colors.accent.copy(alpha = 0.45f) else colors.hairline.copy(alpha = 0.65f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !unlocked -> colors.tile
                                doneCount == stage.lessons.size -> colors.accent
                                else -> colors.accentSoft
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!unlocked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "未解锁",
                            tint = colors.muted,
                            modifier = Modifier.size(17.dp)
                        )
                    } else {
                        Text(
                            text = stage.index.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (doneCount == stage.lessons.size) colors.onAccent else colors.accentText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stage.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (unlocked) colors.ink else colors.muted,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (unlocked) {
                            "${stage.subtitle} · 已完成 $doneCount/${stage.lessons.size}"
                        } else {
                            "完成上一阶段后解锁"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (unlocked) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "收起" else "展开",
                        tint = colors.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (expanded) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stage.goal,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                stage.lessons.forEach { lesson ->
                    LessonRow(
                        lesson = lesson,
                        done = lesson.id in completed,
                        onClick = {
                            when (lesson.kind) {
                                LessonKind.Practice -> onOpenPractice(lesson)
                                LessonKind.Reading -> onOpenReading(lesson)
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun LessonRow(
    lesson: MeditationLesson,
    done: Boolean,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.raised.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (done) colors.accent else colors.tile),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    done -> Icons.Filled.Check
                    lesson.kind == LessonKind.Reading -> Icons.AutoMirrored.Filled.MenuBook
                    else -> Icons.Filled.SelfImprovement
                },
                contentDescription = null,
                tint = if (done) colors.onAccent else colors.muted,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = lesson.title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (lesson.kind == LessonKind.Reading) {
                    "阅读 · 约 ${lesson.minutes} 分钟"
                } else {
                    "练习 · ${lesson.minutes} 分钟"
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted
            )
        }
        Text(
            text = when {
                done -> "已打卡"
                lesson.kind == LessonKind.Reading -> "去阅读"
                else -> "开始"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (done) colors.muted else colors.accentText,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PracticeDialog(
    lesson: MeditationLesson,
    defaultAmbientKey: String,
    onDismiss: () -> Unit,
    onStart: (String?) -> Unit
) {
    val colors = AppTheme.colors
    var ambientKey by remember(lesson.id) { mutableStateOf<String?>(defaultAmbientKey) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.raised,
        title = { Text(lesson.title, color = colors.ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "${lesson.subtitle} · ${lesson.minutes} 分钟",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentText
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = lesson.intro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink.copy(alpha = 0.85f),
                    lineHeight = 21.sp
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "背景音",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.muted
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChip(
                        label = "安静",
                        active = ambientKey == null,
                        onClick = { ambientKey = null }
                    )
                    AmbientLibrary.tracks.forEach { track ->
                        ChoiceChip(
                            label = track.label,
                            active = ambientKey == track.key,
                            onClick = { ambientKey = track.key }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "计时归零、完整练完才算打卡；中途结束不计入。",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted,
                    lineHeight = 16.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(ambientKey) }) { Text("开始练习") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun ReadingDialog(
    lesson: MeditationLesson,
    done: Boolean,
    onDismiss: () -> Unit,
    onComplete: () -> Unit
) {
    val colors = AppTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.raised,
        title = { Text(lesson.title, color = colors.ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "${lesson.subtitle} · 约 ${lesson.minutes} 分钟读完",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentText
                )
                Spacer(Modifier.height(10.dp))
                lesson.paragraphs.forEach { paragraph ->
                    Text(
                        text = paragraph,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink.copy(alpha = 0.86f),
                        lineHeight = 22.sp
                    )
                    Spacer(Modifier.height(10.dp))
                }
                if (lesson.checklist.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "读完记住这几点",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.muted
                    )
                    Spacer(Modifier.height(6.dp))
                    lesson.checklist.forEach { item ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.accentText
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.ink.copy(alpha = 0.8f),
                                lineHeight = 19.sp
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onComplete, enabled = !done) {
                Text(if (done) "已打卡" else "学完了，打卡")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@Composable
private fun ChoiceChip(label: String, active: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val background by animateColorAsState(
        targetValue = if (active) colors.accent else colors.tile.copy(alpha = 0.7f),
        animationSpec = tween(160),
        label = "choiceChip"
    )
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (active) colors.onAccent else colors.muted,
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    )
}

@Composable
private fun AmbientTile(
    track: AmbientTrack,
    selected: Boolean,
    playing: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val background by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else colors.raised.copy(alpha = 0.62f),
        animationSpec = tween(180),
        label = "ambientTile"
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
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.accent else colors.tile),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = if (selected) colors.onAccent else colors.muted,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            if (playing) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = "正在播放",
                    tint = colors.accentText,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = track.label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) colors.accentText else colors.ink,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${track.subtitle} · ${formatClock(track.durationSec * 1000L)}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VolumeRow(
    volume: Float,
    playing: Boolean,
    onToggle: () -> Unit,
    onVolume: (Float) -> Unit
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.raised.copy(alpha = 0.62f))
            .border(1.dp, colors.hairline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggle, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (playing) "暂停" else "播放",
                tint = colors.accentText,
                modifier = Modifier.size(24.dp)
            )
        }
        Icon(
            imageVector = Icons.Filled.VolumeUp,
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
            modifier = Modifier.width(34.dp)
        )
    }
}

/** 全屏引导层：倒计时环 + 呼吸圆 + 当前提示语。 */
@Composable
private fun GuideOverlay(
    session: GuideSessionUi,
    onTogglePause: () -> Unit,
    onClose: () -> Unit
) {
    val colors = AppTheme.colors
    var breathScale by remember { mutableFloatStateOf(0.86f) }

    LaunchedEffect(session.lessonId, session.running) {
        if (!session.running) return@LaunchedEffect
        var last = 0L
        while (isActive) {
            withFrameMillis { now ->
                if (last == 0L) last = now
                val phase = ((now - last) % 10_000L) / 1000f
                breathScale = if (phase < 4f) {
                    0.86f + 0.3f * (phase / 4f)
                } else {
                    1.16f - 0.3f * ((phase - 4f) / 6f)
                }
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.paper)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (session.finished) "练习完成" else "引导练习 · 跟着文字慢慢来",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "结束练习",
                        tint = colors.muted,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier.size(268.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 2.5.dp.toPx()
                    drawCircle(
                        color = colors.hairline,
                        radius = size.minDimension / 2 - stroke,
                        style = Stroke(stroke)
                    )
                    drawArc(
                        color = colors.accent,
                        startAngle = -90f,
                        sweepAngle = 360f * session.progress,
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                        topLeft = Offset(stroke, stroke),
                        size = Size(size.width - stroke * 2, size.height - stroke * 2)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .drawBehind {
                            scale(breathScale, breathScale, pivot = center) {
                                drawCircle(color = colors.accentSoft.copy(alpha = 0.9f))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatClock(session.remainingMs),
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.ink,
                            fontWeight = FontWeight.Light
                        )
                        Text(
                            text = if (session.running) "剩余" else "已暂停",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            AnimatedContent(
                targetState = session.cueText,
                transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(220)) },
                label = "cue"
            ) { cue ->
                Text(
                    text = cue,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.ink.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    lineHeight = 27.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.weight(1f))

            if (session.finished) {
                Text(
                    text = "已打卡，慢慢把这份安静带回今天。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accentText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable(onClick = onClose)
                        .padding(horizontal = 30.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "完成",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable(onClick = onTogglePause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (session.running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (session.running) "暂停" else "继续",
                        tint = colors.onAccent,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "完整练完才算打卡，随时可以结束",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted
                )
            }
        }
    }
}
