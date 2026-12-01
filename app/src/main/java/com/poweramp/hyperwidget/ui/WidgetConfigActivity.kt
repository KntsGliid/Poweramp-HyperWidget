package com.poweramp.hyperwidget.ui

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poweramp.hyperwidget.data.WidgetPreferences
import com.poweramp.hyperwidget.model.*
import com.poweramp.hyperwidget.widget.WidgetRenderer
import com.poweramp.hyperwidget.widget.WidgetUpdater
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // 兼容 HyperOS miuiEditUri 参数 (?appWidgetId=...)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetId = intent?.data?.getQueryParameter("appWidgetId")?.toIntOrNull()
                ?: AppWidgetManager.INVALID_APPWIDGET_ID
        }

        val initialConfig = WidgetPreferences.loadConfig(this, appWidgetId)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                WidgetConfigScreen(
                    appWidgetId = appWidgetId,
                    initialConfig = initialConfig,
                    onSave = { finalConfig ->
                        WidgetPreferences.saveConfig(this, appWidgetId, finalConfig)
                        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            WidgetUpdater.updateWidget(this, AppWidgetManager.getInstance(this), appWidgetId)
                            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            setResult(RESULT_OK, resultValue)
                        } else {
                            WidgetUpdater.updateAllWidgets(this)
                            setResult(RESULT_OK)
                        }
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetConfigScreen(
    appWidgetId: Int,
    initialConfig: WidgetConfig,
    onSave: (WidgetConfig) -> Unit
) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(initialConfig) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("位置与布局", "字体与大小", "透明与配色", "元数据")

    val sampleTrack = remember {
        val loaded = WidgetPreferences.loadTrack(context)
        if (loaded.hasData) loaded else PowerampTrack(
            title = "Hotel California (Live)",
            artist = "Eagles",
            album = "Hell Freezes Over",
            trackNumber = 6,
            totalTracks = 15,
            isPlaying = true
        )
    }
    val albumArt = remember { WidgetPreferences.loadAlbumArt(context) }

    val renderedPreview = remember(config, sampleTrack, albumArt) {
        WidgetRenderer.render(context, sampleTrack, albumArt, config, 310, 135)
    }

    val fontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = copyFontToInternal(context, uri)
            if (saved != null) {
                config = config.copy(
                    fontFamily = FontFamilyOption.CUSTOM_FILE,
                    customFontPath = saved.first,
                    customFontName = saved.second
                )
                Toast.makeText(context, "已导入字体: ${saved.second}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "字体导入失败，请选择 .ttf 或 .otf 文件", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (appWidgetId > 0) "自定义小组件 #$appWidgetId" else "自定义默认小组件样式",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                actions = {
                    Button(
                        onClick = { onSave(config) },
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("应用")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 实时预览区（模拟澎湃OS 4 桌面壁纸背景）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF2B3553), Color(0xFF50385E), Color(0xFF1F273B))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(310.dp)
                        .height(135.dp)
                ) {
                    Image(
                        bitmap = renderedPreview.backgroundBitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.FillBounds
                    )
                    Image(
                        bitmap = renderedPreview.contentBitmap.asImageBitmap(),
                        contentDescription = "小组件实时预览",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.FillBounds
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, maxLines = 1) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> PositionAndLayoutTab(config) { config = it }
                    1 -> FontAndSizeTab(
                        config = config,
                        onUpdate = { config = it },
                        onImportFont = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*")) }
                    )
                    2 -> AppearanceTab(config) { config = it }
                    3 -> MetadataTab(config) { config = it }
                }
            }
        }
    }
}

@Composable
private fun PositionAndLayoutTab(config: WidgetConfig, onUpdate: (WidgetConfig) -> Unit) {
    SectionLabel("布局模式")
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WidgetLayoutMode.entries.forEach { mode ->
            FilterChip(
                selected = config.layoutMode == mode,
                onClick = { onUpdate(config.copy(layoutMode = mode)) },
                label = { Text(mode.label) }
            )
        }
    }

    SectionLabel("水平对齐")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalAlign.entries.forEach { align ->
            FilterChip(
                selected = config.horizontalAlign == align,
                onClick = { onUpdate(config.copy(horizontalAlign = align)) },
                label = { Text(align.label) }
            )
        }
    }

    SectionLabel("垂直对齐")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VerticalAlign.entries.forEach { align ->
            FilterChip(
                selected = config.verticalAlign == align,
                onClick = { onUpdate(config.copy(verticalAlign = align)) },
                label = { Text(align.label) }
            )
        }
    }

    SliderRow("内边距", config.paddingDp, 6f..28f, "${config.paddingDp.roundToInt()} dp") {
        onUpdate(config.copy(paddingDp = it))
    }
    SliderRow("水平位置偏移 (X)", config.offsetXdp, -32f..32f, "${config.offsetXdp.roundToInt()} dp") {
        onUpdate(config.copy(offsetXdp = it))
    }
    SliderRow("垂直位置偏移 (Y)", config.offsetYdp, -32f..32f, "${config.offsetYdp.roundToInt()} dp") {
        onUpdate(config.copy(offsetYdp = it))
    }
}

