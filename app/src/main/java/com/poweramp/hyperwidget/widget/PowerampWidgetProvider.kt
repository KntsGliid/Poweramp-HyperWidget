package com.poweramp.hyperwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.poweramp.hyperwidget.R
import com.poweramp.hyperwidget.data.WidgetPreferences
import com.poweramp.hyperwidget.model.ButtonPosition
import com.poweramp.hyperwidget.model.PressAnimStrength
import com.poweramp.hyperwidget.poweramp.PowerampControlReceiver
import com.poweramp.hyperwidget.ui.LaunchPowerampActivity

open class BasePowerampWidgetProvider(
    private val defaultWidthDp: Int,
    private val defaultHeightDp: Int
) : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            WidgetUpdater.updateWidget(context, appWidgetManager, appWidgetId, defaultWidthDp, defaultHeightDp)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        WidgetUpdater.updateWidget(context, appWidgetManager, appWidgetId, defaultWidthDp, defaultHeightDp)
    }

    override fun onRestored(context: Context, oldWidgetIds: IntArray?, newWidgetIds: IntArray?) {
        super.onRestored(context, oldWidgetIds, newWidgetIds)
        if (oldWidgetIds != null && newWidgetIds != null) {
            for (i in oldWidgetIds.indices) {
                if (i < newWidgetIds.size) {
                    WidgetPreferences.copyConfig(context, oldWidgetIds[i], newWidgetIds[i])
                }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetPreferences.deleteConfig(context, it) }
    }
}

class PowerampWidgetProvider4x4 : BasePowerampWidgetProvider(defaultWidthDp = 310, defaultHeightDp = 260)
class PowerampWidgetProvider4x2 : BasePowerampWidgetProvider(defaultWidthDp = 310, defaultHeightDp = 135)
class PowerampWidgetProvider2x2 : BasePowerampWidgetProvider(defaultWidthDp = 150, defaultHeightDp = 150)

object WidgetUpdater {

    fun updateAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        manager.getAppWidgetIds(ComponentName(context, PowerampWidgetProvider4x4::class.java))
            .forEach { updateWidget(context, manager, it, 310, 260) }
        manager.getAppWidgetIds(ComponentName(context, PowerampWidgetProvider4x2::class.java))
            .forEach { updateWidget(context, manager, it, 310, 135) }
        manager.getAppWidgetIds(ComponentName(context, PowerampWidgetProvider2x2::class.java))
            .forEach { updateWidget(context, manager, it, 150, 150) }
    }

    fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        defaultWidthDp: Int = 310,
        defaultHeightDp: Int = 135
    ) {
        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
        val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defaultWidthDp)
            .takeIf { it > 0 } ?: defaultWidthDp
        val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defaultHeightDp)
            .takeIf { it > 0 } ?: defaultHeightDp

        val track = WidgetPreferences.loadTrack(context)
        val albumArt = WidgetPreferences.loadAlbumArt(context)
        val config = WidgetPreferences.loadConfig(context, appWidgetId)

        val bitmaps = WidgetRenderer.render(context, track, albumArt, config, widthDp, heightDp)
        val views = RemoteViews(context.packageName, R.layout.widget_poweramp).apply {
            setImageViewBitmap(R.id.widget_bg_image, bitmaps.backgroundBitmap)
            setImageViewBitmap(R.id.widget_content_image, bitmaps.contentBitmap)

            val launchIntent = Intent(context, LaunchPowerampActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPi = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setOnClickPendingIntent(R.id.widget_content_container, launchPi)

            setViewVisibility(
                R.id.widget_controls_container,
                if (config.showControls) View.VISIBLE else View.GONE
            )

            if (config.showControls) {
                val showPrevNext = config.showPrevNext && widthDp >= 180
                setViewVisibility(R.id.btn_prev_wrap, if (showPrevNext) View.VISIBLE else View.GONE)
                setViewVisibility(R.id.btn_next_wrap, if (showPrevNext) View.VISIBLE else View.GONE)

                setImageViewBitmap(R.id.btn_prev_bg, bitmaps.buttonBgBitmap)
                setImageViewBitmap(R.id.btn_play_bg, bitmaps.buttonBgBitmap)
                setImageViewBitmap(R.id.btn_next_bg, bitmaps.buttonBgBitmap)

                val iconColor = Color.rgb(
                    Color.red(config.iconsColorHex),
                    Color.green(config.iconsColorHex),
                    Color.blue(config.iconsColorHex)
                )
                setInt(R.id.btn_prev, "setColorFilter", iconColor)
                setInt(R.id.btn_play_pause, "setColorFilter", iconColor)
                setInt(R.id.btn_next, "setColorFilter", iconColor)

                setImageViewResource(
                    R.id.btn_play_pause,
                    if (track.isPlaying) R.drawable.ic_geom_pause else R.drawable.ic_geom_play
                )

                val pressBgRes = when (config.pressAnimStrength) {
                    PressAnimStrength.NONE -> android.R.color.transparent
                    PressAnimStrength.SUBTLE -> R.drawable.widget_btn_press_subtle
                    PressAnimStrength.SNAPPY -> R.drawable.widget_btn_press_snappy
                }
                setInt(R.id.btn_prev, "setBackgroundResource", pressBgRes)
                setInt(R.id.btn_play_pause, "setBackgroundResource", pressBgRes)
                setInt(R.id.btn_next, "setBackgroundResource", pressBgRes)

                val density = context.resources.displayMetrics.density
                val padPx = (config.paddingDp * density).toInt().coerceIn(8, 72)
                val padTopPx = (config.paddingVerDp * density).toInt().coerceIn(8, 72)
                val padBottomPx = (config.paddingBottomDp * density).toInt().coerceIn(8, 72)

                val gravity = when (config.buttonPosition) {
                    ButtonPosition.BOTTOM_START -> Gravity.BOTTOM or Gravity.START
                    ButtonPosition.BOTTOM_CENTER -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    ButtonPosition.BOTTOM_END -> Gravity.BOTTOM or Gravity.END
                    ButtonPosition.TOP_START -> Gravity.TOP or Gravity.START
                    ButtonPosition.TOP_END -> Gravity.TOP or Gravity.END
                    ButtonPosition.CENTER_END -> Gravity.CENTER_VERTICAL or Gravity.END
                }
                setInt(R.id.widget_controls_container, "setGravity", gravity)
                setViewPadding(R.id.widget_controls_container, padPx, padTopPx, padPx, padBottomPx)

                setOnClickPendingIntent(
                    R.id.btn_prev,
                    controlPendingIntent(context, PowerampControlReceiver.ACTION_PREV, 101)
                )
                setOnClickPendingIntent(
                    R.id.btn_play_pause,
                    controlPendingIntent(context, PowerampControlReceiver.ACTION_PLAY_PAUSE, 102)
                )
                setOnClickPendingIntent(
                    R.id.btn_next,
                    controlPendingIntent(context, PowerampControlReceiver.ACTION_NEXT, 103)
                )
            }
        }

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun controlPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, PowerampControlReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
