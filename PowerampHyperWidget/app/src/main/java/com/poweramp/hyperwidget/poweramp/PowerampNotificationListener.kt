package com.poweramp.hyperwidget.poweramp

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.poweramp.hyperwidget.data.WidgetPreferences
import com.poweramp.hyperwidget.model.PowerampTrack
import com.poweramp.hyperwidget.widget.WidgetUpdater

class PowerampNotificationListener : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            metadata?.let { applyMediaMetadata(applicationContext, it, activeController?.playbackState) }
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            activeController?.metadata?.let { applyMediaMetadata(applicationContext, it, state) }
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachToPowerampController(controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        sessionManager = manager
        val component = ComponentName(this, PowerampNotificationListener::class.java)
        runCatching {
            manager.addOnActiveSessionsChangedListener(sessionsListener, component)
            attachToPowerampController(manager.getActiveSessions(component))
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn?.packageName == PowerampConstants.PACKAGE_NAME) {
            val component = ComponentName(this, PowerampNotificationListener::class.java)
            runCatching {
                sessionManager?.getActiveSessions(component)?.let { attachToPowerampController(it) }
            }
        }
    }

    private fun attachToPowerampController(controllers: List<MediaController>?) {
        val paController = controllers?.firstOrNull {
            it.packageName == PowerampConstants.PACKAGE_NAME
        }
        if (paController?.sessionToken != activeController?.sessionToken) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = paController
            paController?.registerCallback(controllerCallback)
        }
        paController?.metadata?.let {
            applyMediaMetadata(applicationContext, it, paController.playbackState)
        }
    }

    companion object {
        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            return flat?.contains(context.packageName) == true
        }

        fun syncNow(context: Context) {
            // 1. Read Poweramp sticky broadcasts (works even without NotificationListener)
            listOf(
                PowerampConstants.ACTION_TRACK_CHANGED,
                PowerampConstants.ACTION_STATUS_CHANGED,
                PowerampConstants.ACTION_AA_CHANGED
            ).forEach { action ->
                val sticky = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(null, IntentFilter(action), Context.RECEIVER_EXPORTED)
                } else {
                    @Suppress("UnspecifiedRegisterReceiverFlag")
                    context.registerReceiver(null, IntentFilter(action))
                }
                if (sticky != null) {
                    PowerampBroadcastReceiver.processIntent(context, sticky)
                }
            }

            // 2. Also query active MediaSession if NotificationListener permission is granted
            if (isEnabled(context)) {
                val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                val component = ComponentName(context, PowerampNotificationListener::class.java)
                val paController = runCatching {
                    manager?.getActiveSessions(component)?.firstOrNull {
                        it.packageName == PowerampConstants.PACKAGE_NAME
                    }
                }.getOrNull()
                paController?.metadata?.let {
                    applyMediaMetadata(context, it, paController.playbackState)
                }
            }

            WidgetUpdater.updateAllWidgets(context)
        }

        fun applyMediaMetadata(context: Context, metadata: MediaMetadata, playbackState: PlaybackState?) {
            val current = WidgetPreferences.loadTrack(context)
            val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE) ?: current.title
            val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: current.artist
            val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: current.album
            val trackNum = metadata.getLong(MediaMetadata.METADATA_KEY_TRACK_NUMBER).toInt()
            val numTracks = metadata.getLong(MediaMetadata.METADATA_KEY_NUM_TRACKS).toInt()
            val durationMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION)

            val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING

            val updated = current.copy(
                title = title,
                artist = artist,
                album = album,
                trackNumber = if (trackNum > 0) trackNum else current.trackNumber,
                totalTracks = if (numTracks > 0) numTracks else current.totalTracks,
                durationSec = if (durationMs > 0) (durationMs / 1000).toInt() else current.durationSec,
                isPlaying = isPlaying,
                updatedAt = System.currentTimeMillis()
            )
            WidgetPreferences.saveTrack(context, updated)

            val art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            if (art != null) {
                WidgetPreferences.saveAlbumArt(context, art)
            }

            WidgetUpdater.updateAllWidgets(context)
        }
    }
}