@Composable
private fun FontAndSizeTab(
    config: WidgetConfig,
    onUpdate: (WidgetConfig) -> Unit,
    onImportFont: () -> Unit
) {
    SectionLabel("字体风格")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FontFamilyOption.entries.forEach { font ->
                FilterChip(
                    selected = config.fontFamily == font,
                    onClick = {
                        if (font == FontFamilyOption.CUSTOM_FILE && config.customFontPath.isBlank()) {
                            onImportFont()
                        } else {
                            onUpdate(config.copy(fontFamily = font))
                        }
                    },
                    label = { Text(font.label) }
                )
            }
        }
        OutlinedButton(onClick = onImportFont) {
            Icon(Icons.Default.FontDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (config.customFontName.isNotBlank()) "更换自定义字体 (${config.customFontName})"
                else "从手机导入自定义字体 (.ttf / .otf)"
            )
        }
    }

    SliderRow("歌曲名大小", config.titleSizeSp, 12f..28f, "${config.titleSizeSp.roundToInt()} sp") {
        onUpdate(config.copy(titleSizeSp = it))
    }
    SliderRow("歌手/专辑大小", config.subtitleSizeSp, 10f..20f, "${config.subtitleSizeSp.roundToInt()} sp") {
        onUpdate(config.copy(subtitleSizeSp = it))
    }
    SliderRow("音轨号/状态大小", config.metaSizeSp, 9f..18f, "${config.metaSizeSp.roundToInt()} sp") {
        onUpdate(config.copy(metaSizeSp = it))
    }
    SliderRow("专辑封面尺寸", config.coverSizeDp, 48f..130f, "${config.coverSizeDp.roundToInt()} dp") {
        onUpdate(config.copy(coverSizeDp = it))
    }
}

@Composable
private fun AppearanceTab(config: WidgetConfig, onUpdate: (WidgetConfig) -> Unit) {
    SliderRow("背景透明度", config.bgOpacity, 0f..1f, "${(config.bgOpacity * 100).roundToInt()}%") {
        onUpdate(config.copy(bgOpacity = it))
    }
    SliderRow("文字透明度", config.textOpacity, 0.2f..1f, "${(config.textOpacity * 100).roundToInt()}%") {
        onUpdate(config.copy(textOpacity = it))
    }
    SliderRow("卡片圆角 (澎湃OS)", config.bgCornerDp, 0f..28f, "${config.bgCornerDp.roundToInt()} dp") {
        onUpdate(config.copy(bgCornerDp = it))
    }
    SliderRow("封面圆角", config.coverCornerDp, 0f..32f, "${config.coverCornerDp.roundToInt()} dp") {
        onUpdate(config.copy(coverCornerDp = it))
    }

    SwitchRow("背景跟随专辑封面取色", config.followAlbumColor) {
        onUpdate(config.copy(followAlbumColor = it))
    }

    if (!config.followAlbumColor) {
        SectionLabel("背景颜色")
        val bgSwatches = listOf(0x1A1C24, 0xFFFFFF, 0x102A43, 0x2B1B2E, 0x162923, 0x2D241E)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            bgSwatches.forEach { hex ->
                ColorDot(hex = hex, selected = config.bgColorHex == hex) {
                    onUpdate(config.copy(bgColorHex = hex))
                }
            }
        }
    }

    SectionLabel("文字颜色")
    val textSwatches = listOf(0xFFFFFF, 0x111318, 0xF5E6CA, 0xB8E1FF, 0xFFD6E0)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        textSwatches.forEach { hex ->
            ColorDot(hex = hex, selected = config.textColorHex == hex) {
                onUpdate(config.copy(textColorHex = hex))
            }
        }
    }

    SectionLabel("强调色 (音轨号与状态)")
    val accentSwatches = listOf(0xFF6D3B, 0x4CC9F0, 0x80ED99, 0xFFD166, 0xFF70A6)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        accentSwatches.forEach { hex ->
            ColorDot(hex = hex, selected = config.accentColorHex == hex) {
                onUpdate(config.copy(accentColorHex = hex))
            }
        }
    }
}

@Composable
private fun MetadataTab(config: WidgetConfig, onUpdate: (WidgetConfig) -> Unit) {
    SwitchRow("显示专辑封面", config.showCover) { onUpdate(config.copy(showCover = it)) }
    SwitchRow("显示歌曲名称", config.showTitle) { onUpdate(config.copy(showTitle = it)) }
    SwitchRow("显示音轨号", config.showTrackNumber) { onUpdate(config.copy(showTrackNumber = it)) }

    if (config.showTrackNumber) {
        SectionLabel("音轨号格式")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrackNumberStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.trackNumberStyle == style,
                    onClick = { onUpdate(config.copy(trackNumberStyle = style)) },
                    label = { Text(style.label) }
                )
            }
        }
    }

    SwitchRow("显示艺术家", config.showArtist) { onUpdate(config.copy(showArtist = it)) }
    SwitchRow("显示专辑名称", config.showAlbum) { onUpdate(config.copy(showAlbum = it)) }
    SwitchRow("显示播放状态 (▶/⏸)", config.showPlayState) { onUpdate(config.copy(showPlayState = it)) }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ColorDot(hex: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0xFF000000 or hex.toLong()))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}

private fun copyFontToInternal(context: android.content.Context, uri: Uri): Pair<String, String>? {
    return runCatching {
        var displayName = "custom_font.ttf"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = cursor.getString(idx)
            }
        }
        val fontsDir = File(context.filesDir, "fonts").apply { mkdirs() }
        val outFile = File(fontsDir, displayName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
        outFile.absolutePath to displayName
    }.getOrNull()
}
