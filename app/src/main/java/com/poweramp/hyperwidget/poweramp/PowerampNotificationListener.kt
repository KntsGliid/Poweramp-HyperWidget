package com.poweramp.hyperwidget.poweramp

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.poweramp.hyperwidget.data.WidgetPreferences
import com.poweramp.hyperwidget.widget.WidgetUpdater

class PowerampNotificationListener : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var dynamicReceiverRegistered = false

    private val dynamicPowerampReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            if (intent == null) return
            PowerampBroadcastReceiver.processIntent(context, intent)
            WidgetUpdater.updateAllWidgets(context)
        }
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            metadata?.let { applyMediaMetadata(applicationContext, it, activeController?.playbackState) }
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            val meta = activeController?.metadata
            if (meta != null) {
                applyMediaMetadata(applicationContext, meta, state)
            } else if (state != null) {
                val current = WidgetPreferences.loadTrack(applicationContext)
                WidgetPreferences.saveTrack(
                    applicationContext,
                    current.copy(isPlaying = state.state == PlaybackState.STATE_PLAYING)
                )
                WidgetUpdater.updateAllWidgets(applicationContext)
            }
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachToPowerampController(controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        registerDynamicPowerampReceiver()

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
        unregisterDynamicPowerampReceiver()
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

    private fun registerDynamicPowerampReceiver() {
        if (dynamicReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(PowerampConstants.ACTION_TRACK_CHANGED)
            addAction(PowerampConstants.ACTION_STATUS_CHANGED)
            addAction(PowerampConstants.ACTION_AA_CHANGED)
            addAction(PowerampConstants.ACTION_PLAYING_MODE_CHANGED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(dynamicPowerampReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(dynamicPowerampReceiver, filter)
            }
            dynamicReceiverRegistered = true
        }
    }

    private fun unregisterDynamicPowerampReceiver() {
        if (!dynamicReceiverRegistered) return
        runCatching { unregisterReceiver(dynamicPowerampReceiver) }
        dynamicReceiverRegistered = false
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

            val inlineArt = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            val resolvedArt = inlineArt ?: loadArtFromMetadataUri(context, metadata)
            if (resolvedArt != null) {
                WidgetPreferences.saveAlbumArt(context, resolvedArt)
            }

            WidgetUpdater.updateAllWidgets(context)
        }

        private fun loadArtFromMetadataUri(context: Context, metadata: MediaMetadata): Bitmap? {
            val uriStr = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
                ?: metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
            val uris = buildList {
                if (!uriStr.isNullOrBlank()) add(Uri.parse(uriStr))
                add(Uri.parse(PowerampConstants.AA_CONTENT_URI))
            }
            for (uri in uris) {
                val bmp = runCatching {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
                    }
                }.getOrNull()
                if (bmp != null) return bmp
            }
            return null
        }
    }
}
