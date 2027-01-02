package app.beansontoast.pastille

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import app.beansontoast.pastille.backup.SnippetBackup
import app.beansontoast.pastille.data.DatabaseHolder
import app.beansontoast.pastille.settings.BackupProblem
import app.beansontoast.pastille.settings.PastilleSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Names that live outside the code: on the phone, or in Android's own settings. The move from
 * app.pastille to app.beansontoast.pastille kept the files and keys, so nothing is lost on update;
 * it changed the components, so Android asks for the keyboard and the tile to be added again. A
 * failure here means an update would do one of those to everyone who has Pastille.
 */
@RunWith(RobolectricTestRunner::class)
class StoredNamesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun `the database keeps its file`() {
        assertEquals("pastille.db", DatabaseHolder.get(context).openHelper.databaseName)
    }

    @Test fun `settings stored before the package moved are read`() {
        context.getSharedPreferences("pastille_settings", Context.MODE_PRIVATE).edit().clear()
            .putString("return_keyboard_id", "com.example.keyboard/.Ime")
            .putString("backup_problem", "access")
            .putBoolean("stickers_enabled", false)
            .commit()
        val settings = PastilleSettings.forContext(context)
        assertEquals("com.example.keyboard/.Ime", settings.returnKeyboardId)
        assertEquals(BackupProblem.Access, settings.backupProblem)
        assertEquals(false, settings.stickersEnabled)
    }

    @Test fun `a backup names no class`() {
        val json = SnippetBackup.encode(emptyList(), emptyList())
        assertTrue(json, "app.pastille" !in json && "beansontoast" !in json)
    }

    // Android keeps the enabled keyboard and the placed tile by these names.
    @Test fun `the keyboard and the tile keep their component names`() {
        val pm = context.packageManager
        listOf("ime.PastilleImeService", "tile.PastilleTileService").forEach {
            val name = "app.beansontoast.pastille.$it"
            assertEquals(name, pm.getServiceInfo(ComponentName(context, name), PackageManager.GET_META_DATA).name)
        }
    }
}
