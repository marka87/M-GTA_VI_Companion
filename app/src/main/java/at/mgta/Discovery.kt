package at.mgta

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import kotlin.math.hypot

val ownable = setOf(Group.Car, Group.Weapon, Group.Estate)

fun Entry.atlas() = id.startsWith("atlas:")
fun Entry.hidden() = id.startsWith("shipmind:") || id.startsWith("atlas:missions:") || id.startsWith("databank:") ||
    id.startsWith("atlas:cheats:") || id.startsWith("atlas:completion:")

fun Entry.distance(player: Profile): Double? {
    if (x == null || y == null || player.x == null || player.y == null) return null
    return hypot(x - player.x, y - player.y)
}

class DiscoverIndex(rows: List<Entry>) {
    private val all = rows.filter { it.alias == null && it.category != "Kategorien" }
    private val byId = all.associateBy { it.id }
    /** Atlas or Databank mission id → Shipmind mission and match status. */
    val counterparts = buildMap {
        for (mission in all) if (mission.chapter != null) JSONObject(mission.payload).optJSONArray("matches")?.objects()
            ?.forEach { put(it.getString("id"), mission to it.getString("status")) }
    }
    /** Searchable rows; exactly matched duplicates of Story missions are merged into the Shipmind mission. */
    val entries = all.filterNot { counterparts[it.id]?.second == "exact" }
    private val groups = mutableMapOf<String, Group>()
    val options = mutableMapOf<String, List<Acquisition>>()
    val prices = mutableMapOf<String, Double>()
    private val types = mutableMapOf<String, String>()
    private val places = mutableMapOf<String, List<Entry>>()
    private val models = mutableMapOf<String, MutableList<Entry>>()

    init {
        for (row in entries) {
            val data = JSONObject(row.payload)
            val group = if (row.x != null) groupFor(data.getString("kind")) else row.group()
            groups[row.id] = group
            val methods = acquisitions(row, data)
            options[row.id] = methods
            methods.mapNotNull { it.price }.minOrNull()?.let { prices[row.id] = it }
            types[row.id] = when {
                row.x == null -> data.value("type")?.fieldLabel() ?: row.category
                group in ownable -> data.value("typeDe") ?: data.value("type") ?: row.category
                else -> row.category
            }
            data.optJSONArray("locationIds")?.let { ids ->
                val linked = List(ids.length()) { byId.getValue(ids.getString(it)) }.distinct()
                places[row.id] = linked
                linked.forEach { models.getOrPut(it.id) { mutableListOf() }.add(row) }
            }
        }
    }

    fun entry(id: String) = byId[id]
    fun group(row: Entry) = groups[row.id] ?: row.group()
    fun places(row: Entry) = places[row.id].orEmpty()
    fun models(row: Entry) = models[row.id].orEmpty()
    fun section(row: Entry) = when {
        row.x != null -> "Fundorte"
        row.atlas() -> "Atlas · " + row.category.removePrefix("Atlas-")
        else -> row.category
    }
    fun subtype(row: Entry) = (if (row.x != null) "Fundorte · " else "Katalog · ") + types.getValue(row.id)

    fun find(query: String, spoilers: Boolean, group: Group?, type: String?): List<Entry> {
        val words = query.lowercase().trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return entries.filter { row ->
            (spoilers || !row.hidden()) &&
                (group == null || group(row) == group && !row.hidden()) &&
                (type == null || subtype(row) == type) &&
                words.all { it in row.search || it in group(row).label.lowercase() || it in types.getValue(row.id).lowercase() }
        }
    }
}

@Composable
fun ResultTile(row: Entry, player: Profile, mark: Mark?, open: (Entry) -> Unit, options: List<Acquisition>? = null) {
    val data = remember(row) { JSONObject(row.payload) }
    val subtitle = listOfNotNull(
        options?.map { it.method.label }?.distinct()?.joinToString(" / "),
        row.category.takeUnless { it == row.title },
        data.value("area") ?: data.value("region"),
        data.value("typeDe") ?: data.value("type")?.fieldLabel(),
        row.distance(player)?.let { "Abstand %.2f (relativ)".format(it) },
        if (mark?.favorite == true) "★" else null, if (mark?.found == true) "✓ Gefunden" else null,
        if (mark?.owned == true) "✓ Besitz" else null, if (mark?.completed == true) "✓ Erledigt" else null)
    Tile(row.title, subtitle.joinToString(" · "), row.group(),
        done = mark?.let { it.found || it.owned || it.completed } == true) { open(row) }
}

