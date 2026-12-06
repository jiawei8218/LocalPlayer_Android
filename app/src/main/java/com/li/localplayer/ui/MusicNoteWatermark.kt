package com.li.localplayer.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.li.localplayer.ui.theme.AppTheme
import kotlin.random.Random

private data class NoteGlyph(
    val glyph: String,
    val x: Float,
    val y: Float,
    val size: Int,
    val rotation: Float,
    val fade: Float
)

/**
 * 播放页浅色音乐符号水印：固定种子生成疏密不一的符号，
 * 不随播放状态重组而变化。alpha 由设置里的透明度换算得到。
 */
@Composable
fun MusicNoteWatermark(modifier: Modifier = Modifier, alpha: Float) {
    if (alpha <= 0f) return
    val colors = AppTheme.colors
    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val widthDp = maxWidth.value
        val heightDp = maxHeight.value
        val notes = remember(widthDp, heightDp) {
            if (widthDp <= 0f || heightDp <= 0f) {
                emptyList()
            } else {
                val symbols = listOf("♪", "♫", "♩", "♬", "𝄞", "♭", "♯")
                val random = Random(2024)
                val columns = 4
                val rows = (heightDp / 92f).toInt().coerceIn(6, 15)
                buildList {
                    repeat(rows) { row ->
                        repeat(columns) { column ->
                            add(
                                NoteGlyph(
                                    glyph = symbols[random.nextInt(symbols.size)],
                                    x = (column + 0.12f + random.nextFloat() * 0.62f) * widthDp / columns,
                                    y = (row + 0.08f + random.nextFloat() * 0.72f) * heightDp / rows,
                                    size = 13 + random.nextInt(18),
                                    rotation = -24f + random.nextFloat() * 48f,
                                    fade = 0.55f + random.nextFloat() * 0.45f
                                )
                            )
                        }
                    }
                }
            }
        }
        notes.forEach { note ->
            Text(
                text = note.glyph,
                color = colors.ink.copy(alpha = (alpha * note.fade).coerceIn(0f, 0.6f)),
                fontSize = note.size.sp,
                maxLines = 1,
                modifier = Modifier
                    .offset(x = note.x.dp, y = note.y.dp)
                    .rotate(note.rotation)
            )
        }
    }
}
