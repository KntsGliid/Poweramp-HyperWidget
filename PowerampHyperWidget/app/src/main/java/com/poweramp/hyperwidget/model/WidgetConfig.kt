package com.poweramp.hyperwidget.model

enum class WidgetLayoutMode(val label: String) {
    LEFT_COVER("封面居左"),
    RIGHT_COVER("封面居右"),
    TOP_COVER("封面居上"),
    BACKDROP("封面铺底沉浸"),
    TEXT_ONLY("纯文字极简")
}

enum class HorizontalAlign(val label: String) {
    START("左对齐"),
    CENTER("居中"),
    END("右对齐")
}

enum class VerticalAlign(val label: String) {
    TOP("顶部"),
    CENTER("垂直居中"),
    BOTTOM("底部")
}

enum class FontFamilyOption(val label: String) {
    SANS("系统默认无衬线"),
    SERIF("优雅衬线 Serif"),
    MONO("等宽数字 Mono"),
    DISPLAY_BOLD("粗体展示 Display"),
    CUSTOM_FILE("自定义字体 (.ttf/.otf)")
}

enum class TrackNumberStyle(val label: String) {
    HASH("#03"),
    TRACK_TOTAL("Track 3/12"),
    SIMPLE("03")
}

data class WidgetConfig(
    val layoutMode: WidgetLayoutMode = WidgetLayoutMode.LEFT_COVER,
    val horizontalAlign: HorizontalAlign = HorizontalAlign.START,
    val verticalAlign: VerticalAlign = VerticalAlign.CENTER,
    val offsetXdp: Float = 0f,
    val offsetYdp: Float = 0f,
    val paddingDp: Float = 14f,
    val fontFamily: FontFamilyOption = FontFamilyOption.SANS,
    val customFontPath: String = "",
    val customFontName: String = "",
    val titleSizeSp: Float = 16f,
    val subtitleSizeSp: Float = 12f,
    val metaSizeSp: Float = 11f,
    val coverSizeDp: Float = 76f,
    val coverCornerDp: Float = 14f,
    val bgCornerDp: Float = 20f,
    val bgOpacity: Float = 0.80f,
    val textOpacity: Float = 1.0f,
    val bgColorHex: Int = 0x1A1C24,
    val textColorHex: Int = 0xFFFFFF,
    val accentColorHex: Int = 0xFF6D3B,
    val followAlbumColor: Boolean = true,
    val showCover: Boolean = true,
    val showTitle: Boolean = true,
    val showTrackNumber: Boolean = true,
    val showArtist: Boolean = true,
    val showAlbum: Boolean = true,
    val showPlayState: Boolean = true,
    val trackNumberStyle: TrackNumberStyle = TrackNumberStyle.HASH
)