@Composable
fun Discovery(maps: MapPackages, progress: Map<String, Status>, index: DiscoverIndex, query: String, edit: (String) -> Unit, spoilers: Boolean,
              change: (Boolean) -> Unit, player: Profile, marks: Map<String, Mark>,
              open: (Entry) -> Unit, mapFilter: (Set<String>?) -> Unit) {
    var group by rememberSaveable { mutableStateOf<Group?>(null) }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var sort by rememberSaveable { mutableStateOf("A–Z") }
    var pending by rememberSaveable { mutableStateOf(false) }
    fun back() {
        when {
            query.isNotBlank() -> edit("")
            type != null -> type = null
            else -> group = null
        }
        pending = false
    }
    BackHandler(group != null || query.isNotBlank()) { back() }
    var placesOnly by rememberSaveable { mutableStateOf(false) }
    val root = group == null && query.isBlank()
    val results = remember(index, group, type, query, spoilers, placesOnly) {
        val matches = index.find(query, spoilers, group, type)
        if (placesOnly) matches.filter { it.x != null } else matches
    }
    val choices = remember(results) { if (group == null) emptyMap() else results.groupBy(index::subtype).toSortedMap() }
    val browsing = query.isBlank() && type == null && choices.size > 1
    val relevant = group in acquisitionGroups || group == null && !root
    val filter = if (relevant) maps.view.filters["discover"]?.takeUnless { it == AcquisitionFilter() } else null
    val modes = remember(results, player) {
        buildList {
            add("A–Z")
            add("Z–A")
            if (player.x != null && results.any { it.x != null }) add("Nähe")
            if (results.any { it.id in index.prices }) addAll(listOf("Preis ↑", "Preis ↓"))
            add("Fortschritt")
        }
    }
    val selectedSort = sort.takeIf { it in modes } ?: modes.first()
    val visible = remember(results, pending, marks, player, selectedSort, root, browsing, filter, progress) {
        if (root) return@remember results
        val list = results.filter {
            if (filter != null && !filter.matches(index.options.getValue(it.id), marks[it.id], progress)) return@filter false
            if (!pending) return@filter true
            val state = marks[it.id]
            state == null || !(state.found || state.owned || state.completed)
        }
        when (selectedSort) {
            "Nähe" -> list.sortedBy { it.distance(player) ?: Double.MAX_VALUE }
            "Fortschritt" -> list.sortedByDescending { marks[it.id]?.run { owned || completed || found } == true }
            "Preis ↓" -> list.sortedByDescending { index.prices[it.id] ?: Double.NEGATIVE_INFINITY }
            "Preis ↑" -> list.sortedBy { index.prices[it.id] ?: Double.MAX_VALUE }
            "Z–A" -> list.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title })
            else -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
        }
    }
    LaunchedEffect(visible, root, filter, marks, progress) {
        mapFilter(if (root) null else visible.flatMap { if (it.x != null) listOf(it) else index.places(it) }
            .filter { filter == null || filter.matches(index.options.getValue(it.id), marks[it.id], progress) }
            .mapTo(mutableSetOf()) { it.id })
    }
    if (root) Sunset("Entdecken")
    if (group != null && placesOnly) TextButton(onClick = { placesOnly = false; type = null }) { Text("Nur Fundorte ×") }
    OutlinedTextField(query, { edit(it); group = null; type = null; pending = false }, Modifier.fillMaxWidth(),
        singleLine = true, placeholder = { Text("Name, Typ oder Gebiet") }, shape = RoundedCornerShape(16.dp),
        trailingIcon = { if (query.isNotEmpty()) TextButton(onClick = { edit("") }) { Text("Leeren") } })
    key(group, type, query, spoilers, pending, selectedSort) {
        LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
            if (group == null) item {
                FlowRow(horizontalArrangement = gap) {
                    FilterChip(placesOnly, { placesOnly = !placesOnly }, { Text("Nur Fundorte") })
                    SpoilerSwitch(spoilers, change)
                }
            }
            if (root) {
                val counts = results.filterNot { it.hidden() }.groupingBy(index::group).eachCount()
                item {
                    val places = results.filter { it.x != null }
                    Meter("Fundorte gefunden", places.count { marks[it.id]?.found == true }, places.size)
                    Heading("Kategorien")
                    Categories(Group.entries.filter { it in counts }.map { g ->
                        CardLink(g.label, counts[g].toString(), g) { group = g }
                    })
                }
                item { Caption(if (placesOnly) "Nur Fundorte" else "Einträge inklusive einzelner Fundorte") }
                return@LazyColumn
            }
            item { TextButton(onClick = ::back) { Text("‹ " + (type ?: group?.label ?: "Alle Kategorien")) } }
            if (relevant) item { AcquisitionControls(maps, "discover") }
            if (browsing) {
                if (visible.isEmpty()) item { Caption("Keine passenden Einträge.") }
                visible.groupBy(index::subtype).toSortedMap().forEach { (name, list) ->
                    item { Tile(name, "${list.size} Einträge", group) { type = name } }
                }
                return@LazyColumn
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), gap, Alignment.CenterVertically) {
                    Caption("${visible.size} Treffer")
                    FilterChip(pending, { pending = !pending }, { Text("Nur offen") })
                    modes.forEach { mode ->
                        FilterChip(selectedSort == mode, { sort = mode }, { Text(mode) })
                    }
                }
            }
            visible.groupBy(index::section).forEach { (section, rows) ->
                item { Heading("$section · ${rows.size}") }
                items(rows, key = { it.id }) { row -> ResultTile(row, player, marks[row.id], open,
                    index.options[row.id]?.takeIf { index.group(row) in acquisitionGroups && !row.hidden() }) }
            }
        }
    }
}
