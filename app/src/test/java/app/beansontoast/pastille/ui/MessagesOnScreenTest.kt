package app.beansontoast.pastille.ui

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import app.beansontoast.pastille.ui.theme.PastilleTheme
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

/** What used to be a toast over Settings is now Settings' own message. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h860dp-xhdpi")
class MessagesOnScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun `a link nothing can open is said on the screen, as a problem, not in a toast`() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).checkActivities(true)
        compose.setContent { PastilleTheme(darkTheme = true) { SettingsScreen(onBack = {}) } }
        compose.onNode(hasText("Source code") and hasClickAction()).performScrollTo().performClick()
        compose.onNodeWithText(NO_BROWSER, useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription(PROBLEM, useUnmergedTree = true).assertExists()
        assertNull(ShadowToast.getLatestToast())
    }
}
