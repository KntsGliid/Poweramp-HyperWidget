package com.poweramp.hyperwidget.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.palette.graphics.Palette
import com.poweramp.hyperwidget.model.FontFamilyOption
import com.poweramp.hyperwidget.model.HorizontalAlign
import com.poweramp.hyperwidget.model.PowerampTrack
import com.poweramp.hyperwidget.model.VerticalAlign
import com.poweramp.hyperwidget.model.WidgetConfig
import com.poweramp.hyperwidget.model.WidgetLayoutMode
import java.io.File
import kotlin.math.roundToInt

data class RenderedWidgetBitmaps(
    val backgroundBitmap: Bitmap,
    val contentBitmap: Bitmap
)

object WidgetRenderer {

    fun render(
        context: Context,
        track: PowerampTrack,
        albumArt: Bitmap?,
        config: WidgetConfig,
        widthDp: Int,
        heightDp: Int
    ): RenderedWidgetBitmaps {
        val density = context.resources.displayMetrics.density
        val maxScale = minOf(density, 720f / maxOf(widthDp, heightDp, 1).toFloat())
        val scale = maxScale.coerceAtLeast(1.5f)

        val widthPx = (widthDp * scale).roundToInt().coerceIn(200, 900)
        val heightPx = (heightDp * scale).roundToInt().coerceIn(160, 900)

        val resolvedBgColor = resolveBackgroundColor(config, albumArt)
        val bgBitmap = renderBackground(widthPx, heightPx, scale, config, resolvedBgColor, albumArt)
        val contentBitmap = renderContent(context, widthPx, heightPx, scale, track, albumArt, config)

        return RenderedWidgetBitmaps(bgBitmap, contentBitmap)
    }

    private fun resolveBackgroundColor(config: WidgetConfig, albumArt: Bitmap?): Int {
        if (!config.followAlbumColor || albumArt == null) {
            return config.bgColorHex and 0x00FFFFFF
        }
        val palette = Palette.from(albumArt).generate()
        val swatchColor = palette.getDarkMutedColor(
            palette.getDarkVibrantColor(
                palette.getDominantColor(config.bgColorHex)
            )
        )
        return swatchColor and 0x00FFFFFF
    }

