package com.li.localplayer.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.li.localplayer.util.formatDuration
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/** 磁带模式主色：1986 版拆封 EF60 底部宝蓝标签条的颜色，用于运输栏播放钮与滑杆。 */
internal val EfBlue = Color(0xFF2E4DBB)

/** 磁带正面宽高比，按用户提供的拆封实物图（2424×1553）量取 ≈ 1.561。 */
private const val CASSETTE_RATIO = 1.561f

/**
 * 磁带模式：点击切换后整屏横屏展示一台磁带机。
 * 进入时自动切到横屏并隐藏系统栏，退出时恢复；磁带机身按真实结构绘制，
 * 两个盘芯按「走带长度恒定」的关系旋转，暂停即刻定格。
 */
@Composable
fun CassetteScreen(
    state: PlayerUiState,
    artist: String,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSetDisplayMode: (PlayerDisplayMode) -> Unit,
    modifier: Modifier = Modifier
) {
    // 进入磁带模式：横屏 + 全屏沉浸；离开时还原竖屏与系统栏。
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        if (activity != null) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            val window = activity.window
            WindowCompat.getInsetsController(window, window.decorView).apply {
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (activity != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val window = activity.window
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val duration = state.durationMs.coerceAtLeast(1L)
    val fraction = if (dragging) {
        dragFraction
    } else {
        (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    }

    // 播放栏与返回键：5 秒无操作后淡出，让磁带占满整屏；任意触摸立即唤回并重新计时。
    var controlsVisible by remember { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    LaunchedEffect(interaction, dragging) {
        if (dragging) {
            controlsVisible = true
        } else {
            controlsVisible = true
            delay(5_000L)
            controlsVisible = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF161116), Color(0xFF0C090D), Color(0xFF050406))
                )
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    interaction++
                    do {
                        val event = awaitPointerEvent()
                    } while (event.changes.any { it.pressed })
                    interaction++
                }
            }
    ) {
        Column(Modifier.fillMaxSize()) {
            // 磁带舞台：尽可能占满剩余空间。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val cassetteHeight = minOf(
                        maxHeight * 0.97f,
                        maxWidth * 0.94f / CASSETTE_RATIO
                    )
                    val cassetteWidth = cassetteHeight * CASSETTE_RATIO
                    CassetteArt(
                        title = state.title,
                        artist = artist,
                        isPlaying = state.isPlaying,
                        progress = fraction,
                        speed = state.speed,
                        modifier = Modifier.size(cassetteWidth, cassetteHeight)
                    )
                }

                // 左上返回（横屏时自动落在机身外的留白里），随播放栏一起自动隐藏。
                if (controlsVisible) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 底部运输条：进度、播放控制与模式切换；5 秒无操作自动隐藏，让磁带铺满整屏。
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 2 },
                exit = fadeOut(tween(260)) + slideOutVertically(tween(260)) { it / 2 }
            ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xF00A0A0B))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                val compact = maxWidth < 640.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!compact) {
                        IconButton(onClick = { onSeekBy(-10_000L) }, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Replay10,
                                contentDescription = "后退 10 秒",
                                tint = Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "上一首",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(48.dp)
                            .shadow(10.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.5f))
                            .clip(CircleShape)
                            .background(EfBlue)
                            .clickable(onClick = onToggle),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) {
                                    Icons.Filled.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                },
                                contentDescription = "播放/暂停",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "下一首",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    if (!compact) {
                        IconButton(onClick = { onSeekBy(10_000L) }, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Forward10,
                                contentDescription = "前进 10 秒",
                                tint = Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formatDuration(
                            if (dragging) (dragFraction * duration).toLong() else state.positionMs
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = Color.White.copy(alpha = 0.66f)
                    )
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
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = EfBlue,
                            activeTrackColor = EfBlue,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                        )
                    )
                    Text(
                        text = formatDuration(state.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = Color.White.copy(alpha = 0.38f)
                    )
                    Spacer(Modifier.width(8.dp))
                    DisplayModeSwitch(
                        mode = PlayerDisplayMode.Cassette,
                        onSelect = onSetDisplayMode,
                        dark = true
                    )
                }
            }
            }
        }
    }
}

/** 向上查找宿主 Activity，用于切换横屏与沉浸式系统栏。 */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * 磁带本体：1:1 参照用户提供的 1986 款 Sony EF60 拆封实物正面照（2424×1553）——
 * 深棕黑方格纹半透明外壳、四角黑色螺丝、灰绿标签座与三行白色书写贴、
 * 黑色大观察窗（暖棕磨砂带卷 + 铬环乳白六齿盘芯 + 中央九组双竖刻度与水平磁带线）、
 * 宝蓝标签条（EF60 / TYPE I (NORMAL) POSITION / NORMAL BIAS 120μs EQ / 衬线 SONY®）、
 * 底部梯形磁头舱（主导轴孔、导带轮窗、柔和反光齿排）；
 * 盘芯随走带旋转，带卷半径随进度变化。
 */
@Composable
private fun CassetteArt(
    title: String,
    artist: String,
    isPlaying: Boolean,
    progress: Float,
    speed: Float,
    modifier: Modifier = Modifier
) {
    // 走带进度平滑过渡：播放器每 400ms 回报一次位置，插值后带卷半径变化不再一跳一跳。
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = LinearEasing),
        label = "走带进度"
    )

    // 收带盘累计转过的角度 + 电机转速（起转稍快、停转带一点惯性滑行）。
    var turns by remember { mutableFloatStateOf(0f) }
    var velocity by remember { mutableFloatStateOf(0f) }
    val playing by rememberUpdatedState(isPlaying)
    val speedState by rememberUpdatedState(speed)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameMillis { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1000f).coerceIn(0f, 0.05f)
                last = now
                val target = if (playing) 1f else 0f
                // 起转更果断，停转稍慢，模拟小电机的惯性。
                val rate = if (target > velocity) 11f else 4.2f
                velocity += (target - velocity) * (1f - exp(-rate * dt))
                if (velocity < 0.001f) velocity = 0f
                if (velocity > 0f) {
                    val drive = speedState.coerceAtLeast(0.25f)
                    turns = (turns + 205f * drive * velocity * dt) % 7200f
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .shadow(
                elevation = 20.dp,
                shape = RoundedCornerShape(percent = 4),
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.65f)
            )
            .clip(RoundedCornerShape(percent = 4))
    ) {
        val w = maxWidth
        val h = maxHeight

        // 磁带是按物理比例绘制的画面：上面所有文字都用「固定物理尺寸」，
        // 不跟随系统字体缩放（sp 会乘 fontScale，大字体下会撑爆固定高度的
        // 贴纸/标签盒，表现为标签文字被裁切）。这里把宽度比例换算成 dp 再转 sp，
        // Dp.toSp() 会除以 fontScale，最终渲染像素保持恒定。
        val cassetteDensity = LocalDensity.current
        fun cSp(widthFraction: Float) =
            with(cassetteDensity) { (w.value * widthFraction).dp.toSp() }
        // 行高同样按物理尺寸锁定：M3 默认样式自带的 lineHeight 是固定 sp，
        // 会随系统 fontScale 一起膨胀，把固定高度贴纸/条带里的文字挤裁。
        fun cLine(widthFraction: Float, factor: Float = 1.18f) =
            cSp(widthFraction * factor)

        Canvas(Modifier.fillMaxSize()) {
            drawEf86DeckScene(smoothProgress, turns)
        }

        // ===== 顶部外壳模压 SONY 浮雕（深色同色塑料，位于右上角方格纹区域） =====
        Box(
            modifier = Modifier
                .offset(x = w * 0.816f, y = h * 0.044f)
                .size(width = w * 0.110f, height = h * 0.046f),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "SONY",
                maxLines = 1,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = cSp(0.024f),
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = cSp(0.001f)
                ),
                color = Color(0xFF1C181E)
            )
        }

        // ===== 白色书写贴第一行（最上方窄行）：演唱者，模拟手写 =====
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = h * 0.139f)
                .height(h * 0.059f)
                .padding(horizontal = w * 0.100f),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = artist.ifBlank { " " },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = cSp(0.0195f),
                    fontWeight = FontWeight.Medium
                ),
                color = Color(0xFF5B657F)
            )
        }

        // ===== 白色书写贴第二行（两条横线之间）：当前曲目，模拟手写 =====
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = h * 0.200f)
                .height(h * 0.058f)
                .padding(horizontal = w * 0.100f),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = title.ifBlank { "未选择曲目" },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = cSp(0.0255f),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = cSp(0.0004f)
                ),
                color = Color(0xFF2D3959)
            )
        }

        // ===== 标签左侧大号白色 A 面标识（实测包围盒 x .093-.138 / y .480-.557） =====
        Box(
            modifier = Modifier
                .offset(x = w * 0.086f, y = h * 0.470f)
                .size(width = w * 0.058f, height = h * 0.090f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "A",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = cSp(0.068f),
                    lineHeight = cLine(0.068f),
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFFF5F7F9)
            )
        }

        // ===== 标签右侧 Japan 产地（实测 x .854-.925 / y .486-.528） =====
        Box(
            modifier = Modifier
                .offset(x = w * 0.852f, y = h * 0.482f)
                .size(width = w * 0.086f, height = h * 0.046f),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "Japan",
                maxLines = 1,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = cSp(0.0215f),
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFFF2F5F7)
            )
        }

        // ===== 宝蓝标签条（实测 y .614-.696 / x .074-.937） =====
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = h * 0.614f)
                .height(h * 0.082f)
        ) {
            // 左侧 EF60（实测包围盒 x .120-.239 / y .632-.692）
            Text(
                text = "EF60",
                maxLines = 1,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = cSp(0.047f),
                    lineHeight = cLine(0.047f, 1.1f),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = cSp(-0.0035f)
                ),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = w * 0.118f)
            )
            // EF60 右侧两行规格小字（实测 x .259 起）
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = w * 0.259f, y = h * 0.002f)
            ) {
                Text(
                    text = "TYPE I (NORMAL) POSITION",
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = cSp(0.0158f),
                        lineHeight = cLine(0.0158f, 1.15f),
                        fontWeight = FontWeight.Medium,
                        letterSpacing = cSp(0.0008f)
                    ),
                    color = Color(0xFFD9E0FF)
                )
                Spacer(Modifier.height(h * 0.004f))
                Text(
                    text = "NORMAL BIAS 120μs EQ",
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = cSp(0.0152f),
                        lineHeight = cLine(0.0152f, 1.15f),
                        fontWeight = FontWeight.Medium,
                        letterSpacing = cSp(0.0006f)
                    ),
                    color = Color(0xFFD2DAFF)
                )
            }
            // 右侧衬线 SONY®（实测 x .690-.892 / y .630-.695）
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = w * 0.092f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SONY",
                    maxLines = 1,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = cSp(0.052f),
                        lineHeight = cLine(0.052f, 1.1f),
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = cSp(0.0005f)
                    ),
                    color = Color.White
                )
                Text(
                    text = "®",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = cSp(0.014f),
                        lineHeight = cLine(0.014f, 1.1f),
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(start = w * 0.002f, bottom = h * 0.020f)
                )
            }
        }
    }
}

