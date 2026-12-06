package com.li.localplayer.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.li.localplayer.data.AppDatabase
import com.li.localplayer.data.FolderEntity
import com.li.localplayer.data.MediaEntity
import com.li.localplayer.data.MediaRepository
import com.li.localplayer.data.PlaylistTrackEntity
import com.li.localplayer.data.PlaylistWithCount
import com.li.localplayer.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QueueItem(
    val index: Int,
    val title: String,
    val subtitle: String,
    val mediaId: String
)

enum class PlayNextResult { Added, AlreadyPresent, Failed }

/** 当前曲目在播放页展示的标签：演唱者 / 专辑 / 发行年代。 */
data class TrackDetails(
    val artist: String = "",
    val album: String = "",
    val year: String = ""
)

enum class SleepMode { Off, Countdown, EndOfTrack }

/** 播放循环方式：顺序 / 单曲 / 随机。 */
enum class LoopMode(val label: String) {
    All("顺序播放"),
    One("单曲循环"),
    Shuffle("随机播放")
}

data class SleepUiState(
    val mode: SleepMode = SleepMode.Off,
    val remainingMs: Long = 0L,
    val minutes: Int = 0
)

/** 播放页背景样式。 */
enum class PlayerBackground(val label: String) {
    Plain("默认"),
    Notes("音乐符号水印"),
    Custom("自定义图片")
}

/** 背景设置：透明度越大越淡，自定义图片存在应用私有目录。 */
data class BackgroundUiState(
    val mode: PlayerBackground = PlayerBackground.Plain,
    val transparency: Int = 88,
    val custom: Bitmap? = null,
    val customPath: String? = null
)

