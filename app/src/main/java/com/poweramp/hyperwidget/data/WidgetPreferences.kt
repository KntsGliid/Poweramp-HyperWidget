package com.poweramp.hyperwidget.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.poweramp.hyperwidget.model.*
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
        val scaled = scaleBitmapDown(bitmap, 600)
        runCatching {
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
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
            putString("${prefix}presetLabel", config.presetLabel)
            putString("${prefix}layoutMode", config.layoutMode.name)
            putString("${prefix}horizontalAlign", config.horizontalAlign.name)
            putString("${prefix}verticalAlign", config.verticalAlign.name)
            putFloat("${prefix}offsetXdp", config.offsetXdp)
            putFloat("${prefix}offsetYdp", config.offsetYdp)
            putFloat("${prefix}paddingDp", config.paddingDp)
            putFloat("${prefix}paddingVerDp", config.paddingVerDp)
            putFloat("${prefix}paddingBottomDp", config.paddingBottomDp)
            putString("${prefix}fontFamily", config.fontFamily.name)
            putString("${prefix}customFontPath", config.customFontPath)
            putString("${prefix}customFontName", config.customFontName)
            putString("${prefix}titleTextStyle", config.titleTextStyle.name)
            putString("${prefix}subTextStyle", config.subTextStyle.name)
            putFloat("${prefix}titleSizeSp", config.titleSizeSp)
            putFloat("${prefix}subtitleSizeSp", config.subtitleSizeSp)
            putFloat("${prefix}metaSizeSp", config.metaSizeSp)
            putFloat("${prefix}coverSizeDp", config.coverSizeDp)
            putFloat("${prefix}coverCornerDp", config.coverCornerDp)
            putFloat("${prefix}bgCornerDp", config.bgCornerDp)
            putFloat("${prefix}bgOpacity", config.bgOpacity)
            putFloat("${prefix}aaAlpha", config.aaAlpha)
            putInt("${prefix}scrimColorHex", config.scrimColorHex)
            putFloat("${prefix}scrimOpacity", config.scrimOpacity)
            putFloat("${prefix}textOpacity", config.textOpacity)
            putFloat("${prefix}shadowAlpha", config.shadowAlpha)
            putInt("${prefix}bgColorHex", config.bgColorHex)
            putInt("${prefix}textColorHex", config.textColorHex)
            putInt("${prefix}accentColorHex", config.accentColorHex)
            putInt("${prefix}iconsColorHex", config.iconsColorHex)
            putInt("${prefix}buttonColorHex", config.buttonColorHex)
            putFloat("${prefix}buttonOpacity", config.buttonOpacity)
            putBoolean("${prefix}followAlbumColor", config.followAlbumColor)
            putBoolean("${prefix}showCover", config.showCover)
            putBoolean("${prefix}showTitle", config.showTitle)
            putBoolean("${prefix}showTrackNumber", config.showTrackNumber)
            putBoolean("${prefix}showArtist", config.showArtist)
            putBoolean("${prefix}showAlbum", config.showAlbum)
            putBoolean("${prefix}showPlayState", config.showPlayState)
            putBoolean("${prefix}showControls", config.showControls)
            putBoolean("${prefix}showPrevNext", config.showPrevNext)
            putString("${prefix}buttonStyle", config.buttonStyle.name)
            putString("${prefix}buttonPosition", config.buttonPosition.name)
            putFloat("${prefix}buttonSizeDp", config.buttonSizeDp)
            putString("${prefix}pressAnimStrength", config.pressAnimStrength.name)
            putString("${prefix}trackNumberStyle", config.trackNumberStyle.name)
            putString("${prefix}trackNumberPosition", config.trackNumberPosition.name)
            putBoolean("${prefix}trackBadgeBgEnabled", config.trackBadgeBgEnabled)
            putInt("${prefix}trackBadgeBgColorHex", config.trackBadgeBgColorHex)
            putFloat("${prefix}trackBadgeBgOpacity", config.trackBadgeBgOpacity)
            putFloat("${prefix}trackBadgeCornerDp", config.trackBadgeCornerDp)
            putFloat("${prefix}trackBadgePadHdp", config.trackBadgePadHdp)
            putFloat("${prefix}trackBadgePadVdp", config.trackBadgePadVdp)
            putBoolean("${prefix}trackFollowMainFont", config.trackFollowMainFont)
            putString("${prefix}trackFontFamily", config.trackFontFamily.name)
            putString("${prefix}trackCustomFontPath", config.trackCustomFontPath)
            putString("${prefix}trackCustomFontName", config.trackCustomFontName)
            putString("${prefix}trackTextStyle", config.trackTextStyle.name)
            putInt("${prefix}trackTextColorHex", config.trackTextColorHex)
            putFloat("${prefix}trackTextOpacity", config.trackTextOpacity)
            putFloat("${prefix}trackShadowAlpha", config.trackShadowAlpha)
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
        val def = WidgetConfig()
        return WidgetConfig(
            presetLabel = sp.getString("${prefix}presetLabel", def.presetLabel) ?: def.presetLabel,
            layoutMode = enumOrDefault(sp.getString("${prefix}layoutMode", null), def.layoutMode),
            horizontalAlign = enumOrDefault(sp.getString("${prefix}horizontalAlign", null), def.horizontalAlign),
            verticalAlign = enumOrDefault(sp.getString("${prefix}verticalAlign", null), def.verticalAlign),
            offsetXdp = sp.getFloat("${prefix}offsetXdp", def.offsetXdp),
            offsetYdp = sp.getFloat("${prefix}offsetYdp", def.offsetYdp),
            paddingDp = sp.getFloat("${prefix}paddingDp", def.paddingDp),
            paddingVerDp = sp.getFloat("${prefix}paddingVerDp", def.paddingVerDp),
            paddingBottomDp = sp.getFloat("${prefix}paddingBottomDp", def.paddingBottomDp),
            fontFamily = enumOrDefault(sp.getString("${prefix}fontFamily", null), def.fontFamily),
            customFontPath = sp.getString("${prefix}customFontPath", def.customFontPath) ?: "",
            customFontName = sp.getString("${prefix}customFontName", def.customFontName) ?: "",
            titleTextStyle = enumOrDefault(sp.getString("${prefix}titleTextStyle", null), def.titleTextStyle),
            subTextStyle = enumOrDefault(sp.getString("${prefix}subTextStyle", null), def.subTextStyle),
            titleSizeSp = sp.getFloat("${prefix}titleSizeSp", def.titleSizeSp),
            subtitleSizeSp = sp.getFloat("${prefix}subtitleSizeSp", def.subtitleSizeSp),
            metaSizeSp = sp.getFloat("${prefix}metaSizeSp", def.metaSizeSp),
            coverSizeDp = sp.getFloat("${prefix}coverSizeDp", def.coverSizeDp),
            coverCornerDp = sp.getFloat("${prefix}coverCornerDp", def.coverCornerDp),
            bgCornerDp = sp.getFloat("${prefix}bgCornerDp", def.bgCornerDp),
            bgOpacity = sp.getFloat("${prefix}bgOpacity", def.bgOpacity),
            aaAlpha = sp.getFloat("${prefix}aaAlpha", def.aaAlpha),
            scrimColorHex = sp.getInt("${prefix}scrimColorHex", def.scrimColorHex),
            scrimOpacity = sp.getFloat("${prefix}scrimOpacity", def.scrimOpacity),
            textOpacity = sp.getFloat("${prefix}textOpacity", def.textOpacity),
            shadowAlpha = sp.getFloat("${prefix}shadowAlpha", def.shadowAlpha),
            bgColorHex = sp.getInt("${prefix}bgColorHex", def.bgColorHex),
            textColorHex = sp.getInt("${prefix}textColorHex", def.textColorHex),
            accentColorHex = sp.getInt("${prefix}accentColorHex", def.accentColorHex),
            iconsColorHex = sp.getInt("${prefix}iconsColorHex", def.iconsColorHex),
            buttonColorHex = sp.getInt("${prefix}buttonColorHex", def.buttonColorHex),
            buttonOpacity = sp.getFloat("${prefix}buttonOpacity", def.buttonOpacity),
            followAlbumColor = sp.getBoolean("${prefix}followAlbumColor", def.followAlbumColor),
            showCover = sp.getBoolean("${prefix}showCover", def.showCover),
            showTitle = sp.getBoolean("${prefix}showTitle", def.showTitle),
            showTrackNumber = sp.getBoolean("${prefix}showTrackNumber", def.showTrackNumber),
            showArtist = sp.getBoolean("${prefix}showArtist", def.showArtist),
            showAlbum = sp.getBoolean("${prefix}showAlbum", def.showAlbum),
            showPlayState = sp.getBoolean("${prefix}showPlayState", def.showPlayState),
            showControls = sp.getBoolean("${prefix}showControls", def.showControls),
            showPrevNext = sp.getBoolean("${prefix}showPrevNext", def.showPrevNext),
            buttonStyle = enumOrDefault(sp.getString("${prefix}buttonStyle", null), def.buttonStyle),
            buttonPosition = enumOrDefault(sp.getString("${prefix}buttonPosition", null), def.buttonPosition),
            buttonSizeDp = sp.getFloat("${prefix}buttonSizeDp", def.buttonSizeDp),
            pressAnimStrength = enumOrDefault(sp.getString("${prefix}pressAnimStrength", null), def.pressAnimStrength),
            trackNumberStyle = enumOrDefault(sp.getString("${prefix}trackNumberStyle", null), def.trackNumberStyle),
            trackNumberPosition = enumOrDefault(sp.getString("${prefix}trackNumberPosition", null), def.trackNumberPosition),
            trackBadgeBgEnabled = sp.getBoolean("${prefix}trackBadgeBgEnabled", def.trackBadgeBgEnabled),
            trackBadgeBgColorHex = sp.getInt("${prefix}trackBadgeBgColorHex", def.trackBadgeBgColorHex),
            trackBadgeBgOpacity = sp.getFloat("${prefix}trackBadgeBgOpacity", def.trackBadgeBgOpacity),
            trackBadgeCornerDp = sp.getFloat("${prefix}trackBadgeCornerDp", def.trackBadgeCornerDp),
            trackBadgePadHdp = sp.getFloat("${prefix}trackBadgePadHdp", def.trackBadgePadHdp),
            trackBadgePadVdp = sp.getFloat("${prefix}trackBadgePadVdp", def.trackBadgePadVdp),
            trackFollowMainFont = sp.getBoolean("${prefix}trackFollowMainFont", def.trackFollowMainFont),
            trackFontFamily = enumOrDefault(sp.getString("${prefix}trackFontFamily", null), def.trackFontFamily),
            trackCustomFontPath = sp.getString("${prefix}trackCustomFontPath", def.trackCustomFontPath) ?: "",
            trackCustomFontName = sp.getString("${prefix}trackCustomFontName", def.trackCustomFontName) ?: "",
            trackTextStyle = enumOrDefault(sp.getString("${prefix}trackTextStyle", null), def.trackTextStyle),
            trackTextColorHex = sp.getInt("${prefix}trackTextColorHex", def.trackTextColorHex),
            trackTextOpacity = sp.getFloat("${prefix}trackTextOpacity", def.trackTextOpacity),
            trackShadowAlpha = sp.getFloat("${prefix}trackShadowAlpha", def.trackShadowAlpha)
        )
    }

    fun copyConfig(context: Context, fromWidgetId: Int, toWidgetId: Int) {
        saveConfig(context, toWidgetId, loadConfig(context, fromWidgetId))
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
