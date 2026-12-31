package com.li.localplayer.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.li.localplayer.data.FolderEntity
import com.li.localplayer.data.MediaEntity
import com.li.localplayer.data.PlaylistTrackEntity
import com.li.localplayer.data.PlaylistWithCount
import com.li.localplayer.ui.theme.AppTheme
import com.li.localplayer.util.formatDuration
import com.li.localplayer.util.formatSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

private enum class MediaFilter(val label: String, val icon: ImageVector) {
    All("全部", Icons.AutoMirrored.Filled.QueueMusic),
    Audio("音频", Icons.Filled.MusicNote),
    Video("视频", Icons.Filled.Movie)
}

/** 首页三个平行的栏目：本地媒体 / 专注模式 / 冥想模式。 */
enum class HomeMode(val label: String, val icon: ImageVector) {
    Media("本地媒体", Icons.AutoMirrored.Filled.QueueMusic),
    Focus("专注模式", Icons.Filled.Spa),
    Meditation("冥想模式", Icons.Filled.SelfImprovement)
}

/** 顶部固定毛玻璃背景：配合下方模糊底图使用较低的透明度。 */
@Composable
internal fun glassHeaderBackground(darkTheme: Boolean): Brush {
    val colors = AppTheme.colors
    val top = if (darkTheme) 0.90f else 0.96f
    val bottom = if (darkTheme) 0.72f else 0.90f
    return Brush.verticalGradient(
        listOf(colors.paper.copy(alpha = top), colors.paper.copy(alpha = bottom))
    )
}

/**
 * 顶部系统栏安全间距（加固版）。
 *
 * 正常情况下使用 Compose 分发的 statusBars inset；同时用系统资源
 * `status_bar_height` 作为下限兜底。部分国产 ROM 在超大系统字体下，状态栏时钟
 * 实际绘制高度会超过系统上报的 inset；从磁带模式（曾沉浸式隐藏系统栏）恢复后，
 * 个别 ROM 也可能持续下发偏小/为 0 的 inset。资源高度至少保证页面标题不被时钟压住。
 */
@Composable
internal fun rememberSafeStatusBarTop(): Dp {
    val context = LocalContext.current
    val density = LocalDensity.current
    val resourceTop = remember(context) {
        val res = context.resources
        val id = res.getIdentifier("status_bar_height", "dimen", "android")
        if (id > 0) with(density) { res.getDimensionPixelSize(id).toDp() } else 0.dp
    }
    val insetTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    return maxOf(insetTop, resourceTop)
}

/** 用 [rememberSafeStatusBarTop] 替代单纯的 statusBarsPadding，作为顶栏间距。 */
@Composable
internal fun Modifier.safeStatusBarsPadding(): Modifier =
    padding(top = rememberSafeStatusBarTop())

/** 把下方内容录进图层，用于在顶栏区域重放一份模糊副本。 */
internal fun Modifier.captureGlass(layer: GraphicsLayer): Modifier =
    drawWithContent {
        layer.record(
            this,
            layoutDirection,
            IntSize(size.width.roundToInt(), size.height.roundToInt())
        ) {
            this@drawWithContent.drawContent()
        }
        drawContent()
    }

/**
 * 顶栏区域的毛玻璃：把列表内容两次降采样再放大，得到柔和的模糊底图。
 * 不依赖 RenderEffect，因此在所有系统版本上表现一致。
 */
@Composable
internal fun GlassBlurLayer(
    layer: GraphicsLayer,
    heightPx: Int,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val down1 = rememberGraphicsLayer()
    val down2 = rememberGraphicsLayer()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(with(density) { heightPx.toDp() })
            .drawBehind {
                val width = size.width
                val height = size.height
                if (width < 8f || height < 8f) return@drawBehind
                val step = 8
                val smallWidth = (width / (step * step)).roundToInt().coerceAtLeast(1)
                val smallHeight = (height / (step * step)).roundToInt().coerceAtLeast(1)
                down1.record(
                    this,
                    layoutDirection,
                    IntSize(
                        (width / step).roundToInt().coerceAtLeast(1),
                        (height / step).roundToInt().coerceAtLeast(1)
                    )
                ) {
                    scale(1f / step, 1f / step, pivot = Offset.Zero) {
                        drawLayer(layer)
                    }
                }
                down2.record(
                    this,
                    layoutDirection,
                    IntSize(smallWidth, smallHeight)
                ) {
                    scale(1f / step, 1f / step, pivot = Offset.Zero) {
                        drawLayer(down1)
                    }
                }
                scale(step * step.toFloat(), step * step.toFloat(), pivot = Offset.Zero) {
                    drawLayer(down2)
                }
            }
    )
}

