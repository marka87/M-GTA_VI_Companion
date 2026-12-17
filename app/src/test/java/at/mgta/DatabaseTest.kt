package at.mgta

import androidx.room.Room
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseTest {
    @Test fun startup() {
        Robolectric.buildActivity(MainActivity::class.java).setup().use {
            assertTrue(it.get().window.decorView.isShown)
        }
    }

    @Test fun offlineImportAndPersistence() = runBlocking {
        withContext(Dispatchers.IO) {
            val app = RuntimeEnvironment.getApplication()
            val starter = Starter { app.assets.open(it).bufferedReader().use { r -> r.readText() } }
            fun users() = Room.databaseBuilder(app, UserDb::class.java, "players-test").build()
            val game = Room.inMemoryDatabaseBuilder(app, GameDb::class.java).build()
            val rows = game.load(starter)
            assertEquals(10502, rows.size)
            val garage = rows.first { it.id == "open-map:garage-002" }
            assertTrue(garage in filterEntries(rows, "GARAGE Mitchel", garage.category, false))
            assertTrue(filterEntries(rows, "", "Missionen", false).isEmpty())
            assertEquals(93, filterEntries(rows, "", "Missionen", true).size)
            val mission = rows.first { it.chapter != null }
            val profile = Profile(1, "Test", 4.0, 7.0)
            val db = users()
            db.players().create(profile)
            db.players().create(Profile(2, "Test 2"))
            val progress = Progress(1, mission.id, Status.Erledigt)
            db.players().save(progress)
            db.close()
            assertThrows(IllegalStateException::class.java) {
                game.runInTransaction {
                    game.catalogue().clear()
                    error("Rollback")
                }
            }
            assertEquals(rows.size, game.load(starter).size)
            game.catalogue().resetVersion()
            game.load(starter)
            game.close()
            val reopened = users()
            assertEquals(profile, reopened.players().profiles().first().first())
            assertEquals(listOf(progress), reopened.players().progress(1).first())
            assertTrue(reopened.players().progress(2).first().isEmpty())
            reopened.close()
        }
    }
}
