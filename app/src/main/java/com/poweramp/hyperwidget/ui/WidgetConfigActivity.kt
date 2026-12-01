package com.poweramp.hyperwidget.ui

import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poweramp.hyperwidget.R
import com.poweramp.hyperwidget.data.PowerampJsonConfig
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
    val tabs = listOf("模板/导入", "位置布局", "字体样式", "透明遮罩", "按钮位置", "音轨与元素")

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

    val previewHeightDp = if (config.layoutMode == WidgetLayoutMode.BACKDROP) 172 else 142
    val renderedPreview = remember(config, sampleTrack, albumArt, previewHeightDp) {
        WidgetRenderer.render(context, sampleTrack, albumArt, config, 310, previewHeightDp)
    }

    val mainFontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = copyFontToInternal(context, uri, "main_")
            if (saved != null) {
                config = config.copy(
                    fontFamily = FontFamilyOption.CUSTOM_FILE,
                    customFontPath = saved.first,
                    customFontName = saved.second
                )
                Toast.makeText(context, "已导入主字体: ${saved.second}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "字体导入失败，请选择 .ttf 或 .otf 文件", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val trackFontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = copyFontToInternal(context, uri, "track_")
            if (saved != null) {
                config = config.copy(
                    trackFollowMainFont = false,
                    trackFontFamily = FontFamilyOption.CUSTOM_FILE,
                    trackCustomFontPath = saved.first,
                    trackCustomFontName = saved.second
                )
                Toast.makeText(context, "已导入音轨字体: ${saved.second}", Toast.LENGTH_SHORT).show()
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
                        if (appWidgetId > 0) "自定义小组件 #$appWidgetId" else "自定义小组件 v0.1.3",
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((previewHeightDp + 30).dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF283452), Color(0xFF4F385C), Color(0xFF1D2538))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(310.dp)
                        .height(previewHeightDp.dp)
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
                    if (config.showControls) {
                        val boxAlign = when (config.buttonPosition) {
                            ButtonPosition.BOTTOM_START -> Alignment.BottomStart
                            ButtonPosition.BOTTOM_CENTER -> Alignment.BottomCenter
                            ButtonPosition.BOTTOM_END -> Alignment.BottomEnd
                            ButtonPosition.TOP_START -> Alignment.TopStart
                            ButtonPosition.TOP_END -> Alignment.TopEnd
                            ButtonPosition.CENTER_END -> Alignment.CenterEnd
                        }
                        Row(
                            modifier = Modifier
                                .align(boxAlign)
                                .padding(
                                    start = config.paddingDp.dp,
                                    end = config.paddingDp.dp,
                                    top = config.paddingVerDp.dp,
                                    bottom = config.paddingBottomDp.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (config.showPrevNext) {
                                PreviewControlButton(
                                    iconRes = R.drawable.ic_geom_prev,
                                    config = config,
                                    buttonBgBitmap = renderedPreview.buttonBgBitmap
                                )
                            }
                            PreviewControlButton(
                                iconRes = if (sampleTrack.isPlaying) R.drawable.ic_geom_pause else R.drawable.ic_geom_play,
                                config = config,
                                buttonBgBitmap = renderedPreview.buttonBgBitmap,
                                isMain = true
                            )
                            if (config.showPrevNext) {
                                PreviewControlButton(
                                    iconRes = R.drawable.ic_geom_next,
                                    config = config,
                                    buttonBgBitmap = renderedPreview.buttonBgBitmap
                                )
                            }
                        }
                    }
                }
            }

            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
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
                    0 -> PresetsAndJsonTab(config) { config = it }
                    1 -> PositionAndLayoutTab(config) { config = it }
                    2 -> FontAndSizeTab(
                        config = config,
                        onUpdate = { config = it },
                        onImportFont = { mainFontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*")) }
                    )
                    3 -> AppearanceTab(config) { config = it }
                    4 -> ControlsAndAnimTab(config) { config = it }
                    5 -> MetadataTab(
                        config = config,
                        onUpdate = { config = it },
                        onImportTrackFont = { trackFontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*")) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewControlButton(
    iconRes: Int,
    config: WidgetConfig,
    buttonBgBitmap: android.graphics.Bitmap,
    isMain: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) config.pressAnimStrength.previewScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "btnScale"
    )
    val sizeDp = if (isMain) config.buttonSizeDp + 4f else config.buttonSizeDp
    val iconColor = Color(0xFF000000 or (config.iconsColorHex and 0xFFFFFF).toLong())

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .scale(scale)
            .clickable(interactionSource = interactionSource, indication = null, onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = buttonBgBitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            colorFilter = ColorFilter.tint(iconColor),
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        )
    }
}

