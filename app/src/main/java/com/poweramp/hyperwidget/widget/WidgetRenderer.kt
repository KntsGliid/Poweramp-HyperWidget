package com.poweramp.hyperwidget.widget

import android.content.Context
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.palette.graphics.Palette
import com.poweramp.hyperwidget.model.*
import java.io.File
import kotlin.math.roundToInt

data class RenderedWidgetBitmaps(
    val backgroundBitmap: Bitmap,
    val contentBitmap: Bitmap,
    val buttonBgBitmap: Bitmap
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
        val maxScale = minOf(density, 640f / maxOf(widthDp, heightDp, 1).toFloat())
        val scale = maxScale.coerceAtLeast(1.5f)

        val widthPx = (widthDp * scale).roundToInt().coerceIn(200, 760)
        val heightPx = (heightDp * scale).roundToInt().coerceIn(160, 760)

        val resolvedBgColor = resolveBackgroundColor(config, albumArt)
        val bgBitmap = renderBackground(widthPx, heightPx, scale, config, resolvedBgColor, albumArt)
        val contentBitmap = renderContent(context, widthPx, heightPx, scale, track, albumArt, config)
        val buttonBgBitmap = renderButtonBackground(config, scale)

        return RenderedWidgetBitmaps(bgBitmap, contentBitmap, buttonBgBitmap)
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

        val bgAlpha = (config.bgOpacity.coerceIn(0f, 1f) * 255).roundToInt()
        if (bgAlpha > 0) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(bgAlpha, Color.red(rgbColor), Color.green(rgbColor), Color.blue(rgbColor))
            }
            canvas.drawRoundRect(rect, cornerPx, cornerPx, bgPaint)
        }

        if (config.layoutMode == WidgetLayoutMode.BACKDROP) {
            val aaAlphaInt = (config.aaAlpha.coerceIn(0f, 1f) * 255).roundToInt()
            if (albumArt != null && aaAlphaInt > 0) {
                val scaledCover = centerCropBitmap(albumArt, widthPx, heightPx)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = BitmapShader(scaledCover, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                    alpha = aaAlphaInt
                }
                canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

                // Poweramp Album 风格双段渐暗遮罩，确保白色文字在亮色封面上依然清晰
                val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, heightPx.toFloat(),
                        intArrayOf(
                            Color.argb((aaAlphaInt * 0.52f).roundToInt(), 10, 12, 16),
                            Color.argb((aaAlphaInt * 0.18f).roundToInt(), 10, 12, 16),
                            Color.argb((aaAlphaInt * 0.62f).roundToInt(), 10, 12, 16)
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(rect, cornerPx, cornerPx, scrimPaint)
            } else if (bgAlpha == 0) {
                // 无封面时给出优雅半透明暗底占位
                val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(175, 22, 24, 32)
                }
                canvas.drawRoundRect(rect, cornerPx, cornerPx, fallbackPaint)
            }
        }
        return bmp
    }

    private fun renderButtonBackground(config: WidgetConfig, scale: Float): Bitmap {
        val sizePx = (config.buttonSizeDp * scale).roundToInt().coerceIn(48, 160)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (config.buttonStyle == ButtonShapeStyle.GHOST || config.buttonOpacity <= 0.01f) {
            return bmp
        }
        val alpha = (config.buttonOpacity.coerceIn(0f, 1f) * 255).roundToInt()
        val rgb = config.buttonColorHex and 0xFFFFFF
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
        }
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val radius = when (config.buttonStyle) {
            ButtonShapeStyle.CIRCLE -> sizePx / 2f
            ButtonShapeStyle.PILL -> sizePx * 0.28f
            ButtonShapeStyle.GHOST -> 0f
        }
        canvas.drawRoundRect(rect, radius, radius, paint)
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
        val shadowAlphaInt = (config.shadowAlpha.coerceIn(0f, 1f) * 255).roundToInt()
        val baseTextColor = config.textColorHex and 0x00FFFFFF
        val primaryTextColor = Color.argb(textAlpha, Color.red(baseTextColor), Color.green(baseTextColor), Color.blue(baseTextColor))
        val secondaryTextColor = Color.argb((textAlpha * 0.80f).roundToInt(), Color.red(baseTextColor), Color.green(baseTextColor), Color.blue(baseTextColor))
        val accentRgb = config.accentColorHex and 0x00FFFFFF
        val accentColor = Color.argb(textAlpha, Color.red(accentRgb), Color.green(accentRgb), Color.blue(accentRgb))

        val padH = config.paddingDp * scale
        val padTop = config.paddingVerDp * scale
        val controlsReserve = if (config.showControls) (config.buttonSizeDp + 18f) * scale else config.paddingBottomDp * scale
        val padBottom = maxOf(config.paddingBottomDp * scale, controlsReserve)

        val offsetX = config.offsetXdp * scale
        val offsetY = config.offsetYdp * scale

        val contentLeft = (padH + offsetX).coerceIn(4f, widthPx * 0.45f)
        val contentRight = (widthPx - padH + offsetX).coerceIn(contentLeft + 60f, widthPx - 4f)
        val contentTop = (padTop + offsetY).coerceIn(4f, heightPx * 0.45f)
        val contentBottom = (heightPx - padBottom + offsetY).coerceIn(contentTop + 36f, heightPx - 4f)
        val availW = (contentRight - contentLeft).coerceAtLeast(40f)
        val availH = (contentBottom - contentTop).coerceAtLeast(36f)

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
                else -> {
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

        val songTitle = if (track.hasData) track.title.ifBlank { "未知歌曲" } else "等待 Poweramp 播放"
        val trackNumStr = if (config.showTrackNumber) track.formattedTrackNumber(config.trackNumberStyle) else ""
        val playBadge = if (config.showPlayState && track.hasData) {
            if (track.isPlaying) "PLAYING" else "PAUSED"
        } else ""

        val topMetaLine = listOf(trackNumStr, playBadge).filter { it.isNotBlank() }.joinToString("  /  ")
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

        val shadowColor = Color.argb(shadowAlphaInt, 0, 0, 0)
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = config.metaSizeSp * scale
            color = accentColor
            if (shadowAlphaInt > 0) setShadowLayer(2.5f * scale, 0f, 1f * scale, shadowColor)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textSize = config.titleSizeSp * scale
            color = primaryTextColor
            if (shadowAlphaInt > 0) setShadowLayer(3f * scale, 0f, 1.2f * scale, shadowColor)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = config.subtitleSizeSp * scale
            color = secondaryTextColor
            if (shadowAlphaInt > 0) setShadowLayer(2f * scale, 0f, 1f * scale, shadowColor)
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
            val matrix = Matrix().apply { setTranslate(x, y) }
            shader.setLocalMatrix(matrix)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
            canvas.drawRoundRect(rect, radius, radius, paint)
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(48, 255, 255, 255)
            }
            canvas.drawRoundRect(rect, radius, radius, bgPaint)

            // 纯净黑白/强调色几何黑胶唱片占位图形（无 emoji）
            val cx = x + size / 2f
            val cy = y + size / 2f
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = size * 0.045f
                color = accentColor
            }
            canvas.drawCircle(cx, cy, size * 0.28f, ringPaint)
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = accentColor
            }
            canvas.drawCircle(cx, cy, size * 0.08f, dotPaint)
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
