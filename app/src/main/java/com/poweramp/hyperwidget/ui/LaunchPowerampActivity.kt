package com.poweramp.hyperwidget.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.poweramp.hyperwidget.poweramp.PowerampConstants

class LaunchPowerampActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openPowerampCurrentTrack()
        finish()
    }

    private fun openPowerampCurrentTrack() {
        // 1. 优先使用 Poweramp 官方 ACTION_SHOW_CURRENT 直达正在播放的曲目界面
        val showCurrentIntent = Intent(PowerampConstants.ACTION_SHOW_CURRENT).apply {
            setPackage(PowerampConstants.PACKAGE_NAME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val resolved = showCurrentIntent.resolveActivity(packageManager)
        if (resolved != null) {
            runCatching {
                startActivity(showCurrentIntent)
                return
            }
        }

        // 2. 回退到 Poweramp 主启动入口
        val launchIntent = packageManager.getLaunchIntentForPackage(PowerampConstants.PACKAGE_NAME)
        if (launchIntent != null) {
            launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "未检测到 Poweramp，请先安装 Poweramp 播放器", Toast.LENGTH_SHORT).show()
        }
    }
}