/** 媒体库 / 专注 的切换胶囊。 */
@Composable
internal fun HomeModeSwitch(
    mode: HomeMode,
    onModeChange: (HomeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.tile.copy(alpha = 0.7f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HomeMode.entries.forEach { entry ->
            val active = entry == mode
            val background by animateColorAsState(
                targetValue = if (active) colors.raised else Color.Transparent,
                animationSpec = tween(160),
                label = "homeModeBg"
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(background)
                    .clickable { onModeChange(entry) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    tint = if (active) colors.accentText else colors.muted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) colors.ink else colors.muted,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun AppRoot(
    vm: PlayerViewModel,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val folders by vm.folders.collectAsStateWithLifecycle()
    val media by vm.media.collectAsStateWithLifecycle()
    val state by vm.playerState.collectAsStateWithLifecycle()
    val cover by vm.cover.collectAsStateWithLifecycle()
    val details by vm.details.collectAsStateWithLifecycle()
    val background by vm.background.collectAsStateWithLifecycle()
    val sleep by vm.sleep.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val focus by vm.focus.collectAsStateWithLifecycle()
    val meditation by vm.meditation.collectAsStateWithLifecycle()
    val lyrics by vm.lyrics.collectAsStateWithLifecycle()
    val displayMode by vm.displayMode.collectAsStateWithLifecycle()

    var homeMode by rememberSaveable { mutableStateOf(HomeMode.Media) }

    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var showFolders by remember { mutableStateOf(false) }
    var showPlaylists by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val isWide = LocalConfiguration.current.screenWidthDp >= 600

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val grantedWrite = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }.isSuccess
            if (!grantedWrite) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            vm.addFolder(uri) { count, ok ->
                Toast.makeText(
                    context,
                    if (ok) "已扫描到 $count 个文件" else "文件夹读取失败，请检查授权",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val showToast: (String) -> Unit = { msg ->
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    BackHandler(enabled = showPlayer || showFolders || showPlaylists || showSettings) {
        when {
            showSettings -> showSettings = false
            showPlaylists -> showPlaylists = false
            showFolders -> showFolders = false
            else -> showPlayer = false
        }
    }

    Box(Modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = showPlayer,
        transitionSpec = {
            if (targetState) {
                (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 16 }) togetherWith
                    fadeOut(tween(130))
            } else {
                fadeIn(tween(180)) togetherWith
                    (fadeOut(tween(150)) + slideOutVertically(tween(210)) { it / 18 })
            }
        },
        label = "root"
    ) { expanded ->
        if (expanded) {
            NowPlayingScreen(
                state = state,
                controller = vm.mediaController(),
                sleep = sleep,
                cover = cover.bitmap,
                coverStatus = cover.status,
                details = details,
                background = background,
                displayMode = displayMode,
                lyrics = lyrics,
                onFetchCover = vm::fetchCover,
                onSetDisplayMode = vm::setDisplayMode,
                onFetchLyrics = vm::fetchLyrics,
                onSeekTo = vm::seekTo,
                onBack = { showPlayer = false },
                onToggle = vm::togglePlayPause,
                onNext = vm::next,
                onPrevious = vm::previous,
                onSeekFraction = vm::seekToFraction,
                onSeekBy = vm::seekBy,
                onSetVideoMode = vm::setVideoMode,
                onSetSpeed = vm::setSpeed,
                onSetSpeedOnlyCurrent = vm::setSpeedOnlyCurrent,
                onCycleLoopMode = vm::cycleLoopMode,
                onSelectQueueItem = vm::skipToQueueItem,
                onSetSleepMinutes = vm::setSleepMinutes,
                onSleepEndOfTrack = vm::setSleepEndOfTrack,
                onClearSleep = vm::clearSleepTimer,
                darkTheme = darkTheme
            )
        } else {
            if (homeMode == HomeMode.Focus) {
                FocusScreen(
                    mode = homeMode,
                    onModeChange = { homeMode = it },
                    state = state,
                    focus = focus,
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    onSelectSound = vm::playNoise,
                    onSelectCustom = vm::playCustomSound,
                    onImportSound = vm::addCustomSound,
                    onRemoveCustom = vm::removeCustomSound,
                    onToggle = vm::toggleFocusPlayback,
                    onSetVolume = vm::setFocusVolume,
                    onSetDuration = vm::setFocusDuration
                )
            } else if (homeMode == HomeMode.Meditation) {
                MeditationScreen(
                    mode = homeMode,
                    onModeChange = { homeMode = it },
                    state = state,
                    meditation = meditation,
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    onStartGuide = vm::startGuide,
                    onToggleGuidePause = vm::toggleGuidePause,
                    onAbandonGuide = vm::abandonGuide,
                    onCompleteReading = vm::completeReading,
                    onSelectAmbient = vm::playAmbient,
                    onToggleAmbient = vm::toggleAmbient,
                    onSetVolume = vm::setMeditationVolume,
                    onDismissCelebration = vm::dismissCelebration
                )
            } else if (isWide) {
                DualPaneScreen(
                    mode = homeMode,
                    onModeChange = { homeMode = it },
                    folders = folders,
                    media = media,
                    state = state,
                    cover = cover.bitmap,
                    scanning = scanning,
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = { showSettings = true },
                    onAddFolder = { folderPicker.launch(null) },
                    onManageFolders = { showFolders = true },
                    onPlayList = vm::playList,
                    onPlayNext = { entity -> vm.playNext(entity) == PlayNextResult.Added },
                    onRemoveFromQueue = vm::removeFromQueue,
                    playlists = playlists,
                    playlistTracks = vm::playlistTracks,
                    onAddToPlaylist = { id, uris ->
                        vm.addToPlaylist(id, uris) { count ->
                            showToast(
                                if (count > 0) "已加入 $count 首到歌单" else "这些文件已在歌单中"
                            )
                        }
                    },
                    onCreatePlaylistWithTracks = { name, uris ->
                        vm.createPlaylistWithTracks(name, uris) { count ->
                            showToast("已新建歌单「$name」，加入 $count 首")
                        }
                    },
                    onCreatePlaylist = { name ->
                        vm.createPlaylist(name) { showToast("已新建歌单「$name」") }
                    },
                    onPlayPlaylist = { id, index -> vm.playPlaylist(id, index) },
                    onRemoveFromPlaylist = { id, uri -> vm.removeFromPlaylist(id, uri) },
                    onReorderPlaylist = vm::reorderPlaylist,
                    onDeletePlaylist = { id ->
                        vm.deletePlaylist(id)
                        showToast("已删除歌单")
                    },
                    onDeleteFiles = { uris ->
                        vm.deleteMedia(uris) { count ->
                            Toast.makeText(
                                context,
                                if (count > 0) "已删除 $count 个文件" else "未能删除所选文件",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onOpenPlayer = { showPlayer = true },
                    onToggle = vm::togglePlayPause,
                    onNext = vm::next
                )
            } else {
            LibraryScreen(
                mode = homeMode,
                onModeChange = { homeMode = it },
                folders = folders,
                media = media,
                state = state,
                cover = cover.bitmap,
                scanning = scanning,
                darkTheme = darkTheme,
                onToggleTheme = onToggleTheme,
                onOpenSettings = { showSettings = true },
                onAddFolder = { folderPicker.launch(null) },
                onManageFolders = { showFolders = true },
                onPlayList = vm::playList,
                onPlayNext = { entity ->
                    val result = vm.playNext(entity)
                    val message = when (result) {
                        PlayNextResult.Added -> "已添加到下一首"
                        PlayNextResult.AlreadyPresent -> "已在播放列表中"
                        PlayNextResult.Failed -> "播放器还没准备好"
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    result == PlayNextResult.Added
                },
                onRemoveFromQueue = { entity ->
                    val removed = vm.removeFromQueue(entity)
                    if (removed) {
                        Toast.makeText(context, "已从播放列表移除", Toast.LENGTH_SHORT).show()
                    }
                    removed
                },
                onAddToPlaylist = { id, uris ->
                    vm.addToPlaylist(id, uris) { count ->
                        showToast(
                            if (count > 0) "已加入 $count 首到歌单" else "这些文件已在歌单中"
                        )
                    }
                },
                onCreatePlaylistWithTracks = { name, uris ->
                    vm.createPlaylistWithTracks(name, uris) { count ->
                        showToast("已新建歌单「$name」，加入 $count 首")
                    }
                },
                onCreatePlaylist = { name ->
                    vm.createPlaylist(name) { showToast("已新建歌单「$name」") }
                },
                onPlayPlaylist = { id -> vm.playPlaylist(id) },
                onDeletePlaylist = { id ->
                    vm.deletePlaylist(id)
                    showToast("已删除歌单")
                },
                onOpenPlaylists = { showPlaylists = true },
                playlists = playlists,
                playlistTracks = vm::playlistTracks,
                onPlayPlaylistAt = { id, index -> vm.playPlaylist(id, index) },
                onDeleteFiles = { uris ->
                    vm.deleteMedia(uris) { count ->
                        Toast.makeText(
                            context,
                            if (count > 0) "已删除 $count 个文件" else "未能删除所选文件",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onOpenPlayer = { showPlayer = true },
                onToggle = vm::togglePlayPause,
                onNext = vm::next
            )
            }
        }
    }

        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn(tween(180)) + slideInHorizontally(tween(240)) { it / 8 },
            exit = fadeOut(tween(140)) + slideOutHorizontally(tween(200)) { it / 10 }
        ) {
            SettingsScreen(
                background = background,
                onBack = { showSettings = false },
                onSelectMode = vm::setBackgroundMode,
                onTransparencyChange = vm::setBackgroundTransparency,
                onPickImage = vm::setCustomBackground,
                onRemoveImage = vm::removeCustomBackground
            )
        }
    }

    if (showFolders) {
        FolderSheet(
            folders = folders,
            onDismiss = { showFolders = false },
            onAddFolder = {
                showFolders = false
                folderPicker.launch(null)
            },
            onRemove = vm::removeFolder,
            onRescan = { folder ->
                vm.rescanFolder(folder) { count, ok ->
                    Toast.makeText(
                        context,
                        if (ok) "已刷新「${folder.name}」，共 $count 个文件" else "刷新失败，请重新添加该文件夹",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    if (showPlaylists) {
        PlaylistManageSheet(
            playlists = playlists,
            media = media,
            playlistTracks = vm::playlistTracks,
            onDismiss = { showPlaylists = false },
            onPlayTrack = { id, index ->
                showPlaylists = false
                vm.playPlaylist(id, index)
            },
            onCreate = { name ->
                vm.createPlaylist(name) { showToast("已新建歌单「$name」") }
            },
            onDelete = { id ->
                vm.deletePlaylist(id)
                showToast("已删除歌单")
            }
        )
    }
}

@Composable
private fun LibraryScreen(
    mode: HomeMode,
    onModeChange: (HomeMode) -> Unit,
    folders: List<FolderEntity>,
    media: List<MediaEntity>,
    state: PlayerUiState,
    cover: android.graphics.Bitmap?,
    scanning: Boolean,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddFolder: () -> Unit,
    onManageFolders: () -> Unit,
    /** 播放当前筛选范围内的整份列表，从点击的曲目开始，随后自动连播下一首。 */
    onPlayList: (List<MediaEntity>, Int) -> Unit,
    onPlayNext: (MediaEntity) -> Boolean,
    onRemoveFromQueue: (MediaEntity) -> Boolean,
    playlists: List<PlaylistWithCount>,
    onOpenPlaylists: () -> Unit,
    onAddToPlaylist: (Long, List<String>) -> Unit,
    onCreatePlaylistWithTracks: (String, List<String>) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onPlayPlaylist: (Long) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    playlistTracks: (Long) -> Flow<List<PlaylistTrackEntity>>,
    onPlayPlaylistAt: (Long, Int) -> Unit,
    onDeleteFiles: (List<String>) -> Unit,
    onOpenPlayer: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit
) {
    val colors = AppTheme.colors
    var filter by rememberSaveable { mutableStateOf(MediaFilter.All) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf(setOf<String>()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pickerUris by remember { mutableStateOf<List<String>?>(null) }
    var createWithUris by remember { mutableStateOf<List<String>?>(null) }
    var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showFolderScope by remember { mutableStateOf(false) }
    var showPlaylistScope by remember { mutableStateOf(false) }
    var headerHeightPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val headerTopPadding = with(density) { headerHeightPx.toDp() }
    val headerInteraction = remember { MutableInteractionSource() }
    val glassLayer = rememberGraphicsLayer()

    val selectedPlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }
    LaunchedEffect(playlists, selectedPlaylistId) {
        if (selectedPlaylistId != null && playlists.none { it.id == selectedPlaylistId }) {
            selectedPlaylistId = null
        }
    }
    val trackFlow = remember(selectedPlaylistId) {
        selectedPlaylistId?.let { playlistTracks(it) } ?: emptyFlow()
    }
    val playlistRows by trackFlow.collectAsStateWithLifecycle(emptyList())
    val playlistTracksMedia = remember(playlistRows, media) {
        val byUri = media.associateBy { it.uri }
        playlistRows.mapNotNull { byUri[it.uri] }
    }
    val visiblePlaylistTracks = remember(playlistTracksMedia, filter) {
        when (filter) {
            MediaFilter.All -> playlistTracksMedia
            MediaFilter.Audio -> playlistTracksMedia.filter { !it.isVideo }
            MediaFilter.Video -> playlistTracksMedia.filter { it.isVideo }
        }
    }
    val filteredPlaylistTracks = remember(visiblePlaylistTracks, searchQuery) {
        visiblePlaylistTracks.filter { it.matchesMediaQuery(searchQuery) }
    }
    val baseFilteredMedia = remember(media, selectedFolder, filter) {
        val scoped = if (selectedFolder == null) {
            media
        } else {
            media.filter { it.treeUri == selectedFolder }
        }
        when (filter) {
            MediaFilter.All -> scoped
            MediaFilter.Audio -> scoped.filter { !it.isVideo }
            MediaFilter.Video -> scoped.filter { it.isVideo }
        }
    }
    val searchedMedia = remember(baseFilteredMedia, searchQuery) {
        baseFilteredMedia.filter { it.matchesMediaQuery(searchQuery) }
    }
    val headerResultCount = if (selectedPlaylist != null) filteredPlaylistTracks.size else searchedMedia.size
    LaunchedEffect(folders, selectedFolder) {
        if (selectedFolder != null && folders.none { it.treeUri == selectedFolder }) {
            selectedFolder = null
        }
    }

    Column(Modifier.fillMaxSize().background(colors.paper)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .captureGlass(glassLayer)
        ) {
        if (selectedPlaylist != null) {
            val playlist = selectedPlaylist
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = headerTopPadding + 4.dp, bottom = 12.dp)
            ) {
                if (filteredPlaylistTracks.isEmpty()) {
                    item(key = "playlist-empty") {
                        Text(
                            text = when {
                                playlistTracksMedia.isEmpty() -> "这个歌单还没有曲目，先在媒体库里长按文件加入"
                                searchQuery.isNotBlank() -> "没有找到匹配「$searchQuery」的内容"
                                else -> "当前筛选下没有内容"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
                itemsIndexed(
                    items = filteredPlaylistTracks,
                    key = { _, entity -> entity.uri }
                ) { index, entity ->
                    val isSelected = entity.uri in selectedUris
                    MediaRow(
                        entity = entity,
                        isCurrent = entity.uri == state.mediaId,
                        isPlaying = state.isPlaying && entity.uri == state.mediaId,
                        selectionMode = selectionMode,
                        selected = isSelected,
                        onClick = {
                            if (selectionMode) {
                                selectedUris = if (isSelected) {
                                    selectedUris - entity.uri
                                } else {
                                    selectedUris + entity.uri
                                }
                            } else if (searchQuery.isNotBlank()) {
                                onPlayList(filteredPlaylistTracks, index)
                            } else {
                                val absoluteIndex = playlistTracksMedia.indexOfFirst { it.uri == entity.uri }
                                onPlayPlaylistAt(
                                    playlist.id,
                                    if (absoluteIndex >= 0) absoluteIndex else index
                                )
                            }
                        },
                        onLongClick = {
                            if (!selectionMode) {
                                selectionMode = true
                                selectedUris = selectedUris + entity.uri
                            }
                        },
                        onToggleSelect = {
                            selectedUris = if (isSelected) {
                                selectedUris - entity.uri
                            } else {
                                selectedUris + entity.uri
                            }
                        },
                        onPlayNext = { onPlayNext(entity) },
                        onRemoveFromQueue = { onRemoveFromQueue(entity) }
                    )
                }
            }
        } else {
            AnimatedContent(
                targetState = filter to selectedFolder,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val direction = if (targetState.first.ordinal >= initialState.first.ordinal) 1 else -1
                    (fadeIn(tween(180)) + slideInHorizontally(tween(220)) {
                        direction * it / 22
                    }) togetherWith fadeOut(tween(110))
                },
                label = "mediaFilter"
            ) { target ->
                val currentMedia = searchedMedia
                val currentGroups = currentMedia.groupBy { it.treeUri }
                Box(Modifier.fillMaxSize()) {
                    if (currentMedia.isEmpty() && !scanning) {
                        if (searchQuery.isNotBlank()) {
                            EmptyMediaSearchResult(
                                query = searchQuery,
                                onClear = { searchQuery = "" }
                            )
                        } else {
                            EmptyLibrary(onAdd = onAddFolder, hasFolders = folders.isNotEmpty())
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = headerTopPadding + 2.dp,
                                bottom = 12.dp
                            )
                        ) {
                            currentGroups.forEach { (treeUri, items) ->
                                item(key = "header-$treeUri") {
                                    FolderHeader(name = items.first().folderName, count = items.size)
                                }
                                items(items = items, key = { it.uri }) { entity ->
                                    val isSelected = entity.uri in selectedUris
                                    MediaRow(
                                        entity = entity,
                                        isCurrent = entity.uri == state.mediaId,
                                        isPlaying = state.isPlaying && entity.uri == state.mediaId,
                                        selectionMode = selectionMode,
                                        selected = isSelected,
                                        onClick = {
                                            if (selectionMode) {
                                                selectedUris = if (isSelected) {
                                                    selectedUris - entity.uri
                                                } else {
                                                    selectedUris + entity.uri
                                                }
                                            } else {
                                                // 把当前筛选/文件夹范围内的整列交给播放器，
                                                // 从点击的这一首开始，ExoPlayer 会自动连播下一首。
                                                val startIndex = currentMedia
                                                    .indexOfFirst { it.uri == entity.uri }
                                                    .coerceAtLeast(0)
                                                onPlayList(currentMedia, startIndex)
                                            }
                                        },
                                        onLongClick = {
                                            if (!selectionMode) {
                                                selectionMode = true
                                                selectedUris = selectedUris + entity.uri
                                            }
                                        },
                                        onToggleSelect = {
                                            selectedUris = if (isSelected) {
                                                selectedUris - entity.uri
                                            } else {
                                                selectedUris + entity.uri
                                            }
                                        },
                                        onPlayNext = { onPlayNext(entity) },
                                        onRemoveFromQueue = { onRemoveFromQueue(entity) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

            // 真实毛玻璃：重放模糊后的列表内容，裁切在顶栏高度内。
            if (headerHeightPx > 0) {
                GlassBlurLayer(
                    layer = glassLayer,
                    heightPx = headerHeightPx,
                    modifier = Modifier.align(Alignment.TopStart)
                )
            }

            // 顶部固定毛玻璃层：列表从其下方穿过，滚动时透出内容。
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
                if (selectionMode) {
                    SelectionHeader(
                        count = selectedUris.size,
                        onExit = {
                            selectionMode = false
                            selectedUris = emptySet()
                        }
                    )
                } else {
                    LibraryHeader(
                        total = media.size,
                        mode = mode,
                        onModeChange = onModeChange,
                        darkTheme = darkTheme,
                        onToggleTheme = onToggleTheme,
                        onSettings = onOpenSettings,
                        onAdd = onAddFolder,
                        onManage = onManageFolders
                    )

                    val scopeLabel = when {
                        selectedPlaylist != null -> "歌单 · ${selectedPlaylist.name}"
                        selectedFolder != null ->
                            "文件夹 · ${folders.firstOrNull { it.treeUri == selectedFolder }?.name.orEmpty()}"
                        else -> null
                    }
                    if (scopeLabel != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.accentSoft.copy(alpha = 0.9f))
                                    .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (selectedPlaylist != null) {
                                        Icons.AutoMirrored.Filled.QueueMusic
                                    } else {
                                        Icons.Filled.FolderOpen
                                    },
                                    contentDescription = null,
                                    tint = colors.accentText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = scopeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "清除范围",
                                    tint = colors.accentText,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable {
                                            selectedFolder = null
                                            selectedPlaylistId = null
                                        }
                                )
                            }
                        }
                    }

                    MediaSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        resultCount = headerResultCount,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp)
                    )

                    if (scanning) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .height(2.dp)
                                .clip(CircleShape),
                            color = colors.accentText,
                            trackColor = colors.accentSoft
                        )
                        Text(
                            text = "正在扫描文件夹…",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted,
                            modifier = Modifier.padding(start = 20.dp, top = 8.dp)
                        )
                    }
                }
            }
        }

        if (selectionMode) {
            SelectionActions(
                count = selectedUris.size,
                onAddToPlaylist = {
                    if (selectedUris.isNotEmpty()) pickerUris = selectedUris.toList()
                },
                onDelete = {
                    if (selectedUris.isNotEmpty()) showDeleteConfirm = true
                },
                modifier = Modifier.navigationBarsPadding()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                AnimatedVisibility(
                    visible = state.hasItem,
                    enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 4 },
                    exit = fadeOut(tween(140))
                ) {
                    MiniPlayer(
                        state = state,
                        cover = cover,
                        onOpen = onOpenPlayer,
                        onToggle = onToggle,
                        onNext = onNext
                    )
                }
                val playlistScopeActive = selectedPlaylist != null
                BottomFilterNav(
                    selected = filter,
                    onSelect = { filter = it },
                    folderActive = selectedFolder != null,
                    playlistActive = playlistScopeActive,
                    onFolders = { showFolderScope = true },
                    onPlaylists = {
                        if (playlists.isEmpty()) onOpenPlaylists() else showPlaylistScope = true
                    },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 6.dp, bottom = 10.dp)
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.raised,
            title = { Text("删除文件") },
            text = {
                Text("将从手机中永久删除选中的 ${selectedUris.size} 个文件，此操作无法撤销。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteFiles(selectedUris.toList())
                        selectionMode = false
                        selectedUris = emptySet()
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }

    pickerUris?.let { uris ->
        PlaylistPickerSheet(
            playlists = playlists,
            onDismiss = { pickerUris = null },
            onPick = { id ->
                onAddToPlaylist(id, uris)
                pickerUris = null
                selectionMode = false
                selectedUris = emptySet()
            },
            onCreateNew = {
                pickerUris = null
                createWithUris = uris
            }
        )
    }

    createWithUris?.let { uris ->
        PlaylistNameDialog(
            title = "新建歌单",
            onDismiss = { createWithUris = null },
            onConfirm = { name ->
                onCreatePlaylistWithTracks(name, uris)
                createWithUris = null
                selectionMode = false
                selectedUris = emptySet()
            }
        )
    }

    if (showFolderScope) {
        ScopeSheet(
            title = "选择文件夹",
            options = listOf("全部文件夹") + folders.map { it.name },
            selectedIndex = if (selectedFolder == null) {
                0
            } else {
                folders.indexOfFirst { it.treeUri == selectedFolder }.let { if (it >= 0) it + 1 else 0 }
            },
            onSelect = { index ->
                selectedPlaylistId = null
                selectedFolder = if (index == 0) null else folders[index - 1].treeUri
                showFolderScope = false
            },
            onDismiss = { showFolderScope = false }
        )
    }

    if (showPlaylistScope) {
        ScopeSheet(
            title = "选择歌单",
            options = listOf("返回媒体库") + playlists.map { it.name },
            selectedIndex = if (selectedPlaylistId == null) {
                0
            } else {
                playlists.indexOfFirst { it.id == selectedPlaylistId } + 1
            },
            onSelect = { index ->
                selectedFolder = null
                selectedPlaylistId = if (index == 0) null else playlists[index - 1].id
                showPlaylistScope = false
            },
            onDismiss = { showPlaylistScope = false }
        )
    }
}

@Composable
private fun SelectionHeader(count: Int, onExit: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .safeStatusBarsPadding()
            .padding(start = 8.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onExit) {
            Icon(Icons.Filled.Close, contentDescription = "退出选择", tint = colors.ink)
        }
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "已选择 $count 项",
                style = MaterialTheme.typography.titleLarge,
                color = colors.accentDeep
            )
            Text(
                text = "点击文件继续选择",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted
            )
        }
    }
}

@Composable
private fun SelectionActions(
    count: Int,
    onAddToPlaylist: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        color = colors.raised.copy(alpha = 0.86f),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, colors.hairline.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentText
                )
            }
            Button(
                onClick = onAddToPlaylist,
                enabled = count > 0,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text("加入歌单")
            }
            Button(
                onClick = onDelete,
                enabled = count > 0,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("删除文件")
            }
        }
    }
}

private enum class DualTab(val label: String) {
    Folders("文件夹"),
    Playlist("播放列表")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DualPaneScreen(
    mode: HomeMode,
    onModeChange: (HomeMode) -> Unit,
    folders: List<FolderEntity>,
    media: List<MediaEntity>,
    state: PlayerUiState,
    cover: android.graphics.Bitmap?,
    scanning: Boolean,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddFolder: () -> Unit,
    onManageFolders: () -> Unit,
    onPlayList: (List<MediaEntity>, Int) -> Unit,
    onPlayNext: (MediaEntity) -> Boolean,
    onRemoveFromQueue: (MediaEntity) -> Boolean,
    playlists: List<PlaylistWithCount>,
    playlistTracks: (Long) -> Flow<List<PlaylistTrackEntity>>,
    onAddToPlaylist: (Long, List<String>) -> Unit,
    onCreatePlaylistWithTracks: (String, List<String>) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onPlayPlaylist: (Long, Int) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onReorderPlaylist: (Long, List<String>) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onDeleteFiles: (List<String>) -> Unit,
    onOpenPlayer: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("dual_pane", Context.MODE_PRIVATE) }
    var tab by rememberSaveable { mutableStateOf(DualTab.Playlist) }
    var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var mediaFilter by rememberSaveable { mutableStateOf(MediaFilter.All) }
    var dualSearchQuery by rememberSaveable { mutableStateOf("") }
    var splitFraction by remember { mutableStateOf(prefs.getFloat("split", 0.36f)) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf(setOf<String>()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pickerUris by remember { mutableStateOf<List<String>?>(null) }
    var createWithUris by remember { mutableStateOf<List<String>?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDeletePlaylist by remember { mutableStateOf<PlaylistWithCount?>(null) }
    var pendingRemoveTrack by remember { mutableStateOf<MediaEntity?>(null) }

    val selectedPlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }
        ?: playlists.firstOrNull()

    LaunchedEffect(playlists) {
        if (playlists.isNotEmpty() && playlists.none { it.id == selectedPlaylistId }) {
            selectedPlaylistId = playlists.first().id
        }
    }

    val trackFlow = remember(selectedPlaylist?.id) {
        selectedPlaylist?.let { playlistTracks(it.id) } ?: emptyFlow()
    }
    val tracks by trackFlow.collectAsStateWithLifecycle(emptyList())
    var orderedUris by remember(selectedPlaylist?.id) { mutableStateOf(tracks.map { it.uri }) }
    LaunchedEffect(tracks) { orderedUris = tracks.map { it.uri } }
    val orderedTracks = remember(orderedUris, media) {
        val byUri = media.associateBy { it.uri }
        orderedUris.mapNotNull { byUri[it] }
    }
    var dragUri by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { 52.dp.toPx() }

    val folderCounts = remember(media) { media.groupingBy { it.treeUri }.eachCount() }
    val rightFiles = remember(media, selectedFolder, mediaFilter, dualSearchQuery) {
        val scoped = if (selectedFolder == null) {
            media
        } else {
            media.filter { it.treeUri == selectedFolder }
        }
        val typeFiltered = when (mediaFilter) {
            MediaFilter.All -> scoped
            MediaFilter.Audio -> scoped.filter { !it.isVideo }
            MediaFilter.Video -> scoped.filter { it.isVideo }
        }
        typeFiltered.filter { it.matchesMediaQuery(dualSearchQuery) }
    }
    val selectedEntities = remember(media, selectedUris) {
        media.filter { it.uri in selectedUris }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(colors.paper)) {
        val density = LocalDensity.current
        val totalPx = with(density) { maxWidth.toPx() }
        val splitWidth = maxWidth * splitFraction
        val haptics = LocalHapticFeedback.current

        Column(Modifier.fillMaxSize()) {
            Row(Modifier.weight(1f).fillMaxWidth()) {

                // ===== 左栏：文件夹 / 播放列表 =====
                Column(
                    Modifier
                        .width(splitWidth)
                        .fillMaxHeight()
                        .background(colors.raised)
                ) {
                    if (selectionMode) {
                        SelectionHeader(
                            count = selectedUris.size,
                            onExit = {
                                selectionMode = false
                                selectedUris = emptySet()
                            }
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .safeStatusBarsPadding()
                                .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DualTab.entries.forEach { entry ->
                                val active = tab == entry
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) colors.accentSoft else colors.tile)
                                        .clickable { tab = entry }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = entry.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) colors.accentText else colors.muted
                                    )
                                }
                            }
                        }
                    }

                    HomeModeSwitch(
                        mode = mode,
                        onModeChange = onModeChange,
                        modifier = Modifier.padding(start = 20.dp, bottom = 12.dp)
                    )

                    if (scanning) {
                        Text(
                            text = "正在扫描文件夹…",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        if (tab == DualTab.Folders) {
                            item(key = "all") {
                                DualEntry(
                                    label = "全部文件",
                                    count = media.size,
                                    selected = selectedFolder == null,
                                    onClick = { selectedFolder = null }
                                )
                            }
                            items(folders, key = { it.treeUri }) { folder ->
                                DualEntry(
                                    label = folder.name,
                                    count = folderCounts[folder.treeUri] ?: 0,
                                    selected = selectedFolder == folder.treeUri,
                                    onClick = { selectedFolder = folder.treeUri }
                                )
                            }
                            item(key = "add") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onAddFolder)
                                        .padding(horizontal = 22.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = colors.accentText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "添加文件夹",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.accentText
                                    )
                                }
                            }
                        } else {
                            items(playlists, key = { it.id }) { playlist ->
                                DualEntry(
                                    label = playlist.name,
                                    count = playlist.trackCount,
                                    selected = playlist.id == selectedPlaylist?.id,
                                    onClick = { selectedPlaylistId = playlist.id },
                                    onLongClick = { pendingDeletePlaylist = playlist }
                                )
                            }
                            if (playlists.isEmpty()) {
                                item(key = "playlist-empty") {
                                    Text(
                                        text = "还没有歌单，新建一个把喜欢的节目收在一起",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.muted,
                                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                                    )
                                }
                            }
                            item(key = "playlist-new") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showCreateDialog = true }
                                        .padding(horizontal = 22.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = colors.accentText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "新建歌单",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.accentText
                                    )
                                }
                            }
                        }
                    }
                }

                // ===== 中间分隔条：长按后左右拖动调宽度 =====
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(16.dp)
                        .pointerInput(totalPx) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    splitFraction =
                                        (splitFraction + dragAmount.x / totalPx).coerceIn(0.24f, 0.6f)
                                },
                                onDragEnd = {
                                    prefs.edit().putFloat("split", splitFraction).apply()
                                },
                                onDragCancel = {
                                    prefs.edit().putFloat("split", splitFraction).apply()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(colors.hairline)
                    )
                    Box(
                        Modifier
                            .width(8.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.accentSoft)
                    )
                }

                // ===== 右栏：对应内容 =====
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .safeStatusBarsPadding()
                            .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (tab == DualTab.Folders) {
                                    selectedFolder?.let { id ->
                                        folders.firstOrNull { it.treeUri == id }?.name ?: "全部文件"
                                    } ?: "全部文件"
                                } else {
                                    selectedPlaylist?.name ?: "歌单"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.accentDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (tab == DualTab.Folders) {
                                    "${rightFiles.size} 个文件"
                                } else {
                                    "${orderedTracks.size} 首"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = "切换主题",
                                tint = colors.accentText
                            )
                        }
                        IconButton(onClick = onManageFolders) {
                            Icon(
                                imageVector = Icons.Filled.FolderOpen,
                                contentDescription = "管理文件夹",
                                tint = colors.accentText
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "设置",
                                tint = colors.accentText
                            )
                        }
                    }

                    if (tab == DualTab.Folders) {
                        MediaSearchBar(
                            query = dualSearchQuery,
                            onQueryChange = { dualSearchQuery = it },
                            resultCount = rightFiles.size,
                            modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
                        )
                    }

                    Box(Modifier.weight(1f)) {
                        if (tab == DualTab.Folders) {
                            if (rightFiles.isEmpty()) {
                                Text(
                                    text = if (dualSearchQuery.isNotBlank()) {
                                        "没有找到匹配「$dualSearchQuery」的内容"
                                    } else {
                                        "这个范围里还没有文件"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.muted,
                                    modifier = Modifier.padding(24.dp)
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 12.dp)
                                ) {
                                    itemsIndexed(items = rightFiles, key = { _, it -> it.uri }) { index, entity ->
                                        val isSelected = entity.uri in selectedUris
                                        MediaRow(
                                            entity = entity,
                                            isCurrent = entity.uri == state.mediaId,
                                            isPlaying = state.isPlaying && entity.uri == state.mediaId,
                                            selectionMode = selectionMode,
                                            selected = isSelected,
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedUris = if (isSelected) {
                                                        selectedUris - entity.uri
                                                    } else {
                                                        selectedUris + entity.uri
                                                    }
                                                } else {
                                                    onPlayList(rightFiles, index)
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    selectionMode = true
                                                    selectedUris = selectedUris + entity.uri
                                                }
                                            },
                                            onToggleSelect = {
                                                selectedUris = if (isSelected) {
                                                    selectedUris - entity.uri
                                                } else {
                                                    selectedUris + entity.uri
                                                }
                                            },
                                            onPlayNext = { onPlayNext(entity) },
                                            onRemoveFromQueue = { onRemoveFromQueue(entity) }
                                        )
                                    }
                                }
                            }
                        } else {
                            val playlist = selectedPlaylist
                            if (playlist == null) {
                                Text(
                                    text = "还没有歌单，在左侧新建一个",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.muted,
                                    modifier = Modifier.padding(24.dp)
                                )
                            } else if (orderedTracks.isEmpty()) {
                                Text(
                                    text = "这个歌单还是空的，长按文件勾选后可加入",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.muted,
                                    modifier = Modifier.padding(24.dp)
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 12.dp)
                                ) {
                                    itemsIndexed(
                                        items = orderedTracks,
                                        key = { _, entity -> entity.uri }
                                    ) { index, entity ->
                                        val current = entity.uri == state.mediaId
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .offset {
                                                    IntOffset(
                                                        0,
                                                        if (entity.uri == dragUri) dragDelta.roundToInt() else 0
                                                    )
                                                }
                                                .zIndex(if (entity.uri == dragUri) 1f else 0f)
                                                .combinedClickable(
                                                    onClick = {
                                                        onPlayPlaylist(playlist.id, index)
                                                    },
                                                    onLongClick = {
                                                        pendingRemoveTrack = entity
                                                    }
                                                )
                                                .padding(horizontal = 20.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (current) colors.accentText else colors.muted,
                                                modifier = Modifier.width(28.dp)
                                            )
                                            Text(
                                                text = entity.title,
                                                modifier = Modifier.weight(1f),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (current) colors.accentDeep else colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (current) {
                                                PlayingBars(color = colors.accentText)
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Filled.DragHandle,
                                                    contentDescription = "拖动调整顺序",
                                                    tint = colors.muted,
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .padding(6.dp)
                                                        .pointerInput(entity.uri) {
                                                            detectDragGesturesAfterLongPress(
                                                                onDragStart = {
                                                                    dragUri = entity.uri
                                                                    dragDelta = 0f
                                                                },
                                                                onDrag = { change, amount ->
                                                                    change.consume()
                                                                    dragDelta += amount.y
                                                                    val from = orderedUris.indexOf(entity.uri)
                                                                    if (from >= 0) {
                                                                        val steps =
                                                                            (dragDelta / rowHeightPx).toInt()
                                                                        if (steps != 0) {
                                                                            val target = (from + steps)
                                                                                .coerceIn(0, orderedUris.size - 1)
                                                                            if (target != from) {
                                                                                orderedUris = orderedUris
                                                                                    .toMutableList()
                                                                                    .apply {
                                                                                        removeAt(from)
                                                                                        add(target, entity.uri)
                                                                                    }
                                                                                dragDelta -= steps * rowHeightPx
                                                                            }
                                                                        }
                                                                    }
                                                                },
                                                                onDragEnd = {
                                                                    dragUri = null
                                                                    dragDelta = 0f
                                                                    onReorderPlaylist(playlist.id, orderedUris)
                                                                },
                                                                onDragCancel = {
                                                                    dragUri = null
                                                                    dragDelta = 0f
                                                                }
                                                            )
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectionMode) {
                SelectionActions(
                    count = selectedUris.size,
                    onAddToPlaylist = {
                        if (selectedUris.isNotEmpty()) pickerUris = selectedUris.toList()
                    },
                    onDelete = {
                        if (selectedUris.isNotEmpty()) showDeleteConfirm = true
                    },
                    modifier = Modifier.navigationBarsPadding()
                )
            } else if (state.hasItem) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(140))
                    ) {
                        MiniPlayer(
                            state = state,
                            cover = cover,
                            onOpen = onOpenPlayer,
                            onToggle = onToggle,
                            onNext = onNext
                        )
                    }
                    if (tab == DualTab.Folders) {
                        BottomFilterNav(
                            selected = mediaFilter,
                            onSelect = { mediaFilter = it },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 6.dp, bottom = 10.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    if (tab == DualTab.Folders) {
                        BottomFilterNav(
                            selected = mediaFilter,
                            onSelect = { mediaFilter = it },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 6.dp, bottom = 10.dp)
                        )
                    } else {
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.raised,
            title = { Text("删除文件") },
            text = {
                Text("将从手机中永久删除选中的 ${selectedUris.size} 个文件，此操作无法撤销。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteFiles(selectedUris.toList())
                        selectionMode = false
                        selectedUris = emptySet()
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }

    pickerUris?.let { uris ->
        PlaylistPickerSheet(
            playlists = playlists,
            onDismiss = { pickerUris = null },
            onPick = { id ->
                onAddToPlaylist(id, uris)
                pickerUris = null
                selectionMode = false
                selectedUris = emptySet()
            },
            onCreateNew = {
                pickerUris = null
                createWithUris = uris
            }
        )
    }

    createWithUris?.let { uris ->
        PlaylistNameDialog(
            title = "新建歌单",
            onDismiss = { createWithUris = null },
            onConfirm = { name ->
                onCreatePlaylistWithTracks(name, uris)
                createWithUris = null
                selectionMode = false
                selectedUris = emptySet()
            }
        )
    }

    if (showCreateDialog) {
        PlaylistNameDialog(
            title = "新建歌单",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            }
        )
    }

    pendingDeletePlaylist?.let { playlist ->
        AlertDialog(
            onDismissRequest = { pendingDeletePlaylist = null },
            containerColor = colors.raised,
            title = { Text("删除歌单") },
            text = { Text("删除「${playlist.name}」？歌单里的文件不会被删除。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePlaylist(playlist.id)
                        pendingDeletePlaylist = null
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePlaylist = null }) {
                    Text("取消")
                }
            }
        )
    }

    pendingRemoveTrack?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingRemoveTrack = null },
            containerColor = colors.raised,
            title = { Text("从歌单移除") },
            text = { Text("将「${item.title}」从歌单中移除？文件本身不会被删除。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedPlaylist?.let { onRemoveFromPlaylist(it.id, item.uri) }
                        pendingRemoveTrack = null
                    }
                ) {
                    Text("移除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveTrack = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DualEntry(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val colors = AppTheme.colors
    val background by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else Color.Transparent,
        animationSpec = tween(180),
        label = "sidebarBackground"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.accentText else colors.ink,
        animationSpec = tween(180),
        label = "sidebarContent"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.accentText else colors.muted
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistPickerSheet(
    playlists: List<PlaylistWithCount>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
    onCreateNew: () -> Unit
) {
    val colors = AppTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.raised,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "加入歌单",
                style = MaterialTheme.typography.titleLarge,
                color = colors.accentDeep
            )
            Spacer(Modifier.height(10.dp))
            if (playlists.isEmpty()) {
                Text(
                    text = "还没有歌单，先新建一个",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
            LazyColumn(Modifier.heightIn(max = 380.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(playlist.id) }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = playlist.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${playlist.trackCount} 首",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                    }
                    HorizontalDivider(color = colors.hairline, thickness = 0.6.dp)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCreateNew)
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    tint = colors.accentText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "新建歌单并加入",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentText
                )
            }
        }
    }
}

@Composable
private fun PlaylistNameDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = AppTheme.colors
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.raised,
        title = { Text(title, color = colors.accentDeep) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("歌单名称") }
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.isNotBlank()
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistManageSheet(
    playlists: List<PlaylistWithCount>,
    media: List<MediaEntity>,
    playlistTracks: (Long) -> Flow<List<PlaylistTrackEntity>>,
    onDismiss: () -> Unit,
    onPlayTrack: (Long, Int) -> Unit,
    onCreate: (String) -> Unit,
    onDelete: (Long) -> Unit
) {
    val colors = AppTheme.colors
    var showCreate by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PlaylistWithCount?>(null) }
    var opened by remember { mutableStateOf<PlaylistWithCount?>(null) }

    val trackFlow = remember(opened?.id) {
        opened?.let { playlistTracks(it.id) } ?: emptyFlow()
    }
    val tracks by trackFlow.collectAsStateWithLifecycle(emptyList())
    val trackEntities = remember(tracks, media) {
        val byUri = media.associateBy { it.uri }
        tracks.mapNotNull { byUri[it.uri] }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.raised,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            if (opened == null) {
                Text(
                    text = "我的歌单",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.accentDeep
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { opened = null }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回歌单列表",
                            tint = colors.ink
                        )
                    }
                    Text(
                        text = opened?.name.orEmpty(),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.accentDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (opened == null) {
            if (playlists.isEmpty()) {
                Text(
                    text = "还没有歌单，新建一个把喜欢的节目收在一起",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
            LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { opened = playlist }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${playlist.trackCount} 首 · 点击查看曲目",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }
                        IconButton(onClick = { pendingDelete = playlist }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "删除歌单",
                                tint = colors.muted
                            )
                        }
                    }
                    HorizontalDivider(color = colors.hairline, thickness = 0.6.dp)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCreate = true }
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    tint = colors.accentText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "新建歌单",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentText
                )
            }
            } else {
                if (trackEntities.isEmpty()) {
                    Text(
                        text = "这个歌单还是空的，长按文件勾选后可加入",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    itemsIndexed(trackEntities, key = { _, entity -> entity.uri }) { index, entity ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    opened?.let { onPlayTrack(it.id, index) }
                                    onDismiss()
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted,
                                modifier = Modifier.width(28.dp)
                            )
                            Text(
                                text = entity.title,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HorizontalDivider(color = colors.hairline, thickness = 0.6.dp)
                    }
                }
            }
        }
    }

    if (showCreate) {
        PlaylistNameDialog(
            title = "新建歌单",
            onDismiss = { showCreate = false },
            onConfirm = { name ->
                onCreate(name)
                showCreate = false
            }
        )
    }

    pendingDelete?.let { playlist ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = colors.raised,
            title = { Text("删除歌单") },
            text = { Text("删除「${playlist.name}」？歌单里的文件不会被删除。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(playlist.id)
                        pendingDelete = null
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun LibraryHeader(
    total: Int,
    mode: HomeMode,
    onModeChange: (HomeMode) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSettings: () -> Unit,
    onAdd: () -> Unit,
    onManage: () -> Unit
) {
    val colors = AppTheme.colors
    Column {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .safeStatusBarsPadding()
            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "媒体库",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "$total 个文件 · 离线可用",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HeaderAction(
                icon = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = if (darkTheme) "切换到亮色模式" else "切换到暗色模式",
                onClick = onToggleTheme
            )
            HeaderAction(
                icon = Icons.Filled.FolderOpen,
                contentDescription = "管理文件夹",
                onClick = onManage
            )
            HeaderAction(
                icon = Icons.Filled.Settings,
                contentDescription = "设置",
                onClick = onSettings
            )
            HeaderAction(
                icon = Icons.Filled.Add,
                contentDescription = "添加文件夹",
                onClick = onAdd,
                emphasized = true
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

@Composable
private fun HeaderAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    emphasized: Boolean = false
) {
    val colors = AppTheme.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (emphasized) colors.accent else colors.ink.copy(alpha = 0.7f),
            modifier = Modifier.size(if (emphasized) 26.dp else 22.dp)
        )
    }
}

/** 底部悬浮胶囊导航：图标 + 小字，选中项用深色圆角图标底。 */
@Composable
private fun BottomFilterNav(
    selected: MediaFilter,
    onSelect: (MediaFilter) -> Unit,
    modifier: Modifier = Modifier,
    folderActive: Boolean = false,
    playlistActive: Boolean = false,
    onFolders: (() -> Unit)? = null,
    onPlaylists: (() -> Unit)? = null
) {
    val colors = AppTheme.colors
    Surface(
        color = colors.raised.copy(alpha = 0.86f),
        shape = CircleShape,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, colors.hairline.copy(alpha = 0.75f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaFilter.entries.forEach { item ->
                NavItem(
                    icon = item.icon,
                    label = item.label,
                    active = item == selected,
                    onClick = { onSelect(item) }
                )
            }
            if (onFolders != null) {
                NavItem(
                    icon = Icons.Filled.FolderOpen,
                    label = "文件夹",
                    active = folderActive,
                    onClick = onFolders
                )
            }
            if (onPlaylists != null) {
                NavItem(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    label = "歌单",
                    active = playlistActive,
                    onClick = onPlaylists
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val badgeColor by animateColorAsState(
        targetValue = if (active) colors.accentSoft else Color.Transparent,
        animationSpec = tween(180),
        label = "navBadge"
    )
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) colors.accentText else colors.muted,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) colors.accentText else colors.muted,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScopeSheet(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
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
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.accentDeep
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                itemsIndexed(options) { index, option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(index) }
                            .padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = option,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (index == selectedIndex) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "已选择",
                                tint = colors.accentText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = colors.hairline, thickness = 0.6.dp)
                }
            }
        }
    }
}

@Composable
private fun FolderHeader(name: String, count: Int) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(colors.tile)
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun MediaRow(
    entity: MediaEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onPlayNext: () -> Boolean,
    onRemoveFromQueue: () -> Boolean
) {
    val colors = AppTheme.colors
    val haptics = LocalHapticFeedback.current
    val swipeEnabled = !isCurrent && !selectionMode
    val invokePlayNext by rememberUpdatedState(onPlayNext)
    val invokeRemove by rememberUpdatedState(onRemoveFromQueue)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd ->
                    if (invokePlayNext()) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }

                SwipeToDismissBoxValue.EndToStart ->
                    if (invokeRemove()) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }

                else -> Unit
            }
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = swipeEnabled,
        enableDismissFromEndToStart = swipeEnabled,
        gesturesEnabled = swipeEnabled,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
        backgroundContent = {
            val adding = dismissState.dismissDirection != SwipeToDismissBoxValue.EndToStart
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (adding) colors.accent else MaterialTheme.colorScheme.error),
                contentAlignment = if (adding) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (adding) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "下一首",
                            color = colors.onAccent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "移除",
                            color = MaterialTheme.colorScheme.onError,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) {
    val rowShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(if (isCurrent) colors.accentSoft else colors.raised)
            .border(
                width = 1.dp,
                color = if (isCurrent) {
                    colors.accent.copy(alpha = 0.28f)
                } else {
                    colors.hairline.copy(alpha = 0.6f)
                },
                shape = rowShape
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(24.dp)
                .clip(CircleShape)
                .background(if (isCurrent) colors.accentText else Color.Transparent)
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    when {
                        isCurrent -> colors.accent.copy(alpha = 0.16f)
                        entity.isVideo -> colors.tile
                        else -> colors.accentSoft
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (entity.isVideo) Icons.Filled.Movie else Icons.Filled.MusicNote,
                contentDescription = null,
                tint = when {
                    isCurrent -> colors.accentText
                    entity.isVideo -> colors.gold
                    else -> colors.accentText
                },
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entity.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) colors.accentText else colors.ink,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    val subPrefix = entity.artist.ifBlank { entity.path }
                    if (subPrefix.isNotEmpty()) {
                        append(subPrefix)
                        append(" · ")
                    }
                    append(if (entity.isVideo) "视频" else "音频")
                    if (entity.durationMs > 0) {
                        append(" · ")
                        append(formatDuration(entity.durationMs))
                    }
                    if (entity.sizeBytes > 0) {
                        append(" · ")
                        append(formatSize(entity.sizeBytes))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                maxLines = 1
            )
        }
        if (selectionMode) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggleSelect() },
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.accent,
                    checkmarkColor = colors.onAccent,
                    uncheckedColor = colors.muted
                )
            )
        } else if (isCurrent) {
            if (isPlaying) {
                PlayingBars(color = colors.accentText)
            } else {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "已暂停",
                    tint = colors.accentText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
    }
}

