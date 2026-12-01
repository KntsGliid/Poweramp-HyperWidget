package com.poweramp.hyperwidget.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.poweramp.hyperwidget.model.FontFamilyOption
import com.poweramp.hyperwidget.model.HorizontalAlign
import com.poweramp.hyperwidget.model.PowerampTrack
import com.poweramp.hyperwidget.model.TrackNumberStyle
import com.poweramp.hyperwidget.model.VerticalAlign
import com.poweramp.hyperwidget.model.WidgetConfig
import com.poweramp.hyperwidget.model.WidgetLayoutMode
import java.io.File
import java.io.FileOutputStream

object WidgetPreferences {
    private const val PREF_TRACK = "poweramp_track_state"
    private const val PREF_WIDGET_CONFIG = "widget_configs"
    private const val ALBUM_ART_FILE = "current_album_art.jpg"

    fun saveTrack(context: Context, track: PowerampTrack) {
        context.getSharedPreferences(PREF_TRACK, Context.MODE_PRIVATE).edit().apply {
            putString("title", track.title)
            putString("artist", track.artist)
            putString("album", track.album)
            putInt("trackNumber", track.trackNumber)
            putInt("totalTracks", track.totalTracks)
            putInt("posInList", track.posInList)
            putInt("listSize", track.listSize)
            putInt("durationSec", track.durationSec)
            putBoolean("isPlaying", track.isPlaying)
            putLong("trackId", track.trackId)
            putLong("updatedAt", track.updatedAt)
            apply()
        }
    }

    fun loadTrack(context: Context): PowerampTrack {
        val sp = context.getSharedPreferences(PREF_TRACK, Context.MODE_PRIVATE)
        return PowerampTrack(
            title = sp.getString("title", "") ?: "",
            artist = sp.getString("artist", "") ?: "",
            album = sp.getString("album", "") ?: "",
            trackNumber = sp.getInt("trackNumber", 0),
            totalTracks = sp.getInt("totalTracks", 0),
            posInList = sp.getInt("posInList", 0),
            listSize = sp.getInt("listSize", 0),
            durationSec = sp.getInt("durationSec", 0),
            isPlaying = sp.getBoolean("isPlaying", false),
            trackId = sp.getLong("trackId", -1L),
            updatedAt = sp.getLong("updatedAt", 0L)
        )
    }

    fun saveAlbumArt(context: Context, bitmap: Bitmap?) {
        val file = File(context.filesDir, ALBUM_ART_FILE)
        if (bitmap == null) {
            if (file.exists()) file.delete()
            return
        }
        val scaled = scaleBitmapDown(bitmap, 512)
        runCatching {
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
        }
    }