data class PlayerUiState(
    val hasItem: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val mediaId: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val hasVideo: Boolean = false,
    val videoMode: Boolean = false,
    val speed: Float = 1f,
    val loopMode: LoopMode = LoopMode.All,
    val currentIndex: Int = 0,
    val queue: List<QueueItem> = emptyList()
)

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private val database = AppDatabase.get(app)
    private val repository = MediaRepository(
        app,
        database.folderDao(),
        database.mediaDao(),
        database.playlistDao()
    )

    val folders: StateFlow<List<FolderEntity>> = repository.observeFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val media: StateFlow<List<MediaEntity>> = repository.observeMedia()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistWithCount>> = repository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning

    private val loopPrefs = getApplication<Application>()
        .getSharedPreferences("player_prefs", android.content.Context.MODE_PRIVATE)
    private var loopMode: LoopMode = LoopMode.entries
        .firstOrNull { it.name == loopPrefs.getString("loop_mode", null) }
        ?: LoopMode.All

    private val _playerState = MutableStateFlow(PlayerUiState(loopMode = loopMode))
    val playerState: StateFlow<PlayerUiState> = _playerState

    private val artworkRepository = com.li.localplayer.data.ArtworkRepository(app)
    private val _cover = MutableStateFlow(CoverUiState())
    val cover: StateFlow<CoverUiState> = _cover

    private val _details = MutableStateFlow(TrackDetails())
    val details: StateFlow<TrackDetails> = _details

    private val _background = MutableStateFlow(loadBackgroundState())
    val background: StateFlow<BackgroundUiState> = _background

    private val _sleep = MutableStateFlow(SleepUiState())
    val sleep: StateFlow<SleepUiState> = _sleep

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var ticker: Job? = null
    private var sleepJob: Job? = null
    private var sleepEndAt = 0L

    /** 用户是否希望看到视频画面；默认纯音频。 */
    private var videoModePreferred = false

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                pauseIfEndOfTrackTimer()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                pauseIfEndOfTrackTimer()
            }
        }
    }

    init {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val connected = runCatching { future.get() }.getOrNull()
            if (connected != null) {
                controller = connected
                connected.addListener(playerListener)
                connected.trackSelectionParameters = connected.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !videoModePreferred)
                    .build()
                applyLoopMode(connected)
                syncState()
                startTicker()
            }
        }, ContextCompat.getMainExecutor(context))

        // 冷启动时恢复自定义背景图。
        val backgroundPath = _background.value.customPath
        if (_background.value.mode == PlayerBackground.Custom && backgroundPath != null) {
            viewModelScope.launch(Dispatchers.IO) {
                val bitmap = decodeBackgroundFile(java.io.File(backgroundPath))
                if (bitmap != null) _background.update { it.copy(custom = bitmap) }
            }
        }
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive) {
                val c = controller
                if (c != null && c.isPlaying) {
                    _playerState.update { it.copy(positionMs = c.currentPosition) }
                }
                delay(400)
            }
        }
    }

    private fun syncState() {
        val c = controller ?: return
        val item = if (c.currentMediaItemIndex in 0 until c.mediaItemCount) c.currentMediaItem else null
        val hasVideo = c.currentTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO }
        val queue = buildList {
            for (index in 0 until c.mediaItemCount) {
                val mediaItem = c.getMediaItemAt(index)
                add(
                    QueueItem(
                        index = index,
                        title = mediaItem.mediaMetadata.title?.toString().orEmpty(),
                        subtitle = mediaItem.mediaMetadata.artist?.toString().orEmpty(),
                        mediaId = mediaItem.mediaId
                    )
                )
            }
        }

        _playerState.value = PlayerUiState(
            hasItem = item != null,
            title = item?.mediaMetadata?.title?.toString().orEmpty(),
            subtitle = item?.mediaMetadata?.artist?.toString().orEmpty(),
            mediaId = item?.mediaId.orEmpty(),
            isPlaying = c.isPlaying,
            isBuffering = c.playbackState == Player.STATE_BUFFERING,
            positionMs = c.currentPosition,
            durationMs = c.duration.coerceAtLeast(0L),
            hasVideo = hasVideo,
            videoMode = videoModePreferred,
            speed = c.playbackParameters.speed,
            loopMode = loopMode,
            currentIndex = c.currentMediaItemIndex,
            queue = queue
        )
        refreshCover(item?.mediaId.orEmpty())
        refreshDetails(item?.mediaId.orEmpty())
    }

    /** 封面状态：None 未加载，Ready 已显示，Missing 无内嵌封面（显示获取按钮），Fetching 获取中，NotFound 获取失败。 */
    enum class CoverStatus { None, Ready, Missing, Fetching, NotFound }

    data class CoverUiState(
        val bitmap: android.graphics.Bitmap? = null,
        val status: CoverStatus = CoverStatus.None
    )

    private var coverUri: String? = null
    private var coverJob: Job? = null
    private var fetchJob: Job? = null
    private var detailsUri: String? = null
    private var detailsJob: Job? = null

    private fun refreshCover(uri: String) {
        if (uri == coverUri) return
        coverUri = uri
        coverJob?.cancel()
        fetchJob?.cancel()
        if (uri.isBlank()) {
            _cover.value = CoverUiState()
            return
        }
        _cover.value = CoverUiState()
        coverJob = viewModelScope.launch {
            val bytes = artworkRepository.localArtwork(uri)
            val bitmap = bytes?.let { artworkRepository.decode(it) }
            _cover.value = CoverUiState(
                bitmap = bitmap,
                status = if (bitmap != null) CoverStatus.Ready else CoverStatus.Missing
            )
        }
    }

    /** 切歌时重新读取演唱者 / 专辑 / 年代；同一首歌不重复读取。 */
    private fun refreshDetails(uri: String) {
        if (uri == detailsUri) return
        detailsUri = uri
        detailsJob?.cancel()
        if (uri.isBlank()) {
            _details.value = TrackDetails()
            return
        }
        detailsJob = viewModelScope.launch {
            val tags = artworkRepository.readTags(uri)
            _details.value = TrackDetails(
                artist = tags.artist,
                album = tags.album,
                year = tags.year
            )
        }
    }

    /** 由用户手动触发：先搜专辑封面，失败再搜歌手图片。 */
    fun fetchCover() {
        val uri = coverUri
        val title = _playerState.value.title
        if (uri.isNullOrBlank() || title.isBlank()) return
        if (_cover.value.status == CoverStatus.Fetching) return
        _cover.value = _cover.value.copy(status = CoverStatus.Fetching)
        fetchJob = viewModelScope.launch {
            val bytes = artworkRepository.remoteArtwork(title)
            val bitmap = bytes?.let { artworkRepository.decode(it) }
            if (bytes != null && bitmap != null) {
                artworkRepository.cacheRemote(uri, bytes)
                _cover.value = CoverUiState(bitmap = bitmap, status = CoverStatus.Ready)
            } else {
                _cover.value = _cover.value.copy(status = CoverStatus.NotFound)
            }
        }
    }

    fun mediaController(): MediaController? = controller

    // ===== 播放页背景设置 =====

    private fun loadBackgroundState(): BackgroundUiState {
        val mode = PlayerBackground.entries
            .firstOrNull { it.name == loopPrefs.getString("bg_mode", null) }
            ?: PlayerBackground.Plain
        val transparency = loopPrefs.getInt(
            transparencyKey(mode),
            defaultTransparency(mode)
        )
        return BackgroundUiState(
            mode = mode,
            transparency = transparency,
            customPath = loopPrefs.getString("bg_custom_path", null)
        )
    }

    private fun transparencyKey(mode: PlayerBackground): String =
        if (mode == PlayerBackground.Custom) "bg_custom_transparency" else "bg_notes_transparency"

    private fun defaultTransparency(mode: PlayerBackground): Int =
        if (mode == PlayerBackground.Custom) 55 else 88

    fun setBackgroundMode(mode: PlayerBackground) {
        loopPrefs.edit().putString("bg_mode", mode.name).apply()
        val transparency = loopPrefs.getInt(transparencyKey(mode), defaultTransparency(mode))
        _background.update { it.copy(mode = mode, transparency = transparency) }
    }

    /** 透明度取值 20–97，数值越大越淡。 */
    fun setBackgroundTransparency(value: Int) {
        val clamped = value.coerceIn(20, 97)
        val mode = _background.value.mode
        loopPrefs.edit().putInt(transparencyKey(mode), clamped).apply()
        _background.update { it.copy(transparency = clamped) }
    }

    /** 把选中的图片复制到私有目录，之后离线也能使用。 */
    fun setCustomBackground(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val file = java.io.File(context.filesDir, "player_background.img")
            val copied = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                } != null
            }.getOrDefault(false)
            if (!copied) return@launch
            val bitmap = withContext(Dispatchers.IO) { decodeBackgroundFile(file) }
            if (bitmap == null) return@launch
            loopPrefs.edit()
                .putString("bg_mode", PlayerBackground.Custom.name)
                .putString("bg_custom_path", file.absolutePath)
                .apply()
            val transparency = loopPrefs.getInt(
                transparencyKey(PlayerBackground.Custom),
                defaultTransparency(PlayerBackground.Custom)
            )
            _background.value = BackgroundUiState(
                mode = PlayerBackground.Custom,
                transparency = transparency,
                custom = bitmap,
                customPath = file.absolutePath
            )
        }
    }

    fun removeCustomBackground() {
        _background.value.customPath?.let { path ->
            runCatching { java.io.File(path).delete() }
        }
        loopPrefs.edit()
            .remove("bg_custom_path")
            .putString("bg_mode", PlayerBackground.Notes.name)
            .apply()
        _background.value = BackgroundUiState(
            mode = PlayerBackground.Notes,
            transparency = loopPrefs.getInt(
                transparencyKey(PlayerBackground.Notes),
                defaultTransparency(PlayerBackground.Notes)
            )
        )
    }

    /** 大图按 1440px 上限采样，避免占用过多内存。 */
    private fun decodeBackgroundFile(file: java.io.File): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > 1440 || bounds.outHeight / sample > 1440) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }

    private fun applyLoopMode(player: Player) {
        player.repeatMode = if (loopMode == LoopMode.One) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_ALL
        }
        player.shuffleModeEnabled = loopMode == LoopMode.Shuffle
    }

    /** 顺序 → 单曲 → 随机 循环切换。 */
    fun cycleLoopMode() {
        loopMode = when (loopMode) {
            LoopMode.All -> LoopMode.One
            LoopMode.One -> LoopMode.Shuffle
            LoopMode.Shuffle -> LoopMode.All
        }
        loopPrefs.edit().putString("loop_mode", loopMode.name).apply()
        controller?.let { applyLoopMode(it) }
        _playerState.update { it.copy(loopMode = loopMode) }
    }

    fun play(item: MediaEntity) {
        val c = controller ?: return
        c.setMediaItems(listOf(item.toMediaItem()), 0, 0L)
        c.trackSelectionParameters = c.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !videoModePreferred)
            .build()
        c.prepare()
        c.play()
    }

    fun createPlaylist(name: String, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            onDone(repository.createPlaylist(name))
        }
    }

    fun createPlaylistWithTracks(name: String, uris: List<String>, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            onDone(repository.addToPlaylist(id, uris))
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun addToPlaylist(playlistId: Long, uris: List<String>, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            onDone(repository.addToPlaylist(playlistId, uris))
        }
    }

    fun removeFromPlaylist(playlistId: Long, uri: String) {
        viewModelScope.launch { repository.removeFromPlaylist(playlistId, uri) }
    }

    fun reorderPlaylist(playlistId: Long, orderedUris: List<String>) {
        viewModelScope.launch { repository.reorderPlaylist(playlistId, orderedUris) }
    }

    fun playlistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>> =
        repository.observePlaylistTracks(playlistId)

    /** 播放整个歌单，从第 startIndex 首开始。 */
    fun playPlaylist(playlistId: Long, startIndex: Int = 0) {
        viewModelScope.launch {
            val items = repository.playlistMedia(playlistId)
            if (items.isEmpty()) return@launch
            val c = controller ?: return@launch
            val index = startIndex.coerceIn(0, items.size - 1)
            c.setMediaItems(items.map { it.toMediaItem() }, index, 0L)
            c.trackSelectionParameters = c.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !videoModePreferred)
                .build()
            c.prepare()
            c.play()
        }
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    /**
     * 把某个文件插到当前曲目之后，播完当前文件立刻播它。
     * 队列里已有同一文件时不重复添加；当前没有内容则直接开始播放。
     */
    fun playNext(item: MediaEntity): PlayNextResult {
        val c = controller ?: return PlayNextResult.Failed
        if (c.mediaItemCount == 0) {
            c.setMediaItems(listOf(item.toMediaItem()), 0, 0L)
            c.trackSelectionParameters = c.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !videoModePreferred)
                .build()
            c.prepare()
            c.play()
            return PlayNextResult.Added
        }
        for (index in 0 until c.mediaItemCount) {
            if (c.getMediaItemAt(index).mediaId == item.uri) {
                return PlayNextResult.AlreadyPresent
            }
        }
        val insertIndex = (c.currentMediaItemIndex + 1).coerceIn(0, c.mediaItemCount)
        c.addMediaItem(insertIndex, item.toMediaItem())
        return PlayNextResult.Added
    }

    /**
     * 从播放队列中移除某个文件（不会移除正在播放的那一首）。
     * 返回是否真的移除了内容，用于界面决定是否给出震动反馈。
     */
    fun removeFromQueue(item: MediaEntity): Boolean {
        val c = controller ?: return false
        var removed = false
        var index = c.mediaItemCount - 1
        while (index >= 0) {
            if (index != c.currentMediaItemIndex && c.getMediaItemAt(index).mediaId == item.uri) {
                c.removeMediaItem(index)
                removed = true
            }
            index--
        }
        return removed
    }

    /** 批量加入播放列表：队列为空时直接开始播放，否则追加到末尾并跳过已存在的。 */
    fun addToQueue(items: List<MediaEntity>): Int {
        val c = controller ?: return 0
        if (items.isEmpty()) return 0
        if (c.mediaItemCount == 0) {
            c.setMediaItems(items.map { it.toMediaItem() }, 0, 0L)
            c.trackSelectionParameters = c.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !videoModePreferred)
                .build()
            c.prepare()
            c.play()
            return items.size
        }
        val existing = mutableSetOf<String>()
        for (index in 0 until c.mediaItemCount) {
            existing += c.getMediaItemAt(index).mediaId
        }
        var added = 0
        for (item in items) {
            if (item.uri !in existing) {
                c.addMediaItem(item.toMediaItem())
                existing += item.uri
                added++
            }
        }
        return added
    }

    /** 从手机永久删除文件，成功后同步从播放队列移除；正在播放的文件会停止播放。 */
    fun deleteMedia(uris: List<String>, onResult: (Int) -> Unit) {
        if (uris.isEmpty()) {
            onResult(0)
            return
        }
        viewModelScope.launch {
            val deleted = repository.deleteMedia(uris)
            removeFromQueueByUris(deleted)
            onResult(deleted.size)
        }
    }

    private fun removeFromQueueByUris(uris: Set<String>) {
        val c = controller ?: return
        if (uris.isEmpty() || c.mediaItemCount == 0) return
        val currentId = c.currentMediaItem?.mediaId
        if (currentId != null && currentId in uris) {
            c.stop()
            c.clearMediaItems()
            return
        }
        for (index in c.mediaItemCount - 1 downTo 0) {
            if (c.getMediaItemAt(index).mediaId in uris) {
                c.removeMediaItem(index)
            }
        }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    fun seekToFraction(fraction: Float) {
        val c = controller ?: return
        val duration = c.duration
        if (duration > 0L) {
            c.seekTo((duration * fraction.coerceIn(0f, 1f)).toLong())
        }
    }

    fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        val upperBound = if (c.duration > 0L) c.duration else Long.MAX_VALUE
        c.seekTo((c.currentPosition + deltaMs).coerceIn(0L, upperBound))
    }

    fun cycleSpeed() {
        val c = controller ?: return
        val options = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
        val current = c.playbackParameters.speed
        val index = options.indexOfFirst { it == current }
        c.setPlaybackSpeed(options[(index + 1) % options.size])
    }

    /** 切换「仅音频 / 视频画面」，不影响播放进度。 */
    fun setVideoMode(enabled: Boolean) {
        videoModePreferred = enabled
        val c = controller ?: return
        c.trackSelectionParameters = c.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !enabled)
            .build()
        if (!enabled) c.clearVideoSurface()
        _playerState.update { it.copy(videoMode = enabled) }
    }

    fun skipToQueueItem(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            c.seekTo(index, 0L)
            c.play()
        }
    }

    /** 定时入睡：到点后自动暂停播放。 */
    fun setSleepMinutes(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _sleep.value = SleepUiState()
            return
        }
        sleepEndAt = SystemClock.elapsedRealtime() + minutes * 60_000L
        _sleep.value = SleepUiState(
            mode = SleepMode.Countdown,
            remainingMs = minutes * 60_000L,
            minutes = minutes
        )
        sleepJob = viewModelScope.launch {
            while (isActive) {
                val remaining = sleepEndAt - SystemClock.elapsedRealtime()
                if (remaining <= 0L) {
                    controller?.pause()
                    _sleep.value = SleepUiState()
                    break
                }
                _sleep.update { it.copy(remainingMs = remaining) }
                delay(500L)
            }
        }
    }

    /** 当前文件播完后暂停。 */
    fun setSleepEndOfTrack() {
        sleepJob?.cancel()
        _sleep.value = SleepUiState(mode = SleepMode.EndOfTrack)
    }

    fun clearSleepTimer() {
        sleepJob?.cancel()
        _sleep.value = SleepUiState()
    }

    private fun pauseIfEndOfTrackTimer() {
        if (_sleep.value.mode == SleepMode.EndOfTrack) {
            controller?.pause()
            _sleep.value = SleepUiState()
        }
    }

    fun addFolder(uri: Uri) {
        viewModelScope.launch {
            _scanning.value = true
            runCatching { repository.addFolder(uri) }
            _scanning.value = false
        }
    }

    fun removeFolder(folder: FolderEntity) {
        viewModelScope.launch { repository.removeFolder(folder) }
    }

    override fun onCleared() {
        ticker?.cancel()
        sleepJob?.cancel()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        controllerFuture = null
        super.onCleared()
    }

    private fun MediaEntity.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(uri)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(folderName)
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .build()
            )
            .build()
}