@Composable
private fun PlayingBars(color: Color) {
    val transition = rememberInfiniteTransition(label = "playing")
    val durations = listOf(420, 300, 520)
    Row(
        modifier = Modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        durations.forEachIndexed { index, duration ->
            val height by transition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = duration + index * 60, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar$index"
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(height)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

/** 歌名 / 文件名 / 歌手 / 专辑匹配：忽略大小写与首尾空格，支持空格分隔多个关键词。 */
private fun MediaEntity.matchesMediaQuery(query: String): Boolean {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return true
    val haystack = listOf(title, name, artist, album)
        .joinToString("\n")
        .lowercase()
    return tokens.all { token -> token in haystack }
}

@Composable
private fun MediaSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    resultCount: Int,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(colors.tile)
            .border(0.5.dp, colors.hairline, CircleShape)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accentText),
            modifier = Modifier.weight(1f),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "搜索歌名、歌手、专辑或文件名",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            }
        )
        if (query.isNotEmpty()) {
            Text(
                text = "$resultCount 项",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "清空搜索",
                    tint = colors.muted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyMediaSearchResult(query: String, onClear: () -> Unit) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "没有找到匹配「$query」的内容",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "试试歌名、歌手、专辑或文件名里的关键词",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted
        )
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onClear) {
            Text("清空搜索", color = colors.accentText)
        }
    }
}