@Composable
private fun PresetsAndJsonTab(
    config: WidgetConfig,
    onApplyConfig: (WidgetConfig) -> Unit
) {
    val context = LocalContext.current

    SectionLabel("Poweramp 剪贴板配置导入 / 导出")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val text = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                if (text.isBlank()) {
                    Toast.makeText(context, "剪贴板为空，请先复制 Poweramp 小组件配置文本", Toast.LENGTH_SHORT).show()
                } else {
                    runCatching { PowerampJsonConfig.importFromJson(text, config) }
                        .onSuccess {
                            onApplyConfig(it)
                            Toast.makeText(context, "已导入 Poweramp 配置: ${it.presetLabel}", Toast.LENGTH_SHORT).show()
                        }
                        .onFailure {
                            Toast.makeText(context, "JSON 格式解析失败，请确认粘贴的是完整配置", Toast.LENGTH_SHORT).show()
                        }
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("从剪贴板导入")
        }

        OutlinedButton(
            onClick = {
                val json = PowerampJsonConfig.exportToJson(config)
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("PowerampWidgetConfig", json))
                Toast.makeText(context, "已导出配置 JSON 到剪贴板", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("导出到剪贴板")
        }
    }

    SectionLabel("内置多风格模板")
    WidgetPresets.all.forEach { preset ->
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onApplyConfig(preset.config) },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (config.presetLabel == preset.config.presetLabel && config.layoutMode == preset.config.layoutMode)
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(preset.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(preset.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PositionAndLayoutTab(config: WidgetConfig, onUpdate: (WidgetConfig) -> Unit) {
    SectionLabel("布局模式（支持专辑封面铺底）")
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

    SliderRow("左右内边距", config.paddingDp, 4f..32f, "${config.paddingDp.roundToInt()} dp") {
        onUpdate(config.copy(paddingDp = it))
    }
    SliderRow("顶部内边距", config.paddingVerDp, 4f..36f, "${config.paddingVerDp.roundToInt()} dp") {
        onUpdate(config.copy(paddingVerDp = it))
    }
    SliderRow("底部内边距", config.paddingBottomDp, 4f..36f, "${config.paddingBottomDp.roundToInt()} dp") {
        onUpdate(config.copy(paddingBottomDp = it))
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
    SectionLabel("主字体风格")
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

    SectionLabel("歌曲名称字形（粗体 / 斜体）")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextStyleOption.entries.forEach { style ->
            FilterChip(
                selected = config.titleTextStyle == style,
                onClick = { onUpdate(config.copy(titleTextStyle = style)) },
                label = { Text(style.label) }
            )
        }
    }

    SectionLabel("副标题字形（粗体 / 斜体）")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextStyleOption.entries.forEach { style ->
            FilterChip(
                selected = config.subTextStyle == style,
                onClick = { onUpdate(config.copy(subTextStyle = style)) },
                label = { Text(style.label) }
            )
        }
    }

    SliderRow("歌曲名大小", config.titleSizeSp, 12f..28f, "${config.titleSizeSp.roundToInt()} sp") {
        onUpdate(config.copy(titleSizeSp = it))
    }
    SliderRow("歌手/专辑大小", config.subtitleSizeSp, 10f..20f, "${config.subtitleSizeSp.roundToInt()} sp") {
        onUpdate(config.copy(subtitleSizeSp = it))
    }
    SliderRow("独立封面尺寸", config.coverSizeDp, 48f..130f, "${config.coverSizeDp.roundToInt()} dp") {
        onUpdate(config.copy(coverSizeDp = it))
    }
}

@Composable
private fun AppearanceTab(config: WidgetConfig, onUpdate: (WidgetConfig) -> Unit) {
    if (config.layoutMode == WidgetLayoutMode.BACKDROP) {
        SliderRow("专辑铺底透明度 (aa_alpha)", config.aaAlpha, 0.1f..1f, "${(config.aaAlpha * 100).roundToInt()}%") {
            onUpdate(config.copy(aaAlpha = it))
        }
        SliderRow("专辑底色遮罩强度（0% 关闭遮罩）", config.scrimOpacity, 0f..1f, "${(config.scrimOpacity * 100).roundToInt()}%") {
            onUpdate(config.copy(scrimOpacity = it))
        }
        SectionLabel("专辑底色遮罩颜色")
        val scrimSwatches = listOf(0x000000, 0x102A43, 0x2B1B2E, 0x162923, 0x3D2314, 0xFFFFFF)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            scrimSwatches.forEach { hex ->
                ColorDot(hex = hex, selected = config.scrimColorHex == hex) {
                    onUpdate(config.copy(scrimColorHex = hex))
                }
            }
        }
    }

    SliderRow("背景底色透明度", config.bgOpacity, 0f..1f, "${(config.bgOpacity * 100).roundToInt()}%") {
        onUpdate(config.copy(bgOpacity = it))
    }
    SliderRow("主文字透明度（最小 0%）", config.textOpacity, 0f..1f, "${(config.textOpacity * 100).roundToInt()}%") {
        onUpdate(config.copy(textOpacity = it))
    }
    SliderRow("文字阴影强度", config.shadowAlpha, 0f..1f, "${(config.shadowAlpha * 100).roundToInt()}%") {
        onUpdate(config.copy(shadowAlpha = it))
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
        val bgSwatches = listOf(0x161820, 0x000000, 0xFFFFFF, 0x102A43, 0x2B1B2E, 0x162923)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            bgSwatches.forEach { hex ->
                ColorDot(hex = hex, selected = config.bgColorHex == hex) {
                    onUpdate(config.copy(bgColorHex = hex))
                }
            }
        }
    }

    SectionLabel("主文字颜色")
    val textSwatches = listOf(0xFFFFFF, 0x111318, 0xF5E6CA, 0xB8E1FF, 0xFFD6E0)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        textSwatches.forEach { hex ->
            ColorDot(hex = hex, selected = config.textColorHex == hex) {
                onUpdate(config.copy(textColorHex = hex))
            }
        }
    }
}

