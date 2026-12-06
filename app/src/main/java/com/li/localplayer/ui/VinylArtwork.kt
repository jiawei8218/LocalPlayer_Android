package com.li.localplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * 没有可用封面时的默认图：蓝色渐变背景 + 居中黑胶唱片。
 * 用 Canvas 绘制，缩放到 46dp 的迷你封面或整块大封面都不失真。
 */
@Composable
fun VinylArtwork(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(Color(0xFF4A86FF), Color(0xFF1B3FA8))
            )
        )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // 碟片略微上移，给底部「获取封面」按钮留出空间。
            val center = Offset(size.width / 2f, size.height * 0.45f)
            val radius = size.minDimension * 0.31f
            val line = (radius * 0.016f).coerceAtLeast(0.6.dp.toPx())

            // 唱片外圈柔和投影，让碟片浮在蓝色背景上。
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.32f), Color.Transparent),
                    center = center,
                    radius = radius * 1.25f
                ),
                radius = radius * 1.25f,
                center = center
            )

            // 碟片本体：左上方打光。
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4A4E58), Color(0xFF191B21), Color(0xFF0A0B0F)),
                    center = Offset(center.x - radius * 0.32f, center.y - radius * 0.36f),
                    radius = radius * 1.6f
                ),
                radius = radius,
                center = center
            )

            // 一圈圈细纹。
            repeat(12) { index ->
                val grooveRadius = radius * (0.48f + 0.48f * (index + 1) / 12f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.045f),
                    radius = grooveRadius,
                    center = center,
                    style = Stroke(width = line)
                )
            }

            // 斜向高光，增加金属质感。
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center
                ),
                startAngle = -70f,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.88f, center.y - radius * 0.88f),
                size = Size(radius * 1.76f, radius * 1.76f),
                style = Stroke(width = radius * 0.15f, cap = StrokeCap.Round)
            )

            // 中央蓝色标签 + 内圈装饰。
            drawCircle(
                color = Color(0xFF4E8BFF),
                radius = radius * 0.31f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = radius * 0.31f,
                center = center,
                style = Stroke(width = line)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.18f),
                radius = radius * 0.12f,
                center = center
            )

            // 中心孔。
            drawCircle(
                color = Color(0xFF0A0C10),
                radius = radius * 0.045f,
                center = center
            )
        }
    }
}
