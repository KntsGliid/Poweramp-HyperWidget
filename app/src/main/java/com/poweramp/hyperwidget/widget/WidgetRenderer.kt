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

                // 自定义专辑底色（遮罩）：scrimOpacity 为 0 时完全不绘制遮罩，保持原始亮丽封面
                val scrimAlpha = (config.scrimOpacity.coerceIn(0f, 1f) * 255).roundToInt()
                if (scrimAlpha > 0) {
                    val sRgb = config.scrimColorHex and 0x00FFFFFF
                    val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(scrimAlpha, Color.red(sRgb), Color.green(sRgb), Color.blue(sRgb))
                    }
                    canvas.drawRoundRect(rect, cornerPx, cornerPx, scrimPaint)
                }
            } else if (bgAlpha == 0) {
                val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(165, 22, 24, 32)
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

        val baseTypeface = loadTypeface(context, config)
        val titleTypeface = Typeface.create(baseTypeface, config.titleTextStyle.typefaceStyle)
        val subTypeface = Typeface.create(baseTypeface, config.subTextStyle.typefaceStyle)

        val textAlpha = (config.textOpacity.coerceIn(0f, 1f) * 255).roundToInt()
        val shadowAlphaInt = (config.shadowAlpha.coerceIn(0f, 1f) * 255).roundToInt()
        val baseTextColor = config.textColorHex and 0x00FFFFFF
        val primaryTextColor = Color.argb(textAlpha, Color.red(baseTextColor), Color.green(baseTextColor), Color.blue(baseTextColor))
        val secondaryTextColor = Color.argb((textAlpha * 0.82f).roundToInt(), Color.red(baseTextColor), Color.green(baseTextColor), Color.blue(baseTextColor))
        val accentRgb = config.accentColorHex and 0x00FFFFFF
        val accentColor = Color.argb(textAlpha, Color.red(accentRgb), Color.green(accentRgb), Color.blue(accentRgb))

        val padH = config.paddingDp * scale
        val padTop = config.paddingVerDp * scale
        val controlsAtBottom = config.showControls && (
            config.buttonPosition == ButtonPosition.BOTTOM_START ||
                config.buttonPosition == ButtonPosition.BOTTOM_CENTER ||
                config.buttonPosition == ButtonPosition.BOTTOM_END
            )
        val controlsReserve = if (controlsAtBottom) (config.buttonSizeDp + 14f) * scale else config.paddingBottomDp * scale
        val padBottom = maxOf(config.paddingBottomDp * scale, controlsReserve)

        val offsetX = config.offsetXdp * scale
        val offsetY = config.offsetYdp * scale

        val contentLeft = (padH + offsetX).coerceIn(4f, maxOf(4f, widthPx * 0.45f))
        val minRight = minOf(widthPx - 4f, contentLeft + 60f)
        val contentRight = (widthPx - padH + offsetX).coerceIn(minRight, maxOf(minRight, widthPx - 4f))

        val contentTop = (padTop + offsetY).coerceIn(4f, maxOf(4f, heightPx * 0.40f))
        val minBottom = minOf(heightPx - 4f, contentTop + 36f)
        val contentBottom = (heightPx - padBottom + offsetY).coerceIn(minBottom, maxOf(minBottom, heightPx - 4f))

        val availW = (contentRight - contentLeft).coerceAtLeast(40f)
        val availH = (contentBottom - contentTop).coerceAtLeast(36f)

        val showCoverNow = config.showCover &&
            config.layoutMode != WidgetLayoutMode.TEXT_ONLY &&
            config.layoutMode != WidgetLayoutMode.BACKDROP

        val gapPx = 12f * scale
        val maxCoverByHeight = if (config.layoutMode == WidgetLayoutMode.TOP_COVER) availH * 0.50f else availH
        val maxCoverByWidth = if (config.layoutMode == WidgetLayoutMode.TOP_COVER) availW else availW * 0.44f
        val maxCover = minOf(maxCoverByHeight, maxCoverByWidth).coerceAtLeast(16f * scale)
        val minCover = minOf(28f * scale, maxCover)
        val coverSizePx = if (showCoverNow) {
            (config.coverSizeDp * scale).coerceIn(minCover, maxCover)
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
                    coverX = (contentRight - coverSizePx).coerceAtLeast(contentLeft)
                    coverY = when (config.verticalAlign) {
                        VerticalAlign.TOP -> contentTop
                        VerticalAlign.CENTER -> contentTop + ((availH - coverSizePx) / 2f).coerceAtLeast(0f)
                        VerticalAlign.BOTTOM -> (contentBottom - coverSizePx).coerceAtLeast(contentTop)
                    }
                    textAreaWidth = (availW - coverSizePx - gapPx).coerceAtLeast(40f)
                }
                WidgetLayoutMode.TOP_COVER -> {
                    coverX = when (config.horizontalAlign) {
                        HorizontalAlign.START -> contentLeft
                        HorizontalAlign.CENTER -> contentLeft + ((availW - coverSizePx) / 2f).coerceAtLeast(0f)
                        HorizontalAlign.END -> (contentRight - coverSizePx).coerceAtLeast(contentLeft)
                    }
                    coverY = contentTop
                    textAreaTop = (contentTop + coverSizePx + (6f * scale)).coerceAtMost(contentBottom - 20f)
                    textAreaHeight = (contentBottom - textAreaTop).coerceAtLeast(20f)
                }
                else -> {
                    coverX = contentLeft
                    coverY = when (config.verticalAlign) {
                        VerticalAlign.TOP -> contentTop
                        VerticalAlign.CENTER -> contentTop + ((availH - coverSizePx) / 2f).coerceAtLeast(0f)
                        VerticalAlign.BOTTOM -> (contentBottom - coverSizePx).coerceAtLeast(contentTop)
                    }
                    textAreaLeft = (contentLeft + coverSizePx + gapPx).coerceAtMost(contentRight - 40f)
                    textAreaWidth = (availW - coverSizePx - gapPx).coerceAtLeast(40f)
                }
            }
            drawAlbumCover(canvas, albumArt, coverX, coverY, coverSizePx, config.coverCornerDp * scale, accentColor)
        }

        val trackNumStr = if (config.showTrackNumber) track.formattedTrackNumber(config.trackNumberStyle) else ""
        val playBadge = if (config.showPlayState && track.hasData) {
            if (track.isPlaying) "PLAYING" else "PAUSED"
        } else ""

        val baseTitle = if (track.hasData) track.title.ifBlank { "未知歌曲" } else "等待 Poweramp 播放"
        val songTitle = if (config.trackNumberPosition == TrackNumberPosition.INLINE_TITLE && trackNumStr.isNotBlank()) {
            "$trackNumStr  $baseTitle"
        } else baseTitle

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
            this.typeface = subTypeface
            textSize = config.metaSizeSp * scale
            color = accentColor
            if (shadowAlphaInt > 0 && textAlpha > 0) setShadowLayer(2.5f * scale, 0f, 1f * scale, shadowColor)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = titleTypeface
            textSize = config.titleSizeSp * scale
            color = primaryTextColor
            if (shadowAlphaInt > 0 && textAlpha > 0) setShadowLayer(3f * scale, 0f, 1.2f * scale, shadowColor)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = subTypeface
            textSize = config.subtitleSizeSp * scale
            color = secondaryTextColor
            if (shadowAlphaInt > 0 && textAlpha > 0) setShadowLayer(2f * scale, 0f, 1f * scale, shadowColor)
        }

        val textWidthInt = textAreaWidth.roundToInt().coerceAtLeast(20)
        val isTrackInFlow = config.trackNumberPosition == TrackNumberPosition.ABOVE_TITLE ||
            config.trackNumberPosition == TrackNumberPosition.BELOW_SUBTITLE

        val showTrackInTopMeta = config.trackNumberPosition == TrackNumberPosition.ABOVE_TITLE && trackNumStr.isNotBlank()
        val topMetaText = when {
            showTrackInTopMeta && !config.trackBadgeBgEnabled && playBadge.isNotBlank() -> "$trackNumStr  /  $playBadge"
            !showTrackInTopMeta && playBadge.isNotBlank() -> playBadge
            else -> ""
        }

        val topMetaLayout = if (topMetaText.isNotBlank()) buildLayout(topMetaText, metaPaint, textWidthInt, alignment, 1) else null
        val titleLayout = if (config.showTitle && textAlpha > 0) buildLayout(songTitle, titlePaint, textWidthInt, alignment, 2) else null
        val subLayout = if (subInfoLine.isNotBlank() && textAlpha > 0) buildLayout(subInfoLine, subPaint, textWidthInt, alignment, 2) else null

        val trackBadgeH = if (isTrackInFlow && trackNumStr.isNotBlank() && (config.trackBadgeBgEnabled || config.trackNumberPosition == TrackNumberPosition.BELOW_SUBTITLE || playBadge.isBlank())) {
            measureBadgeHeight(metaPaint, config, scale)
        } else 0f

        val gapSmall = 3f * scale
        var totalTextH = 0f
        if (config.trackNumberPosition == TrackNumberPosition.ABOVE_TITLE && trackBadgeH > 0f && config.trackBadgeBgEnabled) {
            totalTextH += trackBadgeH + gapSmall
        } else if (topMetaLayout != null) {
            totalTextH += topMetaLayout.height + gapSmall
        } else if (config.trackNumberPosition == TrackNumberPosition.ABOVE_TITLE && trackBadgeH > 0f) {
            totalTextH += trackBadgeH + gapSmall
        }
        if (titleLayout != null) totalTextH += titleLayout.height + gapSmall
        if (subLayout != null) totalTextH += subLayout.height + gapSmall
        if (config.trackNumberPosition == TrackNumberPosition.BELOW_SUBTITLE && trackBadgeH > 0f) {
            totalTextH += trackBadgeH
        }

        var cursorY = when (config.verticalAlign) {
            VerticalAlign.TOP -> textAreaTop
            VerticalAlign.CENTER -> textAreaTop + ((textAreaHeight - totalTextH) / 2f).coerceAtLeast(0f)
            VerticalAlign.BOTTOM -> (textAreaTop + textAreaHeight - totalTextH).coerceAtLeast(textAreaTop)
        }

        canvas.save()
        canvas.clipRect(textAreaLeft, textAreaTop, textAreaLeft + textAreaWidth, textAreaTop + textAreaHeight)

        if (config.trackNumberPosition == TrackNumberPosition.ABOVE_TITLE && trackNumStr.isNotBlank() && config.trackBadgeBgEnabled) {
            val badgeX = computeAlignedBadgeX(textAreaLeft, textAreaWidth, trackNumStr, metaPaint, config, scale)
            drawTrackBadge(canvas, trackNumStr, badgeX, cursorY, metaPaint, config, scale)
            cursorY += trackBadgeH + gapSmall
        } else if (topMetaLayout != null) {
            canvas.save()
            canvas.translate(textAreaLeft, cursorY)
            topMetaLayout.draw(canvas)
            canvas.restore()
            cursorY += topMetaLayout.height + gapSmall
        } else if (config.trackNumberPosition == TrackNumberPosition.ABOVE_TITLE && trackNumStr.isNotBlank()) {
            val badgeX = computeAlignedBadgeX(textAreaLeft, textAreaWidth, trackNumStr, metaPaint, config, scale)
            drawTrackBadge(canvas, trackNumStr, badgeX, cursorY, metaPaint, config, scale)
            cursorY += trackBadgeH + gapSmall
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
            cursorY += it.height + gapSmall
        }

        if (config.trackNumberPosition == TrackNumberPosition.BELOW_SUBTITLE && trackNumStr.isNotBlank()) {
            val badgeX = computeAlignedBadgeX(textAreaLeft, textAreaWidth, trackNumStr, metaPaint, config, scale)
            drawTrackBadge(canvas, trackNumStr, badgeX, cursorY, metaPaint, config, scale)
        }

        canvas.restore()

        // 角落固定位置的音轨号（TOP_LEFT / TOP_RIGHT / BOTTOM_LEFT）
        if (trackNumStr.isNotBlank()) {
            val badgeW = measureBadgeWidth(trackNumStr, metaPaint, config, scale)
            val badgeH = measureBadgeHeight(metaPaint, config, scale)
            val cornerMarginH = config.paddingDp * scale
            val cornerMarginTop = config.paddingVerDp * scale
            val cornerMarginBottom = config.paddingBottomDp * scale
            when (config.trackNumberPosition) {
                TrackNumberPosition.TOP_LEFT -> drawTrackBadge(canvas, trackNumStr, cornerMarginH, cornerMarginTop, metaPaint, config, scale)
                TrackNumberPosition.TOP_RIGHT -> drawTrackBadge(canvas, trackNumStr, (widthPx - cornerMarginH - badgeW).coerceAtLeast(4f), cornerMarginTop, metaPaint, config, scale)
                TrackNumberPosition.BOTTOM_LEFT -> drawTrackBadge(canvas, trackNumStr, cornerMarginH, (heightPx - cornerMarginBottom - badgeH).coerceAtLeast(4f), metaPaint, config, scale)
                else -> Unit
            }
        }

        return bmp
    }

    private fun measureBadgeWidth(text: String, paint: TextPaint, config: WidgetConfig, scale: Float): Float {
        val padH = if (config.trackBadgeBgEnabled) config.trackBadgePadHdp * scale else 0f
        return paint.measureText(text) + padH * 2f
    }

    private fun measureBadgeHeight(paint: TextPaint, config: WidgetConfig, scale: Float): Float {
        val fm = paint.fontMetrics
        val textH = fm.descent - fm.ascent
        val padV = if (config.trackBadgeBgEnabled) config.trackBadgePadVdp * scale else 0f
        return textH + padV * 2f
    }

    private fun computeAlignedBadgeX(
        areaLeft: Float,
        areaWidth: Float,
        text: String,
        paint: TextPaint,
        config: WidgetConfig,
        scale: Float
    ): Float {
        val w = measureBadgeWidth(text, paint, config, scale)
        return when (config.horizontalAlign) {
            HorizontalAlign.START -> areaLeft
            HorizontalAlign.CENTER -> areaLeft + ((areaWidth - w) / 2f).coerceAtLeast(0f)
            HorizontalAlign.END -> (areaLeft + areaWidth - w).coerceAtLeast(areaLeft)
        }
    }

    private fun drawTrackBadge(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        paint: TextPaint,
        config: WidgetConfig,
        scale: Float
    ) {
        val w = measureBadgeWidth(text, paint, config, scale)
        val h = measureBadgeHeight(paint, config, scale)
        val padH = if (config.trackBadgeBgEnabled) config.trackBadgePadHdp * scale else 0f
        val padV = if (config.trackBadgeBgEnabled) config.trackBadgePadVdp * scale else 0f

        if (config.trackBadgeBgEnabled) {
            val alpha = (config.trackBadgeBgOpacity.coerceIn(0f, 1f) * 255).roundToInt()
            if (alpha > 0) {
                val rgb = config.trackBadgeBgColorHex and 0xFFFFFF
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
                }
                val radius = config.trackBadgeCornerDp * scale
                canvas.drawRoundRect(RectF(x, y, x + w, y + h), radius, radius, bgPaint)
            }
        }
        val baseline = y + padV - paint.fontMetrics.ascent
        canvas.drawText(text, x + padH, baseline, paint)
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