@Composable
private fun ControlsAndAnimTab(config: WidgetConfig, onUpdate: (WidgetConfig) -> Unit) {
    SwitchRow("显示播放控制栏", config.showControls) { onUpdate(config.copy(showControls = it)) }
    if (config.showControls) {
        SwitchRow("显示上一曲 / 下一曲", config.showPrevNext) { onUpdate(config.copy(showPrevNext = it)) }

        SectionLabel("播放控制栏位置")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ButtonPosition.entries.forEach { pos ->
                FilterChip(
                    selected = config.buttonPosition == pos,
                    onClick = { onUpdate(config.copy(buttonPosition = pos)) },
                    label = { Text(pos.label) }
                )
            }
        }

        SectionLabel("按钮底色形状")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ButtonShapeStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.buttonStyle == style,
                    onClick = { onUpdate(config.copy(buttonStyle = style)) },
                    label = { Text(style.label) }
                )
            }
        }

        SectionLabel("按下缩放动画强度（点击上方预览可测试）")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PressAnimStrength.entries.forEach { anim ->
                FilterChip(
                    selected = config.pressAnimStrength == anim,
                    onClick = { onUpdate(config.copy(pressAnimStrength = anim)) },
                    label = { Text(anim.label) }
                )
            }
        }

        SliderRow("按钮大小", config.buttonSizeDp, 28f..48f, "${config.buttonSizeDp.roundToInt()} dp") {
            onUpdate(config.copy(buttonSizeDp = it))
        }
        SliderRow("按钮底色透明度", config.buttonOpacity, 0f..1f, "${(config.buttonOpacity * 100).roundToInt()}%") {
            onUpdate(config.copy(buttonOpacity = it))
        }

        SectionLabel("几何图标颜色 (icons_color)")
        val iconSwatches = listOf(0xFFFFFF, 0x111318, 0xFF6D3B, 0xFFD166, 0x4CC9F0)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            iconSwatches.forEach { hex ->
                ColorDot(hex = hex, selected = config.iconsColorHex == hex) {
                    onUpdate(config.copy(iconsColorHex = hex))
                }
            }
        }

        SectionLabel("按钮底色 (button_color)")
        val btnSwatches = listOf(0x000000, 0x1F222C, 0xFFFFFF, 0xFF6D3B, 0x2B1B2E)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            btnSwatches.forEach { hex ->
                ColorDot(hex = hex, selected = config.buttonColorHex == hex) {
                    onUpdate(config.copy(buttonColorHex = hex))
                }
            }
        }
    }
}

