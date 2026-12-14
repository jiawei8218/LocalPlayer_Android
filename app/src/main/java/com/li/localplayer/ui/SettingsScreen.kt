package com.li.localplayer.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.li.localplayer.ui.theme.AppTheme
import kotlin.math.roundToInt

/**
 * 设置页：目前提供播放页背景样式、透明度与自定义图片。
 * 后续不常用的功能都可以继续挂在这里。
 */
@Composable
fun SettingsScreen(
    background: BackgroundUiState,
    onBack: () -> Unit,
    onSelectMode: (PlayerBackground) -> Unit,
    onTransparencyChange: (Int) -> Unit,
    onPickImage: (android.net.Uri) -> Unit,
    onRemoveImage: () -> Unit
) {
    val colors = AppTheme.colors
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickImage(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 8.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = colors.ink
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "设置",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 32.dp)
        ) {
            Text(
                text = "播放页背景",
                style = MaterialTheme.typography.labelMedium,
                color = colors.muted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.raised.copy(alpha = 0.72f))
                    .border(
                        1.dp,
                        colors.hairline.copy(alpha = 0.7f),
                        RoundedCornerShape(18.dp)
                    )
            ) {
                PlayerBackground.entries.forEachIndexed { index, mode ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = colors.hairline,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMode(mode) }
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.ink
                            )
                            val hint = when (mode) {
                                PlayerBackground.Plain -> "保持现在的纯色背景"
                                PlayerBackground.Notes -> "铺一层很浅的音乐符号水印"
                                PlayerBackground.Custom -> "使用自己的图片，可调节透明度"
                            }
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                        if (background.mode == mode) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "已选中",
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (background.mode != PlayerBackground.Plain) {
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "透明度",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.muted
                    )
                    Text(
                        text = "${background.transparency}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentText
                    )
                }
                Slider(
                    value = background.transparency.toFloat(),
                    onValueChange = { onTransparencyChange(it.roundToInt()) },
                    valueRange = 20f..97f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.hairline
                    )
                )
            }

            if (background.mode == PlayerBackground.Custom) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        val bitmap = background.custom
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "自定义背景预览",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            VinylArtwork(Modifier.fillMaxSize())
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Button(
                            onClick = { imagePicker.launch(arrayOf("image/*")) },
                            shape = RoundedCornerShape(percent = 50)
                        ) {
                            Text(if (background.custom == null) "选择图片" else "更换图片")
                        }
                        if (background.custom != null) {
                            TextButton(onClick = onRemoveImage) {
                                Text("移除图片", color = colors.muted)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "透明度越高，背景越淡，文字和按钮越清晰。自定义图片会复制到应用目录，离线也能使用，不会上传。",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted
            )
        }
    }
}