/**
 * 1986 款 Sony EF60 拆封实物正面绘制：比例按用户提供的实物照（2424×1553）量取。
 * 层级：深棕黑半透明外壳与满布方格压纹 → 底部梯形磁头舱 / 导带轮 / 金属齿排 / 主导轴孔
 * → 灰绿标签座 + 三行白色书写贴 → 黑色观察窗（暖棕磨砂带卷、铬环乳白六齿盘芯、
 * 中央水平磁带线与九组双竖刻度）→ 宝蓝 EF60 标签条 → 四角与中央黑色十字螺丝。
 */
private fun DrawScope.drawEf86DeckScene(progress: Float, turns: Float) {
    val w = size.width
    val h = size.height
    val hair = (w * 0.0015f).coerceAtLeast(0.8f)
    val bodyRadius = CornerRadius(w * 0.018f)
    val bodyPath = Path().apply {
        addRoundRect(RoundRect(Rect(0f, 0f, w, h), bodyRadius))
    }

    // 深棕黑半透明塑料外壳（顶部受光偏紫棕，向下沉入暖黑）
    drawRoundRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFF352F3A),
            0.30f to Color(0xFF28222A),
            0.72f to Color(0xFF1E1920),
            1f to Color(0xFF130F15)
        ),
        cornerRadius = bodyRadius
    )

    clipPath(bodyPath) {
        // ===== 底部磁头舱机构（位于方格纹之下的半透明壳层内） =====
        drawEf86BottomMechanism(w, h, hair)

        // ===== 满布外壳的细密方格压纹 =====
        drawEf86Grid(w, h, hair)

        // ===== 两个主导轴通孔（开孔，不被方格纹穿过） =====
        drawEf86CapstanHoles(w, h, hair)

        // ===== 灰绿标签贴纸（实测 x .078-.934 / y .111-.614） =====
        val labelL = w * 0.078f
        val labelT = h * 0.111f
        val labelW = w * 0.856f
        val labelH = h * 0.503f
        val labelR = CornerRadius(w * 0.012f)
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.30f),
            topLeft = Offset(labelL, labelT + hair * 2.2f),
            size = Size(labelW, labelH),
            cornerRadius = labelR
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFF8C9794),
                0.45f to Color(0xFF7E8987),
                1f to Color(0xFF6E797C)
            ),
            topLeft = Offset(labelL, labelT),
            size = Size(labelW, labelH),
            cornerRadius = labelR
        )
        // 贴纸表面的细微横向拉丝
        var ly = labelT + h * 0.012f
        while (ly < labelT + labelH - h * 0.010f) {
            drawLine(
                Color.White.copy(alpha = 0.028f),
                Offset(labelL + w * 0.006f, ly),
                Offset(labelL + labelW - w * 0.006f, ly),
                hair * 0.7f
            )
            ly += h * 0.0105f
        }
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(labelL, labelT),
            size = Size(labelW, labelH),
            cornerRadius = labelR,
            style = Stroke(width = hair)
        )

        // ===== 白色书写贴（实测 x .086-.916 / y .132-.322） =====
        val paperL = w * 0.086f
        val paperT = h * 0.132f
        val paperW = w * 0.830f
        val paperH = h * 0.190f
        val paperR = CornerRadius(w * 0.010f)
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(paperL, paperT + hair * 1.6f),
            size = Size(paperW, paperH),
            cornerRadius = paperR
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFFFFFFFF),
                0.6f to Color(0xFFF6F8F9),
                1f to Color(0xFFEDF1F3)
            ),
            topLeft = Offset(paperL, paperT),
            size = Size(paperW, paperH),
            cornerRadius = paperR
        )
        // 两条浅灰横线（实测 y = .199 / .259），把书写贴分成三行
        listOf(0.199f, 0.259f).forEach { fy ->
            drawLine(
                color = Color(0xFF98A4AE).copy(alpha = 0.85f),
                start = Offset(paperL + w * 0.004f, h * fy),
                end = Offset(paperL + paperW - w * 0.004f, h * fy),
                strokeWidth = hair * 1.3f
            )
        }

        // ===== 黑色大观察窗（外框实测约 x .153-.847 / y .333-.589） =====
        val winL = w * 0.153f
        val winT = h * 0.333f
        val winW = w * 0.694f
        val winH = h * 0.256f
        drawRoundRect(
            color = Color(0xFF070508),
            topLeft = Offset(winL, winT),
            size = Size(winW, winH),
            cornerRadius = CornerRadius(w * 0.013f)
        )
        val innerL = w * 0.161f
        val innerT = h * 0.343f
        val innerR = w * 0.839f
        val innerB = h * 0.580f
        val innerW = innerR - innerL
        val innerH = innerB - innerT
        val innerPath = Path().apply {
            addRoundRect(
                RoundRect(
                    Rect(innerL, innerT, innerR, innerB),
                    CornerRadius(w * 0.008f)
                )
            )
        }
        clipPath(innerPath) {
            // 窗腔深色底（暖黑棕，中央略亮）
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF3A2D36), Color(0xFF1B141B), Color(0xFF080609)),
                    center = Offset(w * 0.50f, h * 0.46f),
                    radius = w * 0.45f
                ),
                topLeft = Offset(innerL, innerT),
                size = Size(innerW, innerH),
                cornerRadius = CornerRadius(w * 0.008f)
            )
            // 观察窗玻璃内的朦胧雾气（实物窗内塑料磨砂，盘芯像隔了层雾）
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF6B5B74).copy(alpha = 0.20f),
                        Color(0xFF6B5B74).copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.46f),
                    radius = w * 0.245f
                ),
                topLeft = Offset(w * 0.255f, h * 0.355f),
                size = Size(w * 0.49f, h * 0.225f)
            )

            val reelY = h * 0.460f
            val leftCenter = Offset(w * 0.300f, reelY)
            val rightCenter = Offset(w * 0.700f, reelY)
            // 实测带卷半径约 0.098w，圆的上下缘被观察窗框裁切
            val maxPack = w * 0.100f
            val minPack = w * 0.072f
            val leftPack = maxPack - (maxPack - minPack) * progress
            val rightPack = minPack + (maxPack - minPack) * progress

            // 左右卷轴圆形凹槽
            listOf(leftCenter, rightCenter).forEach { c ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF3B3038), Color(0xFF1E171D), Color(0xFF080609)),
                        center = Offset(c.x - maxPack * 0.28f, c.y - maxPack * 0.32f),
                        radius = maxPack * 1.55f
                    ),
                    radius = maxPack + w * 0.006f,
                    center = c
                )
            }

            // 暖棕磨砂带卷先画（内缘会被半透明导带桥压住，形成塞入桥后的层次）
            drawEf86Pack(leftCenter, leftPack, hair)
            drawEf86Pack(rightCenter, rightPack, hair)

            // 中央深色透明导带桥（x .382-.620，半透明以透出带卷边缘）
            val bridgeL = w * 0.382f
            val bridgeR = w * 0.620f
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color(0xFF1B141B).copy(alpha = 0.95f),
                    0.5f to Color(0xFF140E15).copy(alpha = 0.93f),
                    1f to Color(0xFF0B080D).copy(alpha = 0.97f)
                ),
                topLeft = Offset(bridgeL, innerT),
                size = Size(bridgeR - bridgeL, innerH)
            )
            // 桥右侧的淡紫环境反光
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    1f to Color(0xFF4A4468).copy(alpha = 0.22f)
                ),
                topLeft = Offset((bridgeL + bridgeR) / 2f, innerT),
                size = Size((bridgeR - bridgeL) / 2f, innerH)
            )
            // 桥体中央若隐若现的竖向烟色亮带（模具塑料的平面反光）
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.5f to Color(0xFF8C8298).copy(alpha = 0.07f),
                    1f to Color.Transparent
                ),
                topLeft = Offset(w * 0.420f, innerT),
                size = Size(w * 0.160f, innerH)
            )
            drawLine(
                Color.White.copy(alpha = 0.10f),
                Offset(bridgeL, innerT),
                Offset(bridgeL, innerB),
                hair
            )
            drawLine(
                Color.White.copy(alpha = 0.07f),
                Offset(bridgeR, innerT),
                Offset(bridgeR, innerB),
                hair
            )

            // 横贯中央的棕色磁带（实测基准 y ≈ .467，暗红棕细线）
            val tapeY = h * 0.467f
            drawLine(
                Color(0xFF241218),
                Offset(w * 0.372f, tapeY),
                Offset(w * 0.632f, tapeY),
                w * 0.0022f
            )
            drawLine(
                Color(0xFF8A565E).copy(alpha = 0.22f),
                Offset(w * 0.372f, tapeY - hair * 0.5f),
                Offset(w * 0.632f, tapeY - hair * 0.5f),
                hair * 0.8f
            )

            // 窗上的九组双竖刻度（用户特别强调）：
            // 以 x=.50 为中心、间距 .0258w 对称排布；中央一组最长，外侧与次外组次之，短组最短。
            for (k in 0..8) {
                val cx = w * (0.50f + (k - 4) * 0.0258f)
                val half = when (k) {
                    4 -> h * 0.0485f
                    0, 8 -> h * 0.0245f
                    2, 6 -> h * 0.0215f
                    else -> h * 0.0072f
                }
                val sep = w * 0.0017f
                listOf(-sep / 2f, sep / 2f).forEach { dx ->
                    // 刻线的暗色衬边（模具槽阴影，极细）
                    drawLine(
                        Color(0xFF08060B).copy(alpha = 0.30f),
                        Offset(cx + dx + hair * 0.4f, tapeY - half),
                        Offset(cx + dx + hair * 0.4f, tapeY + half),
                        hair * 1.2f
                    )
                    // 暗银灰双刻线（实物是窗内模具上的淡蚀刻，不抢眼）
                    drawLine(
                        Color(0xFFC9C6DA).copy(alpha = 0.30f),
                        Offset(cx + dx, tapeY - half),
                        Offset(cx + dx, tapeY + half),
                        hair * 0.75f
                    )
                }
            }

            // 乳白六齿盘芯（左右按走带长度差速；带卷已在导带桥之前绘制）
            val leftDeg = turns * rightPack / leftPack
            drawEf86Hub(leftCenter, w, leftDeg, hair)
            drawEf86Hub(rightCenter, w, turns, hair)

            // 整扇观察窗的烟熏色半透明塑料面罩：压暗并统一所有内部件的色调
            drawRect(
                color = Color(0xFF241F2B).copy(alpha = 0.28f),
                topLeft = Offset(innerL, innerT),
                size = Size(innerW, innerH)
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF8C8298).copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.44f),
                    radius = w * 0.40f
                ),
                topLeft = Offset(innerL, innerT),
                size = Size(innerW, innerH)
            )

            // 窗玻璃顶部压暗与斜向反光
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.40f),
                    0.25f to Color.Transparent
                ),
                topLeft = Offset(innerL, innerT),
                size = Size(innerW, innerH * 0.40f)
            )
            val shine = Path().apply {
                moveTo(innerL + innerW * 0.06f, innerT)
                lineTo(innerL + innerW * 0.20f, innerT)
                lineTo(innerL + innerW * 0.10f, innerB)
                lineTo(innerL + innerW * 0.02f, innerB)
                close()
            }
            drawPath(shine, Color.White.copy(alpha = 0.045f))
        }
        // 窗内缘细描边
        drawRoundRect(
            color = Color.White.copy(alpha = 0.12f),
            topLeft = Offset(innerL, innerT),
            size = Size(innerW, innerH),
            cornerRadius = CornerRadius(w * 0.008f),
            style = Stroke(width = hair)
        )
        // 窗顶的彩色镜面高光点（实拍窗上缘有暖橙/冷蓝细反光）
        drawLine(
            Color(0xFFFFE3BE).copy(alpha = 0.45f),
            Offset(w * 0.208f, winT + h * 0.006f),
            Offset(w * 0.256f, winT + h * 0.006f),
            hair * 1.3f,
            cap = StrokeCap.Round
        )
        drawLine(
            Color(0xFFBCD4FF).copy(alpha = 0.40f),
            Offset(w * 0.288f, winT + h * 0.006f),
            Offset(w * 0.336f, winT + h * 0.006f),
            hair * 1.1f,
            cap = StrokeCap.Round
        )
        drawLine(
            Color(0xFFFFE3BE).copy(alpha = 0.40f),
            Offset(w * 0.664f, winT + h * 0.006f),
            Offset(w * 0.708f, winT + h * 0.006f),
            hair * 1.2f,
            cap = StrokeCap.Round
        )
        drawLine(
            Color(0xFFBCD4FF).copy(alpha = 0.34f),
            Offset(w * 0.742f, winT + h * 0.006f),
            Offset(w * 0.792f, winT + h * 0.006f),
            hair * 1.0f,
            cap = StrokeCap.Round
        )

        // ===== 宝蓝标签条（实测 x .074-.937 / y .614-.695） =====
        val stripL = w * 0.074f
        val stripT = h * 0.614f
        val stripW = w * 0.863f
        val stripH = h * 0.081f
        val stripR = CornerRadius(w * 0.009f)
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.32f),
            topLeft = Offset(stripL, stripT + hair * 1.8f),
            size = Size(stripW, stripH),
            cornerRadius = stripR
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFF3251BF),
                0.5f to Color(0xFF233FA5),
                1f to Color(0xFF1A318D)
            ),
            topLeft = Offset(stripL, stripT),
            size = Size(stripW, stripH),
            cornerRadius = stripR
        )
        drawLine(
            Color.White.copy(alpha = 0.20f),
            Offset(stripL + w * 0.008f, stripT + hair),
            Offset(stripL + stripW - w * 0.008f, stripT + hair),
            hair * 1.2f
        )

        // ===== 顶部外壳模压长槽与左侧方向箭头标记 =====
        drawRoundRect(
            color = Color(0xFF0B090E).copy(alpha = 0.85f),
            topLeft = Offset(w * 0.190f, h * 0.042f),
            size = Size(w * 0.058f, h * 0.011f),
            cornerRadius = CornerRadius(w * 0.0055f)
        )
        drawRoundRect(
            color = Color(0xFF0B090E).copy(alpha = 0.85f),
            topLeft = Offset(w * 0.752f, h * 0.042f),
            size = Size(w * 0.058f, h * 0.011f),
            cornerRadius = CornerRadius(w * 0.0055f)
        )
        val markCx = w * 0.105f
        val markCy = h * 0.066f
        val ms = w * 0.015f
        val markPath = Path().apply {
            moveTo(markCx, markCy - ms)
            lineTo(markCx + ms * 0.95f, markCy - ms * 0.05f)
            lineTo(markCx + ms * 0.45f, markCy - ms * 0.05f)
            lineTo(markCx + ms * 0.45f, markCy + ms * 0.85f)
            lineTo(markCx - ms * 0.45f, markCy + ms * 0.85f)
            lineTo(markCx - ms * 0.45f, markCy - ms * 0.05f)
            lineTo(markCx - ms * 0.95f, markCy - ms * 0.05f)
            close()
        }
        drawPath(markPath, Color(0xFF17121A).copy(alpha = 0.9f))
        drawPath(
            markPath,
            Color.White.copy(alpha = 0.10f),
            style = Stroke(width = hair)
        )
    }

    // ===== 四角黑色十字螺丝 + 梯形舱顶部中央螺丝（最上层） =====
    drawDarkScrew(Offset(w * 0.040f, h * 0.071f), w * 0.0115f, -18f)
    drawDarkScrew(Offset(w * 0.960f, h * 0.071f), w * 0.0115f, 24f)
    drawDarkScrew(Offset(w * 0.040f, h * 0.938f), w * 0.0115f, 32f)
    drawDarkScrew(Offset(w * 0.960f, h * 0.938f), w * 0.0115f, -28f)
    drawDarkScrew(Offset(w * 0.500f, h * 0.828f), w * 0.0120f, 14f)

    // 外壳外缘细描边
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.55f),
        cornerRadius = bodyRadius,
        style = Stroke(width = hair * 1.4f)
    )
}