@Composable
private fun MetadataTab(
    config: WidgetConfig,
    onUpdate: (WidgetConfig) -> Unit,
    onImportTrackFont: () -> Unit
) {
    SwitchRow("显示独立专辑封面", config.showCover) { onUpdate(config.copy(showCover = it)) }
    SwitchRow("显示歌曲名称", config.showTitle) { onUpdate(config.copy(showTitle = it)) }
    SwitchRow("显示艺术家", config.showArtist) { onUpdate(config.copy(showArtist = it)) }
    SwitchRow("显示专辑名称", config.showAlbum) { onUpdate(config.copy(showAlbum = it)) }
    SwitchRow("显示播放状态 (PLAYING/PAUSED)", config.showPlayState) { onUpdate(config.copy(showPlayState = it)) }

    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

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

        SectionLabel("音轨号位置")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrackNumberPosition.entries.forEach { pos ->
                FilterChip(
                    selected = config.trackNumberPosition == pos,
                    onClick = { onUpdate(config.copy(trackNumberPosition = pos)) },
                    label = { Text(pos.label) }
                )
            }
        }

        // 音轨号独立文字样式与颜色
        SwitchRow("音轨号使用独立字体（关闭则跟随主字体）", !config.trackFollowMainFont) {
            onUpdate(config.copy(trackFollowMainFont = !it))
        }
        if (!config.trackFollowMainFont) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FontFamilyOption.entries.forEach { font ->
                    FilterChip(
                        selected = config.trackFontFamily == font,
                        onClick = {
                            if (font == FontFamilyOption.CUSTOM_FILE && config.trackCustomFontPath.isBlank()) {
                                onImportTrackFont()
                            } else {
                                onUpdate(config.copy(trackFontFamily = font))
                            }
                        },
                        label = { Text(font.label) }
                    )
                }
            }
            OutlinedButton(onClick = onImportTrackFont) {
                Icon(Icons.Default.FontDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (config.trackCustomFontName.isNotBlank()) "更换音轨字体 (${config.trackCustomFontName})"
                    else "导入音轨专用字体 (.ttf / .otf)"
                )
            }
        }

        SectionLabel("音轨号字形（粗体 / 斜体）")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextStyleOption.entries.forEach { style ->
                FilterChip(
                    selected = config.trackTextStyle == style,
                    onClick = { onUpdate(config.copy(trackTextStyle = style)) },
                    label = { Text(style.label) }
                )
            }
        }

        SliderRow("音轨号字号", config.metaSizeSp, 8f..22f, "${config.metaSizeSp.roundToInt()} sp") {
            onUpdate(config.copy(metaSizeSp = it))
        }
        SliderRow("音轨号文字透明度", config.trackTextOpacity, 0f..1f, "${(config.trackTextOpacity * 100).roundToInt()}%") {
            onUpdate(config.copy(trackTextOpacity = it))
        }
        SliderRow("音轨号文字阴影", config.trackShadowAlpha, 0f..1f, "${(config.trackShadowAlpha * 100).roundToInt()}%") {
            onUpdate(config.copy(trackShadowAlpha = it))
        }

        SectionLabel("音轨号文字颜色")
        val trackTextSwatches = listOf(0xFF6D3B, 0xFFFFFF, 0x111318, 0xFFD166, 0x4CC9F0, 0x80ED99)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            trackTextSwatches.forEach { hex ->
                ColorDot(hex = hex, selected = config.trackTextColorHex == hex) {
                    onUpdate(config.copy(trackTextColorHex = hex))
                }
            }
        }

        SwitchRow("开启音轨号叠底背景", config.trackBadgeBgEnabled) {
            onUpdate(config.copy(trackBadgeBgEnabled = it))
        }

        if (config.trackBadgeBgEnabled) {
            SectionLabel("音轨号叠底背景颜色")
            val badgeColors = listOf(0x000000, 0xFFFFFF, 0xFF6D3B, 0x102A43, 0x2B1B2E, 0x162923)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                badgeColors.forEach { hex ->
                    ColorDot(hex = hex, selected = config.trackBadgeBgColorHex == hex) {
                        onUpdate(config.copy(trackBadgeBgColorHex = hex))
                    }
                }
            }
            SliderRow("叠底背景透明度", config.trackBadgeBgOpacity, 0f..1f, "${(config.trackBadgeBgOpacity * 100).roundToInt()}%") {
                onUpdate(config.copy(trackBadgeBgOpacity = it))
            }
            SliderRow("叠底背景圆角", config.trackBadgeCornerDp, 0f..20f, "${config.trackBadgeCornerDp.roundToInt()} dp") {
                onUpdate(config.copy(trackBadgeCornerDp = it))
            }
            SliderRow("叠底水平大小 (左右边距)", config.trackBadgePadHdp, 2f..16f, "${config.trackBadgePadHdp.roundToInt()} dp") {
                onUpdate(config.copy(trackBadgePadHdp = it))
            }
            SliderRow("叠底垂直大小 (上下边距)", config.trackBadgePadVdp, 1f..10f, "${config.trackBadgePadVdp.roundToInt()} dp") {
                onUpdate(config.copy(trackBadgePadVdp = it))
            }
        }
    }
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
            .background(Color(0xFF000000 or (hex and 0xFFFFFF).toLong()))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}

private fun copyFontToInternal(context: Context, uri: Uri, prefix: String): Pair<String, String>? {
    return runCatching {
        var displayName = "custom_font.ttf"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = cursor.getString(idx)
            }
        }
        val fontsDir = File(context.filesDir, "fonts").apply { mkdirs() }
        val outFile = File(fontsDir, "$prefix$displayName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
        outFile.absolutePath to displayName
    }.getOrNull()
}
