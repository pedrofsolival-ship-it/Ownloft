package app.ownloft.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ImportsDatabaseTest {
    private lateinit var db: ImportsDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ImportsDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    private fun track(uri: String, title: String) = ImportedTrackEntity(uri = uri, title = title, folder = "Music/")

    @Test
    fun duplicatesAreIgnoredAndRemovalWorks() = runTest {
        val dao = db.importedTrackDao()
        val ids = dao.insertAll(listOf(track("content://a", "B"), track("content://b", "a")))
        assertEquals(2, ids.count { it != -1L })

        val again = dao.insertAll(listOf(track("content://a", "B"), track("content://c", "C")))
        assertEquals(1, again.count { it != -1L })

        assertEquals(setOf("content://a", "content://b", "content://c"), dao.allUris().toSet())
        // Ordenadas por titulo sem distinguir maiusculas.
        assertEquals(listOf("a", "B", "C"), dao.observeAll().first().map { it.title })

        dao.delete(ids.first())
        assertEquals(2, dao.getAll().size)
        assertTrue(dao.getAll().none { it.id == ids.first() })
    }
}
