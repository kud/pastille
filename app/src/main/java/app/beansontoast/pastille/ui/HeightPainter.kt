package app.beansontoast.pastille.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import app.beansontoast.pastille.settings.PanelHeight

/**
 * A phone with the panel's share of it filled, upright or on its side, so the four heights differ by
 * shape before the label is read, and so do Portrait and Landscape. Drawn in a square, so both
 * keep their labels on the same line.
 */
internal data class HeightPainter(private val height: PanelHeight, private val landscape: Boolean) : Painter() {
    private var tint: ColorFilter? = null

    override val intrinsicSize: Size = Size.Unspecified

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        tint = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        val unit = size.minDimension / 24f
        val phone = if (landscape) Size(24f * unit, 16f * unit) else Size(16f * unit, 24f * unit)
        val at = Offset((size.width - phone.width) / 2, (size.height - phone.height) / 2)
        val stroke = 1.5f * unit
        drawRoundRect(
            Color.Black, at + Offset(stroke / 2, stroke / 2), Size(phone.width - stroke, phone.height - stroke),
            CornerRadius(3f * unit), Stroke(stroke), colorFilter = tint,
        )
        // Spread wider than the real 272–432dp, so four steps read as four at this size.
        val share = 0.3f + 0.55f * height.ordinal / (PanelHeight.entries.size - 1)
        val inset = stroke * 2
        val panel = (phone.height - inset * 2) * share
        drawRoundRect(
            Color.Black, at + Offset(inset, phone.height - inset - panel), Size(phone.width - inset * 2, panel),
            CornerRadius(unit), colorFilter = tint,
        )
    }
}
