package at.mgta

import androidx.room.Room
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PersonalTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private fun starter() = Starter { app.assets.open(it).bufferedReader().use { r -> r.readText() } }
    private fun memory() = Room.inMemoryDatabaseBuilder(app, UserDb::class.java).build()
    private fun point(id: String, kind: String, x: Double, y: Double) =
        Entry("open-map:$id", id, kind, null, null, x, y, id, JSONObject().put("kind", kind).toString())

    @Test fun acquisitionConditionsAndBackup() {
        val row = point("test", "weapon", 1.0, 2.0)
        val options = acquisitions(row, JSONObject("""{"acquisitions":[
            {"method":"PURCHASE","source":"test"},
            {"method":"FREE_FIND","source":"test","missions":["a","b"],"description":"Spoiler"}]}"""))
        assertNull(options.first().price)
        assertNull(options.last().details(false))
        assertEquals("Spoiler", options.last().details(true))
        assertEquals(Availability.Gesperrt, options.last().state(emptyMap()))
        val partial = mapOf("a" to Status.Erledigt)
        assertEquals(Availability.Teilweise, options.last().state(partial))
        val done = partial + ("b" to Status.Erledigt)
        val f = AcquisitionFilter(setOf(Method.FREE_FIND, Method.OTHER), Availability.Verfügbar, Personal.Missing)
        assertTrue(f.matches(options, null, done))
        assertFalse(f.matches(options, null, partial))
        assertFalse(f.copy(methods = setOf(Method.PURCHASE)).matches(options, null, done))
        val mark = Mark(1, row.id, favorite = true, owned = true)
        assertFalse(f.matches(options, mark, done))
        val view = MapViewPrefs(filters = mapOf("map" to f))
        val data = UserData(listOf(Profile(1, "Test")), emptyList(), listOf(mark), emptyList(), emptyList())
        val backup = parseBackup(exportBackup(data, 1, "0.9.1", "v", 0, view))
        assertEquals(view, backup.mapView)
        assertEquals(data.marks, backup.data.marks)
        assertEquals(MapViewPrefs(), MapViewPrefs.parse(view.json().apply { remove("filters") }))
    }

    @Test fun locationFiltersAndNearby() {
        val row = point("test", "weapon", 1.0, 2.0)
        val pickup = row.copy(id = "pickup", payload = JSONObject(row.payload).put("type", "Weapon pickup").toString())
        val model = row.copy(id = "atlas:weapons:test", x = null, y = null,
            payload = """{"acquisition":"Kauf","locationIds":["pickup"]}""")
        val index = DiscoverIndex(listOf(row, pickup, model))
        val buy = AcquisitionFilter(setOf(Method.PURCHASE))
        assertTrue(buy.matches(index.options.getValue(model.id), null, emptyMap()))
        assertFalse(buy.matches(index.options.getValue(index.places(model).single().id), null, emptyMap()))
        fun nearby(method: Method) = filteredNearby(index, listOf(row, pickup), emptyList(),
            Profile(1, "Test", 0.0, 0.0), emptyMap(), NearbyFilter(), AcquisitionFilter(setOf(method)), emptyMap())
        assertEquals(row, nearby(Method.UNKNOWN).single().entry)
        assertEquals(pickup, nearby(Method.FIND).single().entry)
        assertTrue(nearby(Method.FREE_FIND).isEmpty())
    }

    @Test fun acquisitionCoverage() {
        val index = DiscoverIndex(starter().parse())
        index.entries.filter { !it.hidden() && index.group(it) in acquisitionGroups }
            .groupBy { index.group(it).name + if (it.atlas()) " Katalog" else " Karte" }
            .forEach { (name, rows) ->
                val sets = rows.map { index.options.getValue(it.id).map { option -> option.method }.toSet() }
                assertTrue(sets.all { it.isNotEmpty() })
                val conditions = rows.count { row -> index.options.getValue(row.id).any { it.condition != null } }
                println("Coverage $name conditions=$conditions ${sets.size} ${Method.entries.map { method -> sets.count { method in it } }} multi=${sets.count { it.size > 1 }} prices=${rows.count { it.id in index.prices }}")
            }
    }

    @Test fun invalidOptionalFieldsMustNotSilentlyEraseData() {
        val data = UserData(listOf(Profile(1, "Test")), emptyList(), emptyList(), emptyList(), emptyList())
        val raw = exportBackup(data, 1, "0.9.0", "v", 0)
        for (field in listOf("pins", "history", "spoilers")) {
            val json = JSONObject(raw)
            json.getJSONArray("profiles").getJSONObject(0).put(field, "defekt")
            assertThrows(IllegalArgumentException::class.java) { parseBackup(json.toString()) }
        }
        assertEquals(data.profiles, parseBackup(JSONObject(raw).put("future", true).toString()).data.profiles)
    }

    @Test fun bundledAssetBytesMatchManifest() {
        val files = JSONObject(app.assets.open("pack.json").bufferedReader().use { it.readText() }).getJSONObject("files")
        for (name in files.keys()) {
            assertEquals(name, files.getString(name), app.assets.open(name).use { sha256(it.readBytes()) })
        }
    }

    @Test fun translationsKeepOriginals() {
        val s = starter()
        assertEquals(s.translationManifest.getInt("texts"), s.translationManifest.getInt("translated"))
        val rows = s.parse().associateBy { it.id }
        val cheat = JSONObject(rows.getValue("atlas:cheats:money-250000").payload)
        assertEquals("Instantly gives you \$250,000", cheat.getString("hint"))
        assertEquals("Gibt dir sofort 250.000 \$", cheat.de("hint"))
        assertEquals("Die Story abschließen", cheat.de("requires"))
        assertEquals("\$250,000", rows.getValue("atlas:cheats:money-250000").title)
        val bank = rows.getValue("atlas:completion:bank-robberies")
        assertEquals("Banküberfälle", bank.title)
        assertEquals("Bank Robberies", JSONObject(bank.payload).getString("name"))
        assertTrue("banküberfälle" in bank.search && "bank robberies" in bank.search)
        // Labels stay, every line of the source keeps its own translation.
        val car = rows.values.first { it.id.startsWith("atlas:vehicles:") && "Diebstahl" in it.payload }
        val data = JSONObject(car.payload)
        assertEquals(data.getString("acquisition").lines().size, data.de("acquisition")!!.lines().size)
        assertTrue(data.originals().any { it.first == "acquisition" })
        assertTrue(rows.values.filter { it.id.startsWith("open-map:") }.none { JSONObject(it.payload).has("hintDe") })
        assertEquals("Im Story-Modus für \$700 im Sortiment von Ammu-Nation.",
            s.translations.de("On the rack at Ammu-Nation for \$700 in story mode."))
        assertNull(s.translations.de("Not a known source text"))
    }

    @Test fun nearbyRanksByRelativeDistance() {
        val points = listOf(point("a", "flamingo", 100.0, 100.0), point("b", "vehicle", 103.0, 100.0),
            point("c", "flamingo", 300.0, 300.0), point("d", "safe", 101.0, 101.0))
        val group = { e: Entry -> groupFor(e.category) }
        val player = Profile(1, "P", 100.0, 100.0)
        val pin = Pin(5, 1, "Boot", x = 102.0, y = 100.0, created = 1, updated = 1)
        val all = rankNearby(points, group, listOf(pin), player, emptyMap(), NearbyFilter())
        assertEquals(listOf("open-map:a", "open-map:d", "pin:5", "open-map:b", "open-map:c"), all.map { it.id })
        assertEquals(Closeness.Direkt, closeness(all[1].distance))
        assertEquals(Closeness.Weit, closeness(all.last().distance))
        assertTrue(all.filter { it.entry != null }.all { it.availability == Availability.Unbekannt })
        // Unknown availability is never treated as locked.
        assertEquals(all.size, rankNearby(points, group, listOf(pin), player, emptyMap(), NearbyFilter(hideLocked = true)).size)
        val marks = mapOf("open-map:a" to Mark(1, "open-map:a", found = true), "open-map:c" to Mark(1, "open-map:c", favorite = true))
        val open = rankNearby(points, group, emptyList(), player, marks, NearbyFilter(groups = setOf(Group.Collect)))
        assertEquals(listOf("open-map:c"), open.map { it.id })
        val favorites = rankNearby(points, group, emptyList(), player, marks, NearbyFilter(hideDone = false, favoritesFirst = true))
        assertEquals("open-map:c", favorites.first().id)
        val locked = rankNearby(points, group, emptyList(), player, emptyMap(), NearbyFilter(hideLocked = true)) {
            if (it.id == "open-map:a") Availability.Gesperrt else Availability.Unbekannt
        }
        assertFalse(locked.any { it.id == "open-map:a" })
        assertTrue(rankNearby(points, group, emptyList(), Profile(1, "P"), emptyMap(), NearbyFilter()).isEmpty())
        val many = List(12000) { point("p$it", "flamingo", (it * 7 % 1024).toDouble(), (it * 13 % 1024).toDouble()) }
        val start = System.nanoTime()
        assertEquals(12000, rankNearby(many, group, emptyList(), player, emptyMap(), NearbyFilter()).size)
        assertTrue((System.nanoTime() - start) / 1_000_000 < 1500)
    }

    @Test fun historyIsPerProfileAndLimited() = runBlocking {
        withContext(Dispatchers.IO) {
            val db = memory()
            val dao = db.players()
            for (i in 1..35) dao.visit(1, "id$i", i.toLong())
            dao.visit(2, "other", 1)
            dao.visit(1, "id10", 100)
            val list = dao.visits(1).first()
            assertEquals(HISTORY_LIMIT, list.size)
            assertEquals("id10", list.first().content)
            assertFalse(list.any { it.content == "id5" })
            assertTrue(list.any { it.content == "id6" })
            dao.forget(1, "id10")
            assertFalse(dao.visits(1).first().any { it.content == "id10" })
            dao.clearVisits(1)
            assertTrue(dao.visits(1).first().isEmpty())
            assertEquals(1, dao.visits(2).first().size)
            dao.save(Pin(profile = 2, name = "Nur Profil 2", x = 1.0, y = 2.0, created = 1, updated = 1))
            assertTrue(dao.pins(1).first().isEmpty())
            assertEquals("Nur Profil 2", dao.pins(2).first().single().name)
            db.close()
        }
    }

    @Test fun backupRoundTripAndRejects() = runBlocking {
        withContext(Dispatchers.IO) {
            val db = memory()
            val dao = db.players()
            dao.create(Profile(1, "Haupt", 10.0, 20.0, spoilers = true))
            dao.create(Profile(4, "Zweit"))
            dao.save(Progress(1, "shipmind:prologue", Status.Erledigt))
            dao.save(Progress(4, "unbekannte:id", Status.Aktiv))
            dao.save(Mark(1, "atlas:completion:vaults-hit", completed = true))
            dao.save(Pin(profile = 1, name = "Versteck", note = "unter Brücke", kind = PinKind.Geheimnis.name, color = 2,
                x = 512.5, y = 3.0, created = 10, updated = 20, done = true))
            dao.visit(4, "open-map:garage-002", 30)
            val before = dao.dump()
            val text = exportBackup(before, 4, "0.5 (6)", "v", 0)
            assertFalse("pmtiles" in text.lowercase())
            val backup = parseBackup(text)
            assertNull(backup.mapView)
            val view = MapViewPrefs(listOf(Group.Car), true, false, 345f, 233f, 4f)
            val updated = parseBackup(exportBackup(before, 4, "0.7.1", "v", 0, view))
            assertEquals(view, updated.mapView)
            assertEquals(backup.data.profiles, updated.data.profiles)
            MapPackages(app).restoreView(view)
            assertEquals(view, MapPackages(app).view)
            assertThrows(IllegalArgumentException::class.java) {
                MapViewPrefs.parse(view.json().put("zoom", -1))
            }
            assertEquals(4L, backup.selected)
            assertEquals(1, backup.unknown(setOf("shipmind:prologue", "atlas:completion:vaults-hit", "open-map:garage-002")))
            dao.replaceAll(UserData(listOf(Profile(9, "Andere")), emptyList(), emptyList(), emptyList(), emptyList()))
            dao.replaceAll(backup.data)
            val after = dao.dump()
            assertEquals(before.profiles, after.profiles)
            assertEquals(before.progress.toSet(), after.progress.toSet())
            assertEquals(before.marks, after.marks)
            assertEquals(before.pins, after.pins)
            assertEquals(before.visits, after.visits)
            // A failing insert rolls the whole restore back.
            val broken = UserData(listOf(Profile(7, "Neu")), listOf(Progress(7, "x", Status.Offen), Progress(7, "x", Status.Aktiv)),
                emptyList(), emptyList(), emptyList())
            assertTrue(runCatching { dao.replaceAll(broken) }.isFailure)
            assertEquals(before.profiles, dao.dump().profiles)
            val json = JSONObject(text)
            for ((change, message) in listOf<Pair<(JSONObject) -> Any?, String>>(
                { j: JSONObject -> j.put("format", "x") } to "Keine Sicherung dieser App.",
                { j: JSONObject -> j.put("formatVersion", 2) } to "Sicherung stammt aus einer neueren App-Version. Bitte die App aktualisieren.",
                { j: JSONObject -> j.getJSONArray("profiles").getJSONObject(0).getJSONArray("progress").getJSONObject(0).put("status", "Fertig") } to "Ungültiger Missionsstatus.",
                { j: JSONObject -> j.getJSONArray("profiles").getJSONObject(1).put("id", 1) } to "Doppelte oder ungültige Profil-ID.",
                { j: JSONObject -> j.getJSONArray("profiles").getJSONObject(0).getJSONArray("pins").getJSONObject(0).put("x", 2000) } to "Koordinate außerhalb der Karte.",
                { j: JSONObject -> j.getJSONArray("profiles").getJSONObject(0).remove("marks") } to "Unvollständige oder beschädigte Sicherung.")) {
                val copy = JSONObject(json.toString()).also { change(it) }
                assertEquals(message, runCatching { parseBackup(copy.toString()) }.exceptionOrNull()?.message)
            }
            assertEquals("Keine gültige JSON-Datei.", runCatching { parseBackup("{kaputt") }.exceptionOrNull()?.message)
            db.close()
        }
    }

    @Test fun migrateVersionTwoKeepsData() = runBlocking {
        withContext(Dispatchers.IO) {
            val name = "users-v2"
            app.openOrCreateDatabase(name, 0, null).use {
                it.execSQL("CREATE TABLE Profile (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, x REAL, y REAL)")
                it.execSQL("CREATE TABLE Progress (profile INTEGER NOT NULL, mission TEXT NOT NULL, status TEXT NOT NULL, PRIMARY KEY(profile, mission))")
                it.execSQL("""CREATE TABLE Mark (profile INTEGER NOT NULL, content TEXT NOT NULL, favorite INTEGER NOT NULL,
                    found INTEGER NOT NULL, owned INTEGER NOT NULL, completed INTEGER NOT NULL, PRIMARY KEY(profile, content))""")
                it.execSQL("INSERT INTO Profile VALUES (1,'Spielstand 1',4,7)")
                it.execSQL("INSERT INTO Progress VALUES (1,'shipmind:prologue','Erledigt')")
                it.execSQL("INSERT INTO Mark VALUES (1,'open-map:garage-002',1,0,0,0)")
                it.version = 2
            }
            val db = Room.databaseBuilder(app, UserDb::class.java, name).addMigrations(USER_MIGRATION, USER_MIGRATION_3).build()
            val dao = db.players()
            assertEquals(Profile(1, "Spielstand 1", 4.0, 7.0, spoilers = false), dao.profiles().first().single())
            assertEquals(Progress(1, "shipmind:prologue", Status.Erledigt), dao.progress(1).first().single())
            assertTrue(dao.marks(1).first().single().favorite)
            assertTrue(dao.pins(1).first().isEmpty() && dao.visits(1).first().isEmpty())
            dao.move(Profile(1, "Spielstand 1", 4.0, 7.0, spoilers = true))
            assertTrue(dao.profiles().first().single().spoilers)
            db.close()
        }
    }
}