/** 满布磁带外壳的细密方格压纹：等距横竖细线交织成小方格。 */
private fun DrawScope.drawEf86Grid(w: Float, h: Float, hair: Float) {
    val step = w * 0.0037f
    var gx = step
    while (gx < w) {
        drawLine(
            Color(0xFFCDBFD8).copy(alpha = 0.22f),
            Offset(gx, 0f),
            Offset(gx, h),
            hair * 0.9f
        )
        gx += step
    }
    var gy = step
    while (gy < h) {
        drawLine(
            Color(0xFFCDBFD8).copy(alpha = 0.19f),
            Offset(0f, gy),
            Offset(w, gy),
            hair * 0.9f
        )
        gy += step
    }
}

/** 底部梯形磁头舱：梯形凹槽、左右透明定位圆盘、柔和反光齿排与两个导带轮窗。 */
private fun DrawScope.drawEf86BottomMechanism(w: Float, h: Float, hair: Float) {
    // 梯形磁头舱凹槽（上宽下窄，两侧斜边）
    val trap = Path().apply {
        moveTo(w * 0.232f, h * 0.756f)
        lineTo(w * 0.768f, h * 0.756f)
        lineTo(w * 0.838f, h * 0.994f)
        lineTo(w * 0.162f, h * 0.994f)
        close()
    }
    drawPath(trap, Color(0xFF141017).copy(alpha = 0.82f))
    drawPath(trap, Color(0xFF07060A), style = Stroke(width = w * 0.0065f))

    // 凹槽顶部的厚实横梁与上沿高光
    drawRoundRect(
        color = Color(0xFF1C1821),
        topLeft = Offset(w * 0.196f, h * 0.740f),
        size = Size(w * 0.608f, h * 0.030f),
        cornerRadius = CornerRadius(h * 0.014f)
    )
    drawLine(
        Color.White.copy(alpha = 0.10f),
        Offset(w * 0.208f, h * 0.744f),
        Offset(w * 0.792f, h * 0.744f),
        hair * 1.6f
    )

    // 左右两个半透明圆形定位结构（同心环 + 六边形 + 中心孔）
    listOf(Offset(w * 0.112f, h * 0.886f), Offset(w * 0.888f, h * 0.886f)).forEach { c ->
        drawCircle(Color.White.copy(alpha = 0.045f), w * 0.030f, c)
        drawCircle(
            Color(0xFFB8B3C6).copy(alpha = 0.22f),
            w * 0.030f,
            c,
            style = Stroke(width = hair * 1.4f)
        )
        drawCircle(
            Color(0xFFB8B3C6).copy(alpha = 0.14f),
            w * 0.021f,
            c,
            style = Stroke(width = hair)
        )
        val hex = Path()
        for (i in 0..6) {
            val a = (Math.toRadians((60.0 * i - 90.0))).toFloat()
            val px = c.x + cos(a) * w * 0.0145f
            val py = c.y + sin(a) * w * 0.0145f
            if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
        }
        drawPath(hex, Color(0xFFC9C4D8).copy(alpha = 0.20f), style = Stroke(width = hair * 1.2f))
        drawCircle(Color(0xFF0B090E), w * 0.0075f, c)
        drawCircle(
            Color.White.copy(alpha = 0.25f),
            w * 0.0075f,
            c,
            style = Stroke(width = hair)
        )
    }

    // 中央压带垫齿排：暗色槽 + 一排柔和的浅灰反光（原图为反光，不做成亮白金属齿）
    drawRoundRect(
        color = Color(0xFF17141D).copy(alpha = 0.72f),
        topLeft = Offset(w * 0.392f, h * 0.878f),
        size = Size(w * 0.216f, h * 0.028f),
        cornerRadius = CornerRadius(h * 0.010f)
    )
    val toothN = 26
    val toothX0 = w * 0.400f
    val toothX1 = w * 0.600f
    val toothStep = (toothX1 - toothX0) / toothN
    for (i in 0 until toothN) {
        val tw = toothStep * 0.62f
        val tx = toothX0 + toothStep * i + (toothStep - tw) / 2f
        drawRoundRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFFB9B3C4).copy(alpha = 0.30f),
                0.5f to Color(0xFF8A8498).copy(alpha = 0.20f),
                1f to Color(0xFF5A5568).copy(alpha = 0.10f)
            ),
            topLeft = Offset(tx, h * 0.884f),
            size = Size(tw, h * 0.015f),
            cornerRadius = CornerRadius(w * 0.0010f)
        )
    }
    drawCircle(Color(0xFFE7A06B).copy(alpha = 0.38f), w * 0.0020f, Offset(w * 0.396f, h * 0.892f))
    drawCircle(Color(0xFFE7A06B).copy(alpha = 0.38f), w * 0.0020f, Offset(w * 0.604f, h * 0.892f))

    // 两个导带轮 / 小窗：圆环 + 中央横档 + 底部两点高光
    listOf(Offset(w * 0.360f, h * 0.912f), Offset(w * 0.640f, h * 0.912f)).forEach { c ->
        drawCircle(Color(0xFF0A080D), w * 0.0165f, c)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF56515F), Color(0xFF221E28), Color(0xFF0E0B12)),
                center = Offset(c.x - w * 0.004f, c.y - w * 0.005f),
                radius = w * 0.020f
            ),
            radius = w * 0.0145f,
            center = c
        )
        drawCircle(
            Color.White.copy(alpha = 0.18f),
            w * 0.0145f,
            c,
            style = Stroke(width = hair)
        )
        drawLine(
            Color(0xFF0C0A10),
            Offset(c.x - w * 0.013f, c.y),
            Offset(c.x + w * 0.013f, c.y),
            w * 0.0055f
        )
        drawCircle(Color.White.copy(alpha = 0.45f), w * 0.0021f, Offset(c.x - w * 0.0055f, c.y + h * 0.010f))
        drawCircle(Color.White.copy(alpha = 0.45f), w * 0.0021f, Offset(c.x + w * 0.0055f, c.y + h * 0.010f))
    }
}

