package com.poweramp.hyperwidget.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poweramp.hyperwidget.data.WidgetPreferences
import com.poweramp.hyperwidget.poweramp.PowerampNotificationListener
import com.poweramp.hyperwidget.widget.PowerampWidgetProvider2x2
import com.poweramp.hyperwidget.widget.PowerampWidgetProvider4x2
import com.poweramp.hyperwidget.widget.PowerampWidgetProvider4x4

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PowerampNotificationListener.syncNow(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                MainScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    var track by remember { mutableStateOf(WidgetPreferences.loadTrack(context)) }
    var albumArt by remember { mutableStateOf(WidgetPreferences.loadAlbumArt(context)) }
    var listenerEnabled by remember { mutableStateOf(PowerampNotificationListener.isEnabled(context)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Poweramp 灵动小组件", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        PowerampNotificationListener.syncNow(context)
                        track = WidgetPreferences.loadTrack(context)
                        albumArt = WidgetPreferences.loadAlbumArt(context)
                        listenerEnabled = PowerampNotificationListener.isEnabled(context)
                        Toast.makeText(context, "已同步 Poweramp 播放状态", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "同步")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF2B2E3B)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (albumArt != null) {
                            Image(
                                bitmap = albumArt!!.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFFFF6D3B))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (track.hasData) track.title else "未检测到 Poweramp 正在播放",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (track.hasData) "${track.artist} · ${track.album}" else "请先在 Poweramp 播放一首歌曲",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        if (track.trackNumber > 0) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "音轨号: #${String.format("%02d", track.trackNumber)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFF6D3B)
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (listenerEnabled) MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (listenerEnabled) "媒体会话同步已开启" else "建议开启通知使用权",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "开启通知使用权后可直接读取系统 MediaSession，确保澎湃OS 4 后台切换歌曲时封面、音轨号毫秒级同步。",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (!listenerEnabled) {
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }) {
                            Text("前往开启通知使用权")
                        }
                    }
                }
            }

            Card(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("添加到澎湃OS 4 桌面", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { requestPinWidget(context, PowerampWidgetProvider4x4::class.java) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("4×4")
                        }
                        Button(
                            onClick = { requestPinWidget(context, PowerampWidgetProvider4x2::class.java) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("4×2")
                        }
                        OutlinedButton(
                            onClick = { requestPinWidget(context, PowerampWidgetProvider2x2::class.java) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("2×2")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            context.startActivity(Intent(context, WidgetConfigActivity::class.java))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("样式配置 / 剪贴板导入 Poweramp JSON")
                    }
                }
            }

            Card(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("澎湃OS 4 添加与使用提示", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("1. 若点击上方按钮无弹窗，请在「应用管理 → 权限管理」中开启「桌面快捷方式」，或在桌面双指捏合 → 添加小部件 → 搜索「安卓小部件」找到本应用。", style = MaterialTheme.typography.bodySmall)
                    Text("2. 建议开启「自启动」并将省电策略设为「无限制」，避免切歌时被系统回收。", style = MaterialTheme.typography.bodySmall)
                    Text("3. 点击播放/上下曲几何按钮可控制 Poweramp，点击卡片其他区域直接跳转 Poweramp 正在播放界面。", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun requestPinWidget(context: android.content.Context, providerClass: Class<*>) {
    val manager = AppWidgetManager.getInstance(context)
    val provider = ComponentName(context, providerClass)
    if (manager.isRequestPinAppWidgetSupported) {
        manager.requestPinAppWidget(provider, null, null)
    } else {
        Toast.makeText(context, "请在桌面双指捏合 → 添加小部件 → 安卓小部件中手动添加", Toast.LENGTH_LONG).show()
    }
}
