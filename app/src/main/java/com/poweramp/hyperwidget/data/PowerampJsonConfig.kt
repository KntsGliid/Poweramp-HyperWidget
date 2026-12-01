package com.poweramp.hyperwidget.data

import com.poweramp.hyperwidget.model.ButtonShapeStyle
import com.poweramp.hyperwidget.model.FontFamilyOption
import com.poweramp.hyperwidget.model.HorizontalAlign
import com.poweramp.hyperwidget.model.VerticalAlign
import com.poweramp.hyperwidget.model.WidgetConfig
import com.poweramp.hyperwidget.model.WidgetLayoutMode
import org.json.JSONObject
import kotlin.math.roundToInt

object PowerampJsonConfig {

    fun importFromJson(rawJson: String, base: WidgetConfig = WidgetConfig()): WidgetConfig {
        val json = JSONObject(rawJson.trim())

        val style = json.optInt("style", 5)
        val layoutMode = when (style) {
            5 -> WidgetLayoutMode.BACKDROP
            4 -> WidgetLayoutMode.TEXT_ONLY
            3 -> WidgetLayoutMode.TOP_COVER
            2 -> WidgetLayoutMode.RIGHT_COVER
            else -> WidgetLayoutMode.LEFT_COVER
        }

        val bgParsed = parseHexColor(json.optString("bg_color", "#0"))
        val textParsed = parseHexColor(json.optString("text_color", "#ffffffff"))
        val iconsParsed = parseHexColor(json.optString("icons_color", "#ffffff"))
        val btnParsed = parseHexColor(json.optString("button_color", "#ff000000"))

        val aaAlpha = parseHexByte(json.optString("aa_alpha", "0xff"), 255) / 255f
        val shadowAlpha = parseHexByte(json.optString("shadow_alpha", "0x0"), 0) / 255f
        val flags = parseHexInt(json.optString("flags", "0xcce"), 0xcce)

        val fontFamily = when (json.optInt("font_family", 0)) {
            1 -> FontFamilyOption.SERIF
            2 -> FontFamilyOption.MONO
            3 -> FontFamilyOption.DISPLAY_BOLD
            else -> FontFamilyOption.SANS
        }

        val fontSizeStep = json.optInt("font_size", 1).coerceIn(0, 10)
        val titleSizeStep = json.optInt("title_font_size", 4).coerceIn(0, 12)

        val align = when (json.optInt("text_align", 0)) {
            1 -> HorizontalAlign.CENTER
            2 -> HorizontalAlign.END
            else -> HorizontalAlign.START
        }

        val paddingHor = json.optDouble("padding_hor", 14.0).toFloat().let {
            if (it <= 0f) 14f else it.coerceIn(0f, 36f)
        }
        val paddingVer = json.optDouble("padding_ver", 16.0).toFloat().coerceIn(0f, 40f)
        val paddingVer2 = json.optDouble("padding_ver2", 12.0).toFloat().coerceIn(0f, 40f)

        val cornerRadius = json.optDouble("corner_radius", 16.0).toFloat().coerceIn(0f, 32f)
        val aaCornerRadius = json.optDouble("aa_corner_radius", 5.0).toFloat().coerceIn(0f, 32f)

        // flags bits: 0x1 title, 0x2 artist/album, 0x4 cover, 0x8 controls, etc.
        val showControls = (flags and 0x008) != 0 || flags == 0xcce
        val showArtist = (flags and 0x002) != 0 || flags == 0xcce
        val showAlbum = (flags and 0x004) != 0 || flags == 0xcce

        return base.copy(
            presetLabel = json.optString("label", base.presetLabel),
            layoutMode = layoutMode,
            horizontalAlign = align,
            verticalAlign = VerticalAlign.TOP,
            paddingDp = paddingHor,
            paddingVerDp = paddingVer,
            paddingBottomDp = if (paddingVer2 > 0f) paddingVer2 else base.paddingBottomDp,
            fontFamily = fontFamily,
            titleSizeSp = (12f + titleSizeStep * 1.2f).coerceIn(12f, 28f),
            subtitleSizeSp = (10f + fontSizeStep * 1.0f).coerceIn(10f, 20f),
            bgCornerDp = cornerRadius,
            coverCornerDp = aaCornerRadius,
            bgColorHex = bgParsed.first,
            bgOpacity = bgParsed.second,
            textColorHex = textParsed.first,
            textOpacity = textParsed.second.coerceAtLeast(0.2f),
            iconsColorHex = iconsParsed.first,
            buttonColorHex = btnParsed.first,
            buttonOpacity = btnParsed.second,
            buttonStyle = if (btnParsed.second <= 0.02f) ButtonShapeStyle.GHOST else ButtonShapeStyle.CIRCLE,
            aaAlpha = aaAlpha,
            shadowAlpha = shadowAlpha,
            followAlbumColor = false,
            showControls = showControls,
            showArtist = showArtist,
            showAlbum = showAlbum
        )
    }

