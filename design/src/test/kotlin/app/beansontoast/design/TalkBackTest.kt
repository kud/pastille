package app.beansontoast.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What TalkBack finds: one target per row, the right role, and a reason in words on anything disabled. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class TalkBackTest {
    @get:Rule val compose = createComposeRule()

    private fun show(content: @Composable () -> Unit) = compose.setContent { MaterialTheme { SettingsGroup("Group") { content() } } }

    private fun role(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    @Test fun `a switch row is one target, whichever end is tapped`() {
        var on by mutableStateOf(false)
        show { SwitchRow("Return", on, { on = it }, detail = "Go back") }
        assertEquals(1, compose.onAllNodes(hasClickAction(), useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodes(isToggleable(), useUnmergedTree = true).fetchSemanticsNodes().size)
        val row = compose.onNodeWithText("Return").assert(role(Role.Switch)).assertTextContains("Go back").assertHeightIsAtLeast(48.dp)
        row.performTouchInput { click(centerLeft.copy(x = 4f)) }
        assertTrue(on)
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        row.performTouchInput { click(centerRight.copy(x = right - 60f)) }
        assertFalse(on)
    }

    @Test fun `a disabled row does nothing and says why`() {
        var presses = 0
        show {
            SwitchRow("Images", true, { presses++ }, detail = "Recent images", reason = "One always stays on")
            SettingsRow("Restore", detail = "Adds the rest", reason = "No access", onClick = { presses++ })
        }
        compose.onNodeWithText("Images").assertIsNotEnabled().assertTextContains("One always stays on").performClick()
        compose.onNodeWithText("Restore").assertIsNotEnabled().assertTextContains("No access").performClick()
        assertEquals(0, presses)
    }

    @Test fun `a row that does nothing is information, not a dead button`() {
        show { SettingsRow("Licence", detail = "GPL") }
        compose.onNodeWithText("Licence").assertTextContains("GPL").assertIsEnabled()
        assertEquals(0, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
    }

    @Test fun `segments are radio buttons under the setting's name`() {
        var chosen by mutableStateOf("Compact")
        show { OptionsRow("Portrait", listOf("Compact", "Tall").map { Choice(it, it) }, chosen, { chosen = it }) }
        compose.onNodeWithContentDescription("Portrait").assertExists()
        compose.onNodeWithText("Compact").assert(role(Role.RadioButton)).assertIsSelected()
        compose.onNodeWithText("Tall").assert(role(Role.RadioButton)).assertIsNotSelected().performClick()
        assertEquals("Tall", chosen)
        compose.onNodeWithText("Tall").assertIsSelected()
    }

    @Test fun `choosing the chosen segment again writes nothing`() {
        var writes = 0
        show { OptionsRow("Portrait", listOf("Compact", "Tall").map { Choice(it, it) }, "Tall", { writes++ }) }
        compose.onNodeWithText("Tall").performClick()
        assertEquals(0, writes)
    }

    @Test fun `disabled segments say why with their name`() {
        compose.setContent { MaterialTheme { SegmentedControl("Save as", listOf("Image", "Sticker").map { Choice(it, it) }, "Image", {}, reason = "Saving…") } }
        compose.onNodeWithContentDescription("Save as, Saving…").assertExists()
        compose.onNodeWithText("Sticker").assertIsNotEnabled()
    }

    @Test fun `an option is a radio button, and an unavailable one says why`() {
        show {
            ChoiceOption("Auto", selected = true, onClick = {}, detail = "Follows Android")
            ChoiceOption("Wallpaper", selected = false, onClick = {}, detail = "Your colours", reason = "Needs Android 12")
        }
        compose.onNodeWithText("Auto").assert(role(Role.RadioButton)).assertIsSelected().assertTextContains("Follows Android")
        compose.onNodeWithText("Wallpaper").assertIsNotEnabled().assertTextContains("Needs Android 12")
    }
}
