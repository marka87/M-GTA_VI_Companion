package at.mgta

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class StarterTest {
    private fun read(path: String) = File("../data", path).readText()

    @Test fun rejectMissionWithoutOrder() {
        assertThrows(IllegalArgumentException::class.java) {
            Starter { path ->
                if (path == "story/missions.json") read(path).replaceFirst("\"order\": 1,", "")
                else read(path)
            }.parse()
        }
    }

    @Test fun bundledSnapshot() {
        val start = System.nanoTime()
        val rows = Starter(::read).parse()
        val parsed = System.nanoTime()
        val index = DiscoverIndex(rows)
        val indexed = System.nanoTime()
        val player = Profile(1, "Test", 512.0, 512.0)
        val points = index.entries.filter { it.x != null }
        val search = List(11) { kotlin.system.measureNanoTime {
            assertTrue(index.find("auto", true, null, null).isNotEmpty())
        } }.sorted()
        val nearby = List(11) { kotlin.system.measureNanoTime {
            assertTrue(rankNearby(points, index::group, emptyList(), player, emptyMap(), NearbyFilter()).isNotEmpty())
        } }.sorted()
        println("JVM ms parse=${(parsed-start)/1e6} index=${(indexed-parsed)/1e6} search=${search[5]/1e6} nearby=${nearby[5]/1e6}")
        assertTrue(rows.all { it.category.isNotBlank() })
        assertEquals(91, rows.count { it.chapter != null && !it.optional() })
        assertEquals(11364, rows.size)
        assertEquals(rows.size, rows.distinctBy { it.id }.size)
        assertEquals(10322, rows.count { it.x != null && it.alias == null })
        assertEquals(93, rows.count { it.chapter != null })
        val atlas = rows.filter { it.id.startsWith("atlas:") }
        assertEquals(801, atlas.size)
        assertEquals(88, atlas.count { it.category == "Atlas-Missionen" && it.chapter == null })
        assertEquals(332, atlas.sumOf { org.json.JSONObject(it.payload).optJSONArray("locationIds")?.length() ?: 0 })
        assertThrows(IllegalArgumentException::class.java) {
            atlasEntries(Starter(::read).atlas, "[]", rows)
        }
        assertEquals(17, rows.count { "reportedSafeCodes" in it.payload })
    }

    @Test fun rejectInvalidData() {
        for ((key, replacement) in listOf(
            "501.5" to "1025", "\"sameAs\":\"open-map:fence-007\"" to "\"sameAs\":\"open-map:missing\"",
            "points-02" to "points-01", "\"schemaVersion\": 1" to "\"schemaVersion\": 2",
            "haircut-001" to "clothing-001"
        )) {
            assertThrows(IllegalArgumentException::class.java) {
                Starter { read(it).replace(key, replacement) }.parse()
            }
        }
    }
}
