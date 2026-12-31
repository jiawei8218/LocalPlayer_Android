package com.li.localplayer.ui

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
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
import com.li.localplayer.data.AmbientLibrary
import com.li.localplayer.data.AmbientTrack
import com.li.localplayer.data.AppDatabase
import com.li.localplayer.data.CustomSound
import com.li.localplayer.data.FocusSource
import com.li.localplayer.data.FolderEntity
import com.li.localplayer.data.Lyrics
import com.li.localplayer.data.LyricsRepository
import com.li.localplayer.data.MediaEntity
import com.li.localplayer.data.MeditationLesson
import com.li.localplayer.data.MeditationProgram
import com.li.localplayer.data.MediaRepository
import com.li.localplayer.data.PlaylistTrackEntity
import com.li.localplayer.data.PlaylistWithCount
import com.li.localplayer.data.WhiteNoiseRepository
import com.li.localplayer.data.WhiteNoiseSound
import com.li.localplayer.playback.PlaybackService
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.li.localplayer.data.parseTitleAndArtist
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
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

private const val KEY_SAVED_QUEUE = "saved_queue_v1"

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

/** 播放页主视觉：专辑封面 / 滚动歌词 / 磁带机。 */
enum class PlayerDisplayMode(val label: String) {
    Artwork("封面"),
    Lyrics("歌词"),
    Cassette("磁带")
}

/** 歌词状态：Idle 未获取，Loading 搜索中，Ready 已就绪，NotFound 未找到。 */
enum class LyricsStatus { Idle, Loading, Ready, NotFound }

