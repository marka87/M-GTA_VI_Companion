package at.mgta

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

private val atlasGroups = mapOf(
    "vehicles" to "Fahrzeuge", "weapons" to "Waffen",
    "properties" to "Immobilien und Garagen", "interiors" to "Dienstleistungen",
    "collectibles" to "Sammelobjekte", "completion" to "Spielziele",
    "missions" to "Atlas-Missionen", "cheats" to "Atlas-Cheats"
)

fun sha256(content: String) = MessageDigest.getInstance("SHA-256")
    .digest(content.replace("\r\n", "\n").toByteArray()).joinToString("") { "%02x".format(it) }

fun atlasEntries(manifest: JSONObject, content: String, entries: List<Entry>): List<Entry> {
    require(sha256(content) == manifest.getString("sha256"))
    val points = entries.filter { it.x != null && it.alias == null }.associateBy { it.id }
    val ids = mutableSetOf<String>()
    val counts = mutableMapOf<String, Int>()
    val result = JSONArray(content).objects().map { row ->
        val id = row.getString("id")
        val dataset = id.split(':')[1]
        val group = atlasGroups.getValue(dataset)
        val title = row.getString("name")
        require(id.startsWith("atlas:") && ids.add(id) && title.isNotBlank())
        require(row.getJSONArray("sources").length() > 0)
        row.optJSONArray("locationIds")?.let { links ->
            for (i in 0 until links.length()) {
                val point = JSONObject(points.getValue(links.getString(i)).payload)
                require(point.getString("name") == title)
                require(point.getString("kind") == when (dataset) {
                    "vehicles" -> "vehicle"
                    "weapons" -> "weapon"
                    "properties" -> "safehouse"
                    else -> error("Unzulässige Zuordnung")
                })
            }
        }
        counts[dataset] = counts.getOrDefault(dataset, 0) + 1
        val search = listOfNotNull(title, id, group, row.value("type"), row.value("location"),
            row.value("manufacturer")).joinToString(" ").lowercase()
        Entry(id, title, group, null, null, null, null, search, row.toString())
    }
    val files = manifest.getJSONObject("files")
    require(atlasGroups.keys.all { counts[it] == files.getJSONObject(it).getInt("rows") })
    return result
}
