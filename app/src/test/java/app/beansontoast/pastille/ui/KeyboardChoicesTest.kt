package app.beansontoast.pastille.ui

import android.app.Application
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import app.beansontoast.pastille.settings.ReturnChoice
import app.beansontoast.pastille.ui.theme.PastilleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Settings › Switch back to: each keyboard's own icon, said to nobody twice, and nothing that moves. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class KeyboardChoicesTest {
    @get:Rule val compose = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    private fun choice(value: String, label: String, subtype: Int? = null, note: String? = null, available: Boolean = true, selected: Boolean = false) =
        ReturnChoice(value, subtype, label, note, available, selected)

    @Test fun `a keyboard shows its own icon, and one with none never shows Android's robot`() {
        val drawn = InputMethodInfo("com.example.keys", "com.example.keys.Ime", "Gboard", null).apply { serviceInfo.icon = 7 }
        val plain = InputMethodInfo("com.example.plain", "com.example.plain.Ime", "Plain", null)
        shadowOf(app.packageManager).addDrawableResolution("com.example.keys", 7, ColorDrawable(0xFF3B6FD4.toInt()))
        shadowOf(app.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).setInputMethodInfoList(listOf(drawn, plain))
        assertEquals(48, ownIcon(app, drawn.id, 48)?.width)
        assertNotNull(ownIcon(app, drawn.id, 48))
        assertNull(ownIcon(app, plain.id, 48))
        assertNull(ownIcon(app, "com.example.gone/.Ime", 48))
    }

    @Test fun `choosing moves nothing, and a language lines up with its keyboard's name`() {
        var chosen by mutableStateOf("a" to null as Int?)
        compose.setContent {
            PastilleTheme(darkTheme = true) {
                Column { KeyboardChoices(
                    listOf(choice("a", "Gboard"), choice("a", "French", subtype = 1, note = "FR · Gboard"), choice("b", "Voice typing"), choice("c", "Asleep", note = "Not enabled", available = false))
                        .map { it.copy(selected = it.value == chosen.first && it.subtype == chosen.second) },
                    isTyping = { it != "b" },
                    onChoose = { chosen = it.value!! to it.subtype },
                ) }
            }
        }
        fun left(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        val names = listOf("Gboard", "French", "Voice typing", "Asleep")
        val before = names.map(::left)
        assertEquals("all names on one line", 1, before.distinct().size)
        compose.onNodeWithText("Voice typing").performClick().assertIsSelected()
        assertEquals(before, names.map(::left))
        // The icon adds no target and no words: each row is heard by its name.
        assertEquals(4, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription), useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onNodeWithContentDescription("French, FR · Gboard").assertExists()
    }
}
