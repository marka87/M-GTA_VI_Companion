package at.mgta

import androidx.room.Room
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PackTest {
    @get:Rule val tmp = TemporaryFolder()
    private val data = File("../data")
    private val app = 7L
    private fun bytes(path: String) = String(File(data, path).readBytes()).replace("\r\n", "\n").toByteArray()
    private val bundled get() = PackInfo.parse(String(bytes("pack.json")), "mgta-gamedata")

    /** Pack ZIP from data/ with optional edits; file checksums are recomputed unless [raw] writes the ZIP itself. */
    private fun pack(version: Int = 2, minApp: Long = 7, edit: (MutableMap<String, ByteArray>) -> Unit = {},
                     meta: (JSONObject) -> Unit = {}, keepSums: Boolean = false): File {
        val info = JSONObject(String(bytes("pack.json")))
        val files = info.getJSONObject("files").keys().asSequence().associateWithTo(sortedMapOf()) { bytes(it) }
        edit(files)
        if (!keepSums) info.put("files", JSONObject(files.mapValues { sha256(it.value) }))
        info.put("packVersion", version).put("minAppVersion", minApp)
        meta(info)
        return zip(listOf("pack.json" to info.toString().toByteArray()) + files.toList())
    }

    private fun zip(entries: List<Pair<String, ByteArray>>) = tmp.newFile().apply {
        ZipOutputStream(outputStream()).use { z ->
            for ((name, content) in entries) {
                z.putNextEntry(ZipEntry(name))
                z.write(content)
                z.closeEntry()
            }
        }
    }

    private fun failure(zip: File, dir: File = tmp.newFolder()): String {
        val e = assertThrows(PackError::class.java) { unpack(zip, dir, app) }
        assertFalse("Fehlerhaftes Paket darf nichts hinterlassen", dir.exists())
        return e.message!!
    }

    private fun JSONArray.edit(index: Int, block: JSONObject.() -> Unit) = apply { getJSONObject(index).block() }

    @Test fun bundledPackMatchesData() {
        val info = bundled
        assertEquals(DATA_SCHEMA, info.dataSchema)
        assertTrue(info.compatible(app))
        val files = info.json.getJSONObject("files")
        for (name in files.keys()) assertEquals(name, files.getString(name), sha256(bytes(name)))
        // Everything the importer reads is listed, and the listed files are all it needs.
        val read = mutableSetOf<String>()
        Starter { read += it; String(bytes(it)) }.parse()
        val licenses = files.keys().asSequence().filter { it.endsWith("LICENSE.txt") }.toSet()
        assertEquals(5, licenses.size)
        assertEquals(files.keys().asSequence().toSet() + "pack.json", read + licenses)
    }

    @Test fun publishedPackAndIndexAreValid() {
        val index = UpdateIndex.parse(File("../updates/latest.json").readText())
        assertTrue(index.url.startsWith("https://raw.githubusercontent.com/marka87/M-GTA_VI_Companion/main/updates/packs/"))
        val zip = File("../updates/packs/" + index.url.substringAfterLast('/'))
        assertEquals(index.size, zip.length())
        assertEquals(index.sha256, sha256(zip.readBytes()))
        val staged = unpack(zip, tmp.newFolder(), app)
        assertEquals(index.info.version, staged.info.version)
        assertEquals(bundled.json.getJSONObject("files").toString(), staged.info.json.getJSONObject("files").toString())
        assertTrue(staged.rows.size > 10_000)
    }

    @Test fun manifestAndCompatibility() {
        val index = JSONObject(File("../updates/latest.json").readText())
        fun bad(change: JSONObject.() -> Unit) =
            assertThrows(PackError::class.java) { UpdateIndex.parse(JSONObject(index.toString()).apply(change).toString()) }.message!!
        assertTrue(bad { put("url", "http://raw.githubusercontent.com/x.zip") }.contains("HTTPS"))
        assertTrue(bad { put("url", "https://example.com/x.zip") }.contains("nicht freigegeben"))
        assertTrue(bad { put("size", MAX_PACK + 1) }.contains("Grenze"))
        assertTrue(bad { put("sha256", "abc") }.contains("Prüfsumme"))
        assertTrue(bad { put("schemaVersion", 2) }.contains("Manifestversion"))
        assertTrue(bad { put("format", "mgta-gamedata") }.contains("Dateiformat"))
        assertTrue(bad { getJSONArray("sources").edit(0) { remove("license") } }.contains("Lizenz"))
        assertThrows(PackError::class.java) { UpdateIndex.parse("{kaputt") }
        val newer = PackInfo(JSONObject(index.toString()).put("minAppVersion", 99))
        assertFalse(newer.compatible(app))
        assertTrue(newer.problem(app)!!.contains("neuere App"))
        val schema = PackInfo(JSONObject(index.toString()).put("dataSchema", 2))
        assertTrue(schema.problem(app)!!.contains("Datenformat"))
        assertTrue(failure(pack(minApp = 99)).contains("neuere App"))
    }

    @Test fun rejectsBrokenPacks() {
        val good = pack()
        assertTrue(failure(tmp.newFile().apply { writeBytes(good.readBytes().copyOf(good.length().toInt() / 2)) })
            .let { "beschädigt" in it || "unvollständig" in it || "pack.json" in it })
        assertTrue(failure(tmp.newFile().apply { writeBytes(ByteArray(1000) { it.toByte() }) }).contains("pack.json"))
        assertTrue(failure(tmp.newFile().apply { writeText("{\"format\":\"m-gta-vi-companion-backup\"}") }).contains("pack.json"))
        // Missing file, unexpected file, wrong checksum.
        assertTrue(failure(pack(keepSums = true, edit = { it.remove("story/cheats.json") })).contains("unvollständig"))
        assertTrue(failure(pack(keepSums = true, edit = { it["story/cheats.json"] = "{}".toByteArray() })).contains("Prüfsumme"))
        assertTrue(failure(pack(edit = { it["story/extra.json"] = "{}".toByteArray() })).contains("Unerwartete"))
        // pack.json must come first; executables or other names are refused.
        val info = String(ZipBytes(good)["pack.json"]!!).toByteArray()
        assertTrue(failure(zip(listOf("story/cheats.json" to "{}".toByteArray(), "pack.json" to info))).contains("erste"))
        assertTrue(failure(zip(listOf("pack.json" to info, "lib/evil.so" to ByteArray(4)))).contains("Dateipfad"))
    }

    @Test fun rejectsPathTraversalAndBombs() {
        val outside = File(tmp.root, "evil.json")
        val info = ZipBytes(pack())["pack.json"]!!
        for (name in listOf("../evil.json", "story/../../evil.json", "/evil.json", "story\\..\\evil.json", "story/"))
            assertTrue(name, failure(zip(listOf("pack.json" to info, name to "{}".toByteArray()))).contains("Dateipfad"))
        assertFalse(outside.exists())
        // 17 MB of zeros compress to a few KB: the limit counts real bytes, not the declared size.
        assertTrue(failure(zip(listOf("pack.json" to info, "story/big.json" to ByteArray(17 shl 20)))).contains("Grenze"))
        val many = listOf("pack.json" to info) + (1..MAX_ENTRIES).map { "story/f$it.json" to ByteArray(1) }
        assertTrue(failure(zip(many)).contains("Zu viele"))
    }

    @Test fun rejectsInvalidData() {
        fun points(change: JSONArray.() -> Unit): (MutableMap<String, ByteArray>) -> Unit = { files ->
            files["open-map/points-01.json"] = JSONArray(String(files.getValue("open-map/points-01.json"))).apply(change).toString().toByteArray()
        }
        assertTrue(failure(pack(edit = { it["story/missions.json"] = "[{".toByteArray() })).contains("ungültig"))
        // Duplicate stable id, coordinate outside the grid, mission in a chapter that does not exist.
        assertTrue(failure(pack(edit = points { edit(1) { put("id", getJSONObject(0).getString("id")); put("sourceId", getJSONObject(0).getString("sourceId")) } })).contains("ungültig"))
        assertTrue(failure(pack(edit = points { edit(0) { put("x", 2000) } })).contains("ungültig"))
        assertTrue(failure(pack(edit = { f ->
            f["story/missions.json"] = JSONArray(String(f.getValue("story/missions.json"))).edit(0) { put("chapterId", "kapitel-99") }.toString().toByteArray()
        })).contains("ungültig"))
        // Translations that do not match their manifest.
        assertTrue(failure(pack(edit = { f ->
            f["translations/de.json"] = String(f.getValue("translations/de.json")).replace("Banküberfälle", "Bankraub").toByteArray()
        })).contains("ungültig"))
    }

    @Test fun installRollbackAndStartRules() {
        val root = tmp.newFolder()
        val store = PackStore(root, bundled, app)
        assertNull(store.selected())
        val v2 = store.stage(pack(2))
        assertNull("Prüfen allein installiert nichts", store.active())
        store.install(v2.info, "Download")
        assertEquals(2, store.selected()!!.info.version)
        store.install(store.stage(pack(3)).info, "Lokaler Import")
        assertEquals(3, store.selected()!!.info.version)
        assertEquals("Lokaler Import", store.active()!!.origin)
        assertEquals(2, store.previous()!!.info.version)
        assertEquals(2, File(root, "packs").list()!!.size)
        // Restart: a new store over the same directory keeps the installed pack (no reset to bundled data).
        val restarted = PackStore(root, bundled, app).apply { cleanup() }
        assertEquals(3, restarted.selected()!!.info.version)
        restarted.restorePrevious()
        assertEquals(2, restarted.selected()!!.info.version)
        assertEquals(3, restarted.previous()!!.info.version)
        restarted.useBundled()
        assertNull(restarted.selected())
        assertEquals(2, restarted.previous()!!.info.version)
        restarted.restorePrevious()
        assertEquals(2, restarted.selected()!!.info.version)
        // A newer APK with older bundled data keeps the download; newer bundled data wins over an older download.
        val bundled5 = PackInfo(JSONObject(bundled.json.toString()).put("packVersion", 5))
        assertNull(PackStore(root, bundled5, app).selected())
        assertEquals(2, PackStore(root, bundled5, app).active()!!.info.version)
        // A pack that needs another data schema is never selected.
        val newerApp = PackStore(root, bundled, app)
        assertEquals(2, newerApp.selected()!!.info.version)
        val dir = newerApp.active()!!.dir
        File(dir, "pack.json").writeText(JSONObject(File(dir, "pack.json").readText()).put("dataSchema", 2).toString())
        assertNull(newerApp.selected())
    }

    @Test fun interruptedInstallLeavesOldState() {
        val root = tmp.newFolder()
        val store = PackStore(root, bundled, app)
        store.install(store.stage(pack(2)).info, "Download")
        // Crash after extraction / after moving into packs/ but before state.json was replaced / during download.
        store.stage(pack(3))
        File(root, "packs/pack-3-1").mkdirs()
        File(root, "download.zip.part").writeText("halb")
        File(root, "state.tmp").writeText("{kaputt")
        val restarted = PackStore(root, bundled, app).apply { cleanup() }
        assertEquals(2, restarted.selected()!!.info.version)
        assertFalse(File(root, "staging").exists())
        assertFalse(File(root, "packs/pack-3-1").exists())
        assertFalse(File(root, "download.zip.part").exists())
        // Unreadable state: falls back to the bundled data instead of failing.
        File(root, "state.json").writeText("{kaputt")
        assertNull(PackStore(root, bundled, app).selected())
    }

    @Test fun downloadChecksSizeChecksumAndCancel() = runBlocking {
        val content = "paket".repeat(50_000).toByteArray()
        val sha = sha256(content)
        val target = File(tmp.root, "download.zip")
        fun fail(input: InputStream, size: Long = content.size.toLong(), sum: String = sha) =
            assertThrows(PackError::class.java) { runBlocking { save(input, size, sum, target) } }.message!!
        assertTrue(fail(ByteArrayInputStream(content.copyOf(1000))).contains("unvollständig"))
        assertTrue(fail(ByteArrayInputStream(content), size = 1000).contains("größer"))
        assertTrue(fail(ByteArrayInputStream(content), sum = "0".repeat(64)).contains("Prüfsumme"))
        assertFalse(target.exists())
        assertFalse(File(target.path + ".part").exists())
        val slow = object : InputStream() {
            var n = 0
            override fun read() = if (n++ < content.size) content[n - 1].toInt() else -1
            override fun read(b: ByteArray, off: Int, len: Int): Int { Thread.sleep(20); return super.read(b, off, minOf(len, 100)) }
        }
        val job = launch(Dispatchers.IO) { save(slow, content.size.toLong(), sha, target) }
        delay(200)
        job.cancelAndJoin()
        assertFalse(target.exists())
        assertFalse(File(target.path + ".part").exists())
        save(ByteArrayInputStream(content), content.size.toLong(), sha, target)
        assertArrayEquals(content, target.readBytes())
        assertTrue(networkMessage(java.net.UnknownHostException("raw.githubusercontent.com")).contains("Keine Internetverbindung"))
        assertTrue(networkMessage(java.net.SocketTimeoutException()).contains("Zeitüberschreitung"))
        assertThrows(PackError::class.java) { runBlocking { download("http://raw.githubusercontent.com/a", 1, sha, target) } }
        assertThrows(PackError::class.java) { fetchIndex("https://example.com/latest.json") }
        Unit
    }

    @Test fun updateKeepsPersonalDataAndShowsChanges() = runBlocking(Dispatchers.IO) {
        val context = RuntimeEnvironment.getApplication()
        val game = Room.inMemoryDatabaseBuilder(context, GameDb::class.java).build()
        val users = Room.inMemoryDatabaseBuilder(context, UserDb::class.java).build()
        val players = users.players()
        val read = { p: String -> String(bytes(p)) }
        val before = game.load(Starter(read))
        players.create(Profile(1, "Test", 100.0, 200.0, spoilers = true))
        val point = before.first { it.id.startsWith("open-map:") && it.x != null }
        players.save(Progress(1, "shipmind:ch1-prologue", Status.Erledigt))
        players.save(Mark(1, point.id, favorite = true, owned = true))
        players.save(Pin(profile = 1, name = "Eigener", x = 1.0, y = 2.0, created = 1, updated = 1))
        players.visit(1, point.id, 5)
        val mine = players.dump()
        // New pack: one point renamed, one new translation text in the translations file.
        val store = PackStore(tmp.newFolder(), bundled, app)
        val staged = store.stage(pack(2, edit = { f ->
            val list = JSONArray(String(f.getValue("open-map/points-01.json")))
            for (i in 0 until list.length()) if (list.getJSONObject(i).getString("id") == point.id)
                list.getJSONObject(i).put("name", "Geänderter Name").remove("nameDe")
            f["open-map/points-01.json"] = list.toString().toByteArray()
        }))
        val changes = packChanges(before, staged.rows)
        assertEquals(listOf("Fundorte: 1 geändert"), changes)
        assertFalse("Vorschau nennt keine Titel", changes.any { "Geänderter" in it })
        store.install(staged.info, "Download")
        val dir = store.selected()!!.dir
        val after = game.load(Starter { File(dir, it).readText() })
        assertEquals("Geänderter Name", after.first { it.id == point.id }.title)
        assertEquals(before.size, after.size)
        val kept = players.dump()
        assertEquals(mine.profiles, kept.profiles)
        assertEquals(mine.progress, kept.progress)
        assertEquals(mine.marks, kept.marks)
        assertEquals(mine.pins, kept.pins)
        assertEquals(mine.visits, kept.visits)
        // Backup made after the update restores into the bundled data version and vice versa.
        val backup = parseBackup(exportBackup(kept, 1, "0.6 (7)", Starter { File(dir, it).readText() }.version, 0))
        assertEquals(0, backup.unknown(after.mapTo(HashSet()) { it.id }))
        assertEquals(mine.pins, backup.data.pins)
        assertTrue(assertThrows(IllegalArgumentException::class.java) { parseBackup(String(pack().readBytes(), Charsets.ISO_8859_1)) }
            .message!!.contains("Spieldatenpaket"))
        // Rollback to the bundled data reloads the old title; personal data still unchanged.
        store.useBundled()
        assertNull(store.selected())
        assertEquals(point.title, game.load(Starter(read)).first { it.id == point.id }.title)
        assertEquals(mine.marks, players.dump().marks)
        game.close()
        users.close()
    }
}

/** Entry name → bytes of a ZIP file, for tests that rebuild archives by hand. */
private class ZipBytes(file: File) {
    private val map = java.util.zip.ZipFile(file).use { z -> z.entries().toList().associate { it.name to z.getInputStream(it).readBytes() } }
    operator fun get(name: String) = map[name]
}