@Composable
private fun EmptyLibrary(onAdd: () -> Unit, hasFolders: Boolean) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.FolderOpen,
                contentDescription = null,
                tint = colors.accentText,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (hasFolders) "这个分类下还没有内容" else "还没有添加媒体",
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "选择手机里的文件夹，只读取 MP3、WAV 和 MP4\n文件不会离开这台设备",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            lineHeight = 20.sp
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onAdd,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            )
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("选择文件夹")
        }
    }
}

@Composable
private fun MiniPlayer(
    state: PlayerUiState,
    cover: android.graphics.Bitmap?,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val progress = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    Surface(
        color = colors.raised.copy(alpha = 0.86f),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, colors.hairline.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (cover != null) {
                    Image(
                        bitmap = cover.asImageBitmap(),
                        contentDescription = "专辑封面",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    VinylArtwork(Modifier.fillMaxSize())
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = state.title.ifBlank { "未在播放" },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(state.subtitle)
                        if (state.hasVideo) {
                            append(if (state.videoMode) " · 视频" else " · 音频模式")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 1
                )
                Spacer(Modifier.height(7.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(CircleShape),
                    color = colors.accentText,
                    trackColor = colors.tile
                )
            }
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
            ) {
                AnimatedContent(
                    targetState = state.isPlaying,
                    transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(100)) },
                    label = "miniPlayState"
                ) { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "播放/暂停",
                        tint = colors.onAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            IconButton(onClick = onNext) {
                Icon(
                    Icons.Filled.SkipNext,
                    contentDescription = "下一首",
                    tint = colors.accentText,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderSheet(
    folders: List<FolderEntity>,
    onDismiss: () -> Unit,
    onAddFolder: () -> Unit,
    onRemove: (FolderEntity) -> Unit,
    onRescan: (FolderEntity) -> Unit
) {
    val colors = AppTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.raised,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.hairline) }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = "已授权文件夹",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Text(
                text = "只读取你选择的文件夹，随时可以移除",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(10.dp))

            if (folders.isEmpty()) {
                Text(
                    text = "还没有文件夹",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }

            folders.forEach { folder ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = colors.accentText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = folder.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(onClick = { onRescan(folder) }) {
                        Text("刷新", color = colors.accentText)
                    }
                    TextButton(onClick = { onRemove(folder) }) {
                        Text("移除", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onAddFolder,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("添加文件夹")
            }
        }
    }
}
