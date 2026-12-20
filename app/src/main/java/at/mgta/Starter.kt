package at.mgta

import org.json.JSONArray
import org.json.JSONObject

fun JSONObject.value(key: String) = if (isNull(key)) null else get(key).toString()
fun JSONArray.objects() = List(length()) { getJSONObject(it) }

class Starter(private val read: (String) -> String) {
    private fun manifest(path: String, source: String) =
        JSONObject(read("$path/manifest.json")).apply {
            require(getInt("schemaVersion") == 1 && getString("sourceId") == source)
            require(getString("upstreamCommit").matches(Regex("[a-f0-9]{40}")))
        }

    val map = manifest("open-map", "open-map")
    val story = manifest("story", "shipmind")
    val atlas = JSONObject(read("atlas/manifest.json"))
    val databank = JSONObject(read("databank/manifest.json")).apply {
        require(getInt("schemaVersion") == 1 && getString("sourceId") == "databank")
    }
    private val missionMap = read("story/mission-map.json")
    val notes = JSONObject(read("guide/notes.json")).apply { require(getInt("schemaVersion") == 1) }
    private val german = read("translations/de.json")
    val translationManifest = JSONObject(read("translations/manifest.json")).apply {
        require(getInt("schemaVersion") == 1 && getString("sha256") == sha256(german)) { "Übersetzungen passen nicht zum Manifest" }
    }
    val translations = Translations(JSONObject(german).apply { require(getInt("schemaVersion") == 1 && getString("language") == "de") })
    /** Installed game data: changes whenever any file of the pack changes (pack.json lists all file checksums). */
    val version = listOf(map, story).joinToString("/") { it.getString("upstreamCommit") } + "/" +
        listOf(atlas.getString("sha256"), databank.getString("sha256"), sha256(missionMap),
            translationManifest.getString("sha256"), sha256(read("pack.json")).take(16)).joinToString("/")

    private fun rows(path: String) = JSONArray(read(path)).objects()

    fun parse(): List<Entry> {
        val entries = mutableListOf<Entry>()
        val ids = mutableSetOf<String>()
        fun add(row: JSONObject, id: String, group: String, title: String, chapter: String? = null) {
            require(ids.add(id) && title.isNotBlank()) { "Ungültiger Eintrag $id" }
            val search = listOfNotNull(title, group, id, row.value("name"), row.value("type"),
                row.value("typeDe"), row.value("area"), row.value("region")).joinToString(" ").lowercase()
            entries += Entry(id, title, group, chapter, row.value("sameAs"),
                row.value("x")?.toDouble(), row.value("y")?.toDouble(), search, row.toString())
        }

        require(map.getJSONObject("coordinateSystem").getString("id") == "open-map-1024")
        require(map.getString("categoriesFile") == "data/open-map/categories.json")
        val categories = rows("open-map/categories.json").associate { row ->
            val kind = row.getString("id")
            val label = row.value("nameDe") ?: row.getString("name")
            add(row, "open-map:category:$kind", "Kategorien", label)
            kind to label
        }
        require(categories.size == 55)
        val files = map.getJSONArray("files").objects()
        require(files.size == 14)
        val counts = mutableMapOf<String, Int>()
        files.forEachIndexed { index, file ->
            val path = "open-map/points-${(index + 1).toString().padStart(2, '0')}.json"
            require(file.getString("path") == "data/$path")
            val points = rows(path)
            require(points.size == file.getInt("count"))
            for (p in points) {
                val kind = p.getString("kind")
                counts[kind] = counts.getOrDefault(kind, 0) + 1
                val id = p.getString("id")
                require(id == "open-map:" + p.getString("sourceId") && id.length > 9)
                require(p.getString("sourceFile") in setOf("locations.json", "places.json"))
                require(p.getDouble("x") in 0.0..1024.0 && p.getDouble("y") in 0.0..1024.0)
                add(p, id, categories.getValue(kind), p.value("nameDe") ?: p.getString("name"))
            }
        }
        require(counts.values.sum() == map.getInt("total"))
        val expected = map.getJSONObject("countsByKind")
        require(expected.length() == counts.size && counts.all { expected.getInt(it.key) == it.value })
        val canonical = entries.filter { it.x != null && it.alias == null }.map { it.id }.toSet()
        require(entries.all { it.alias == null || it.alias in canonical })

        val chapters = rows("story/chapters.json")
        require(chapters.size == story.getInt("chapters"))
        require(chapters.map { it.getInt("number") }.distinct().size == chapters.size)
        val chapterIds = chapters.map { "shipmind:chapter:" + it.getString("id") }.toSet()
        for (c in chapters) {
            add(c, "shipmind:chapter:" + c.getString("id"), "Kapitel", c.getString("title"))
        }
        val missions = rows("story/missions.json")
        require(missions.count { it.getBoolean("optional") } == story.getInt("optionalMissions"))
        require(missions.count { !it.getBoolean("optional") } == story.getInt("mandatoryMissions"))
        val orders = mutableSetOf<Pair<String, Int>>()
        for (m in missions) {
            val chapter = "shipmind:chapter:" + m.getString("chapterId")
            val order = m.optInt("order", -1)
            require(order > 0 && orders.add(chapter to order)) { "Fehlende oder ungültige Missionsreihenfolge" }
            require(chapter in chapterIds && m.getString("id") == "shipmind:" + m.getString("sourceId"))
            add(m, m.getString("id"), "Missionen", m.getString("title"), chapter)
        }
        fun extras(file: String, key: String, group: String, title: String) {
            val rows = JSONObject(read("story/$file.json")).getJSONArray(key).objects()
            require(rows.size == story.getInt(key))
            for (r in rows) add(r, "shipmind:$file:" + r.getString("id"), group, r.getString(title))
        }
        extras("completion", "requirements", "Spielziele", "title")
        extras("cheats", "cheats", "Cheats", "name")
        val all = entries + atlasEntries(atlas, read("atlas/catalog.json"), entries) +
            databankEntries(databank, read("databank/missions.json"))
        val translated = translations.apply(linkMissions(all, JSONObject(missionMap), notes))
        require(translated.map { it.id }.toSet().size == translated.size && translated.all { it.category.isNotBlank() })
        val missionIds = missions.map { it.getString("id") }.toSet()
        for (row in translated) if ("\"acquisitions\"" in row.payload) {
            val payload = JSONObject(row.payload)
            payload.getJSONArray("acquisitions")
            require(acquisitions(row, payload).all { missionIds.containsAll(it.missions) }) {
                "Unbekannte Missionsreferenz bei ${row.id}"
            }
        }
        return translated
    }
}
