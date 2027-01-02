package app.beansontoast.pastille.ui

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.beansontoast.pastille.data.PastilleDatabase
import app.beansontoast.pastille.data.SnippetRepository
import org.junit.rules.ExternalResource

/**
 * An empty database for a screen under test. Give it a lower rule order than the Compose rule, so it
 * closes after the screen has gone: closed under a screen still reading it, the query in flight fails.
 */
class ScreenDatabase : ExternalResource() {
    private lateinit var db: PastilleDatabase
    lateinit var repository: SnippetRepository
        private set

    override fun before() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Application>(), PastilleDatabase::class.java)
            .allowMainThreadQueries().build()
        repository = SnippetRepository.forDatabase(db)
    }

    override fun after() = db.close()
}
