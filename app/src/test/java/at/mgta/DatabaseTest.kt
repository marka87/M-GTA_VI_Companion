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
            assertEquals(11362, rows.size)
            val garage = rows.first { it.id == "open-map:garage-002" }
            val index = DiscoverIndex(rows)
            assertFalse(index.find("", false, null, null).any { it.chapter != null })
            assertEquals(93, index.find("", true, null, null).count { it.chapter != null })
            val cars = index.find("", false, Group.Car, null)
            assertEquals(849, cars.count { it.x != null })
            assertEquals(324, cars.count { it.atlas() })
            val linked = cars.first { index.places(it).isNotEmpty() }
            assertTrue(index.places(linked).all { linked in index.models(it) && it.x != null })
            assertTrue(garage in index.find("garage MITCHEL", false, Group.Estate, index.subtype(garage)))
            assertTrue(index.find("Prologue", false, null, null).none { it.chapter != null })
            assertTrue(index.find("Prologue", true, null, null).any { it.chapter != null })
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

    @Test fun migrateProfilesAndSaveMarks() = runBlocking {
        withContext(Dispatchers.IO) {
            val app = RuntimeEnvironment.getApplication()
            val name = "legacy-users"
            app.openOrCreateDatabase(name, 0, null).use {
                it.execSQL("CREATE TABLE Profile (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, x REAL, y REAL)")
                it.execSQL("CREATE TABLE Progress (profile INTEGER NOT NULL, mission TEXT NOT NULL, status TEXT NOT NULL, PRIMARY KEY(profile, mission))")
                it.execSQL("INSERT INTO Profile VALUES (1,'Test',4,7)")
                it.execSQL("INSERT INTO Progress VALUES (1,'test','Aktiv')")
                it.version = 1
            }
            fun open() = Room.databaseBuilder(app, UserDb::class.java, name).addMigrations(USER_MIGRATION, USER_MIGRATION_3).build()
            val mark = Mark(1, "test", favorite = true, owned = true)
            val db = open()
            db.players().save(mark)
            db.close()
            val reopened = open()
            val dao = reopened.players()
            assertEquals(Profile(1, "Test", 4.0, 7.0), dao.profiles().first().single())
            assertEquals(Progress(1, "test", Status.Aktiv), dao.progress(1).first().single())
            assertEquals(mark, dao.marks(1).first().single())
            assertTrue(dao.marks(2).first().isEmpty())
            dao.save(mark.copy(owned = false))
            assertEquals(mark.copy(owned = false), dao.marks(1).first().single())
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
            dao.applyStory(1, main, main[42], setOf(main[0], main[3]), Status.Aktiv)
            assertEquals(before + mapOf(main[0] to Status.Erledigt, main[3] to Status.Erledigt,
                main[4] to Status.Offen, main[42] to Status.Aktiv), states())
            dao.save(Progress(1, main[3], Status.Offen))
            assertEquals(Status.Offen, states()[main[3]])
            for (bad in listOf(side.first(), main[45])) {
                val result = runCatching { dao.applyStory(1, main, main[20], setOf(bad), Status.Erledigt) }
                assertTrue(result.isFailure)
            }
            val prior = states()
            dao.applyStory(1, main, main[30], setOf(main[2]), Status.Erledigt)
            assertEquals(prior + mapOf(main[2] to Status.Erledigt, main[30] to Status.Erledigt), states())
            assertEquals(Status.Aktiv, states()[main[42]])
            assertEquals(listOf(Progress(2, main[4], Status.Aktiv)), dao.progress(2).first())
            db.close()
        }
    }
}
