package com.poweramp.hyperwidget.model

enum class WidgetLayoutMode(val label: String) {
    LEFT_COVER("封面居左"),
    RIGHT_COVER("封面居右"),
    TOP_COVER("封面居上"),
    BACKDROP("封面铺底"),
    TEXT_ONLY("纯文字")
}

enum class HorizontalAlign(val label: String) {
    START("左对齐"),
    CENTER("居中"),
    END("右对齐")
}

enum class VerticalAlign(val label: String) {
    TOP("顶部"),
    CENTER("居中"),
    BOTTOM("底部")
}

enum class FontFamilyOption(val label: String) {
    SANS("无衬线 Sans"),
    SERIF("衬线 Serif"),
    MONO("等宽 Mono"),
    DISPLAY_BOLD("粗体 Display"),
    CUSTOM_FILE("自定义 (.ttf/.otf)")
}

enum class TrackNumberStyle(val label: String) {
    HASH("#03"),
    TRACK_TOTAL("Track 3/12"),
    SIMPLE("03")
}

enum class ButtonShapeStyle(val label: String) {
    CIRCLE("圆形底"),
    PILL("圆角矩形"),
    GHOST("无底色")
}

enum class ButtonPosition(val label: String) {
    BOTTOM_END("右下角"),
    BOTTOM_CENTER("底部居中"),
    BOTTOM_START("左下角")
}

enum class PressAnimStrength(val label: String, val previewScale: Float) {
    NONE("无缩放", 1.0f),
    SUBTLE("轻柔缩放", 0.90f),
    SNAPPY("强力弹压", 0.80f)
}

data class WidgetConfig(
    val presetLabel: String = "Album",
    val layoutMode: WidgetLayoutMode = WidgetLayoutMode.BACKDROP,
    val horizontalAlign: HorizontalAlign = HorizontalAlign.START,
    val verticalAlign: VerticalAlign = VerticalAlign.BOTTOM,
    val offsetXdp: Float = 0f,
    val offsetYdp: Float = 0f,
    val paddingDp: Float = 16f,
    val paddingVerDp: Float = 16f,
    val paddingBottomDp: Float = 14f,
    val fontFamily: FontFamilyOption = FontFamilyOption.SANS,
    val customFontPath: String = "",
    val customFontName: String = "",
    val titleSizeSp: Float = 18f,
    val subtitleSizeSp: Float = 12f,
    val metaSizeSp: Float = 11f,
    val coverSizeDp: Float = 74f,
    val coverCornerDp: Float = 8f,
    val bgCornerDp: Float = 16f,
    val bgOpacity: Float = 0.0f,
    val aaAlpha: Float = 1.0f,
    val textOpacity: Float = 1.0f,
    val shadowAlpha: Float = 0.45f,
    val bgColorHex: Int = 0x161820,
    val textColorHex: Int = 0xFFFFFF,
    val accentColorHex: Int = 0xFF6D3B,
    val iconsColorHex: Int = 0xFFFFFF,
    val buttonColorHex: Int = 0x000000,
    val buttonOpacity: Float = 0.55f,
    val followAlbumColor: Boolean = false,
    val showCover: Boolean = true,
    val showTitle: Boolean = true,
    val showTrackNumber: Boolean = true,
    val showArtist: Boolean = true,
    val showAlbum: Boolean = true,
    val showPlayState: Boolean = true,
    val showControls: Boolean = true,
    val showPrevNext: Boolean = true,
    val buttonStyle: ButtonShapeStyle = ButtonShapeStyle.CIRCLE,
    val buttonPosition: ButtonPosition = ButtonPosition.BOTTOM_END,
    val buttonSizeDp: Float = 38f,
    val pressAnimStrength: PressAnimStrength = PressAnimStrength.SNAPPY,
    val trackNumberStyle: TrackNumberStyle = TrackNumberStyle.HASH
)

object WidgetPresets {
    data class Preset(val name: String, val desc: String, val config: WidgetConfig)