/** 底部两个主导轴通孔：深邃圆孔、金属套环与底部月牙高光。 */
private fun DrawScope.drawEf86CapstanHoles(w: Float, h: Float, hair: Float) {
    listOf(Offset(w * 0.263f, h * 0.944f), Offset(w * 0.735f, h * 0.944f)).forEach { c ->
        drawCircle(Color(0xFF050408), w * 0.0215f, c)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF231E29), Color(0xFF120F17), Color(0xFF050408)),
                center = Offset(c.x - w * 0.005f, c.y - w * 0.006f),
                radius = w * 0.022f
            ),
            radius = w * 0.0195f,
            center = c
        )
        drawCircle(
            Color(0xFF8E899D).copy(alpha = 0.55f),
            w * 0.0135f,
            c,
            style = Stroke(width = hair * 1.3f)
        )
        drawCircle(Color(0xFF000000), w * 0.0105f, c)
        drawArc(
            color = Color.White.copy(alpha = 0.34f),
            startAngle = 26f,
            sweepAngle = 128f,
            useCenter = false,
            topLeft = Offset(c.x - w * 0.019f, c.y - w * 0.019f),
            size = Size(w * 0.038f, w * 0.038f),
            style = Stroke(width = hair * 1.7f, cap = StrokeCap.Round)
        )
        drawCircle(Color(0xFFDCE8FF).copy(alpha = 0.55f), w * 0.0020f, Offset(c.x, c.y + w * 0.0185f))
    }
}