data class LyricsUiState(
    val status: LyricsStatus = LyricsStatus.Idle,
    val lyrics: Lyrics? = null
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

/** 专注模式状态：当前声音来源、生成中标记、倒计时、音量与已导入的自定义声音。 */
data class FocusUiState(
    val sourceId: String = FocusSource.NOISE + WhiteNoiseSound.RAIN.key,
    val customSounds: List<CustomSound> = emptyList(),
    val preparing: Boolean = false,
    val remainingMs: Long = 0L,
    val durationMin: Int = 30,
    val volume: Float = 0.7f,
    val running: Boolean = false
)

/** 正在进行的引导练习：进度、当前提示语与背景音。 */
data class GuideSessionUi(
    val lessonId: String,
    val title: String,
    val totalMs: Long,
    val remainingMs: Long,
    val running: Boolean,
    val cueText: String,
    val finished: Boolean = false
) {
    val progress: Float
        get() = if (totalMs <= 0L) 0f else (1f - remainingMs.toFloat() / totalMs).coerceIn(0f, 1f)
}

/** 冥想模式状态：打卡进度、累计时长、自由聆听与当前引导练习。 */
data class MeditationUiState(
    val completed: Set<String> = emptySet(),
    val checkinDates: List<String> = emptyList(),
    val totalMinutes: Int = 0,
    val ambientKey: String = AmbientLibrary.default.key,
    val volume: Float = 0.5f,
    val session: GuideSessionUi? = null,
    val celebration: String? = null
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
    val speedOnlyCurrent: Boolean = false,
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
        .getSharedPreferences(PlaybackService.PREFS_NAME, android.content.Context.MODE_PRIVATE)
    private var loopMode: LoopMode = LoopMode.entries
        .firstOrNull { it.name == loopPrefs.getString("loop_mode", null) }
        ?: LoopMode.All
    private var speedOnlyCurrent: Boolean =
        loopPrefs.getBoolean("speed_only_current", false)
    private var lastSyncedMediaId: String = ""

    private val _playerState = MutableStateFlow(
        PlayerUiState(loopMode = loopMode, speedOnlyCurrent = speedOnlyCurrent)
    )
    val playerState: StateFlow<PlayerUiState> = _playerState

    private val artworkRepository = com.li.localplayer.data.ArtworkRepository(app)
    private val _cover = MutableStateFlow(CoverUiState())
    val cover: StateFlow<CoverUiState> = _cover

    private val _details = MutableStateFlow(TrackDetails())
    val details: StateFlow<TrackDetails> = _details

    private val lyricsRepository = LyricsRepository(app)
    private val _lyrics = MutableStateFlow(LyricsUiState())
    val lyrics: StateFlow<LyricsUiState> = _lyrics

    /** 播放页主视觉模式，记住上次的选择。 */
    private val _displayMode = MutableStateFlow(
        PlayerDisplayMode.entries
            .firstOrNull { it.name == loopPrefs.getString("display_mode", null) }
            ?: PlayerDisplayMode.Artwork
    )
    val displayMode: StateFlow<PlayerDisplayMode> = _displayMode

    private val _background = MutableStateFlow(loadBackgroundState())
    val background: StateFlow<BackgroundUiState> = _background

    private val _sleep = MutableStateFlow(SleepUiState())
    val sleep: StateFlow<SleepUiState> = _sleep

    private val noiseRepository = WhiteNoiseRepository(app)
    private val _focus = MutableStateFlow(loadFocusState())
    val focus: StateFlow<FocusUiState> = _focus

    private val _meditation = MutableStateFlow(loadMeditationState())
    val meditation: StateFlow<MeditationUiState> = _meditation

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var ticker: Job? = null
    private var sleepJob: Job? = null
    private var sleepEndAt = 0L
    private var focusJob: Job? = null
    private var focusEndAt = 0L
    private var guideJob: Job? = null
    private var guideLastTick = 0L
    private var lastQueuePersistAt = 0L
    private var queueRestoreRequested = false
    private val queuePersistLock = Any()

    /** 用户是否希望看到视频画面；默认纯音频。 */
    private var videoModePreferred = false

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncState()
            if (events.contains(Player.EVENT_TIMELINE_CHANGED) ||
                events.contains(Player.EVENT_POSITION_DISCONTINUITY) ||
                events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED)
            ) {
                persistQueue(player)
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
                restoreSavedQueue(connected)
                syncState()
                startTicker()
            }
        }, ContextCompat.getMainExecutor(context))
        restoreSleepTimer()
        restoreFocusTimer()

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
                if (_sleep.value.mode == SleepMode.EndOfTrack &&
                    loopPrefs.getString(PlaybackService.KEY_SLEEP_MODE, null) != SleepMode.EndOfTrack.name
                ) {
                    _sleep.value = SleepUiState()
                }
                // 播放中每 2 秒落盘一次队列与进度，进程被强杀时最多损失 2 秒进度。
                val now = SystemClock.elapsedRealtime()
                if (c != null && now - lastQueuePersistAt >= 2_000L) {
                    lastQueuePersistAt = now
                    persistQueue(c)
                }
                delay(150)
            }
        }
    }

    private fun syncState() {
        val c = controller ?: return
        val item = if (c.currentMediaItemIndex in 0 until c.mediaItemCount) c.currentMediaItem else null
        val mediaId = item?.mediaId.orEmpty()
        // 开了「只应用到当前节目」时，切歌后自动把倍速恢复为 1.0x。
        if (mediaId != lastSyncedMediaId) {
            val previous = lastSyncedMediaId
            lastSyncedMediaId = mediaId
            if (previous.isNotBlank() && mediaId.isNotBlank() &&
                speedOnlyCurrent && c.playbackParameters.speed != 1f
            ) {
                c.setPlaybackSpeed(1f)
            }
        }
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
            speedOnlyCurrent = speedOnlyCurrent,
            loopMode = loopMode,
            currentIndex = c.currentMediaItemIndex,
            queue = queue
        )
        refreshCover(item?.mediaId.orEmpty())
        refreshDetails(item?.mediaId.orEmpty())
        refreshLyrics(item?.mediaId.orEmpty())

        // 外部暂停/恢复专注声音（通知栏、耳机、迷你播放栏）时同步专注计时器。
        val fid = currentFocusSourceId()
        if (fid != null && _focus.value.durationMin > 0 && c.isPlaying != _focus.value.running) {
            if (c.isPlaying) {
                startFocusTimerCountdown(resetToFull = _focus.value.remainingMs <= 0L)
            } else {
                pauseFocusTimer()
            }
        }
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
            if (uri != coverUri) return@launch
            _cover.value = CoverUiState(
                bitmap = bitmap,
                status = if (bitmap != null) CoverStatus.Ready else CoverStatus.Missing
            )
            // 内嵌封面首次落盘后，立刻同步到 MediaItem，通知栏封面不用等切歌才更新。
            if (bytes != null) refreshQueueArtwork(uri)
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
        val forceTitle = parseTitleAndArtist(title, _details.value.artist)
        fetchJob = viewModelScope.launch {
            val entity = repository.findMedia(uri)
            val fallbackArtist = entity?.let { parseTitleAndArtist(it.name, "").second }.orEmpty()
            val bytes = artworkRepository.remoteArtwork(
                forceTitle.first,
                _details.value.artist.ifBlank { fallbackArtist.ifBlank { forceTitle.second } }
            )
            val bitmap = bytes?.let { artworkRepository.decode(it) }
            if (bytes != null && bitmap != null) {
                artworkRepository.cacheRemote(uri, bytes)
                refreshQueueArtwork(uri)
                if (coverUri == uri) {
                    _cover.value = CoverUiState(bitmap = bitmap, status = CoverStatus.Ready)
                }
            } else if (coverUri == uri) {
                _cover.value = _cover.value.copy(status = CoverStatus.NotFound)
            }
        }
    }

    /** 把已落盘的封面 Uri 写回队列中所有对应条目，触发 ExoPlayer 元数据变化以刷新通知栏封面。 */
    private fun refreshQueueArtwork(mediaUri: String) {
        val c = controller ?: return
        val artUri = artworkRepository.cachedArtworkUri(mediaUri) ?: return
        for (index in 0 until c.mediaItemCount) {
            val item = c.getMediaItemAt(index)
            if (item.mediaId == mediaUri && item.mediaMetadata.artworkUri != artUri) {
                val metadata = item.mediaMetadata.buildUpon()
                    .setArtworkUri(artUri)
                    .build()
                c.replaceMediaItem(index, item.buildUpon().setMediaMetadata(metadata).build())
            }
        }
    }

    fun mediaController(): MediaController? = controller

    // ===== 歌词：点一下才联网，优先读本机缓存 =====

    private var lyricsUri: String? = null
    private var lyricsJob: Job? = null

    /** 切歌时只查本机缓存；没有缓存就停在「未获取」，等用户点击再联网。 */
    private fun refreshLyrics(uri: String) {
        if (uri == lyricsUri) return
        lyricsUri = uri
        lyricsJob?.cancel()
        _lyrics.value = LyricsUiState()
        if (uri.isBlank()) return
        lyricsJob = viewModelScope.launch {
            val cached = lyricsRepository.cached(uri)
            if (cached != null) {
                if (lyricsUri == uri) _lyrics.value = LyricsUiState(LyricsStatus.Ready, cached)
                return@launch
            }
            // 离线兜底：查找与音频同目录、同名的 .lrc 文件。
            val treeUri = repository.findMedia(uri)?.treeUri
            val sidecar = lyricsRepository.localSidecar(uri, treeUri)
            if (sidecar != null && lyricsUri == uri) {
                _lyrics.value = LyricsUiState(LyricsStatus.Ready, sidecar)
            }
        }
    }

    /** 由用户手动触发：用歌名与演唱者在线搜索歌词，找到后缓存到本机；已有歌词时强制重搜。 */
    fun fetchLyrics() {
        val uri = lyricsUri
        val snapshot = _playerState.value
        if (uri.isNullOrBlank() || snapshot.title.isBlank()) return
        if (_lyrics.value.status == LyricsStatus.Loading) return
        val force = _lyrics.value.status == LyricsStatus.Ready
        _lyrics.value = LyricsUiState(LyricsStatus.Loading)
        lyricsJob?.cancel()
        val tagArtist = _details.value.artist
        val (cleanTitle, titleArtist) = parseTitleAndArtist(snapshot.title, tagArtist)
        lyricsJob = viewModelScope.launch {
            val fallbackArtist = repository.findMedia(uri)
                ?.let { parseTitleAndArtist(it.name, "").second }.orEmpty()
            val artist = tagArtist.ifBlank { fallbackArtist.ifBlank { titleArtist } }
            val found = lyricsRepository.fetch(uri, cleanTitle, artist, snapshot.durationMs, force = force)
            if (lyricsUri != uri) return@launch
            _lyrics.value = if (found != null) {
                LyricsUiState(LyricsStatus.Ready, found)
            } else {
                LyricsUiState(LyricsStatus.NotFound)
            }
        }
    }

    fun setDisplayMode(mode: PlayerDisplayMode) {
        if (_displayMode.value == mode) return
        loopPrefs.edit().putString("display_mode", mode.name).apply()
        _displayMode.value = mode
    }

    /** 歌词点击某一行后跳转到对应时间点。 */
    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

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
        leaveFocusPlayback()
        abandonGuide()
        c.volume = 1f
        applyLoopMode(c)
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

    /**
     * 播放当前媒体列表（如媒体库筛选结果、某个文件夹）：
     * 整列一次性入队，从 [startIndex] 开始播放，ExoPlayer 会按循环模式自动连播下一首。
     */
    fun playList(items: List<MediaEntity>, startIndex: Int = 0) {
        if (items.isEmpty()) return
        val c = controller ?: return
        leaveFocusPlayback()
        abandonGuide()
        c.volume = 1f
        applyLoopMode(c)
        val index = startIndex.coerceIn(0, items.size - 1)
        c.setMediaItems(items.map { it.toMediaItem() }, index, 0L)
        c.trackSelectionParameters = c.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !videoModePreferred)
            .build()
        c.prepare()
        c.play()
    }

    /** 播放整个歌单，从第 startIndex 首开始。 */
    fun playPlaylist(playlistId: Long, startIndex: Int = 0) {
        viewModelScope.launch {
            val items = repository.playlistMedia(playlistId)
            if (items.isEmpty()) return@launch
            playList(items, startIndex)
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
        if (c.mediaItemCount == 0 || isSpecialLoopMedia(c.currentMediaItem?.mediaId)) {
            leaveFocusPlayback()
            abandonGuide()
            c.volume = 1f
            applyLoopMode(c)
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
        if (c.mediaItemCount == 0 || isSpecialLoopMedia(c.currentMediaItem?.mediaId)) {
            leaveFocusPlayback()
            abandonGuide()
            c.volume = 1f
            applyLoopMode(c)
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

    private fun isSpecialLoopMedia(id: String?): Boolean =
        id != null && (FocusSource.isFocus(id) || AmbientLibrary.fromMediaId(id) != null)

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
        setSpeed(options[(index + 1) % options.size])
    }

    /** 设置播放倍速（0.5x–3.0x），由播放页的倍速刻度尺调用。 */
    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 3.0f)
        controller?.setPlaybackSpeed(clamped)
        _playerState.update { it.copy(speed = clamped) }
    }

    /** 「只应用到当前节目」：开启后切歌自动回到 1.0x。 */
    fun setSpeedOnlyCurrent(enabled: Boolean) {
        speedOnlyCurrent = enabled
        loopPrefs.edit().putBoolean("speed_only_current", enabled).apply()
        _playerState.update { it.copy(speedOnlyCurrent = enabled) }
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

    /** 定时入睡：到点后自动暂停播放；截止时间持久化，由播放服务在后台继续执行。 */
    fun setSleepMinutes(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            clearSleepTimer()
            return
        }
        val durationMs = minutes * 60_000L
        sleepEndAt = System.currentTimeMillis() + durationMs
        loopPrefs.edit()
            .putString(PlaybackService.KEY_SLEEP_MODE, SleepMode.Countdown.name)
            .putLong(PlaybackService.KEY_SLEEP_END_AT, sleepEndAt)
            .apply()
        _sleep.value = SleepUiState(
            mode = SleepMode.Countdown,
            remainingMs = durationMs,
            minutes = minutes
        )
        launchSleepCountdownJob()
    }

    private fun launchSleepCountdownJob() {
        sleepJob?.cancel()
        sleepJob = viewModelScope.launch {
            while (isActive) {
                val remaining = sleepEndAt - System.currentTimeMillis()
                val stillCountdown = loopPrefs.getString(
                    PlaybackService.KEY_SLEEP_MODE,
                    SleepMode.Off.name
                ) == SleepMode.Countdown.name
                if (remaining <= 0L || !stillCountdown) {
                    if (remaining <= 0L) clearSleepTimerPrefOnly()
                    _sleep.value = SleepUiState()
                    break
                }
                _sleep.update { it.copy(remainingMs = remaining) }
                delay(500L)
            }
        }
    }

    private fun restoreSleepTimer() {
        when (loopPrefs.getString(PlaybackService.KEY_SLEEP_MODE, SleepMode.Off.name)) {
            SleepMode.Countdown.name -> {
                val endAt = loopPrefs.getLong(PlaybackService.KEY_SLEEP_END_AT, 0L)
                val remaining = endAt - System.currentTimeMillis()
                if (endAt > 0L && remaining > 0L) {
                    sleepEndAt = endAt
                    _sleep.value = SleepUiState(
                        mode = SleepMode.Countdown,
                        remainingMs = remaining,
                        minutes = ((remaining + 59_999L) / 60_000L).toInt()
                    )
                    launchSleepCountdownJob()
                } else {
                    clearSleepTimer()
                }
            }

            SleepMode.EndOfTrack.name -> {
                _sleep.value = SleepUiState(mode = SleepMode.EndOfTrack)
            }
        }
    }

    /** 当前文件播完后暂停（由播放服务监听曲末并执行）。 */
    fun setSleepEndOfTrack() {
        sleepJob?.cancel()
        loopPrefs.edit()
            .putString(PlaybackService.KEY_SLEEP_MODE, SleepMode.EndOfTrack.name)
            .remove(PlaybackService.KEY_SLEEP_END_AT)
            .apply()
        _sleep.value = SleepUiState(mode = SleepMode.EndOfTrack)
    }

    fun clearSleepTimer() {
        sleepJob?.cancel()
        clearSleepTimerPrefOnly()
        _sleep.value = SleepUiState()
    }

    private fun clearSleepTimerPrefOnly() {
        loopPrefs.edit()
            .remove(PlaybackService.KEY_SLEEP_MODE)
            .remove(PlaybackService.KEY_SLEEP_END_AT)
            .apply()
    }

    // ===== 专注模式：白噪音 / 冥想音乐 / 自定义声音 与专注计时 =====

    private fun loadFocusState(): FocusUiState {
        val stored = loopPrefs.getString("focus_source", null)
            ?: loopPrefs.getString("focus_sound", null)?.let { FocusSource.NOISE + it }
        val volume = loopPrefs.getInt("focus_volume", 70) / 100f
        val duration = loopPrefs.getInt("focus_duration", 30)
        val customs = loadCustomSounds()
        val source = stored?.takeIf { id ->
            when {
                id.startsWith(FocusSource.NOISE) ->
                    WhiteNoiseSound.fromKey(id.removePrefix(FocusSource.NOISE)) != null

                id.startsWith(FocusSource.CUSTOM) ->
                    customs.any { it.uri == id.removePrefix(FocusSource.CUSTOM) }

                else -> false
            }
        } ?: FocusSource.NOISE + WhiteNoiseSound.RAIN.key
        return FocusUiState(
            sourceId = source,
            customSounds = customs,
            durationMin = duration.coerceIn(0, 240),
            volume = volume.coerceIn(0f, 1f)
        )
    }

    private fun loadCustomSounds(): List<CustomSound> {
        val raw = loopPrefs.getString("focus_custom_sounds", null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val uri = item.optString("uri")
                    if (uri.isNotEmpty()) {
                        add(CustomSound(uri, item.optString("name").ifBlank { "自定义声音" }))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCustomSounds(sounds: List<CustomSound>) {
        val array = JSONArray()
        sounds.forEach { sound ->
            array.put(JSONObject().put("uri", sound.uri).put("name", sound.displayName))
        }
        loopPrefs.edit().putString("focus_custom_sounds", array.toString()).apply()
    }

    private fun currentFocusSourceId(): String? {
        val id = controller?.currentMediaItem?.mediaId
        return if (FocusSource.isFocus(id)) id else null
    }

    /** 真正把某个来源交给播放器：单曲循环、固定音量、禁用视频轨。 */
    private fun startFocusSource(mediaId: String, uri: Uri, title: String, artist: String) {
        _focus.update { it.copy(sourceId = mediaId, preparing = true) }
        loopPrefs.edit().putString("focus_source", mediaId).apply()
        viewModelScope.launch {
            val c = controller
            if (c == null) {
                _focus.update { it.copy(preparing = false) }
                return@launch
            }
            c.volume = _focus.value.volume
            c.repeatMode = Player.REPEAT_MODE_ONE
            c.shuffleModeEnabled = false
            c.trackSelectionParameters = c.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                .build()
            c.setMediaItem(
                MediaItem.Builder()
                    .setMediaId(mediaId)
                    .setUri(uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(title)
                            .setArtist(artist)
                            .setIsBrowsable(false)
                            .setIsPlayable(true)
                            .build()
                    )
                    .build()
            )
            c.prepare()
            c.play()
            _focus.update { it.copy(preparing = false) }
            if (_focus.value.durationMin > 0 && !_focus.value.running) {
                startFocusTimerCountdown(resetToFull = _focus.value.remainingMs <= 0L)
            }
        }
    }

    /** 播放某一种白噪音：会替换掉正在播放的音乐（同一时间只播一个声音）。 */
    fun playNoise(sound: WhiteNoiseSound) {
        val mediaId = FocusSource.NOISE + sound.key
        _focus.update { it.copy(sourceId = mediaId, preparing = true) }
        viewModelScope.launch {
            val file = noiseRepository.loopFile(sound)
            if (file == null) {
                _focus.update { it.copy(preparing = false) }
                return@launch
            }
            startFocusSource(mediaId, Uri.fromFile(file), sound.label, "专注白噪音")
        }
    }

    /** 播放用户导入的本地音频。 */
    fun playCustomSound(sound: CustomSound) {
        startFocusSource(sound.sourceId, Uri.parse(sound.uri), sound.displayName, "自定义声音")
    }

    /** 导入本地音频：记住读取权限、按显示名入库。 */
    fun addCustomSound(uri: Uri) {
        val context = getApplication<Application>()
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst() && cursor.columnCount > 0) cursor.getString(0) else null
                }
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "自定义声音"
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val updated = _focus.value.customSounds.filterNot { it.uri == uri.toString() } +
            CustomSound(uri.toString(), name)
        saveCustomSounds(updated)
        _focus.update { it.copy(customSounds = updated) }
    }

    fun removeCustomSound(sound: CustomSound) {
        val updated = _focus.value.customSounds.filterNot { it.uri == sound.uri }
        saveCustomSounds(updated)
        _focus.update { it.copy(customSounds = updated) }
        runCatching {
            getApplication<Application>().contentResolver.releasePersistableUriPermission(
                Uri.parse(sound.uri),
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        // 删掉的正是当前选中的声音时，回退到默认雨声，避免卡片指向一个已不存在的条目。
        val isPlayingThis = currentFocusSourceId() == sound.sourceId
        if (isPlayingThis) controller?.pause()
        if (isPlayingThis || _focus.value.sourceId == sound.sourceId) {
            val fallback = FocusSource.NOISE + WhiteNoiseSound.RAIN.key
            focusJob?.cancel()
            loopPrefs.edit()
                .putString("focus_source", fallback)
                .remove(PlaybackService.KEY_FOCUS_END_AT)
                .apply()
            _focus.update { it.copy(sourceId = fallback, remainingMs = 0L, running = false) }
        }
    }

    /** 专注页的大按钮：在播放/暂停与重新开始上一次声音之间切换。 */
    fun toggleFocusPlayback() {
        val c = controller ?: return
        val sourceId = _focus.value.sourceId
        if (currentFocusSourceId() == sourceId) {
            if (c.isPlaying) {
                c.pause()
                pauseFocusTimer()
            } else {
                c.play()
                if (_focus.value.durationMin > 0) {
                    startFocusTimerCountdown(resetToFull = _focus.value.remainingMs <= 0L)
                }
            }
        } else {
            restoreFocusSource(sourceId)
        }
    }

    private fun restoreFocusSource(sourceId: String) {
        when {
            sourceId.startsWith(FocusSource.NOISE) ->
                WhiteNoiseSound.fromKey(sourceId.removePrefix(FocusSource.NOISE))?.let { playNoise(it) }

            sourceId.startsWith(FocusSource.CUSTOM) -> {
                val uri = sourceId.removePrefix(FocusSource.CUSTOM)
                _focus.value.customSounds.firstOrNull { it.uri == uri }?.let { playCustomSound(it) }
            }
        }
    }

    fun setFocusVolume(value: Float) {
        val volume = value.coerceIn(0f, 1f)
        _focus.update { it.copy(volume = volume) }
        loopPrefs.edit().putInt("focus_volume", (volume * 100).roundToInt()).apply()
        if (currentFocusSourceId() != null) controller?.volume = volume
    }

    /** 设置专注时长（分钟），0 表示不限时；到点后自动暂停当前专注声音。 */
    fun setFocusDuration(minutes: Int) {
        focusJob?.cancel()
        val clamped = minutes.coerceIn(0, 240)
        loopPrefs.edit().putInt("focus_duration", clamped).apply()
        val stillPlaying = currentFocusSourceId() != null && controller?.isPlaying == true
        _focus.update {
            it.copy(
                durationMin = clamped,
                remainingMs = clamped * 60_000L,
                running = false
            )
        }
        if (clamped > 0 && stillPlaying) {
            startFocusTimerCountdown(resetToFull = true)
        } else {
            loopPrefs.edit().remove(PlaybackService.KEY_FOCUS_END_AT).apply()
        }
    }

    private fun startFocusTimerCountdown(resetToFull: Boolean) {
        focusJob?.cancel()
        val dur = _focus.value.durationMin
        if (dur <= 0) {
            loopPrefs.edit().remove(PlaybackService.KEY_FOCUS_END_AT).apply()
            _focus.update { it.copy(remainingMs = 0L, running = false) }
            return
        }
        val base = if (!resetToFull && _focus.value.remainingMs > 0L) {
            _focus.value.remainingMs
        } else {
            dur * 60_000L
        }
        focusEndAt = System.currentTimeMillis() + base
        loopPrefs.edit().putLong(PlaybackService.KEY_FOCUS_END_AT, focusEndAt).apply()
        launchFocusCountdownJob(base)
    }

    private fun launchFocusCountdownJob(base: Long) {
        _focus.update { it.copy(remainingMs = base, running = true) }
        focusJob = viewModelScope.launch {
            while (isActive) {
                val remaining = focusEndAt - System.currentTimeMillis()
                val persistedEnd = loopPrefs.getLong(PlaybackService.KEY_FOCUS_END_AT, 0L)
                if (remaining <= 0L || persistedEnd <= 0L) {
                    loopPrefs.edit().remove(PlaybackService.KEY_FOCUS_END_AT).apply()
                    if (remaining <= 0L && currentFocusSourceId() != null) controller?.pause()
                    _focus.update { it.copy(remainingMs = 0L, running = false) }
                    break
                }
                _focus.update { it.copy(remainingMs = remaining) }
                delay(500L)
            }
        }
    }

    private fun restoreFocusTimer() {
        val endAtWall = loopPrefs.getLong(PlaybackService.KEY_FOCUS_END_AT, 0L)
        if (endAtWall <= 0L) return
        val remaining = endAtWall - System.currentTimeMillis()
        if (remaining > 0L && _focus.value.durationMin > 0) {
            focusEndAt = endAtWall
            launchFocusCountdownJob(remaining)
        } else {
            loopPrefs.edit().remove(PlaybackService.KEY_FOCUS_END_AT).apply()
        }
    }

    private fun pauseFocusTimer() {
        if (!_focus.value.running) return
        focusJob?.cancel()
        val remaining = (focusEndAt - System.currentTimeMillis()).coerceAtLeast(0L)
        loopPrefs.edit().remove(PlaybackService.KEY_FOCUS_END_AT).apply()
        _focus.update { it.copy(running = false, remainingMs = remaining) }
    }

    /** 开始播放音乐时退出专注计时，避免定时器误暂停音乐。 */
    private fun leaveFocusPlayback() {
        focusJob?.cancel()
        loopPrefs.edit().remove(PlaybackService.KEY_FOCUS_END_AT).apply()
        _focus.update { it.copy(remainingMs = 0L, running = false) }
    }

    // ===== 冥想模式：阶段课程、打卡与自由聆听 =====

    private fun loadMeditationState(): MeditationUiState {
        val completed = runCatching {
            val array = JSONArray(loopPrefs.getString("meditation_completed", "[]"))
            buildSet {
                for (index in 0 until array.length()) {
                    val id = array.optString(index)
                    if (id.isNotBlank()) add(id)
                }
            }
        }.getOrDefault(emptySet())
        val dates = runCatching {
            val array = JSONArray(loopPrefs.getString("meditation_dates", "[]"))
            buildList {
                for (index in 0 until array.length()) {
                    val day = array.optString(index)
                    if (day.isNotBlank()) add(day)
                }
            }
        }.getOrDefault(emptyList())
        return MeditationUiState(
            completed = completed,
            checkinDates = dates.sorted(),
            totalMinutes = loopPrefs.getInt("meditation_minutes", 0),
            ambientKey = AmbientLibrary.fromKey(loopPrefs.getString("meditation_ambient", null))?.key
                ?: AmbientLibrary.default.key,
            volume = (loopPrefs.getInt("meditation_volume", 50) / 100f).coerceIn(0f, 1f)
        )
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun stageUnlocked(index: Int, completed: Set<String>): Boolean {
        if (index <= 1) return true
        val previous = MeditationProgram.stages.firstOrNull { it.index == index - 1 } ?: return true
        return previous.lessons.all { it.id in completed }
    }

    /** 记录一次打卡：完成条目、累计练习分钟，并按天记一次打卡日期。 */
    private fun markCompleted(lesson: MeditationLesson, minutes: Int) {
        val current = _meditation.value
        val completed = current.completed + lesson.id
        val dates = (current.checkinDates + todayKey()).distinct().sorted()
        val total = current.totalMinutes + minutes
        loopPrefs.edit()
            .putString("meditation_completed", JSONArray(completed.toList()).toString())
            .putString("meditation_dates", JSONArray(dates).toString())
            .putInt("meditation_minutes", total)
            .apply()
        _meditation.update {
            it.copy(completed = completed, checkinDates = dates, totalMinutes = total)
        }
    }

    /** 解锁下一阶段时给出提示文案，否则返回普通打卡文案。 */
    private fun checkinMessage(
        lesson: MeditationLesson,
        beforeCompleted: Set<String>,
        action: String
    ): String {
        val stage = MeditationProgram.stageOf(lesson.id)
        val next = stage?.let { current ->
            MeditationProgram.stages.firstOrNull { it.index == current.index + 1 }
        }
        val unlockedNow = next != null &&
            !stageUnlocked(next.index, beforeCompleted) &&
            stageUnlocked(next.index, _meditation.value.completed)
        return if (unlockedNow && next != null) {
            "$action · 已解锁「${next.title}」"
        } else {
            "$action · 连续练习保持中"
        }
    }

    private fun startAmbientPlayback(track: AmbientTrack) {
        _meditation.update { it.copy(ambientKey = track.key) }
        loopPrefs.edit().putString("meditation_ambient", track.key).apply()
        viewModelScope.launch {
            val c = controller ?: return@launch
            c.volume = _meditation.value.volume
            c.repeatMode = Player.REPEAT_MODE_ONE
            c.shuffleModeEnabled = false
            c.trackSelectionParameters = c.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                .build()
            c.setMediaItem(
                MediaItem.Builder()
                    .setMediaId(track.mediaId)
                    .setUri(Uri.parse(track.assetUri))
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(track.label)
                            .setArtist("冥想背景音")
                            .setIsBrowsable(false)
                            .setIsPlayable(true)
                            .build()
                    )
                    .build()
            )
            c.prepare()
            c.play()
        }
    }

    /** 自由聆听：选一首氛围音乐循环播放，会结束正在进行的引导练习。 */
    fun playAmbient(track: AmbientTrack) {
        leaveFocusPlayback()
        abandonGuide()
        startAmbientPlayback(track)
    }

    /** 自由聆听区的播放按钮：在同一首曲子上切换播放 / 暂停。 */
    fun toggleAmbient() {
        val c = controller ?: return
        val track = AmbientLibrary.fromKey(_meditation.value.ambientKey) ?: return
        if (c.currentMediaItem?.mediaId == track.mediaId) {
            if (c.isPlaying) c.pause() else c.play()
        } else {
            playAmbient(track)
        }
    }

    fun setMeditationVolume(value: Float) {
        val volume = value.coerceIn(0f, 1f)
        _meditation.update { it.copy(volume = volume) }
        loopPrefs.edit().putInt("meditation_volume", (volume * 100).roundToInt()).apply()
        if (AmbientLibrary.fromMediaId(controller?.currentMediaItem?.mediaId) != null) {
            controller?.volume = volume
        }
    }

    /** 开始一次引导练习；ambientKey 为 null 表示不带背景音。 */
    fun startGuide(lessonId: String, ambientKey: String?) {
        val lesson = MeditationProgram.lesson(lessonId) ?: return
        if (lesson.cues.isEmpty()) return
        leaveFocusPlayback()
        if (ambientKey == null) controller?.pause()
        guideJob?.cancel()
        val totalMs = lesson.minutes * 60_000L
        guideLastTick = SystemClock.elapsedRealtime()
        _meditation.update {
            it.copy(
                session = GuideSessionUi(
                    lessonId = lesson.id,
                    title = lesson.title,
                    totalMs = totalMs,
                    remainingMs = totalMs,
                    running = true,
                    cueText = lesson.cues.first().text
                ),
                celebration = null
            )
        }
        AmbientLibrary.fromKey(ambientKey)?.let { startAmbientPlayback(it) }
        guideJob = viewModelScope.launch {
            while (isActive) {
                val session = _meditation.value.session ?: break
                if (session.lessonId != lesson.id) break
                val now = SystemClock.elapsedRealtime()
                if (!session.running) {
                    guideLastTick = now
                    delay(200L)
                    continue
                }
                val delta = (now - guideLastTick).coerceIn(0L, 1_000L)
                guideLastTick = now
                val remaining = (session.remainingMs - delta).coerceAtLeast(0L)
                if (remaining <= 0L) {
                    finishGuide()
                    break
                }
                val progress = 1f - remaining.toFloat() / totalMs
                val cue = lesson.cues.lastOrNull { it.at <= progress }?.text ?: session.cueText
                _meditation.update {
                    it.copy(session = session.copy(remainingMs = remaining, cueText = cue))
                }
                delay(200L)
            }
        }
    }

    fun toggleGuidePause() {
        val session = _meditation.value.session ?: return
        if (session.finished) return
        if (session.running) {
            val remaining = (
                session.remainingMs -
                    (SystemClock.elapsedRealtime() - guideLastTick).coerceIn(0L, 1_000L)
                ).coerceAtLeast(0L)
            _meditation.update {
                it.copy(session = session.copy(running = false, remainingMs = remaining))
            }
            if (AmbientLibrary.fromMediaId(controller?.currentMediaItem?.mediaId) != null) {
                controller?.pause()
            }
        } else {
            guideLastTick = SystemClock.elapsedRealtime()
            _meditation.update { it.copy(session = session.copy(running = true)) }
            val ambient = AmbientLibrary.fromKey(_meditation.value.ambientKey)
            if (ambient != null && controller?.currentMediaItem?.mediaId == ambient.mediaId) {
                controller?.play()
            }
        }
    }

    /** 提前结束：不计入打卡。 */
    fun abandonGuide() {
        guideJob?.cancel()
        if (AmbientLibrary.fromMediaId(controller?.currentMediaItem?.mediaId) != null) {
            controller?.pause()
        }
        _meditation.update { it.copy(session = null) }
    }

    /** 完整练完一次：计时归零后写入打卡。 */
    private fun finishGuide() {
        val session = _meditation.value.session ?: return
        val lesson = MeditationProgram.lesson(session.lessonId) ?: return
        if (AmbientLibrary.fromMediaId(controller?.currentMediaItem?.mediaId) != null) {
            controller?.pause()
        }
        val before = _meditation.value.completed
        markCompleted(lesson, lesson.minutes)
        val message = checkinMessage(lesson, before, "打卡成功 · 《${lesson.title}》")
        _meditation.update {
            it.copy(
                session = session.copy(
                    remainingMs = 0L,
                    running = false,
                    finished = true,
                    cueText = "练习结束，慢慢睁开眼睛。"
                ),
                celebration = message
            )
        }
    }

    /** 阅读完一段课程内容后打卡。 */
    fun completeReading(lessonId: String) {
        val lesson = MeditationProgram.lesson(lessonId) ?: return
        if (lesson.id in _meditation.value.completed) {
            _meditation.update {
                it.copy(celebration = "这一段已经打过卡了 · 《${lesson.title}》")
            }
            return
        }
        val before = _meditation.value.completed
        markCompleted(lesson, 0)
        val message = checkinMessage(lesson, before, "打卡成功 · 学完《${lesson.title}》")
        _meditation.update { it.copy(celebration = message) }
    }

    fun dismissCelebration() {
        _meditation.update { it.copy(celebration = null) }
    }

    fun addFolder(uri: Uri, onResult: (count: Int, ok: Boolean) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            _scanning.value = true
            val result = runCatching { repository.addFolder(uri) }
            _scanning.value = false
            val value = result.getOrNull()
            onResult(value ?: 0, result.isSuccess)
        }
    }

    fun rescanFolder(folder: FolderEntity, onResult: (count: Int, ok: Boolean) -> Unit = { _, _ -> }) {
        addFolder(Uri.parse(folder.treeUri), onResult)
    }

    fun removeFolder(folder: FolderEntity) {
        viewModelScope.launch {
            val removed = repository.removeFolder(folder)
            removeFromQueueByUris(removed.toSet())
        }
    }

    // ===== 播放队列持久化与恢复 =====

    /** 保存队列 uri、当前位置与进度；白噪音等专注循环不写入，避免覆盖音乐列表。 */
    private fun persistQueue(player: Player, blocking: Boolean = false) {
        val count = player.mediaItemCount
        if (count > 0 && isSpecialLoopMedia(player.currentMediaItem?.mediaId)) return
        val json = if (count == 0) {
            null
        } else {
            val uris = JSONArray()
            for (i in 0 until count) uris.put(player.getMediaItemAt(i).mediaId)
            JSONObject()
                .put("index", player.currentMediaItemIndex)
                .put("pos", player.currentPosition.coerceAtLeast(0L))
                .put("items", uris)
                .toString()
        }
        if (blocking) {
            synchronized(queuePersistLock) {
                val editor = loopPrefs.edit()
                if (json != null) editor.putString(KEY_SAVED_QUEUE, json) else editor.remove(KEY_SAVED_QUEUE)
                editor.commit()
            }
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                synchronized(queuePersistLock) {
                    val editor = loopPrefs.edit()
                    if (json != null) editor.putString(KEY_SAVED_QUEUE, json) else editor.remove(KEY_SAVED_QUEUE)
                    editor.commit()
                }
            }
        }
    }

    /** 冷启动连接到播放器时恢复上次队列：剔除已删除文件，暂停在原位置不自动播放。 */
    private fun restoreSavedQueue(connected: MediaController) {
        if (queueRestoreRequested || connected.mediaItemCount > 0) return
        queueRestoreRequested = true
        val raw = loopPrefs.getString(KEY_SAVED_QUEUE, null) ?: return
        viewModelScope.launch {
            val restored = withContext(Dispatchers.IO) {
                runCatching {
                    val obj = JSONObject(raw)
                    val arr = obj.optJSONArray("items") ?: JSONArray()
                    val uris = buildList {
                        for (i in 0 until arr.length()) add(arr.getString(i))
                    }
                    if (uris.isEmpty()) return@runCatching null
                    val byUri = repository.mediaByUris(uris).associateBy { it.uri }
                    val ordered = uris.mapNotNull { byUri[it] }
                    if (ordered.isEmpty()) return@runCatching null
                    val rawIndex = obj.optInt("index", 0).coerceIn(0, uris.lastIndex)
                    val currentUri = uris.getOrNull(rawIndex)
                    val targetIndex = ordered.indexOfFirst { it.uri == currentUri }
                        .takeIf { it >= 0 } ?: rawIndex.coerceIn(0, ordered.lastIndex)
                    val targetPos = if (ordered[targetIndex].uri == currentUri) {
                        obj.optLong("pos", 0L).coerceAtLeast(0L)
                    } else {
                        0L
                    }
                    Triple(ordered.map { it.toMediaItem() }, targetIndex, targetPos)
                }.getOrNull()
            } ?: return@launch
            withContext(Dispatchers.Main) {
                // 查询数据库期间若用户已开始播放或队列非空，不覆盖现有播放。
                if (connected.mediaItemCount > 0) return@withContext
                connected.playWhenReady = false
                connected.setMediaItems(restored.first, restored.second, restored.third)
                connected.prepare()
                syncState()
            }
        }
    }

    override fun onCleared() {
        controller?.let { persistQueue(it, blocking = true) }
        ticker?.cancel()
        sleepJob?.cancel()
        focusJob?.cancel()
        guideJob?.cancel()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        controllerFuture = null
        super.onCleared()
    }

    private fun MediaEntity.toMediaItem(): MediaItem {
        val (cleanTitle, fallbackArtist) = parseTitleAndArtist(name, "")
        val coverUri = artworkRepository.cachedArtworkUri(uri)
        return MediaItem.Builder()
            .setMediaId(uri)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(cleanTitle)
                    .setArtist(artist.ifBlank { fallbackArtist }.ifBlank { null })
                    .apply {
                        if (album.isNotBlank()) setAlbumTitle(album)
                        if (coverUri != null) setArtworkUri(coverUri)
                    }
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .build()
            )
            .build()
    }
}