    val all = listOf(
        Preset(
            name = "Poweramp Album 铺底",
            desc = "复刻示例配置：整张专辑封面铺底 + 底部信息与黑底几何按钮",
            config = WidgetConfig(
                presetLabel = "Album",
                layoutMode = WidgetLayoutMode.BACKDROP,
                horizontalAlign = HorizontalAlign.START,
                verticalAlign = VerticalAlign.TOP,
                paddingDp = 16f,
                paddingVerDp = 18f,
                paddingBottomDp = 14f,
                titleSizeSp = 19f,
                subtitleSizeSp = 12f,
                metaSizeSp = 11f,
                bgCornerDp = 16f,
                bgOpacity = 0f,
                aaAlpha = 1f,
                shadowAlpha = 0.35f,
                bgColorHex = 0x12141A,
                textColorHex = 0xFFFFFF,
                iconsColorHex = 0xFFFFFF,
                buttonColorHex = 0x000000,
                buttonOpacity = 0.65f,
                followAlbumColor = false,
                buttonStyle = ButtonShapeStyle.CIRCLE,
                buttonPosition = ButtonPosition.BOTTOM_END,
                pressAnimStrength = PressAnimStrength.SNAPPY
            )
        ),
        Preset(
            name = "Poweramp 经典 4×2",
            desc = "左侧圆角封面 + 右侧歌名/音轨 + 底部居中控制栏",
            config = WidgetConfig(
                presetLabel = "Classic",
                layoutMode = WidgetLayoutMode.LEFT_COVER,
                horizontalAlign = HorizontalAlign.START,
                verticalAlign = VerticalAlign.TOP,
                paddingDp = 14f,
                paddingVerDp = 12f,
                paddingBottomDp = 12f,
                titleSizeSp = 16f,
                subtitleSizeSp = 12f,
                coverSizeDp = 78f,
                coverCornerDp = 12f,
                bgCornerDp = 20f,
                bgOpacity = 0.85f,
                followAlbumColor = true,
                buttonStyle = ButtonShapeStyle.PILL,
                buttonPosition = ButtonPosition.BOTTOM_END,
                buttonOpacity = 0.35f,
                pressAnimStrength = PressAnimStrength.SUBTLE
            )
        ),
        Preset(
            name = "Poweramp 极简透明",
            desc = "全透明背景 + 清晰阴影文字 + 无底色几何图标",
            config = WidgetConfig(
                presetLabel = "Minimal",
                layoutMode = WidgetLayoutMode.TEXT_ONLY,
                horizontalAlign = HorizontalAlign.CENTER,
                verticalAlign = VerticalAlign.TOP,
                paddingDp = 16f,
                paddingVerDp = 14f,
                titleSizeSp = 18f,
                subtitleSizeSp = 12f,
                bgCornerDp = 16f,
                bgOpacity = 0f,
                shadowAlpha = 0.75f,
                textColorHex = 0xFFFFFF,
                iconsColorHex = 0xFFFFFF,
                buttonStyle = ButtonShapeStyle.GHOST,
                buttonPosition = ButtonPosition.BOTTOM_CENTER,
                buttonOpacity = 0f,
                pressAnimStrength = PressAnimStrength.SNAPPY
            )
        ),
        Preset(
            name = "Poweramp 杂志衬线",
            desc = "衬线大标题 + 右侧封面 + 胶囊控制键",
            config = WidgetConfig(
                presetLabel = "Editorial",
                layoutMode = WidgetLayoutMode.RIGHT_COVER,
                horizontalAlign = HorizontalAlign.START,
                verticalAlign = VerticalAlign.TOP,
                fontFamily = FontFamilyOption.SERIF,
                paddingDp = 16f,
                paddingVerDp = 14f,
                titleSizeSp = 17f,
                subtitleSizeSp = 12f,
                coverSizeDp = 76f,
                coverCornerDp = 16f,
                bgCornerDp = 22f,
                bgOpacity = 0.90f,
                bgColorHex = 0x1E1B18,
                textColorHex = 0xF5E6CA,
                accentColorHex = 0xFFD166,
                iconsColorHex = 0xF5E6CA,
                buttonColorHex = 0x332D26,
                buttonOpacity = 0.80f,
                followAlbumColor = false,
                buttonStyle = ButtonShapeStyle.PILL,
                buttonPosition = ButtonPosition.BOTTOM_START,
                pressAnimStrength = PressAnimStrength.SUBTLE
            )
        )
    )
}
