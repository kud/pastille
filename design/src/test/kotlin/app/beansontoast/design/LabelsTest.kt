package app.beansontoast.design

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * No label is ever cut, in English or French, on a 360 dp phone at any font size Android offers:
 * segments while they fit, the sheet when they don't, and a control on its own wraps. Measured with
 * the real text engine (GraphicsMode NATIVE); the legacy one gives every letter the same width.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class LabelsTest {
    @get:Rule val compose = createComposeRule()

    private var scale by mutableFloatStateOf(1f)

    private val lists = mapOf(
        "Panel height" to listOf("Compact", "Standard", "Roomy", "Tall"),
        "Hauteur du clavier" to listOf("Compacte", "Standard", "Aérée", "Haute"),
        "Image" to listOf("On", "Off"),
        "Affichage" to listOf("Toujours", "Jamais", "Selon le thème"),
        "Économie d'énergie" to listOf("Désactivée", "Faible", "Élevée", "Image désactivée"),
    )

    @Test fun `a settings choice shows every label whole, as segments or in its sheet`() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                MaterialTheme {
                    SettingsGroup("Group") {
                        lists.forEach { (title, labels) -> OptionsRow(title, labels.map { Choice(it, it) }, labels.first(), onSelect = {}) }
                    }
                }
            }
        }
        val asSegments = mutableMapOf<Float, Set<String>>()
        for (font in FONTS) {
            scale = font
            compose.waitForIdle()
            asSegments[font] = lists.filterValues { labels ->
                labels.drop(1).all { compose.onAllNodesWithText(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            }.keys
            lists.values.flatten().distinct().forEach { label ->
                compose.onAllNodesWithText(label, useUnmergedTree = true).fetchSemanticsNodes().indices.forEach {
                    assertWhole("$label at $font", compose.onAllNodesWithText(label, useUnmergedTree = true)[it])
                }
            }
        }
        // The rule really chooses: short pairs stay segments, a long French list and large fonts don't.
        assertTrue("Image" in asSegments.getValue(1f))
        assertTrue("Affichage" in asSegments.getValue(1f))
        assertFalse("Économie d'énergie" in asSegments.getValue(1f))
        assertFalse("Hauteur du clavier" in asSegments.getValue(2f))
    }

    @Test fun `the sheet lists every option the segments had no room for`() {
        val labels = lists.getValue("Économie d'énergie")
        var chosen = "Faible"
        compose.setContent { MaterialTheme { OptionsRow("Économie d'énergie", labels.map { Choice(it, it) }, chosen, onSelect = { chosen = it }) } }
        compose.onNodeWithText("Économie d'énergie").performClick()
        labels.forEach { compose.onAllNodesWithText(it)[0].assertExists() }
        compose.onNodeWithText("Image désactivée").performClick()
        compose.waitForIdle()
        assertEquals("Image désactivée", chosen)
        assertEquals("the sheet closed", 0, compose.onAllNodesWithText("Élevée").fetchSemanticsNodes().size)
    }

    @Test fun `a control on its own never cuts a label`() {
        val pairs = listOf(listOf("Snippets", "Stickers"), listOf("Extraits", "Autocollants"), listOf("Image", "Sticker"), listOf("Image", "Autocollant"))
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                MaterialTheme { Column { pairs.forEach { pair -> SegmentedControl("Choice", pair.map { Choice(it, it) }, pair.first(), {}) } } }
            }
        }
        for (font in FONTS) {
            scale = font
            compose.waitForIdle()
            pairs.flatten().distinct().forEach { label ->
                val nodes = compose.onAllNodesWithText(label, useUnmergedTree = true)
                assertTrue(label, nodes.fetchSemanticsNodes().isNotEmpty())
                nodes.fetchSemanticsNodes().indices.forEach { assertWhole("$label at $font", nodes[it]) }
            }
        }
    }

    @Test fun `pictured choices stay whole, in a row or two by two, and choosing moves nothing`() {
        val sets = listOf(listOf("Compact", "Standard", "Roomy", "Tall"), listOf("Compacte", "Normale", "Aérée", "Haute"))
        var chosen by mutableStateOf(0)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                MaterialTheme {
                    SettingsGroup("Group") {
                        sets.forEachIndexed { i, labels ->
                            OptionsRow("Row $i", labels.mapIndexed { n, it -> Choice(n, it, icon = ColorPainter(Color.Black)) }, chosen, onSelect = { chosen = it })
                        }
                    }
                }
            }
        }
        fun tops(labels: List<String>) = labels.map { compose.onNodeWithText(it, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot }
        for (font in FONTS) {
            scale = font
            compose.waitForIdle()
            sets.forEach { labels ->
                labels.forEach { assertWhole("$it at $font", compose.onNodeWithText(it, useUnmergedTree = true)) }
                chosen = 0
                compose.waitForIdle()
                val before = tops(labels)
                assertEquals("one line of labels per row at $font", if (before.map { it.top }.distinct().size == 1) 1 else 2, before.map { it.top }.distinct().size)
                // The short set holds one row at the normal size; the longer French ones may go two by two.
                if (font <= 1f && "Compact" in labels) assertEquals("one row of four at $font", 1, before.map { it.top }.distinct().size)
                chosen = 3
                compose.waitForIdle()
                tops(labels).zip(before).forEach { (now, then) ->
                    assertEquals(then.top, now.top, 0.5f)
                    assertEquals(then.center.x, now.center.x, 1f)
                }
            }
        }
    }

    /** The text as laid out: nothing ellipsised or clipped, and no line ends in the middle of a word. */
    private fun assertWhole(what: String, node: SemanticsNodeInteraction) {
        val results = mutableListOf<TextLayoutResult>()
        compose.runOnUiThread { node.fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results) }
        val layout = results.single()
        // The layout is redone at the segment's full width, so hasVisualOverflow compares two different
        // boxes: the words' own width and height against the room the label was given say it directly.
        assertFalse("$what loses a line", layout.didOverflowHeight || layout.multiParagraph.didExceedMaxLines)
        val text = layout.layoutInput.text.text
        (0 until layout.lineCount).forEach { line ->
            assertFalse("$what is ellipsised", layout.isLineEllipsized(line))
            assertTrue("$what is cut", layout.getLineRight(line) - layout.getLineLeft(line) <= layout.size.width + 1)
            val end = layout.getLineEnd(line)
            assertTrue("$what breaks inside a word", end == text.length || text[end - 1] == ' ')
        }
    }

    private companion object {
        val FONTS = listOf(0.85f, 1f, 1.15f, 1.3f, 1.5f, 1.8f, 2f)
    }
}
