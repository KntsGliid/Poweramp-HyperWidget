package com.poweramp.hyperwidget.poweramp

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.session.MediaSessionManager
import com.poweramp.hyperwidget.data.WidgetPreferences
import com.poweramp.hyperwidget.widget.WidgetUpdater

class PowerampControlReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val cmdName = when (action) {
            ACTION_PREV -> "PREVIOUS"
            ACTION_PLAY_PAUSE -> "TOGGLE_PLAY_PAUSE"
            ACTION_NEXT -> "NEXT"
            else -> return
        }

        // 1. 发送 Poweramp 官方 API_COMMAND 广播
        val apiIntent = Intent(PowerampConstants.ACTION_API_COMMAND).apply {
            setPackage(PowerampConstants.PACKAGE_NAME)
            putExtra("cmd", cmdName)
        }
        runCatching { context.sendBroadcast(apiIntent) }

        // 2. 如果已开启 MediaSession 监听权限，同步通过 TransportControls 触发
        if (PowerampNotificationListener.isEnabled(context)) {
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val component = ComponentName(context, PowerampNotificationListener::class.java)
            val controller = runCatching {
                manager?.getActiveSessions(component)?.firstOrNull {
                    it.packageName == PowerampConstants.PACKAGE_NAME
                }
            }.getOrNull()

            controller?.transportControls?.let { tc ->
                when (action) {
                    ACTION_PREV -> tc.skipToPrevious()
                    ACTION_NEXT -> tc.skipToNext()
                    ACTION_PLAY_PAUSE -> {
                        val track = WidgetPreferences.loadTrack(context)
                        if (track.isPlaying) tc.pause() else tc.play()
                    }
                }
            }
        }

        // 立即乐观切换本地播放状态并刷新小组件图标
        if (action == ACTION_PLAY_PAUSE) {
            val current = WidgetPreferences.loadTrack(context)
            WidgetPreferences.saveTrack(context, current.copy(isPlaying = !current.isPlaying))
            WidgetUpdater.updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_PREV = "com.poweramp.hyperwidget.ACTION_PREV"
        const val ACTION_PLAY_PAUSE = "com.poweramp.hyperwidget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.poweramp.hyperwidget.ACTION_NEXT"
    }
}
