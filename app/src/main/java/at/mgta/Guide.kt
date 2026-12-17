package at.mgta

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer

/** Same normalization as tools/match_missions.py: ASCII, lower case, no punctuation. */
fun String.norm() = Normalizer.normalize(this, Normalizer.Form.NFKD).replace(Regex("[^\\x00-\\x7F]"), "")
    .lowercase().replace("&", " and ").replace("'", "").replace(Regex("[^a-z0-9 ]"), " ")
    .split(' ').filter { it.isNotEmpty() }.joinToString(" ")

fun JSONObject.add(key: String, value: Any) {
    (optJSONArray(key) ?: JSONArray().also { put(key, it) }).put(value)
}

fun JSONObject.strings(key: String) = optJSONArray(key)?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()
fun Entry.links(key: String) = JSONObject(payload).strings(key)

fun databankEntries(manifest: JSONObject, content: String): List<Entry> {
    require(sha256(content) == manifest.getString("sha256"))
    val ids = mutableSetOf<String>()
    return JSONArray(content).objects().map { row ->
        val id = row.getString("id")
        val title = row.getString("name")
        require(id.startsWith("databank:missions:") && ids.add(id) && title.isNotBlank())
        require(row.getString("sourceUrl").startsWith("https://"))
        Entry(id, title, "Databank-Missionen", null, null, null, null,
            listOf(title, id, "Databank-Missionen").joinToString(" ").lowercase(), row.toString())
    }.also { require(it.size == manifest.getInt("rows")) }
}

/** Validates story/mission-map.json against the parsed data and stores links in the Shipmind mission payloads. */
fun linkMissions(entries: List<Entry>, map: JSONObject, notes: JSONObject): List<Entry> {
    require(map.getInt("schemaVersion") == 1)
    val byId = entries.associateBy { it.id }
    val missions = entries.filter { it.chapter != null }.associateBy { it.id }
    val number = entries.filter { it.category == "Kapitel" }.associate { it.id to JSONObject(it.payload).getInt("number") }
    val extra = missions.keys.associateWith { JSONObject() }
    val seen = mutableSetOf<String>()
    val exact = mutableSetOf<String>()
    val counts = mutableMapOf<String, Int>()
    for (m in map.getJSONArray("matches").objects()) {
        val mission = missions.getValue(m.getString("mission"))
        val source = m.getString("source")
        val other = byId.getValue(m.getString("id"))
        val status = m.getString("status")
        require(seen.add(other.id) && other.id.startsWith("$source:missions:") && status in setOf("exact", "uncertain"))
        val chapter = JSONObject(other.payload).optInt("chapterNumber", 0)
        require(chapter == 0 || chapter == number[mission.chapter])
        if (status == "exact") {
            // Exact means identical normalized names; list positions never count.
            require(mission.title.norm() == other.title.norm())
            exact += other.id
        } else require(chapter != 0 && mission.title.norm() != other.title.norm())
        counts["$source/$status"] = counts.getOrDefault("$source/$status", 0) + 1
        extra.getValue(mission.id).add("matches", JSONObject().put("id", other.id).put("status", status))
    }
    val summary = map.getJSONObject("summary")
    for (source in listOf("atlas", "databank")) for (status in listOf("exact", "uncertain"))
        require(summary.getJSONObject(source).getInt(status) == counts.getOrDefault("$source/$status", 0))
    for (r in map.getJSONArray("relations").objects()) {
        val from = missions.getValue(r.getString("from")).id
        val to = missions.getValue(r.getString("to")).id
        require(r.getString("type") == "unlocks" && from != to)
        require(r.strings("sources").isNotEmpty() && r.strings("sources").all { it in exact })
        when (r.getString("status")) {
            "documented" -> {
                extra.getValue(from).add("unlocks", to)
                extra.getValue(to).add("requires", from)
            }
            "disputed" -> {
                extra.getValue(from).add("disputed", to)
                extra.getValue(to).add("disputed", from)
            }
            else -> error("Unbekannter Beziehungsstatus")
        }
    }
    for (l in map.getJSONArray("locations").objects()) {
        val point = byId.getValue(l.getString("location"))
        require(point.x != null && point.alias == null && l.strings("sources").all { it in exact })
        extra.getValue(missions.getValue(l.getString("mission")).id).add("locations", point.id)
    }
    for (c in map.getJSONArray("conflicts").objects()) {
        for (id in c.strings("ids")) extra[id]?.add("conflicts", c.getString("detail"))
    }
    // Completion links are only valid while the linked category has exactly the documented total.
    for (link in notes.getJSONObject("completion").getJSONArray("links").objects()) {
        val total = JSONObject(byId.getValue(link.getString("completion")).payload).getInt("targetTotal")
        val kind = link.getString("kind")
        require(entries.count { it.x != null && it.alias == null && JSONObject(it.payload).getString("kind") == kind } == total)
    }
    return entries.map { e ->
        val add = extra[e.id] ?: return@map e
        val data = JSONObject(e.payload)
        add.keys().forEach { data.put(it, add.get(it)) }
        e.copy(payload = data.toString())
    }
}

enum class Availability(val label: String, val mark: String) {
    Verfügbar("Voraussetzungen erfüllt", "◇"),
    Teilweise("Voraussetzungen teilweise erfüllt", "◐"),
    Gesperrt("Noch gesperrt", "⊘"),
    Unbekannt("Verfügbarkeit unbekannt", "?")
}

/** Documented prerequisites only. Missions without documented prerequisites or inside a cycle stay unknown. */
class StoryGraph(missions: List<Entry>) {
    val requires = missions.associate { it.id to it.links("requires") }
    val unlocks = missions.associate { it.id to it.links("unlocks") }
    val cyclic: Set<String> = buildSet {
        val state = mutableMapOf<String, Int>()
        fun visit(node: String, path: List<String>) {
            state[node] = 1
            for (next in requires[node].orEmpty()) when (state[next]) {
                1 -> addAll(path.subList(path.indexOf(next), path.size))
                null -> visit(next, path + next)
            }
            state[node] = 2
        }
        for (node in requires.keys) if (node !in state) visit(node, listOf(node))
    }

    fun availability(id: String, progress: Map<String, Status>): Availability {
        val needed = requires[id].orEmpty()
        if (needed.isEmpty() || id in cyclic) return Availability.Unbekannt
        return when (needed.count { progress[it] == Status.Erledigt }) {
            needed.size -> Availability.Verfügbar
            0 -> Availability.Gesperrt
            else -> Availability.Teilweise
        }
    }
}

fun storyComplete(missions: List<Entry>, progress: Map<String, Status>) =
    missions.filterNot { it.optional() }.let { main -> main.isNotEmpty() && main.all { progress[it.id] == Status.Erledigt } }

fun activeMain(missions: List<Entry>, progress: Map<String, Status>) =
    missions.filter { !it.optional() && progress[it.id] == Status.Aktiv }

private val directions = mapOf("Up" to "↑", "Down" to "↓", "Left" to "←", "Right" to "→")
private val directionWords = mapOf("Up" to "hoch", "Down" to "runter", "Left" to "links", "Right" to "rechts")
fun arrows(sequence: String) = sequence.split(' ').joinToString(" ") { directions.getValue(it) }
fun spoken(sequence: String) = sequence.split(' ').joinToString(", ") { directionWords.getValue(it) }
