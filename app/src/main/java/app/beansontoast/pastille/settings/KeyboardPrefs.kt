package app.beansontoast.pastille.settings

enum class KeyboardStyle(val key: String) {
    Auto("auto"),
    GboardDark("gboard_dark"),
    GboardLight("gboard_light"),
    MaterialYou("material_you"),
    ;

    companion object {
        fun fromKey(key: String?): KeyboardStyle = entries.firstOrNull { it.key == key } ?: Auto
    }
}

// Portrait heights are total panel heights in dp (toolbar included, nav bar excluded);
// landscape ones are fractions of the window height.
enum class PanelHeight(val key: String, val label: String, val portraitDp: Int, val landscapeFraction: Float) {
    Compact("compact", "Compact", 272, 0.38f),
    Standard("gboard", "Standard", 320, 0.44f),
    Roomy("comfortable", "Roomy", 368, 0.50f),
    Tall("tall", "Tall", 432, 0.55f),
    ;

    companion object {
        val Default = Roomy

        fun fromKey(key: String?): PanelHeight = entries.firstOrNull { it.key == key } ?: Default
    }
}

// Declared in tab-bar order: Clipboard, Snippets, Stickers, Images. The clipboard is a tab like the
// others, remembered like them, but it holds no content of its own: the rest are the content tabs.
enum class KeyboardMode(val key: String, val label: String) {
    Clipboard("clipboard", "Clipboard"),
    Snippets("snippets", "Snippets"),
    Stickers("stickers", "Stickers"),
    Images("images", "Images"),
    ;

    val isContent: Boolean get() = this != Clipboard

    companion object {
        val content: List<KeyboardMode> get() = entries.filter { it.isContent }

        fun fromKey(key: String?): KeyboardMode = entries.firstOrNull { it.key == key } ?: Snippets
    }
}

const val TOOLBAR_HEIGHT_DP = 48
private const val PORTRAIT_CAP = 0.5f

// Total panel height in dp for the window the keyboard sits in.
fun panelHeightDp(preset: PanelHeight, landscape: Boolean, windowHeightDp: Int): Int {
    val total = if (landscape) {
        windowHeightDp * preset.landscapeFraction
    } else {
        minOf(preset.portraitDp.toFloat(), windowHeightDp * PORTRAIT_CAP)
    }
    return total.toInt().coerceAtLeast(TOOLBAR_HEIGHT_DP + 96)
}

fun tileColumns(widthDp: Int): Int = (widthDp / 195).coerceIn(2, 4)

// Image tiles are 4:3, a photo's own shape, so a landscape photo shows whole and a portrait one
// loses only its edges. Capped so one full row plus a peek of the next fits the grid at every
// panel height (4dp top padding, 8dp gap, 24dp peek), never below the 88dp text tile.
fun imageTileHeightDp(columnWidthDp: Int, gridHeightDp: Int): Int {
    val photo = columnWidthDp * 3 / 4
    val fits = gridHeightDp - 4 - 8 - 24
    return minOf(photo, fits).coerceAtLeast(88)
}

// A thumbnail about as tall as a phone screen (19:10 or taller) is a screenshot: its app bar is
// the legible part, so the crop keeps the top. Anything else, photos included, crops round the middle.
fun cropKeepsTop(widthPx: Int, heightPx: Int): Boolean = widthPx > 0 && heightPx * 10 >= widthPx * 19

// The keyboard reopens on the tab last used. A switched-off one gives way to the first enabled content
// tab in bar order, never to the clipboard: it is opened on purpose, not landed on.
fun effectiveMode(saved: KeyboardMode, enabled: Set<KeyboardMode>): KeyboardMode = when {
    saved in enabled -> saved
    else -> KeyboardMode.content.firstOrNull { it in enabled } ?: KeyboardMode.Snippets
}

// Square sticker cells about 72dp wide: columns follow the width, rows the panel height.
fun stickerColumns(widthDp: Int): Int = ((widthDp - 12) / 72).coerceIn(4, 10)

// At least one content tab stays on; the clipboard can always go, so it is never the last one left.
fun canSwitchOff(mode: KeyboardMode, enabled: Set<KeyboardMode>): Boolean =
    !mode.isContent || mode !in enabled || enabled.count { it.isContent } > 1