    fun exportToJson(config: WidgetConfig): String {
        val style = when (config.layoutMode) {
            WidgetLayoutMode.BACKDROP -> 5
            WidgetLayoutMode.TEXT_ONLY -> 4
            WidgetLayoutMode.TOP_COVER -> 3
            WidgetLayoutMode.RIGHT_COVER -> 2
            WidgetLayoutMode.LEFT_COVER -> 1
        }
        val fontIdx = when (config.fontFamily) {
            FontFamilyOption.SERIF -> 1
            FontFamilyOption.MONO -> 2
            FontFamilyOption.DISPLAY_BOLD -> 3
            else -> 0
        }
        val align = when (config.horizontalAlign) {
            HorizontalAlign.CENTER -> 1
            HorizontalAlign.END -> 2
            HorizontalAlign.START -> 0
        }

        val obj = JSONObject().apply {
            put("type", "4x4")
            put("label", config.presetLabel.ifBlank { "Custom" })
            put("flags", "0xcce")
            put("style", style)
            put("bg_color", formatColor(config.bgColorHex, config.bgOpacity))
            put("text_color", formatColor(config.textColorHex, config.textOpacity))
            put("icons_color", String.format("#%06x", config.iconsColorHex and 0xFFFFFF))
            put("shadow_alpha", String.format("0x%x", (config.shadowAlpha * 255).roundToInt().coerceIn(0, 255)))
            put("corner_radius", config.bgCornerDp.roundToInt())
            put("aa_alpha", String.format("0x%x", (config.aaAlpha * 255).roundToInt().coerceIn(0, 255)))
            put("font_family", fontIdx)
            put("font_size", ((config.subtitleSizeSp - 10f) / 1.0f).roundToInt().coerceIn(0, 10))
            put("title_font_size", ((config.titleSizeSp - 12f) / 1.2f).roundToInt().coerceIn(0, 12))
            put("aa_corner_radius", config.coverCornerDp.roundToInt())
            put("padding_hor", config.paddingDp.toDouble())
            put("padding_ver", config.paddingVerDp.toDouble())
            put("padding_ver2", config.paddingBottomDp.toDouble())
            put("text_align", align)
            put("theme", 0)
            put("button_color", formatColor(config.buttonColorHex, if (config.buttonStyle == ButtonShapeStyle.GHOST) 0f else config.buttonOpacity))
        }
        return obj.toString()
    }

    private fun parseHexColor(raw: String): Pair<Int, Float> {
        val clean = raw.trim().removePrefix("#")
        if (clean == "0" || clean.isEmpty()) return 0x000000 to 0f
        val value = clean.toLongOrNull(16) ?: return 0xFFFFFF to 1f
        return if (clean.length <= 6) {
            (value.toInt() and 0xFFFFFF) to 1f
        } else {
            val alpha = ((value ushr 24) and 0xFF).toInt() / 255f
            (value.toInt() and 0xFFFFFF) to alpha
        }
    }

    private fun parseHexByte(raw: String, fallback: Int): Int {
        val clean = raw.trim().removePrefix("0x").removePrefix("0X")
        return clean.toIntOrNull(16)?.coerceIn(0, 255) ?: fallback
    }

    private fun parseHexInt(raw: String, fallback: Int): Int {
        val clean = raw.trim().removePrefix("0x").removePrefix("0X")
        return clean.toIntOrNull(16) ?: fallback
    }

    private fun formatColor(rgb: Int, alpha: Float): String {
        val a = (alpha.coerceIn(0f, 1f) * 255).roundToInt()
        if (a == 0 && (rgb and 0xFFFFFF) == 0) return "#0"
        return String.format("#%02x%06x", a, rgb and 0xFFFFFF)
    }
}
