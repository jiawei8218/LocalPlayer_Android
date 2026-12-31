package com.li.localplayer.playback

import android.app.PendingIntent
import android.content.Intent
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.li.localplayer.data.FocusSource
import com.li.localplayer.ui.SleepMode

/**
 * 前台播放服务：负责后台 / 息屏播放、通知栏控制和耳机按键。
 * 音频与视频共用同一个播放器实例，切换只是换渲染方式，进度不丢。
 * 睡眠倒计时与专注倒计时也在本服务内守护：退出或销毁界面后照常到点暂停。
 */
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private lateinit var timerPrefs: SharedPreferences
    private val handler = Handler(Looper.getMainLooper())

    private val timerChecker = object : Runnable {
        override fun run() {
            enforceCountdownTimers()
            handler.postDelayed(this, 500L)
        }
    }

    private val timerPlayerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
            ) {
                checkEndOfTrackSleep()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) checkEndOfTrackSleep()
        }
    }

    override fun onCreate() {
        super.onCreate()
        timerPrefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.setSeekParameters(SeekParameters.EXACT)
        player.addListener(timerPlayerListener)

        // 通知栏 / 锁屏媒体卡片点击后回到应用主界面。
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName)
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        session = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
        handler.post(timerChecker)
    }

    private fun enforceCountdownTimers() {
        val now = System.currentTimeMillis()
        if (timerPrefs.getString(KEY_SLEEP_MODE, SleepMode.Off.name) == SleepMode.Countdown.name) {
            val endAt = timerPrefs.getLong(KEY_SLEEP_END_AT, 0L)
            if (endAt <= 0L || now >= endAt) {
                clearSleepTimerPref()
                session?.player?.pause()
            }
        }
        val focusEndAt = timerPrefs.getLong(KEY_FOCUS_END_AT, 0L)
        if (focusEndAt > 0L && now >= focusEndAt) {
            timerPrefs.edit().remove(KEY_FOCUS_END_AT).apply()
            val player = session?.player
            if (player != null && FocusSource.isFocus(player.currentMediaItem?.mediaId)) {
                player.pause()
            }
        }
    }

    private fun checkEndOfTrackSleep() {
        if (timerPrefs.getString(KEY_SLEEP_MODE, SleepMode.Off.name) == SleepMode.EndOfTrack.name) {
            clearSleepTimerPref()
            session?.player?.let {
                it.pause()
                it.seekTo(0)
            }
        }
    }

    private fun clearSleepTimerPref() {
        timerPrefs.edit().remove(KEY_SLEEP_MODE).remove(KEY_SLEEP_END_AT).apply()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(timerChecker)
        session?.player?.removeListener(timerPlayerListener)
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    companion object {
        const val PREFS_NAME = "player_prefs"
        const val KEY_SLEEP_MODE = "sleep_timer_mode"
        const val KEY_SLEEP_END_AT = "sleep_timer_end_at"
        const val KEY_FOCUS_END_AT = "focus_timer_end_at"
    }
}
