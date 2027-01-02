package app.beansontoast.pastille.ui

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import app.beansontoast.pastille.settings.BackupProblem
import app.beansontoast.pastille.settings.PastilleSettings
import app.beansontoast.pastille.ui.theme.PastilleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every control of Settings, pressed on the real screen, against the raw value it has always stored. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h860dp-xhdpi")
class SettingsValuesTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val prefs: SharedPreferences get() = app.getSharedPreferences("pastille_settings", Context.MODE_PRIVATE)

    @Before fun twoOtherKeyboards() {
        val enabled = listOf(
            InputMethodInfo(app.packageName, "app.beansontoast.pastille.ime.PastilleIme", "Pastille", null),
            InputMethodInfo("com.example.keys", "com.example.keys.Ime", "Gboard", null),
        )
        val asleep = InputMethodInfo("com.example.other", "com.example.other.Ime", "Other keys", null)
        listOf<Context>(app, compose.activity).forEach {
            shadowOf(it.getSystemService(InputMethodManager::class.java)).apply {
                setEnabledInputMethodInfoList(enabled)
                setInputMethodInfoList(enabled + asleep)
            }
        }
    }

    private fun show() {
        compose.setContent { PastilleTheme(darkTheme = true) { SettingsScreen(onBack = {}) } }
        compose.waitForIdle()
    }

    private fun switch(title: String): SemanticsNodeInteraction = compose.onNode(hasText(title) and isToggleable()).performScrollTo()

    @Test fun `each switch stores the value it always did`() {
        show()
        listOf(
            Triple("Return after a snippet", "return_after_snippet", true),
            Triple("Return after an image", "return_after_image", false),
            Triple("Clipboard", "clipboard_enabled", true),
            Triple("Snippets", "snippets_enabled", true),
            Triple("Stickers", "stickers_enabled", true),
        ).forEach { (title, key, before) ->
            assertFalse("$key is unset", prefs.contains(key))
            switch(title).performClick()
            compose.waitForIdle()
            assertEquals(title, !before, prefs.getBoolean(key, before))
        }
    }

    @Test fun `the last content tab stays on and says why`() {
        show()
        switch("Snippets").assertIsEnabled().performClick()
        switch("Stickers").performClick()
        switch("Images").assertIsOn().assertIsNotEnabled().assertTextContains(LAST_TAB_REASON).performClick()
        assertTrue(PastilleSettings.forContext(app).imagesEnabled)
        // The clipboard isn't a content tab: it can go even then.
        switch("Clipboard").assertIsEnabled()
        switch("Stickers").performClick()
        switch("Images").assertIsEnabled()
    }

    @Test fun `clear after copying stores its key from the sheet`() {
        show()
        compose.onNodeWithText("Clear after copying").performScrollTo().assertTextContains("Off").performClick()
        compose.onNodeWithText("30 s").performClick()
        compose.waitForIdle()
        assertEquals("30", prefs.getString("clipboard_clear_delay", null))
        compose.onNodeWithText("Clear after copying").assertTextContains("30 s")
    }

    @Test fun `a style stores its key and that it was chosen`() {
        show()
        compose.onNodeWithText("Style").performClick()
        compose.onNodeWithText("Match Gboard: Light").performScrollTo().performClick()
        assertEquals("gboard_light", prefs.getString("keyboard_style", null))
        assertTrue(prefs.getBoolean("keyboard_style_chosen", false))
    }

    @Test fun `portrait and landscape heights are stored apart`() {
        show()
        compose.onNodeWithText("Height").performClick()
        fun option(row: String, label: String) = compose.onNode(hasText(label) and hasClickAction() and hasAnyAncestor(hasContentDescription(row)))
        option("Portrait", "Compact").performClick()
        option("Landscape", "Tall").performClick()
        assertEquals("compact", prefs.getString("panel_height_portrait", null))
        assertEquals("tall", prefs.getString("panel_height_landscape", null))
        compose.onNodeWithText("Landscape preview").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Compact upright · Tall sideways", useUnmergedTree = true).assertExists()
    }

    private fun switchBack() = compose.onNode(hasText("Switch back to") and hasClickAction())

    @Test fun `switch back to stores the keyboard from its sheet, and one that isn't enabled can't be chosen`() {
        show()
        switchBack().performScrollTo().assertTextContains("Gboard").performClick()
        compose.onNodeWithText("Other keys").assertIsNotEnabled().assertTextContains("Not enabled")
        compose.onNodeWithText("Enable keyboards").assertExists()
        compose.onNodeWithText("Previous keyboard").performClick()
        compose.waitForIdle()
        assertEquals("previous", prefs.getString("return_keyboard_id", null))
        switchBack().assertTextContains("Previous keyboard").performClick()
        compose.onNodeWithText("Gboard").performClick()
        compose.waitForIdle()
        assertEquals("com.example.keys/.Ime", prefs.getString("return_keyboard_id", null))
        switchBack().assertTextContains("Gboard")
    }

    @Test fun `a chosen keyboard since uninstalled shows the one that takes its place and stays stored`() {
        PastilleSettings.forContext(app).setReturnKeyboard("com.example.gone/.Ime", 7)
        show()
        switchBack().performScrollTo().assertTextContains("Gboard")
        assertEquals("com.example.gone/.Ime", prefs.getString("return_keyboard_id", null))
        assertEquals(7, prefs.getInt("return_keyboard_subtype", 0))
    }

    @Test fun `switch back to stays usable with both returns off, for the keyboard button`() {
        PastilleSettings.forContext(app).apply { returnAfterSnippet = false; returnAfterImage = false }
        show()
        switchBack().performScrollTo().assertIsEnabled()
    }

    @Test fun `a sync that lost its file says so on both rows, in words`() {
        PastilleSettings.forContext(app).apply {
            backupUri = "content://com.example.documents/document/1"
            backupProblem = BackupProblem.Access
        }
        show()
        switch("Sync automatically").assertIsOn().assertTextContains("Not syncing", substring = true)
        compose.onNodeWithText("Restore from the synced file").performScrollTo().assertIsNotEnabled()
            .assertTextContains("Pastille lost access to this file")
    }
}
