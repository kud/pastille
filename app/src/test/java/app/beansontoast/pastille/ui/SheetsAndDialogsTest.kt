package app.beansontoast.pastille.ui

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.beansontoast.pastille.data.PastilleDatabase
import app.beansontoast.pastille.data.SnippetRepository
import app.beansontoast.pastille.model.CategoryRecord
import app.beansontoast.pastille.model.SnippetRecord
import app.beansontoast.pastille.ui.theme.PastilleTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Every question still asks, and only its named button acts. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h860dp-xhdpi")
class SheetsAndDialogsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private lateinit var db: PastilleDatabase
    private lateinit var repository: SnippetRepository

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Application>(), PastilleDatabase::class.java).allowMainThreadQueries().build()
        repository = SnippetRepository.forDatabase(db)
    }

    @After fun close() = db.close()

    private fun waitFor(text: String) = compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    private fun button(text: String) = compose.onNode(hasText(text) and hasClickAction())

    @Test fun `deleting a folder names it, and only Delete deletes`() {
        runBlocking { repository.upsert(SnippetRecord(title = "Note", text = "Body", categoryId = repository.createCategory("Work"))) }
        compose.setContent { PastilleTheme(darkTheme = true) { SnippetListScreen(repository = repository, onCreate = {}, onEdit = {}, onOpenSettings = {}) } }
        fun ask() {
            waitFor("Note")
            compose.onAllNodesWithText("Work")[0].performTouchInput { longClick() }
            waitFor("Rename")
            button("Delete").performClick()
            compose.onNodeWithText("Delete “Work”?").assertExists()
            compose.onNodeWithText("Snippets in “Work” move to the top level.").assertExists()
        }
        ask()
        button("Cancel").performClick()
        compose.waitForIdle()
        assertEquals(1, runBlocking { repository.observeCategories().first() }.size)
        ask()
        button("Delete").performClick()
        compose.waitUntil(5_000) { runBlocking { repository.observeCategories().first() }.isEmpty() }
        assertEquals("the snippet stays", 1, runBlocking { repository.observeSnippets().first() }.size)
    }

    @Test fun `emptying the bin asks first`() {
        runBlocking { repository.delete(repository.upsert(SnippetRecord(title = "Old", text = "Body"))) }
        compose.setContent { PastilleTheme(darkTheme = true) { BinScreen(repository, onBack = {}) } }
        fun ask() {
            waitFor("Old")
            compose.onNodeWithContentDescription("More options").performClick()
            button("Empty bin").performClick()
            compose.onNodeWithText("Delete 1 snippet forever?").assertExists()
        }
        ask()
        button("Cancel").performClick()
        compose.waitForIdle()
        assertEquals(1, runBlocking { repository.observeBin().first() }.size)
        ask()
        button("Empty bin").performClick()
        compose.waitUntil(5_000) { runBlocking { repository.observeBin().first() }.isEmpty() }
    }

    @Test fun `organise shows the folder it is in and moves on a tap`() {
        val moves = mutableListOf<Long?>()
        compose.setContent {
            PastilleTheme(darkTheme = true) {
                OrganiseSheet(
                    SnippetRecord(id = 1, title = "Note", text = "Body", categoryId = 5),
                    listOf(CategoryRecord(id = 5, name = "Work"), CategoryRecord(id = 6, name = "Travel")),
                    allTags = emptyList(), onMove = { moves += it }, onTagsChange = {}, onDismiss = {},
                )
            }
        }
        button("Work").assertIsSelected()
        button("Travel").performClick()
        button(TOP_LEVEL_LABEL).performClick()
        assertEquals(listOf<Long?>(6, null), moves)
    }
}