/** 暖棕磨砂磁带卷：径向棕黑底 + 确定性颗粒 + 同心绕带纹 + 外缘暗边。 */
private fun DrawScope.drawEf86Pack(center: Offset, packRadius: Float, hair: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF66595F),
                Color(0xFF4A3F47),
                Color(0xFF2A2229),
                Color(0xFF151016)
            ),
            center = Offset(center.x - packRadius * 0.28f, center.y - packRadius * 0.32f),
            radius = packRadius * 1.65f
        ),
        radius = packRadius,
        center = center
    )
    // 磨砂颗粒（确定性分布，避免每帧闪烁）
    val dots = 104
    for (i in 0 until dots) {
        val angle = i * 2.399963f
        val rr = packRadius * (0.20f + 0.78f * ((i * 0.6180339f) % 1f))
        val dotCenter = Offset(center.x + cos(angle) * rr, center.y + sin(angle) * rr)
        drawCircle(
            color = if (i % 3 == 0) {
                Color(0xFFB89AA4).copy(alpha = 0.10f)
            } else {
                Color(0xFF0A070B).copy(alpha = 0.16f)
            },
            radius = packRadius * 0.018f,
            center = dotCenter
        )
    }
    // 同心绕带层（细密柔和的缠绕纹，避免生硬斑马环）
    val rings = 16
    for (i in 1..rings) {
        val r = packRadius * (0.50f + 0.47f * i / rings)
        drawCircle(
            color = if (i % 2 == 0) Color(0xFFD8C2C8).copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.14f),
            radius = r,
            center = center,
            style = Stroke(width = hair * 0.85f)
        )
    }
    // 带卷表面隔着窗玻璃的一层薄雾反光
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFB6A8C0).copy(alpha = 0.10f),
                Color(0xFFB6A8C0).copy(alpha = 0.03f),
                Color.Transparent
            ),
            center = Offset(center.x - packRadius * 0.25f, center.y - packRadius * 0.30f),
            radius = packRadius * 1.4f
        ),
        radius = packRadius,
        center = center
    )
    // 带卷最外缘的暖棕磨边
    drawCircle(
        color = Color(0xFFB8968C).copy(alpha = 0.18f),
        radius = packRadius * 0.985f,
        center = center,
        style = Stroke(width = hair * 1.5f)
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.50f),
        radius = packRadius,
        center = center,
        style = Stroke(width = hair * 1.8f)
    )
    drawCircle(
        color = Color(0xFFCBB6BE).copy(alpha = 0.14f),
        radius = packRadius - hair * 2.2f,
        center = center,
        style = Stroke(width = hair)
    )
}

/**
 * EF60 盘芯：镀铬亮环 + 乳白色六齿花键 + 磨砂淡蓝中心圆。
 * 花键随走带角度 [degrees] 旋转，铬环镜面高光不转。
 */
private fun DrawScope.drawEf86Hub(center: Offset, w: Float, degrees: Float, hair: Float) {
    val chromeR = w * 0.0575f
    val creamR = w * 0.0515f

    // 镀铬外圈（细而暗，只有局部反射弧提亮）
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFDDE2F0),
                Color(0xFF9AA1B8),
                Color(0xFF565C72),
                Color(0xFF262A38),
                Color(0xFF14161F)
            ),
            center = Offset(center.x - chromeR * 0.30f, center.y - chromeR * 0.34f),
            radius = chromeR * 1.75f
        ),
        radius = chromeR,
        center = center
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.60f),
        radius = chromeR,
        center = center,
        style = Stroke(width = hair * 1.5f)
    )

    rotate(degrees = degrees, pivot = center) {
        // 齿圈暗底
        drawCircle(Color(0xFF17141B), creamR + hair * 1.6f, center)
        // 乳白偏灰的齿圈底（实物盘芯处于磨砂窗后，整体灰暗低饱和）
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFB9BEAF), Color(0xFF939A8C), Color(0xFF6E756A)),
                center = Offset(center.x - creamR * 0.25f, center.y - creamR * 0.30f),
                radius = creamR * 1.5f
            ),
            radius = creamR,
            center = center
        )
        // 六个向内伸出的矩形花键齿
        val lugW = creamR * 0.30f
        val lugLen = creamR * 0.52f
        repeat(6) { index ->
            rotate(degrees = 60f * index, pivot = center) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.28f),
                    topLeft = Offset(
                        center.x - lugW / 2f + hair,
                        center.y - creamR * 0.99f + hair * 1.2f
                    ),
                    size = Size(lugW, lugLen),
                    cornerRadius = CornerRadius(lugW * 0.22f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0f to Color(0xFFC8CDBC),
                        1f to Color(0xFF8B9282)
                    ),
                    topLeft = Offset(center.x - lugW / 2f, center.y - creamR * 0.99f),
                    size = Size(lugW, lugLen),
                    cornerRadius = CornerRadius(lugW * 0.22f)
                )
            }
        }
        // 六齿之间的深色槽隙（实物齿圈不是连续亮环）
        repeat(6) { index ->
            rotate(degrees = 30f + 60f * index, pivot = center) {
                drawRoundRect(
                    color = Color(0xFF17141B).copy(alpha = 0.28f),
                    topLeft = Offset(center.x - lugW * 0.42f, center.y - creamR * 0.97f),
                    size = Size(lugW * 0.84f, lugLen * 0.82f),
                    cornerRadius = CornerRadius(lugW * 0.18f)
                )
            }
        }
        // 磨砂灰蓝中心圆（窗后雾气形成的大面积雾面穹顶）
        val dishR = creamR * 0.66f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFAEB9D4),
                    Color(0xFF7E8BA9),
                    Color(0xFF565F7B),
                    Color(0xFF3A425C)
                ),
                center = Offset(center.x - dishR * 0.26f, center.y - dishR * 0.30f),
                radius = dishR * 1.6f
            ),
            radius = dishR,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.18f),
            radius = dishR,
            center = center,
            style = Stroke(width = hair)
        )
        drawCircle(Color(0xFF3D4663), creamR * 0.10f, center)
    }

    // 铬环上固定的镜面高光弧（右下冷白、左上暖橙，参照实拍反光）
    drawArc(
        color = Color.White.copy(alpha = 0.60f),
        startAngle = -52f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(center.x - chromeR * 0.98f, center.y - chromeR * 0.98f),
        size = Size(chromeR * 1.96f, chromeR * 1.96f),
        style = Stroke(width = hair * 2.2f, cap = StrokeCap.Round)
    )
    drawArc(
        color = Color(0xFFFFD6AE).copy(alpha = 0.30f),
        startAngle = 118f,
        sweepAngle = 52f,
        useCenter = false,
        topLeft = Offset(center.x - chromeR * 0.99f, center.y - chromeR * 0.99f),
        size = Size(chromeR * 1.98f, chromeR * 1.98f),
        style = Stroke(width = hair * 1.8f, cap = StrokeCap.Round)
    )
}

/** 黑色氧化十字螺丝：深色沉孔、球面钉头、十字槽与左上月牙高光。 */
private fun DrawScope.drawDarkScrew(center: Offset, radius: Float, angle: Float = 30f) {
    drawCircle(Color.Black.copy(alpha = 0.60f), radius * 1.50f, center)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF57525F), Color(0xFF2A2631), Color(0xFF0B090F)),
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.34f),
            radius = radius * 1.6f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.70f),
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.10f)
    )
    rotate(degrees = angle, pivot = center) {
        val slotW = radius * 0.24f
        val slotL = radius * 1.18f
        drawRoundRect(
            color = Color(0xFF07060A),
            topLeft = Offset(center.x - slotL / 2f, center.y - slotW / 2f),
            size = Size(slotL, slotW),
            cornerRadius = CornerRadius(slotW * 0.30f)
        )
        rotate(degrees = 90f, pivot = center) {
            drawRoundRect(
                color = Color(0xFF07060A),
                topLeft = Offset(center.x - slotL / 2f, center.y - slotW / 2f),
                size = Size(slotL, slotW),
                cornerRadius = CornerRadius(slotW * 0.30f)
            )
        }
        drawLine(
            Color.White.copy(alpha = 0.14f),
            Offset(center.x - slotL * 0.42f, center.y - slotW * 0.62f),
            Offset(center.x + slotL * 0.42f, center.y - slotW * 0.62f),
            radius * 0.07f
        )
    }
    drawArc(
        color = Color.White.copy(alpha = 0.30f),
        startAngle = 198f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 0.92f),
        size = Size(radius * 1.84f, radius * 1.84f),
        style = Stroke(width = radius * 0.10f, cap = StrokeCap.Round)
    )
}

/**
 * 【已停用 · 1992 款 Super EF60 场景】保留备查；当前播放页使用 [drawEf86DeckScene]。
 * 画整盘磁带：浅棕半透明磨砂方格外壳、白底深蓝带标签、观察窗、镀铬十字盘芯与走带路径。
 */
