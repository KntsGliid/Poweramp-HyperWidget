package com.poweramp.hyperwidget.poweramp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import com.poweramp.hyperwidget.data.WidgetPreferences
import com.poweramp.hyperwidget.model.PowerampTrack
import com.poweramp.hyperwidget.widget.WidgetUpdater

class PowerampBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            PowerampConstants.ACTION_TRACK_CHANGED,
            PowerampConstants.ACTION_STATUS_CHANGED,
            PowerampConstants.ACTION_AA_CHANGED -> {
                processIntent(context, intent)
                WidgetUpdater.updateAllWidgets(context)
            }
        }
    }

    companion object {
        @Suppress("DEPRECATION")
        fun processIntent(context: Context, intent: Intent) {
            val current = WidgetPreferences.loadTrack(context)

            // Support both pre-948 "track" Bundle and 948+ top-level extras
            val trackBundle: Bundle? = intent.getBundleExtra(PowerampConstants.EXTRA_TRACK)
            val source = trackBundle ?: intent.extras

            var updated = current
            if (source != null) {
                val title = source.getString(PowerampConstants.TRACK_TITLE)
                    ?: intent.getStringExtra(PowerampConstants.TRACK_TITLE)
                val artist = source.getString(PowerampConstants.TRACK_ARTIST)
                    ?: intent.getStringExtra(PowerampConstants.TRACK_ARTIST)
                val album = source.getString(PowerampConstants.TRACK_ALBUM)
                    ?: intent.getStringExtra(PowerampConstants.TRACK_ALBUM)

                val trackNum = when {
                    source.containsKey(PowerampConstants.TRACK_NUMBER) ->
                        source.getInt(PowerampConstants.TRACK_NUMBER, current.trackNumber)
                    source.containsKey("track") ->
                        source.getInt("track", current.trackNumber)
                    else -> current.trackNumber
                }

                val posInList = if (source.containsKey(PowerampConstants.TRACK_POS_IN_LIST)) {
                    source.getInt(PowerampConstants.TRACK_POS_IN_LIST, current.posInList)
                } else {
                    current.posInList
                }

                val listSize = if (source.containsKey(PowerampConstants.TRACK_LIST_SIZE)) {
                    source.getInt(PowerampConstants.TRACK_LIST_SIZE, current.listSize)
                } else {
                    current.listSize
                }

                val duration = if (source.containsKey(PowerampConstants.TRACK_DURATION)) {
                    source.getInt(PowerampConstants.TRACK_DURATION, current.durationSec)
                } else {
                    current.durationSec
                }

                val trackId = if (source.containsKey(PowerampConstants.TRACK_ID)) {
                    source.getLong(PowerampConstants.TRACK_ID, current.trackId)
                } else {
                    current.trackId
                }

                val isPlaying = when {
                    intent.hasExtra(PowerampConstants.EXTRA_PAUSED) ->
                        !intent.getBooleanExtra(PowerampConstants.EXTRA_PAUSED, !current.isPlaying)
                    intent.hasExtra(PowerampConstants.EXTRA_STATE) ->
                        intent.getIntExtra(PowerampConstants.EXTRA_STATE, 0) == 1
                    else -> current.isPlaying
                }

                updated = PowerampTrack(
                    title = title ?: current.title,
                    artist = artist ?: current.artist,
                    album = album ?: current.album,
                    trackNumber = trackNum,
                    totalTracks = current.totalTracks,
                    posInList = posInList,
                    listSize = listSize,
                    durationSec = duration,
                    isPlaying = isPlaying,
                    trackId = trackId,
                    updatedAt = System.currentTimeMillis()
                )
                WidgetPreferences.saveTrack(context, updated)
            }

            // Try to extract Album Art from Intent or Poweramp ContentProvider
            val aaBitmap: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(PowerampConstants.EXTRA_AA_BITMAP, Bitmap::class.java)
            } else {
                intent.getParcelableExtra(PowerampConstants.EXTRA_AA_BITMAP)
            }

            if (aaBitmap != null) {
                WidgetPreferences.saveAlbumArt(context, aaBitmap)
            } else if (updated.trackId > 0 || intent.action == PowerampConstants.ACTION_AA_CHANGED || intent.action == PowerampConstants.ACTION_TRACK_CHANGED) {
                loadAlbumArtFromProvider(context, updated.trackId)?.let { bmp ->
                    WidgetPreferences.saveAlbumArt(context, bmp)
                }
            }
        }

        private fun loadAlbumArtFromProvider(context: Context, trackId: Long): Bitmap? {
            val uris = buildList {
                if (trackId > 0) {
                    add(Uri.parse("${PowerampConstants.AA_CONTENT_URI}/files/$trackId"))
                }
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