    fun loadAlbumArt(context: Context): Bitmap? {
        val file = File(context.filesDir, ALBUM_ART_FILE)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    private fun scaleBitmapDown(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    fun saveConfig(context: Context, appWidgetId: Int, config: WidgetConfig) {
        val prefix = if (appWidgetId <= 0) "default_" else "w_${appWidgetId}_"
        context.getSharedPreferences(PREF_WIDGET_CONFIG, Context.MODE_PRIVATE).edit().apply {
            putString("${prefix}layoutMode", config.layoutMode.name)
            putString("${prefix}horizontalAlign", config.horizontalAlign.name)
            putString("${prefix}verticalAlign", config.verticalAlign.name)
            putFloat("${prefix}offsetXdp", config.offsetXdp)
            putFloat("${prefix}offsetYdp", config.offsetYdp)
            putFloat("${prefix}paddingDp", config.paddingDp)
            putString("${prefix}fontFamily", config.fontFamily.name)
            putString("${prefix}customFontPath", config.customFontPath)
            putString("${prefix}customFontName", config.customFontName)
            putFloat("${prefix}titleSizeSp", config.titleSizeSp)
            putFloat("${prefix}subtitleSizeSp", config.subtitleSizeSp)
            putFloat("${prefix}metaSizeSp", config.metaSizeSp)
            putFloat("${prefix}coverSizeDp", config.coverSizeDp)
            putFloat("${prefix}coverCornerDp", config.coverCornerDp)
            putFloat("${prefix}bgCornerDp", config.bgCornerDp)
            putFloat("${prefix}bgOpacity", config.bgOpacity)
            putFloat("${prefix}textOpacity", config.textOpacity)
            putInt("${prefix}bgColorHex", config.bgColorHex)
            putInt("${prefix}textColorHex", config.textColorHex)
            putInt("${prefix}accentColorHex", config.accentColorHex)
            putBoolean("${prefix}followAlbumColor", config.followAlbumColor)
            putBoolean("${prefix}showCover", config.showCover)
            putBoolean("${prefix}showTitle", config.showTitle)
            putBoolean("${prefix}showTrackNumber", config.showTrackNumber)
            putBoolean("${prefix}showArtist", config.showArtist)
            putBoolean("${prefix}showAlbum", config.showAlbum)
            putBoolean("${prefix}showPlayState", config.showPlayState)
            putString("${prefix}trackNumberStyle", config.trackNumberStyle.name)
            apply()
        }
    }

    fun loadConfig(context: Context, appWidgetId: Int): WidgetConfig {
        val sp = context.getSharedPreferences(PREF_WIDGET_CONFIG, Context.MODE_PRIVATE)
        val prefix = if (appWidgetId > 0 && sp.contains("w_${appWidgetId}_layoutMode")) {
            "w_${appWidgetId}_"
        } else {
            "default_"
        }
        return WidgetConfig(
            layoutMode = enumOrDefault(sp.getString("${prefix}layoutMode", null), WidgetLayoutMode.LEFT_COVER),
            horizontalAlign = enumOrDefault(sp.getString("${prefix}horizontalAlign", null), HorizontalAlign.START),
            verticalAlign = enumOrDefault(sp.getString("${prefix}verticalAlign", null), VerticalAlign.CENTER),
            offsetXdp = sp.getFloat("${prefix}offsetXdp", 0f),
            offsetYdp = sp.getFloat("${prefix}offsetYdp", 0f),
            paddingDp = sp.getFloat("${prefix}paddingDp", 14f),
            fontFamily = enumOrDefault(sp.getString("${prefix}fontFamily", null), FontFamilyOption.SANS),
            customFontPath = sp.getString("${prefix}customFontPath", "") ?: "",
            customFontName = sp.getString("${prefix}customFontName", "") ?: "",
            titleSizeSp = sp.getFloat("${prefix}titleSizeSp", 16f),
            subtitleSizeSp = sp.getFloat("${prefix}subtitleSizeSp", 12f),
            metaSizeSp = sp.getFloat("${prefix}metaSizeSp", 11f),
            coverSizeDp = sp.getFloat("${prefix}coverSizeDp", 76f),
            coverCornerDp = sp.getFloat("${prefix}coverCornerDp", 14f),
            bgCornerDp = sp.getFloat("${prefix}bgCornerDp", 20f),
            bgOpacity = sp.getFloat("${prefix}bgOpacity", 0.80f),
            textOpacity = sp.getFloat("${prefix}textOpacity", 1.0f),
            bgColorHex = sp.getInt("${prefix}bgColorHex", 0x1A1C24),
            textColorHex = sp.getInt("${prefix}textColorHex", 0xFFFFFF),
            accentColorHex = sp.getInt("${prefix}accentColorHex", 0xFF6D3B),
            followAlbumColor = sp.getBoolean("${prefix}followAlbumColor", true),
            showCover = sp.getBoolean("${prefix}showCover", true),
            showTitle = sp.getBoolean("${prefix}showTitle", true),
            showTrackNumber = sp.getBoolean("${prefix}showTrackNumber", true),
            showArtist = sp.getBoolean("${prefix}showArtist", true),
            showAlbum = sp.getBoolean("${prefix}showAlbum", true),
            showPlayState = sp.getBoolean("${prefix}showPlayState", true),
            trackNumberStyle = enumOrDefault(sp.getString("${prefix}trackNumberStyle", null), TrackNumberStyle.HASH)
        )
    }

    fun copyConfig(context: Context, fromWidgetId: Int, toWidgetId: Int) {
        val cfg = loadConfig(context, fromWidgetId)
        saveConfig(context, toWidgetId, cfg)
    }

    fun deleteConfig(context: Context, appWidgetId: Int) {
        val sp = context.getSharedPreferences(PREF_WIDGET_CONFIG, Context.MODE_PRIVATE)
        val prefix = "w_${appWidgetId}_"
        val editor = sp.edit()
        sp.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
        editor.apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }
}