@Suppress("unused")
private fun DrawScope.drawCassetteShell(progress: Float, turns: Float) {
    val w = size.width
    val h = size.height
    val hair = (w * 0.0016f).coerceAtLeast(0.8f)
    val shellR = w * 0.028f
    val shellRadius = CornerRadius(shellR)
    val shellPath = Path().apply {
        addRoundRect(RoundRect(Rect(0f, 0f, w, h), CornerRadius(shellR)))
    }

    // ===== 1. 浅棕半透明磨砂外壳 =====
    drawRoundRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFFDCCAB0).copy(alpha = 0.96f),
            0.30f to Color(0xFFCBB494).copy(alpha = 0.94f),
            0.70f to Color(0xFFB99F7C).copy(alpha = 0.94f),
            1f to Color(0xFFA18663).copy(alpha = 0.96f)
        ),
        cornerRadius = shellRadius
    )

    // 方格压纹：竖横各一组，柔和亮暗两条错开形成磨砂浮雕感。
    clipPath(shellPath) {
        val step = w * 0.0105f
        var gx = 0f
        while (gx <= w) {
            drawLine(
                color = Color(0xFFFFF4E2).copy(alpha = 0.30f),
                start = Offset(gx, 0f),
                end = Offset(gx, h),
                strokeWidth = hair * 0.9f
            )
            drawLine(
                color = Color(0xFF6E583D).copy(alpha = 0.26f),
                start = Offset(gx + hair, 0f),
                end = Offset(gx + hair, h),
                strokeWidth = hair * 0.9f
            )
            gx += step
        }
        var gy = 0f
        while (gy <= h) {
            drawLine(
                color = Color(0xFFFFF4E2).copy(alpha = 0.30f),
                start = Offset(0f, gy),
                end = Offset(w, gy),
                strokeWidth = hair * 0.9f
            )
            drawLine(
                color = Color(0xFF6E583D).copy(alpha = 0.26f),
                start = Offset(0f, gy + hair),
                end = Offset(w, gy + hair),
                strokeWidth = hair * 0.9f
            )
            gy += step
        }
        // 磨砂半透明质感：顶部柔光、斜向雾面反光、底部压暗。
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFFFFF8EC).copy(alpha = 0.34f),
                0.14f to Color.Transparent
            ),
            topLeft = Offset.Zero,
            size = Size(w, h * 0.30f)
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFF7E8).copy(alpha = 0.18f),
                    Color.Transparent,
                    Color.Transparent,
                    Color(0xFFFFF7E8).copy(alpha = 0.08f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset.Zero,
            size = Size(w, h)
        )
        drawRect(
            brush = Brush.verticalGradient(
                0.76f to Color.Transparent,
                1f to Color(0xFF4A3826).copy(alpha = 0.28f)
            ),
            topLeft = Offset(0f, h * 0.76f),
            size = Size(w, h * 0.24f)
        )
    }
    // 外缘暗边 + 内缘高光。
    drawRoundRect(
        color = Color(0xFF3E3020).copy(alpha = 0.75f),
        cornerRadius = shellRadius,
        style = Stroke(width = hair)
    )
    drawRoundRect(
        color = Color(0xFFFFF3DF).copy(alpha = 0.30f),
        topLeft = Offset(w * 0.006f, h * 0.010f),
        size = Size(w * 0.988f, h * 0.980f),
        cornerRadius = CornerRadius(shellR * 0.82f),
        style = Stroke(width = hair)
    )

    // ===== 2. 白底深蓝带纸标签（Sony Super EF60 风格） =====
    val labelLeft = w * 0.055f
    val labelTop = h * 0.078f
    val labelW = w * 0.89f
    val labelH = h * 0.607f
    val labelRadius = CornerRadius(w * 0.006f)
    val bandTop = h * 0.595f
    val bandH = h * 0.090f
    // 纸边投影。
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(labelLeft - hair, labelTop - hair + hair * 2f),
        size = Size(labelW + hair * 2f, labelH + hair * 2f),
        cornerRadius = labelRadius
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFF4F6FA), Color(0xFFE9ECF2), Color(0xFFDFE3EB))
        ),
        topLeft = Offset(labelLeft, labelTop),
        size = Size(labelW, labelH),
        cornerRadius = labelRadius
    )
    // 底部深蓝横带。
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1C3370), Color(0xFF132452), Color(0xFF0E1C42)),
            startY = bandTop,
            endY = bandTop + bandH
        ),
        topLeft = Offset(labelLeft, bandTop),
        size = Size(labelW, bandH)
    )
    // 横带上的细黄线（压在 SONY 与 TYPE I 文字下方）。
    drawLine(
        color = Color(0xFFF2C21A).copy(alpha = 0.95f),
        start = Offset(labelLeft + labelW * 0.018f, bandTop + bandH * 0.86f),
        end = Offset(w * 0.585f, bandTop + bandH * 0.86f),
        strokeWidth = hair * 1.7f
    )
    // 右侧蓝色竖条（Made in Japan 底）。
    val winLeft = w * 0.175f
    val winTop = h * 0.312f
    val winW = w * 0.65f
    val winH = h * 0.272f
    val framePad = w * 0.012f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1C3370), Color(0xFF132452), Color(0xFF0F1F47)),
            startY = winTop - framePad,
            endY = bandTop
        ),
        topLeft = Offset(winLeft + winW + framePad, winTop - framePad),
        size = Size(labelLeft + labelW - (winLeft + winW + framePad), bandTop - (winTop - framePad))
    )
    // 标签顶部 TITLE 细线。
    val ruleY = labelTop + labelH * 0.055f
    drawLine(
        color = Color(0xFF22357A).copy(alpha = 0.85f),
        start = Offset(w * 0.118f, ruleY),
        end = Offset(labelLeft + labelW - w * 0.012f, ruleY),
        strokeWidth = hair * 1.1f
    )
    drawRoundRect(
        color = Color(0xFF13214E).copy(alpha = 0.30f),
        topLeft = Offset(labelLeft, labelTop),
        size = Size(labelW, labelH),
        cornerRadius = labelRadius,
        style = Stroke(width = hair)
    )

    // ===== 3. 观察窗 =====
    val winR = w * 0.016f
    val winRadius = CornerRadius(winR)
    // 深色窗框 + 外侧高光、内侧压暗，做出凹进去的层次。
    drawRoundRect(
        color = Color(0xFF0C0F16),
        topLeft = Offset(winLeft - framePad, winTop - framePad),
        size = Size(winW + framePad * 2f, winH + framePad * 2f),
        cornerRadius = CornerRadius(w * 0.022f)
    )
    drawRoundRect(
        color = Color(0xFF46516B).copy(alpha = 0.60f),
        topLeft = Offset(winLeft - framePad, winTop - framePad),
        size = Size(winW + framePad * 2f, winH + framePad * 2f),
        cornerRadius = CornerRadius(w * 0.022f),
        style = Stroke(width = hair)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.18f),
        topLeft = Offset(winLeft - framePad + hair, winTop - framePad + hair),
        size = Size(winW + framePad * 2f - hair * 2f, winH + framePad * 2f - hair * 2f),
        cornerRadius = CornerRadius(w * 0.021f),
        style = Stroke(width = hair * 0.9f)
    )
    // 窗内黑色腔体。
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF161B26), Color(0xFF04060A)),
            center = Offset(winLeft + winW * 0.5f, winTop + winH * 0.35f),
            radius = winW * 0.60f
        ),
        topLeft = Offset(winLeft, winTop),
        size = Size(winW, winH),
        cornerRadius = winRadius
    )

    val winPath = Path().apply {
        addRoundRect(RoundRect(Rect(winLeft, winTop, winLeft + winW, winTop + winH), winRadius))
    }
    clipPath(winPath) {
        // ===== 4. 走带、带卷与盘芯 =====
        val reelY = winTop + winH * 0.50f
        val hubR = w * 0.056f
        val minPack = w * 0.0565f
        val maxPack = w * 0.0825f
        val leftPack = minPack + (maxPack - minPack) * (1f - progress)
        val rightPack = minPack + (maxPack - minPack) * progress
        val leftX = w * 0.30f
        val rightX = w * 0.70f
        val leftCenter = Offset(leftX, reelY)
        val rightCenter = Offset(rightX, reelY)

        // 两个卷轴圆形凹槽：烟灰蓝透明塑料圈，左上受光。
        val wellR = maxPack + w * 0.004f
        listOf(leftCenter, rightCenter).forEach { c ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4A566B), Color(0xFF222B3B), Color(0xFF080B12)),
                    center = Offset(c.x - wellR * 0.30f, c.y - wellR * 0.35f),
                    radius = wellR * 1.5f
                ),
                radius = wellR,
                center = c
            )
            drawCircle(
                color = Color(0xFF9FB4D6).copy(alpha = 0.24f),
                radius = wellR,
                center = c,
                style = Stroke(width = hair * 1.5f)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.65f),
                radius = wellR - hair * 1.2f,
                center = c,
                style = Stroke(width = hair)
            )
        }

        // 两盘之间的导带桥：深色带格纹，带三道横向亮栅。
        val bridgeW = w * 0.15f
        val bridgeX = w * 0.5f - bridgeW * 0.5f
        drawRect(
            color = Color(0xFF07090E),
            topLeft = Offset(bridgeX, winTop),
            size = Size(bridgeW, winH)
        )
        val bStep = w * 0.0075f
        var bx = bridgeX
        while (bx <= bridgeX + bridgeW) {
            drawLine(
                color = Color(0xFF223049).copy(alpha = 0.75f),
                start = Offset(bx, winTop),
                end = Offset(bx, winTop + winH),
                strokeWidth = hair * 0.7f
            )
            bx += bStep
        }
        var by = winTop
        while (by <= winTop + winH) {
            drawLine(
                color = Color(0xFF223049).copy(alpha = 0.75f),
                start = Offset(bridgeX, by),
                end = Offset(bridgeX + bridgeW, by),
                strokeWidth = hair * 0.7f
            )
            by += bStep
        }
        listOf(0.30f, 0.44f, 0.58f, 0.72f).forEach { fy ->
            val y = winTop + winH * fy
            drawLine(
                color = Color.White.copy(alpha = 0.20f),
                start = Offset(bridgeX + bridgeW * 0.30f, y),
                end = Offset(bridgeX + bridgeW * 0.70f, y),
                strokeWidth = hair * 1.4f
            )
        }

        // 走带路径：沿窗口下缘连接两盘。
        val bandPath = Path().apply {
            moveTo(leftX, reelY + leftPack)
            lineTo(w * 0.42f, winTop + winH * 0.93f)
            lineTo(w * 0.58f, winTop + winH * 0.93f)
            lineTo(rightX, reelY + rightPack)
        }
        drawPath(
            path = bandPath,
            color = Color(0xFF15171C),
            style = Stroke(width = w * 0.006f, cap = StrokeCap.Round)
        )
        drawPath(
            path = bandPath,
            color = Color(0xFF6B768A).copy(alpha = 0.45f),
            style = Stroke(width = w * 0.0015f, cap = StrokeCap.Round)
        )

        // 两盘磁带卷与盘芯：供带盘半径小、转得更快，走带速度看起来才一致。
        val leftDeg = turns * rightPack / leftPack
        drawTapePack(leftCenter, leftPack, hubR, hair, leftDeg)
        drawTapePack(rightCenter, rightPack, hubR, hair, turns)
        drawReelHub(leftCenter, hubR, leftDeg, hair)
        drawReelHub(rightCenter, hubR, turns, hair)

        // 两侧的带卷厚度刻度：0（空）在底部，满卷在顶部，金色指针指示当前厚度。
        drawTapeScale(
            center = leftCenter,
            scaleX = w * 0.195f,
            isLeft = true,
            packRadius = leftPack,
            minPack = minPack,
            maxPack = maxPack,
            hair = hair,
            gaugeHalf = w * 0.068f
        )
        drawTapeScale(
            center = rightCenter,
            scaleX = w * 0.805f,
            isLeft = false,
            packRadius = rightPack,
            minPack = minPack,
            maxPack = maxPack,
            hair = hair,
            gaugeHalf = w * 0.068f
        )

        // 窗内顶部压暗 + 玻璃反光。
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.50f),
                0.18f to Color.Transparent
            ),
            topLeft = Offset(winLeft, winTop),
            size = Size(winW, winH * 0.30f)
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.02f),
                    Color.Transparent,
                    Color.White.copy(alpha = 0.025f)
                ),
                start = Offset(winLeft, winTop),
                end = Offset(winLeft + winW, winTop + winH)
            ),
            topLeft = Offset(winLeft, winTop),
            size = Size(winW, winH)
        )
        val shine = Path().apply {
            moveTo(winLeft + winW * 0.14f, winTop)
            lineTo(winLeft + winW * 0.26f, winTop)
            lineTo(winLeft + winW * 0.08f, winTop + winH)
            lineTo(winLeft + winW * 0.02f, winTop + winH)
            close()
        }
        drawPath(shine, color = Color.White.copy(alpha = 0.045f))
    }
    drawRoundRect(
        color = Color.White.copy(alpha = 0.08f),
        topLeft = Offset(winLeft, winTop),
        size = Size(winW, winH),
        cornerRadius = winRadius,
        style = Stroke(width = hair)
    )
    // 窗框内沿压暗，强化下沉感。
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(winLeft + hair, winTop + hair),
        size = Size(winW - hair * 2f, winH - hair * 2f),
        cornerRadius = CornerRadius(winR * 0.92f),
        style = Stroke(width = hair * 1.2f)
    )

    // ===== 5. 底部走带开口与孔位 =====
    // 中央磁头窗口。
    drawRoundRect(
        color = Color(0xFF05070C),
        topLeft = Offset(w * 0.365f, h * 0.848f),
        size = Size(w * 0.27f, h * 0.108f),
        cornerRadius = CornerRadius(w * 0.008f)
    )
    drawRoundRect(
        color = Color(0xFF4C5C7A).copy(alpha = 0.55f),
        topLeft = Offset(w * 0.365f, h * 0.848f),
        size = Size(w * 0.27f, h * 0.108f),
        cornerRadius = CornerRadius(w * 0.008f),
        style = Stroke(width = hair)
    )
    // 压带毡垫。
    drawRoundRect(
        color = Color(0xFFE6E1D2),
        topLeft = Offset(w * 0.472f, h * 0.864f),
        size = Size(w * 0.056f, h * 0.038f),
        cornerRadius = CornerRadius(w * 0.005f)
    )
    drawRoundRect(
        color = Color(0xFF4B566B).copy(alpha = 0.7f),
        topLeft = Offset(w * 0.472f, h * 0.864f),
        size = Size(w * 0.056f, h * 0.038f),
        cornerRadius = CornerRadius(w * 0.005f),
        style = Stroke(width = hair)
    )
    // 两个主导轴孔（带金属圈）。
    listOf(0.315f, 0.685f).forEach { fx ->
        val c = Offset(w * fx, h * 0.902f)
        val r = w * 0.019f
        drawCircle(color = Color(0xFF05070C), radius = r, center = c)
        drawCircle(
            color = Color(0xFF9AA6BC).copy(alpha = 0.8f),
            radius = r,
            center = c,
            style = Stroke(width = hair * 1.6f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.14f),
            radius = r * 0.78f,
            center = c,
            style = Stroke(width = hair)
        )
    }
    // 导带定位方孔。
    listOf(0.262f, 0.738f).forEach { fx ->
        drawRoundRect(
            color = Color(0xFF05070C),
            topLeft = Offset(w * fx - w * 0.013f, h * 0.878f),
            size = Size(w * 0.026f, h * 0.040f),
            cornerRadius = CornerRadius(w * 0.003f)
        )
    }

    // ===== 6. 五颗镀铬十字螺丝（四角贴近边角 + 底部中央） =====
    val screwRadius = w * 0.0125f
    drawScrew(Offset(w * 0.030f, h * 0.070f), screwRadius, 22f)
    drawScrew(Offset(w * 0.970f, h * 0.070f), screwRadius, 58f)
    drawScrew(Offset(w * 0.030f, h * 0.935f), screwRadius, 38f)
    drawScrew(Offset(w * 0.970f, h * 0.935f), screwRadius, 12f)
    drawScrew(Offset(w * 0.50f, h * 0.742f), screwRadius * 0.92f, 44f)
}

