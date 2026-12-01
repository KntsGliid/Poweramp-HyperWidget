package com.poweramp.hyperwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.poweramp.hyperwidget.R
import com.poweramp.hyperwidget.data.WidgetPreferences
import com.poweramp.hyperwidget.poweramp.PowerampConstants
import com.poweramp.hyperwidget.ui.LaunchPowerampActivity

open class BasePowerampWidgetProvider(
    private val defaultWidthDp: Int,
    private val defaultHeightDp: Int
) : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == PowerampConstants.ACTION_MIUI_APPWIDGET_UPDATE) {
            val appWidgetIds = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
            if (appWidgetIds != null && appWidgetIds.isNotEmpty()) {
                onUpdate(context, AppWidgetManager.getInstance(context), appWidgetIds)
            } else {
                WidgetUpdater.updateAllWidgets(context)
            }
            return
        }
        super.onReceive(context, intent)
    }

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
        // HyperOS / MIUI 云恢复小组件 ID 迁移
        if (newOptions.getBoolean(PowerampConstants.MIUI_ID_CHANGED, false) &&
            !newOptions.getBoolean(PowerampConstants.MIUI_ID_CHANGED_COMPLETE, false)
        ) {
            val oldIds = newOptions.getIntArray(PowerampConstants.MIUI_OLD_IDS)
            val newIds = newOptions.getIntArray(PowerampConstants.MIUI_NEW_IDS)
            if (oldIds != null && newIds != null) {
                for (i in oldIds.indices) {
                    if (i < newIds.size) {
                        WidgetPreferences.copyConfig(context, oldIds[i], newIds[i])
                    }
                }
            }
            newOptions.putBoolean(PowerampConstants.MIUI_ID_CHANGED_COMPLETE, true)
            appWidgetManager.updateAppWidgetOptions(appWidgetId, newOptions)
        }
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

class PowerampWidgetProvider4x2 : BasePowerampWidgetProvider(defaultWidthDp = 310, defaultHeightDp = 135)
class PowerampWidgetProvider2x2 : BasePowerampWidgetProvider(defaultWidthDp = 150, defaultHeightDp = 150)

object WidgetUpdater {

    fun updateAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids4x2 = manager.getAppWidgetIds(ComponentName(context, PowerampWidgetProvider4x2::class.java))
        ids4x2.forEach { updateWidget(context, manager, it, 310, 135) }

        val ids2x2 = manager.getAppWidgetIds(ComponentName(context, PowerampWidgetProvider2x2::class.java))
        ids2x2.forEach { updateWidget(context, manager, it, 150, 150) }
    }

    fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        defaultWidthDp: Int = 310,
        defaultHeightDp: Int = 135
    ) {
        val options = appWidgetManager.getAppWidgetOptions(appWidgetId) ?: Bundle()
        val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defaultWidthDp)
            .takeIf { it > 0 } ?: defaultWidthDp
        val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defaultHeightDp)
            .takeIf { it > 0 } ?: defaultHeightDp

        // 注册 HyperOS 长按编辑入口 (miuiEditUri)
        val editUri = "hyperwidget://com.poweramp.hyperwidget/widget/edit?appWidgetId=$appWidgetId"
        if (options.getString(PowerampConstants.MIUI_EDIT_URI) != editUri) {
            options.putString(PowerampConstants.MIUI_EDIT_URI, editUri)
            appWidgetManager.updateAppWidgetOptions(appWidgetId, options)
        }

        val track = WidgetPreferences.loadTrack(context)
        val albumArt = WidgetPreferences.loadAlbumArt(context)
        val config = WidgetPreferences.loadConfig(context, appWidgetId)

        val bitmaps = WidgetRenderer.render(context, track, albumArt, config, widthDp, heightDp)
        val views = RemoteViews(context.packageName, R.layout.widget_poweramp).apply {
            setImageViewBitmap(R.id.widget_bg_image, bitmaps.backgroundBitmap)
            setImageViewBitmap(R.id.widget_content_image, bitmaps.contentBitmap)

            // HyperOS 规范推荐：点击小组件直接通过 PendingIntent.getActivity 跳转
            val launchIntent = Intent(context, LaunchPowerampActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setOnClickPendingIntent(R.id.widget_content_container, pendingIntent)
        }

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
