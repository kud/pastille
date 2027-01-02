package app.beansontoast.pastille.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import app.beansontoast.pastille.ui.theme.PastilleTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The controls of :design on Pastille's two palettes (WCAG AA): 4.5:1 for words, 3:1 for the marks
 * that tell a state by shape (the check, the warning, the ring).
 */
@RunWith(RobolectricTestRunner::class)
class ControlContrastTest {
    @get:Rule val compose = createComposeRule()

    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test fun `words and marks read on every surface they sit on, light and dark`() {
        val schemes = mutableMapOf<String, ColorScheme>()
        compose.setContent {
            PastilleTheme(darkTheme = true) { schemes["dark"] = MaterialTheme.colorScheme }
            PastilleTheme(darkTheme = false) { schemes["light"] = MaterialTheme.colorScheme }
        }
        compose.waitForIdle()
        schemes.forEach { (theme, c) ->
            // The chosen segment, in a settings card and on its own: its fill is SegmentedControl's tint.
            val pills = listOf(c.surfaceContainerHigh, c.surfaceContainerHighest).map { lerp(it, c.primary, 0.16f) }
            val tracks = listOf(c.surfaceContainerLow, c.surfaceContainerHigh)
            val words = pills.map { c.onSurface to it } +
                tracks.map { c.onSurfaceVariant to it } +
                listOf(c.surfaceContainer, c.surfaceContainerHigh).flatMap { listOf(c.onSurface to it, c.onSurfaceVariant to it) } +
                // A message: its words, its action and its glyphs.
                listOf(c.onSurface, c.onSurfaceVariant, c.primary).map { it to c.surfaceContainerHighest } +
                // A menu: a destructive item's words.
                (c.error to c.surfaceContainerHigh) +
                // A sheet or dialog: its words, and a destructive button.
                listOf(c.onSurface to c.surfaceContainerLow, c.onSurfaceVariant to c.surfaceContainerLow, c.onErrorContainer to c.errorContainer) +
                // A disabled row's title, faded to 0.6 on its card.
                (c.onSurface.copy(alpha = 0.6f).compositeOver(c.surfaceContainer) to c.surfaceContainer)
            // A height's picture and label, chosen or not, are in full ink on the track.
            val pictures = (pills + tracks).map { c.onSurface to it }
            pictures.forEach { (ink, ground) -> assertTrue("$theme picture", contrast(ink, ground) >= 4.5f) }
            val marks = listOf(c.error to c.surfaceContainerHighest) + (pills + c.surfaceContainerHigh + c.surfaceContainer).map { c.primary to it }
            words.forEach { (ink, ground) -> assertTrue("$theme words ${contrast(ink, ground)}", contrast(ink, ground) >= 4.5f) }
            marks.forEach { (ink, ground) -> assertTrue("$theme mark ${contrast(ink, ground)}", contrast(ink, ground) >= 3f) }
            println("$theme: words ≥ ${words.minOf { contrast(it.first, it.second) }}, marks ≥ ${marks.minOf { contrast(it.first, it.second) }}")
        }
    }
}