/** 带卷厚度刻度：竖向标尺 + 8 格刻度 + 金色指针（左盘指针朝右，右盘朝左）。 */
private fun DrawScope.drawTapeScale(
    center: Offset,
    scaleX: Float,
    isLeft: Boolean,
    packRadius: Float,
    minPack: Float,
    maxPack: Float,
    hair: Float,
    gaugeHalf: Float
) {
    val top = center.y - gaugeHalf
    val bottom = center.y + gaugeHalf
    // 刻度朝远离卷轴的一侧伸出，指针朝卷轴。
    val tickDir = if (isLeft) -1f else 1f
    // 半透明底衬，避免刻度压在暗色玻璃上看不清。
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(scaleX - hair * 2.5f, top - hair * 2f),
        size = Size(hair * 5f, (bottom - top) + hair * 4f),
        cornerRadius = CornerRadius(hair * 2f)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.22f),
        start = Offset(scaleX, top),
        end = Offset(scaleX, bottom),
        strokeWidth = hair
    )
    for (index in 0..8) {
        val fraction = index / 8f
        val y = bottom - (bottom - top) * fraction
        val major = index % 2 == 0
        val length = if (major) hair * 6.5f else hair * 3.6f
        drawLine(
            color = Color.White.copy(alpha = if (major) 0.58f else 0.32f),
            start = Offset(scaleX, y),
            end = Offset(scaleX + tickDir * length, y),
            strokeWidth = if (major) hair * 1.2f else hair * 0.8f
        )
    }
    // 当前厚度指针：0 在底部，满卷在顶部。
    val thickness = ((packRadius - minPack) / (maxPack - minPack)).coerceIn(0f, 1f)
    val pointerY = bottom - (bottom - top) * thickness
    val tipX = scaleX - tickDir * hair * 7.5f
    val pointerColor = Color(0xFFF2C21A)
    drawLine(
        color = pointerColor.copy(alpha = 0.9f),
        start = Offset(scaleX, pointerY),
        end = Offset(tipX - tickDir * hair * 2f, pointerY),
        strokeWidth = hair * 1.8f,
        cap = StrokeCap.Round
    )
    val pointer = Path().apply {
        moveTo(scaleX + tickDir * hair * 1.8f, pointerY - hair * 4.2f)
        lineTo(scaleX + tickDir * hair * 1.8f, pointerY + hair * 4.2f)
        lineTo(tipX - tickDir * hair * 1.5f, pointerY)
        close()
    }
    drawPath(pointer, color = pointerColor)
}

