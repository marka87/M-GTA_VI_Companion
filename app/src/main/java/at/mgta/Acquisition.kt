package at.mgta

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import org.json.JSONObject

enum class Method(val label: String) {
    PURCHASE("$ Kaufbar"), FIND("◎ Fund / Spawn"), FREE_FIND("◎ Kostenlos finden"),
    MISSION_REWARD("🏆 Missionsbelohnung"), STORY_UNLOCK("🔓 Story"),
    CHALLENGE_REWARD("🏆 Herausforderung"), OTHER("◇ Sonstige"), UNKNOWN("ⓘ Unbekannt")
}

data class Acquisition(
    val method: Method, val source: String, val quality: String?, val price: Double? = null,
    val currency: String? = null, val place: String? = null, val description: String? = null,
    val missions: Set<String> = emptySet(), val condition: String? = null,
    val availability: Availability = Availability.Unbekannt, val variant: String? = null
) {
    fun state(progress: Map<String, Status>): Availability {
        if (missions.isEmpty()) return availability
        return when (missions.count { progress[it] == Status.Erledigt }) {
            missions.size -> Availability.Verfügbar
            0 -> Availability.Gesperrt
            else -> Availability.Teilweise
        }
    }

    fun details(spoilers: Boolean) = if (!spoilers) null else
        listOfNotNull(place, description, condition).distinct().joinToString(" · ").ifBlank { null }
}

val acquisitionGroups = ownable + setOf(Group.Collect, Group.Cash, Group.Secret)

fun acquisitions(row: Entry, data: JSONObject): List<Acquisition> {
    val quality = data.value("confidence") ?: data.value("sourceConfidence")
    val price = (data.value("price") ?: data.value("reportedPrice"))?.toDoubleOrNull()
    data.optJSONArray("acquisitions")?.objects()?.takeIf { it.isNotEmpty() }?.let { rows ->
        return rows.map { option ->
            val ids = option.optJSONArray("missions")
            val method = Method.valueOf(option.getString("method"))
            Acquisition(method, option.getString("source").also { require(it.isNotBlank()) },
                option.value("quality") ?: quality,
                option.value("price")?.toDouble()?.also { require(it.isFinite() && it >= 0 && method == Method.PURCHASE) },
                option.value("currency"), option.value("place"), option.value("description"),
                if (ids == null) emptySet() else List(ids.length()) { ids.getString(it) }.toSet(),
                option.value("condition"), option.value("availability")?.let(Availability::valueOf) ?: Availability.Unbekannt)
        }
    }
    val translated = data.de("acquisition")?.lines()
    val options = data.value("acquisition")?.lines().orEmpty().mapIndexedNotNull { i, line ->
        val method = when (line.substringBefore(" · ")) {
            "Kauf" -> Method.PURCHASE
            "Fund" -> Method.FIND
            "Diebstahl", "Belohnung", "Mission" -> Method.OTHER
            else -> return@mapIndexedNotNull null
        }
        val purchase = method == Method.PURCHASE
        Acquisition(method, row.id, quality, price.takeIf { purchase },
            "$".takeIf { purchase && '$' in line }, "Ammu-Nation".takeIf { "Ammu-Nation" in line },
            translated?.getOrNull(i) ?: line,
            condition = when {
                "Ultimate Edition" in line -> "Ultimate Edition"
                "pre-order pack" in line -> "Vorbestellerpaket"
                "GTA+ membership" in line -> "GTA+"
                else -> null
            }, variant = line.substringBefore(" · ").takeIf { method == Method.OTHER })
    }
    if (options.isNotEmpty()) return options.distinct()
    val method = when {
        price != null && price > 0 && (row.id.startsWith("atlas:properties:") ||
            data.optString("kind") == "safehouse" && data.optString("type") == "Garage") -> Method.PURCHASE
        data.optString("type") == "Weapon pickup" || data.optString("type") == "Vehicle spawn" -> Method.FIND
        else -> Method.UNKNOWN
    }
    return listOf(Acquisition(method, row.id, quality, price.takeIf { method == Method.PURCHASE },
        place = row.title.takeIf { row.x != null }))
}

enum class Personal(val label: String) {
    Missing("Noch nicht erhalten"), Found("Gefunden"), Owned("Im Besitz"), Favorite("★ Favoriten"), Done("Erledigt")
}

data class AcquisitionFilter(val methods: Set<Method> = emptySet(), val state: Availability? = null,
                             val personal: Personal? = null) {
    fun matches(options: List<Acquisition>, mark: Mark?, progress: Map<String, Status>): Boolean {
        val accepted = when (personal) {
            Personal.Missing -> mark?.found != true && mark?.owned != true && mark?.completed != true
            Personal.Found -> mark?.found == true
            Personal.Owned -> mark?.owned == true
            Personal.Favorite -> mark?.favorite == true
            Personal.Done -> mark?.completed == true
            null -> true
        }
        return accepted && options.any {
            (methods.isEmpty() || it.method in methods) && (state == null || it.state(progress) == state)
        }
    }

    fun json() = JSONObject().put("methods", org.json.JSONArray(methods.map { it.name }))
        .put("state", state?.name).put("personal", personal?.name)

    companion object {
        fun parse(o: JSONObject): AcquisitionFilter {
            val a = o.getJSONArray("methods")
            return AcquisitionFilter(List(a.length()) { Method.valueOf(a.getString(it)) }.toSet(),
                o.value("state")?.let(Availability::valueOf), o.value("personal")?.let(Personal::valueOf))
        }
    }
}

@Composable
fun AcquisitionControls(maps: MapPackages, key: String, changed: () -> Unit = {}) {
    val f = maps.view.filters[key] ?: AcquisitionFilter()
    fun save(next: AcquisitionFilter) {
        maps.saveView(maps.view.copy(filters = maps.view.filters + (key to next)))
        changed()
    }
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column {
        TextButton({ expanded = !expanded }) {
            Text("Erwerb & Status" + (if (f != AcquisitionFilter()) " · aktiv" else "") + if (expanded) " ▴" else " ▾")
        }
        if (expanded) {
            Row(Modifier.horizontalScroll(rememberScrollState()), gap) {
                FilterChip(f.methods.isEmpty(), { save(f.copy(methods = emptySet())) }, { Text("Alle Arten") })
                Method.entries.forEach { m ->
                    val active = m in f.methods
                    FilterChip(active, { save(f.copy(methods = if (active) f.methods - m else f.methods + m)) }, { Text(m.label) })
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), gap) {
                FilterChip(f.state == null, { save(f.copy(state = null)) }, { Text("Alle Verfügbarkeiten") })
                Availability.entries.forEach { s ->
                    FilterChip(f.state == s, { save(f.copy(state = s)) }, { Text(s.label) })
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), gap) {
                FilterChip(f.personal == null, { save(f.copy(personal = null)) }, { Text("Alle Status") })
                Personal.entries.forEach { p ->
                    FilterChip(f.personal == p, { save(f.copy(personal = p)) }, { Text(p.label) })
                }
            }
            TextButton({ save(AcquisitionFilter()) }) { Text("Zurücksetzen") }
        }
    }
}
