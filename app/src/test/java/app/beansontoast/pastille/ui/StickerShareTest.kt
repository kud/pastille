package app.beansontoast.pastille.ui

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.beansontoast.pastille.data.PastilleDatabase
import app.beansontoast.pastille.data.SnippetRepository
import app.beansontoast.pastille.settings.PastilleSettings
import app.beansontoast.pastille.ui.theme.PastilleTheme
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A sticker whose file is gone says so when shared, as a snippet does; it used to fail in silence. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h860dp-xhdpi")
class StickerShareTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun `sharing a sticker whose image is gone says so`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, PastilleDatabase::class.java).allowMainThreadQueries().build()
        val repository = SnippetRepository.forDatabase(db)
        runBlocking { repository.setSticker(repository.insertImage("Wave", "missing.png", 256, 256), true) }
        PastilleSettings.forContext(app).appStickersMode = true
        compose.setContent { PastilleTheme(darkTheme = true) { SnippetListScreen(repository = repository, onCreate = {}, onEdit = {}, onOpenSettings = {}) } }
        fun sticker() = compose.onAllNodesWithContentDescription("Wave", substring = true, useUnmergedTree = true)
        compose.waitUntil(5_000) { sticker().fetchSemanticsNodes().isNotEmpty() }
        sticker()[0].performTouchInput { longClick() }
        compose.onNode(hasText("Share") and hasClickAction()).performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasText(IMAGE_GONE), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        db.close()
    }
}
