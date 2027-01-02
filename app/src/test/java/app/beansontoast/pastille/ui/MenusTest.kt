package app.beansontoast.pastille.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import app.beansontoast.pastille.model.CategoryRecord
import app.beansontoast.pastille.model.SnippetRecord
import app.beansontoast.pastille.qr.QR_TOO_LONG
import app.beansontoast.pastille.ui.theme.PastilleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The row's menu still does what it did, with Delete last, and folders chosen from a sheet. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class MenusTest {
    @get:Rule val compose = createComposeRule()
    private val work = CategoryRecord(id = 1, name = "Work")
    private val travel = CategoryRecord(id = 2, name = "Travel")
    private val moves = mutableListOf<Long?>()
    private var deleted = 0

    private fun row(text: String = "See you at six") = compose.setContent {
        PastilleTheme(darkTheme = true) {
            SnippetRow(
                snippet = SnippetRecord(id = 7, title = "Meeting", text = text, categoryId = 1),
                onEdit = {}, onCopy = {}, onDelete = { deleted++ }, onSwipeStartToEnd = {},
                folders = listOf(work, travel), onMove = { moves += it },
            )
        }
    }

    private fun openMenu() {
        compose.onNodeWithText("Meeting").performTouchInput { longClick() }
        compose.waitForIdle()
    }

    private fun top(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().positionOnScreen.y

    @Test fun `delete is last, and deletes`() {
        row()
        openMenu()
        listOf("Move to folder", "Share", "Show QR code", "Send to another phone").forEach { assertTrue(it, top(it) < top("Delete")) }
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertEquals(1, deleted)
    }

    @Test fun `move to folder checks the current one and moves only to another`() {
        row()
        openMenu()
        compose.onNodeWithText("Move to folder").performClick()
        compose.onNodeWithText("Work").assertIsSelected().performClick()
        compose.waitForIdle()
        assertEquals(emptyList<Long?>(), moves)
        openMenu()
        compose.onNodeWithText("Move to folder").performClick()
        compose.onNodeWithText("Travel").performClick()
        compose.waitForIdle()
        openMenu()
        compose.onNodeWithText("Move to folder").performClick()
        compose.onNodeWithText(TOP_LEVEL_LABEL).performClick()
        compose.waitForIdle()
        assertEquals(listOf<Long?>(2, null), moves)
    }

    @Test fun `a text too long for a QR code says so on its item`() {
        row("x".repeat(5000))
        openMenu()
        compose.onNodeWithText("Show QR code").assertIsNotEnabled().assertTextContains(QR_TOO_LONG)
    }
}
