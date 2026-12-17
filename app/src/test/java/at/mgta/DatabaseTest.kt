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

    @Test fun transferIsSelectiveAndReversible() = runBlocking {
        withContext(Dispatchers.IO) {
            val app = RuntimeEnvironment.getApplication()
            val rows = Starter { app.assets.open(it).bufferedReader().use { r -> r.readText() } }.parse()
            val missions = orderedMissions(rows)
            val main = missions.filterNot { it.optional() }.map { it.id }
            val side = missions.filter { it.optional() }.map { it.id }
            assertEquals(91, main.size)
            val db = Room.inMemoryDatabaseBuilder(app, UserDb::class.java).build()
            val dao = db.players()
            dao.save(Progress(1, side.first(), Status.Aktiv))
            dao.save(Progress(1, side.last(), Status.Verfügbar))
            dao.save(Progress(1, main[1], Status.Verfügbar))
            dao.save(Progress(1, main[4], Status.Aktiv))
            dao.save(Progress(1, main[70], Status.Erledigt))
            dao.save(Progress(2, main[4], Status.Aktiv))
            suspend fun states() = dao.progress(1).first().associate { it.mission to it.status }
            val before = states()
            dao.activate(1, main, main[42], setOf(main[0], main[3]))
            assertEquals(before + mapOf(main[0] to Status.Erledigt, main[3] to Status.Erledigt,
                main[4] to Status.Offen, main[42] to Status.Aktiv), states())
            dao.save(Progress(1, main[3], Status.Offen))
            assertEquals(Status.Offen, states()[main[3]])
            for (bad in listOf(side.first(), main[45])) {
                val result = runCatching { dao.activate(1, main, main[20], setOf(bad)) }
                assertTrue(result.isFailure)
            }
            assertEquals(Status.Aktiv, states()[main[42]])
            assertEquals(listOf(Progress(2, main[4], Status.Aktiv)), dao.progress(2).first())
            db.close()
        }
    }
}