    private fun renderBackground(
        widthPx: Int,
        heightPx: Int,
        scale: Float,
        config: WidgetConfig,
        rgbColor: Int,
        albumArt: Bitmap?
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cornerPx = config.bgCornerDp * scale
        val rect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
        val alpha = (config.bgOpacity.coerceIn(0f, 1f) * 255).roundToInt()

        if (config.layoutMode == WidgetLayoutMode.BACKDROP && albumArt != null && alpha > 0) {
            val scaledCover = centerCropBitmap(albumArt, widthPx, heightPx)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(scaledCover, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                this.alpha = alpha
            }
            canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((alpha * 0.55f).roundToInt(), 12, 14, 20)
            }
            canvas.drawRoundRect(rect, cornerPx, cornerPx, scrimPaint)
        } else {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(alpha, Color.red(rgbColor), Color.green(rgbColor), Color.blue(rgbColor))
            }
            canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)
        }
        return bmp
    }

    private fun renderContent(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        scale: Float,
        track: PowerampTrack,
        albumArt: Bitmap?,
        config: WidgetConfig
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val typeface = loadTypeface(context, config)
        val textAlpha = (config.textOpacity.coerceIn(0.15f, 1f) * 255).roundToInt()
        val baseTextColor = config.textColorHex and 0x00FFFFFF
        val primaryTextColor = Color.argb(
            textAlpha,
            Color.red(baseTextColor),
            Color.green(baseTextColor),
            Color.blue(baseTextColor)
        )
        val secondaryTextColor = Color.argb(
            (textAlpha * 0.78f).roundToInt(),
            Color.red(baseTextColor),
            Color.green(baseTextColor),
            Color.blue(baseTextColor)
        )
        val accentRgb = config.accentColorHex and 0x00FFFFFF
        val accentColor = Color.argb(
            textAlpha,
            Color.red(accentRgb),
            Color.green(accentRgb),
            Color.blue(accentRgb)
        )

        val padPx = config.paddingDp * scale
        val offsetX = config.offsetXdp * scale
        val offsetY = config.offsetYdp * scale

        val contentLeft = (padPx + offsetX).coerceIn(4f, widthPx * 0.45f)
        val contentRight = (widthPx - padPx + offsetX).coerceIn(contentLeft + 60f, widthPx - 4f)
        val contentTop = (padPx + offsetY).coerceIn(4f, heightPx * 0.45f)
        val contentBottom = (heightPx - padPx + offsetY).coerceIn(contentTop + 40f, heightPx - 4f)
        val availW = (contentRight - contentLeft).coerceAtLeast(40f)
        val availH = (contentBottom - contentTop).coerceAtLeast(40f)

        val showCoverNow = config.showCover &&
            config.layoutMode != WidgetLayoutMode.TEXT_ONLY &&
            config.layoutMode != WidgetLayoutMode.BACKDROP

        val gapPx = 12f * scale
        val maxCoverByHeight = if (config.layoutMode == WidgetLayoutMode.TOP_COVER) availH * 0.48f else availH
        val maxCoverByWidth = if (config.layoutMode == WidgetLayoutMode.TOP_COVER) availW else availW * 0.44f
        val coverSizePx = if (showCoverNow) {
            (config.coverSizeDp * scale).coerceIn(32f * scale, minOf(maxCoverByHeight, maxCoverByWidth))
        } else 0f

        var textAreaLeft = contentLeft
        var textAreaWidth = availW
        var textAreaTop = contentTop
        var textAreaHeight = availH

        if (showCoverNow) {
            val coverX: Float
            val coverY: Float
            when (config.layoutMode) {
                WidgetLayoutMode.RIGHT_COVER -> {
                    coverX = contentRight - coverSizePx
                    coverY = when (config.verticalAlign) {
                        VerticalAlign.TOP -> contentTop
                        VerticalAlign.CENTER -> contentTop + (availH - coverSizePx) / 2f
                        VerticalAlign.BOTTOM -> contentBottom - coverSizePx
                    }
                    textAreaWidth = (availW - coverSizePx - gapPx).coerceAtLeast(40f)
                }
                WidgetLayoutMode.TOP_COVER -> {
                    coverX = when (config.horizontalAlign) {
                        HorizontalAlign.START -> contentLeft
                        HorizontalAlign.CENTER -> contentLeft + (availW - coverSizePx) / 2f
                        HorizontalAlign.END -> contentRight - coverSizePx
                    }
                    coverY = contentTop
                    textAreaTop = contentTop + coverSizePx + (8f * scale)
                    textAreaHeight = (contentBottom - textAreaTop).coerceAtLeast(24f)
                }
                else -> { // LEFT_COVER
                    coverX = contentLeft
                    coverY = when (config.verticalAlign) {
                        VerticalAlign.TOP -> contentTop
                        VerticalAlign.CENTER -> contentTop + (availH - coverSizePx) / 2f
                        VerticalAlign.BOTTOM -> contentBottom - coverSizePx
                    }
                    textAreaLeft = contentLeft + coverSizePx + gapPx
                    textAreaWidth = (availW - coverSizePx - gapPx).coerceAtLeast(40f)
                }
            }
            drawAlbumCover(canvas, albumArt, coverX, coverY, coverSizePx, config.coverCornerDp * scale, accentColor)
        }

        // Prepare metadata lines
        val songTitle = if (track.hasData) track.title.ifBlank { "未知歌曲" } else "等待 Poweramp 播放"
        val trackNumStr = if (config.showTrackNumber) track.formattedTrackNumber(config.trackNumberStyle) else ""
        val playBadge = if (config.showPlayState && track.hasData) {
            if (track.isPlaying) "▶ 播放中" else "⏸ 已暂停"
        } else ""

        val topMetaLine = listOf(trackNumStr, playBadge).filter { it.isNotBlank() }.joinToString("  •  ")
        val artistLine = if (config.showArtist) track.artist else ""
        val albumLine = if (config.showAlbum) track.album else ""
        val subInfoLine = when {
            track.hasData -> listOf(artistLine, albumLine).filter { it.isNotBlank() }.joinToString(" · ")
            else -> "点击卡片打开 Poweramp"
        }

        val alignment = when (config.horizontalAlign) {
            HorizontalAlign.START -> Layout.Alignment.ALIGN_NORMAL
            HorizontalAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
            HorizontalAlign.END -> Layout.Alignment.ALIGN_OPPOSITE
        }

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = config.metaSizeSp * scale
            color = accentColor
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textSize = config.titleSizeSp * scale
            color = primaryTextColor
            setShadowLayer(2f * scale, 0f, 1f * scale, Color.argb(70, 0, 0, 0))
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = config.subtitleSizeSp * scale
            color = secondaryTextColor
        }

        val textWidthInt = textAreaWidth.roundToInt().coerceAtLeast(20)
        val metaLayout = if (topMetaLine.isNotBlank()) buildLayout(topMetaLine, metaPaint, textWidthInt, alignment, 1) else null
        val titleLayout = if (config.showTitle) buildLayout(songTitle, titlePaint, textWidthInt, alignment, 2) else null
        val subLayout = if (subInfoLine.isNotBlank()) buildLayout(subInfoLine, subPaint, textWidthInt, alignment, 2) else null

        val gapSmall = 3f * scale
        var totalTextH = 0f
        if (metaLayout != null) totalTextH += metaLayout.height + gapSmall
        if (titleLayout != null) totalTextH += titleLayout.height + gapSmall
        if (subLayout != null) totalTextH += subLayout.height

        var cursorY = when (config.verticalAlign) {
            VerticalAlign.TOP -> textAreaTop
            VerticalAlign.CENTER -> textAreaTop + ((textAreaHeight - totalTextH) / 2f).coerceAtLeast(0f)
            VerticalAlign.BOTTOM -> (textAreaTop + textAreaHeight - totalTextH).coerceAtLeast(textAreaTop)
        }

        canvas.save()
        canvas.clipRect(textAreaLeft, textAreaTop, textAreaLeft + textAreaWidth, textAreaTop + textAreaHeight)

        metaLayout?.let {
            canvas.save()
            canvas.translate(textAreaLeft, cursorY)
            it.draw(canvas)
            canvas.restore()
            cursorY += it.height + gapSmall
        }
        titleLayout?.let {
            canvas.save()
            canvas.translate(textAreaLeft, cursorY)
            it.draw(canvas)
            canvas.restore()
            cursorY += it.height + gapSmall
        }
        subLayout?.let {
            canvas.save()
            canvas.translate(textAreaLeft, cursorY)
            it.draw(canvas)
            canvas.restore()
        }

        canvas.restore()
        return bmp
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment,
        maxLines: Int
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setIncludePad(false)
            .build()
    }

    private fun drawAlbumCover(
        canvas: Canvas,
        albumArt: Bitmap?,
        x: Float,
        y: Float,
        size: Float,
        cornerRadius: Float,
        accentColor: Int
    ) {
        val rect = RectF(x, y, x + size, y + size)
        val radius = cornerRadius.coerceAtMost(size / 2f)
        if (albumArt != null) {
            val cropped = centerCropBitmap(albumArt, size.roundToInt().coerceAtLeast(1), size.roundToInt().coerceAtLeast(1))
            val shader = BitmapShader(cropped, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val matrix = android.graphics.Matrix().apply { setTranslate(x, y) }
            shader.setLocalMatrix(matrix)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
            canvas.drawRoundRect(rect, radius, radius, paint)
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(55, 255, 255, 255)
            }
            canvas.drawRoundRect(rect, radius, radius, bgPaint)

            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = size * 0.42f
                textAlign = Paint.Align.CENTER
            }
            val fm = notePaint.fontMetrics
            val cy = y + size / 2f - (fm.ascent + fm.descent) / 2f
            canvas.drawText("♫", x + size / 2f, cy, notePaint)
        }
    }

    private fun centerCropBitmap(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val dstRatio = targetW.toFloat() / targetH.toFloat()
        val cropW: Int
        val cropH: Int
        val cropX: Int
        val cropY: Int
        if (srcRatio > dstRatio) {
            cropH = src.height
            cropW = (src.height * dstRatio).roundToInt().coerceAtMost(src.width)
            cropX = (src.width - cropW) / 2
            cropY = 0
        } else {
            cropW = src.width
            cropH = (src.width / dstRatio).roundToInt().coerceAtMost(src.height)
            cropX = 0
            cropY = (src.height - cropH) / 2
        }
        val cropped = Bitmap.createBitmap(src, cropX.coerceAtLeast(0), cropY.coerceAtLeast(0), cropW.coerceAtLeast(1), cropH.coerceAtLeast(1))
        return Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
    }

    private fun loadTypeface(context: Context, config: WidgetConfig): Typeface {
        return when (config.fontFamily) {
            FontFamilyOption.SANS -> Typeface.SANS_SERIF
            FontFamilyOption.SERIF -> Typeface.SERIF
            FontFamilyOption.MONO -> Typeface.MONOSPACE
            FontFamilyOption.DISPLAY_BOLD -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            FontFamilyOption.CUSTOM_FILE -> {
                val file = File(config.customFontPath)
                if (config.customFontPath.isNotBlank() && file.exists()) {
                    runCatching { Typeface.createFromFile(file) }.getOrDefault(Typeface.SANS_SERIF)
                } else {
                    Typeface.SANS_SERIF
                }
            }
        }
    }
}
