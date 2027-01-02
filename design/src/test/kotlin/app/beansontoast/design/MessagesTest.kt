package app.beansontoast.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A message says its kind beside its words, is announced, and never squeezes or loses its action. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class MessagesTest {
    @get:Rule val compose = createComposeRule()
    private val state = SnackbarHostState()
    private var result: SnackbarResult? = null

    private fun show(text: String, kind: MessageKind, action: String? = null, font: Float = 1f, still: Boolean = false) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font), LocalReducedMotion provides still) {
                MaterialTheme { MessageHost(state, problemLabel = "Problem") }
            }
        }
        compose.runOnUiThread {
            CoroutineScope(Dispatchers.Main.immediate).launch { result = state.showMessage(text, kind, action, SnackbarDuration.Indefinite) }
        }
        compose.waitForIdle()
    }

    private fun bounds(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test fun `a problem is said as one, and the message is announced`() {
        show("That image is gone", MessageKind.PROBLEM)
        compose.onNodeWithContentDescription("Problem", useUnmergedTree = true).assertExists()
        assertEquals(1, compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion), useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test fun `done, news and work under way carry no word of their own`() {
        show("Synced", MessageKind.DONE)
        compose.onNodeWithContentDescription("Problem", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun `with animations off, work under way shows a still glyph, not a stopped spinner`() {
        show("Adding 6 stickers…", MessageKind.WORKING, still = true)
        compose.onNodeWithText("Adding 6 stickers…", useUnmergedTree = true).assertExists()
        assertEquals(0, compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo), useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test fun `the action sits beside short words and answers the caller`() {
        show("Moved to bin", MessageKind.DONE, "Undo")
        assertTrue(bounds("Undo").left > bounds("Moved to bin").left)
        assertEquals(bounds("Moved to bin").center.y, bounds("Undo").center.y, 2f)
        assertNull(result)
        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()
        assertEquals(SnackbarResult.ActionPerformed, result)
    }

    @Test fun `at the largest font a long message keeps its width and the action goes under it`() {
        val long = "Added 20 of 34 stickers · 2 moved from snippets"
        show(long, MessageKind.DONE, "Undo", font = 2f)
        assertTrue(bounds("Undo").top >= bounds(long).bottom)
        val layouts = mutableListOf<TextLayoutResult>()
        compose.runOnUiThread {
            compose.onNodeWithText(long, useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        }
        assertFalse(layouts.single().didOverflowHeight)
    }
}
