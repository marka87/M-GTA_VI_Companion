package at.mgta

import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class GuideTest {
    private fun read(path: String) = File("../data", path).readText()
    private val rows by lazy { Starter(::read).parse() }
    private val missions by lazy { orderedMissions(rows) }
    private fun payload(id: String) = JSONObject(rows.first { it.id == id }.payload)

    @Test fun missionIdsAndMatchCounts() {
        val original = JSONArray(read("story/missions.json")).objects().map { it.getString("id") }
        assertEquals(original.toSet(), missions.map { it.id }.toSet())
        val matches = missions.flatMap { m -> JSONObject(m.payload).optJSONArray("matches")?.objects().orEmpty() }
        fun count(prefix: String, status: String) = matches.count { it.getString("id").startsWith(prefix) && it.getString("status") == status }
        assertEquals(86, count("atlas:", "exact"))
        assertEquals(2, count("atlas:", "uncertain"))
        assertEquals(58, count("databank:", "exact"))
        assertEquals(0, count("databank:", "uncertain"))
        assertEquals(88, missions.count { m -> JSONObject(m.payload).optJSONArray("matches")?.objects().orEmpty().any { it.getString("status") == "exact" } })
        val index = DiscoverIndex(rows)
        assertNull(index.counterparts["databank:missions:clonin-keys-makin-gs"])
        assertEquals("shipmind:ch3-car-service", index.counterparts.getValue("atlas:missions:car-services").first.id)
        // Exactly matched duplicates leave search, uncertain and unmatched ones stay separate.
        val story = index.find("", true, null, null)
        assertEquals(2, story.count { it.id.startsWith("atlas:missions:") })
        assertEquals(1, story.count { it.id.startsWith("databank:") })
        assertEquals(1, index.find("Gone Fishing", true, null, null).size)
        assertTrue(index.find("Gone Fishing", false, null, null).isEmpty())
        assertTrue(index.find("Clonin", false, null, null).isEmpty())
        assertTrue(payload("shipmind:ch3-car-service").strings("conflicts").any { "Car Services" in it })
    }

    @Test fun mappingNeverFollowsListPosition() {
        val map = JSONObject(read("story/mission-map.json"))
        val good = Starter(::read)
        // Point Gear Up at the Atlas row in the same list position of another mission.
        val matches = map.getJSONArray("matches")
        val gear = matches.objects().indexOfFirst { it.getString("id") == "atlas:missions:gear-up" }
        val scratch = matches.objects().indexOfFirst { it.getString("id") == "atlas:missions:just-a-scratch" }
        matches.getJSONObject(gear).put("id", "atlas:missions:just-a-scratch")
        matches.getJSONObject(scratch).put("id", "atlas:missions:gear-up")
        val plain = good.parse().map { e ->
            if (e.chapter == null) e else e.copy(payload = JSONObject(e.payload).apply {
                listOf("matches", "requires", "unlocks", "locations", "conflicts").forEach { remove(it) }
            }.toString())
        }
        assertThrows(IllegalArgumentException::class.java) { linkMissions(plain, map, good.notes) }
        val wrongCount = JSONObject(read("story/mission-map.json"))
        wrongCount.getJSONObject("summary").getJSONObject("atlas").put("exact", 87)
        assertThrows(IllegalArgumentException::class.java) { linkMissions(plain, wrongCount, good.notes) }
        val wrongKind = JSONObject(read("guide/notes.json"))
        wrongKind.getJSONObject("completion").getJSONArray("links").getJSONObject(0).put("kind", "flamingo")
        assertThrows(IllegalArgumentException::class.java) {
            linkMissions(plain, JSONObject(read("story/mission-map.json")), wrongKind)
        }
    }

    @Test fun documentedDependenciesAndAvailability() {
        val graph = StoryGraph(missions)
        assertEquals(14, graph.requires.values.sumOf { it.size })
        assertTrue(graph.cyclic.isEmpty())
        val pipework = "shipmind:ch1-pipework"
        val before = graph.requires.getValue(pipework)
        assertEquals(4, before.size)
        assertEquals(Availability.Gesperrt, graph.availability(pipework, emptyMap()))
        assertEquals(Availability.Teilweise, graph.availability(pipework, mapOf(before[0] to Status.Erledigt)))
        assertEquals(Availability.Verfügbar, graph.availability(pipework, before.associateWith { Status.Erledigt }))
        // No documented prerequisite: unknown even if every earlier mission in the list is done.
        val done = missions.associate { it.id to Status.Erledigt }
        assertEquals(Availability.Unbekannt, graph.availability("shipmind:ch1-prologue", done))
        assertEquals(Availability.Unbekannt, graph.availability("shipmind:ch4-sunset", done))
        assertEquals(listOf("shipmind:ch1-gone-fishing"), graph.requires["shipmind:ch1-gear-up"])
        assertEquals(listOf("open-map:L1018"), payload(pipework).strings("locations"))
    }

    @Test fun cyclesAndDisputesStayUnknown() {
        fun mission(id: String, vararg requires: String) = Entry(id, id, "Missionen", "c", null, null, null, id,
            JSONObject().put("optional", false).put("requires", JSONArray(requires.toList())).toString())
        val graph = StoryGraph(listOf(mission("a", "b"), mission("b", "a"), mission("c", "a"), mission("d")))
        assertEquals(setOf("a", "b"), graph.cyclic)
        val all = mapOf("a" to Status.Erledigt, "b" to Status.Erledigt)
        assertEquals(Availability.Unbekannt, graph.availability("a", all))
        assertEquals(Availability.Verfügbar, graph.availability("c", all))
        assertEquals(Availability.Unbekannt, graph.availability("d", all))

        val base = Starter(::read)
        val plain = base.parse().map { e ->
            if (e.chapter == null) e else e.copy(payload = JSONObject(e.payload).apply {
                listOf("matches", "requires", "unlocks", "locations", "conflicts").forEach { remove(it) }
            }.toString())
        }
        val map = JSONObject(read("story/mission-map.json"))
        map.getJSONArray("relations").objects().first { it.getString("to") == "shipmind:ch1-island-dreams" }.put("status", "disputed")
        val linked = orderedMissions(linkMissions(plain, map, base.notes))
        val island = linked.first { it.id == "shipmind:ch1-island-dreams" }
        assertTrue(island.links("requires").isEmpty())
        assertEquals(listOf("shipmind:ch1-hey-arnold"), island.links("disputed"))
        assertEquals(Availability.Unbekannt, StoryGraph(linked).availability(island.id, emptyMap()))
    }

    @Test fun cheatsCompletionAndNormalization() {
        val cheats = rows.filter { it.id.startsWith("atlas:cheats:") }
        assertEquals(61, cheats.size)
        assertEquals(19, cheats.count { JSONObject(it.payload).has("sequence") })
        assertEquals("↑ → ↓ ← ↑ ← ↓ →", arrows(payload("atlas:cheats:money-250000").getString("sequence")))
        val completion = rows.filter { it.id.startsWith("atlas:completion:") }
        assertEquals(100, completion.sumOf { JSONObject(it.payload).getInt("weightPercent") })
        assertEquals(6, rows.count { JSONObject(it.payload).optJSONArray("objectives") != null })
        assertEquals("here kitty kitty", "Here, Kitty Kitty".norm())
        assertEquals("girls trip", "Girls’ Trip".norm())
        assertEquals("photo shoot", "Photo/Shoot".norm())
        assertEquals("drequan", "Dre’Quan".norm())
        val main = missions.filterNot { it.optional() }
        assertFalse(storyComplete(missions, main.dropLast(1).associate { it.id to Status.Erledigt }))
        assertTrue(storyComplete(missions, main.associate { it.id to Status.Erledigt }))
        val progress = mapOf(main[0].id to Status.Aktiv, main[1].id to Status.Erledigt, missions.first { it.optional() }.id to Status.Aktiv)
        assertEquals(listOf(main[0]), activeMain(missions, progress))
    }
}
