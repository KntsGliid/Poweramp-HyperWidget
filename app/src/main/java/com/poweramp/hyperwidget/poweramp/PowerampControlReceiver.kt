package com.poweramp.hyperwidget.poweramp

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import com.poweramp.hyperwidget.data.WidgetPreferences
import com.poweramp.hyperwidget.widget.WidgetUpdater

class PowerampControlReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != ACTION_PREV && action != ACTION_PLAY_PAUSE && action != ACTION_NEXT) return

        var handledByMediaSession = false

        // 1. 优先使用 MediaSession TransportControls（最准确，直接读取实时播放状态，不会二次反转）
        if (PowerampNotificationListener.isEnabled(context)) {
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val component = ComponentName(context, PowerampNotificationListener::class.java)
            val controller = runCatching {
                manager?.getActiveSessions(component)?.firstOrNull {
                    it.packageName == PowerampConstants.PACKAGE_NAME
                }
            }.getOrNull()

            if (controller != null) {
                val tc = controller.transportControls
                when (action) {
                    ACTION_PREV -> tc.skipToPrevious()
                    ACTION_NEXT -> tc.skipToNext()
                    ACTION_PLAY_PAUSE -> {
                        val isCurrentlyPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                        if (isCurrentlyPlaying) tc.pause() else tc.play()
                        val current = WidgetPreferences.loadTrack(context)
                        WidgetPreferences.saveTrack(context, current.copy(isPlaying = !isCurrentlyPlaying))
                        WidgetUpdater.updateAllWidgets(context)
                    }
                }
                handledByMediaSession = true
            }
        }

        // 2. 若未开启通知使用权或未找到活跃会话，发送 Poweramp 官方整型指令 + 媒体按键事件兜底
        if (!handledByMediaSession) {
            val intCmd = when (action) {
                ACTION_PLAY_PAUSE -> 1 // PowerampAPI.Commands.TOGGLE_PLAY_PAUSE
                ACTION_NEXT -> 4       // PowerampAPI.Commands.NEXT
                ACTION_PREV -> 5       // PowerampAPI.Commands.PREVIOUS
                else -> 1
            }

            val apiIntent = Intent(PowerampConstants.ACTION_API_COMMAND).apply {
                component = ComponentName(
                    PowerampConstants.PACKAGE_NAME,
                    "com.maxmpz.audioplayer.player.PowerampAPIReceiver"
                )
                putExtra("cmd", intCmd)
            }
            val broadcastSent = runCatching {
                context.sendBroadcast(apiIntent)
                true
            }.getOrDefault(false)

            // 针对播放/暂停若 Poweramp 服务休眠导致广播未响应，使用系统媒体按键兜底
            if (action == ACTION_PLAY_PAUSE || !broadcastSent) {
                val keyCode = when (action) {
                    ACTION_PREV -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                    ACTION_NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
                    else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                }
                dispatchMediaKey(context, keyCode)
            }

            if (action == ACTION_PLAY_PAUSE) {
                val current = WidgetPreferences.loadTrack(context)
                WidgetPreferences.saveTrack(context, current.copy(isPlaying = !current.isPlaying))
                WidgetUpdater.updateAllWidgets(context)
            }
        }

        // 3. 切歌后延迟 350ms 主动拉取最新曲目元数据与封面并刷新小组件
        val pendingResult = goAsync()
        Handler(Looper.getMainLooper()).postDelayed({
            runCatching { PowerampNotificationListener.syncNow(context.applicationContext) }
            pendingResult.finish()
        }, 350L)
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val now = SystemClock.uptimeMillis()
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    companion object {
        const val ACTION_PREV = "com.poweramp.hyperwidget.ACTION_PREV"
        const val ACTION_PLAY_PAUSE = "com.poweramp.hyperwidget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.poweramp.hyperwidget.ACTION_NEXT"
    }
}