/** 一盘磁带卷：深灰黑带体 + 层叠绕带纹 + 外缘暗边与高光 + 随转动扫过的柔光。 */
private fun DrawScope.drawTapePack(
    center: Offset,
    packRadius: Float,
    hubRadius: Float,
    hair: Float,
    degrees: Float
) {
    val inner = hubRadius * 0.94f
    if (packRadius <= inner) return
    // EF 磁带的带卷是深灰偏黑，透出一点烟熏蓝。
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF4E4F52),
                Color(0xFF313235),
                Color(0xFF1B1C1F),
                Color(0xFF0C0D10)
            ),
            center = Offset(center.x - packRadius * 0.28f, center.y - packRadius * 0.32f),
            radius = packRadius * 1.65f
        ),
        radius = packRadius,
        center = center
    )
    // 绕带层：明暗交替的同心细圈。
    val rings = 16
    for (index in 1..rings) {
        val t = index / rings.toFloat()
        val r = inner + (packRadius - inner) * t
        drawCircle(
            color = if (index % 2 == 0) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.22f),
            radius = r,
            center = center,
            style = Stroke(width = hair)
        )
    }
    drawCircle(
        color = Color.White.copy(alpha = 0.06f),
        radius = inner + (packRadius - inner) * 0.55f,
        center = center,
        style = Stroke(width = hair * 2.4f)
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.24f),
        radius = inner + (packRadius - inner) * 0.80f,
        center = center,
        style = Stroke(width = hair * 1.8f)
    )
    // 随带卷一起转动的表面柔光。
    val rad = (degrees * PI / 180.0).toFloat()
    val sheenCenter = Offset(
        center.x + cos(rad) * packRadius * 0.44f,
        center.y + sin(rad) * packRadius * 0.44f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFBFD0EE).copy(alpha = 0.14f), Color.Transparent),
            center = sheenCenter,
            radius = packRadius * 0.9f
        ),
        radius = packRadius,
        center = center
    )
    // 卷的外缘：深色边 + 一圈半透明高光。
    drawCircle(
        color = Color(0xFF0A0C10).copy(alpha = 0.85f),
        radius = packRadius,
        center = center,
        style = Stroke(width = hair * 1.9f)
    )
    drawCircle(
        color = Color(0xFFC6D4EE).copy(alpha = 0.16f),
        radius = packRadius - hair * 2.4f,
        center = center,
        style = Stroke(width = hair)
    )
    // 卷根部的阴影。
    drawCircle(
        color = Color.Black.copy(alpha = 0.40f),
        radius = inner + hair,
        center = center,
        style = Stroke(width = hair * 2f)
    )
}

/**
 * Sony Super EF 的镀铬十字盘芯：烟灰外圈 + 亮银圆盘 + 内凹暗环 + 四臂十字镀铬轴，
 * 十字随播放角度 rotate 旋转。
 */
private fun DrawScope.drawReelHub(
    center: Offset,
    hubRadius: Float,
    degrees: Float,
    hair: Float
) {
    // 外圈烟灰蓝塑料环。
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF6E7B92), Color(0xFF3C4658), Color(0xFF1B2230), Color(0xFF0B0F17)),
            center = Offset(center.x - hubRadius * 0.30f, center.y - hubRadius * 0.34f),
            radius = hubRadius * 1.6f
        ),
        radius = hubRadius,
        center = center
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.60f),
        radius = hubRadius,
        center = center,
        style = Stroke(width = hair * 1.4f)
    )
    drawCircle(
        color = Color(0xFFD5E2FA).copy(alpha = 0.26f),
        radius = hubRadius * 0.95f,
        center = center,
        style = Stroke(width = hair)
    )

    // 镀铬圆盘。
    val dishR = hubRadius * 0.86f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFE3E7ED),
                Color(0xFFA9B0BA),
                Color(0xFF666C77),
                Color(0xFF333841)
            ),
            center = Offset(center.x - dishR * 0.32f, center.y - dishR * 0.36f),
            radius = dishR * 1.75f
        ),
        radius = dishR,
        center = center
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.55f),
        radius = dishR,
        center = center,
        style = Stroke(width = hair)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = dishR * 0.92f,
        center = center,
        style = Stroke(width = hair * 0.9f)
    )

    // 内凹暗环。
    val recessR = hubRadius * 0.68f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF32373F), Color(0xFF14171C), Color(0xFF080A0D)),
            center = Offset(center.x - recessR * 0.2f, center.y - recessR * 0.25f),
            radius = recessR * 1.5f
        ),
        radius = recessR,
        center = center
    )
    drawCircle(
        color = Color(0xFF9BA4B2).copy(alpha = 0.65f),
        radius = recessR,
        center = center,
        style = Stroke(width = hair * 1.1f)
    )

    // 四臂十字镀铬轴（随角度旋转）。
    rotate(degrees = degrees, pivot = center) {
        repeat(4) { index ->
            rotate(degrees = 90f * index, pivot = center) {
                val armLeft = center.x + hubRadius * 0.07f
                val armTop = center.y - hubRadius * 0.115f
                val armLen = hubRadius * 0.60f
                val armW = hubRadius * 0.23f
                val armRadius = CornerRadius(hubRadius * 0.105f)
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(armLeft + hair, armTop + hair * 1.2f),
                    size = Size(armLen, armW),
                    cornerRadius = armRadius
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFE8ECF1),
                            Color(0xFFB6BCC6),
                            Color(0xFF6E7480)
                        ),
                        start = Offset(armLeft, armTop),
                        end = Offset(armLeft + armLen, armTop + armW)
                    ),
                    topLeft = Offset(armLeft, armTop),
                    size = Size(armLen, armW),
                    cornerRadius = armRadius
                )
                drawRoundRect(
                    color = Color(0xFF1B1F25).copy(alpha = 0.55f),
                    topLeft = Offset(armLeft, armTop),
                    size = Size(armLen, armW),
                    cornerRadius = armRadius,
                    style = Stroke(width = hair * 0.8f)
                )
                // 臂上的高光条。
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(armLeft + armLen * 0.18f, armTop + armW * 0.24f),
                    end = Offset(armLeft + armLen * 0.82f, armTop + armW * 0.24f),
                    strokeWidth = hair * 1.2f,
                    cap = StrokeCap.Round
                )
            }
        }
        // 中央镀铬圆台。
        val bossR = hubRadius * 0.25f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFD5DAE2),
                    Color(0xFF8C93A0),
                    Color(0xFF3E444E)
                ),
                center = Offset(center.x - bossR * 0.35f, center.y - bossR * 0.38f),
                radius = bossR * 1.7f
            ),
            radius = bossR,
            center = center
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.50f),
            radius = bossR,
            center = center,
            style = Stroke(width = hair)
        )
        // 中心轴孔。
        drawCircle(color = Color(0xFF080A0D), radius = hubRadius * 0.07f, center = center)
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = hubRadius * 0.07f,
            center = center,
            style = Stroke(width = hair)
        )
    }
}

private fun polar(center: Offset, radius: Float, angleDeg: Float): Offset {
    val rad = (angleDeg * PI / 180.0).toFloat()
    return Offset(center.x + radius * cos(rad), center.y + radius * sin(rad))
}

/** 带沉孔与十字槽的镀铬螺丝：亮银金属渐变钉头、斜向高光、四向槽口。 */
private fun DrawScope.drawScrew(center: Offset, radius: Float, angle: Float = 35f) {
    val slotW = radius * 0.30f
    val slotLen = radius * 0.55f
    val slotRadius = CornerRadius(radius * 0.10f)
    // 沉孔：外圈暗环 + 右下受光弧。
    drawCircle(
        color = Color.Black.copy(alpha = 0.65f),
        radius = radius * 1.42f,
        center = center
    )
    drawCircle(
        color = Color(0xFFA8B6CE).copy(alpha = 0.45f),
        radius = radius * 1.42f,
        center = center,
        style = Stroke(width = radius * 0.12f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.22f),
        radius = radius * 1.32f,
        center = Offset(center.x + radius * 0.06f, center.y + radius * 0.06f),
        style = Stroke(width = radius * 0.08f)
    )
    // 镀铬钉头。
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFF7F9FC),
                Color(0xFFD2D7DF),
                Color(0xFF8B919C),
                Color(0xFF3C414A)
            ),
            center = Offset(center.x - radius * 0.34f, center.y - radius * 0.38f),
            radius = radius * 1.75f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.70f),
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.10f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = radius * 0.86f,
        center = center,
        style = Stroke(width = radius * 0.08f)
    )
    // 十字槽：两个垂直方向的圆角槽，带边缘高光。
    rotate(degrees = angle, pivot = center) {
        listOf(0f, 90f).forEach { slotAngle ->
            rotate(degrees = slotAngle, pivot = center) {
                // 槽口高光边（略偏右下）。
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(center.x - slotLen + radius * 0.06f, center.y - slotW * 0.5f + radius * 0.06f),
                    size = Size(slotLen * 2f, slotW),
                    cornerRadius = slotRadius
                )
                drawRoundRect(
                    color = Color(0xFF0A0D13),
                    topLeft = Offset(center.x - slotLen, center.y - slotW * 0.5f),
                    size = Size(slotLen * 2f, slotW),
                    cornerRadius = slotRadius
                )
            }
        }
    }
    // 槽口中心的小圆凹点。
    drawCircle(
        color = Color(0xFF070A0F).copy(alpha = 0.90f),
        radius = radius * 0.15f,
        center = center
    )
}
