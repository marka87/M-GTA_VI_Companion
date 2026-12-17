package at.mgta

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

/** Sub views reachable from Home and Mein Spiel. */
enum class View(val label: String) {
    Nearby("In meiner Nähe"), History("Zuletzt angesehen"), Pins("Eigene Marker"),
    Cheats("Cheats"), Completion("100 % Spielfortschritt")
}

/** Personal counters; each content type is counted on its own, never summed up. */
fun collectionCounts(index: DiscoverIndex, marks: Map<String, Mark>, spoilers: Boolean): List<Pair<String, String>> {
    val marked = marks.values.filter { it.favorite || it.found || it.owned || it.completed }
        .mapNotNull { m -> index.entry(m.content)?.let { it to m } }
        .filter { (e, _) -> spoilers || !e.hidden() }
    val points = marked.filter { it.first.x != null }
    val collect = points.filter { index.group(it.first) == Group.Collect }
    val collectTotal = index.entries.count { it.x != null && index.group(it) == Group.Collect }
    fun owned(g: Group) = marked.count { (e, m) -> m.owned && index.group(e) == g }
    return listOf(
        "Sammelobjekte gefunden" to "${collect.count { it.second.found }}/$collectTotal",
        "Weitere Fundorte gefunden" to points.count { (e, m) -> m.found && index.group(e) != Group.Collect }.toString(),
        "Fahrzeuge im Besitz" to owned(Group.Car).toString(),
        "Waffen im Besitz" to owned(Group.Weapon).toString(),
        "Immobilien im Besitz" to owned(Group.Estate).toString(),
        "Aktivitäten abgeschlossen" to marked.count { (e, m) -> m.completed && index.group(e) == Group.Activity }.toString(),
        "Favoriten" to marked.count { it.second.favorite }.toString()
    )
}

@Composable
fun Home(lib: Library, profiles: List<Profile>, player: Profile, play: Play, index: DiscoverIndex, marks: Map<String, Mark>,
         pins: List<Pin>, visits: List<Visit>, spoilers: Boolean, spoil: (Boolean) -> Unit, open: (Entry) -> Unit,
         locate: (Entry) -> Unit, go: (Page) -> Unit, collection: (String) -> Unit, show: (View) -> Unit, editPin: (Pin) -> Unit) {
    val missions = play.missions
    val progress = play.progress
    val (side, main) = remember(missions) { missions.partition { it.optional() } }
    val active = activeMain(missions, progress)
    LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 12.dp)) {
        item(key = "head") {
            Sunset("Home")
            Column {
                var menu by remember { mutableStateOf(false) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(player.name, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (profiles.size > 1) Box {
                        TextButton(onClick = { menu = true }) { Text("Profil wechseln") }
                        DropdownMenu(menu, { menu = false }) {
                            for (p in profiles) DropdownMenuItem({ Text(if (p == player) "✓ ${p.name}" else p.name) },
                                onClick = { menu = false; lib.select(p.id) })
                        }
                    }
                }
                if (spoilers) active.firstOrNull()?.chapter?.let(index::entry)?.let {
                    Caption("Kapitel ${JSONObject(it.payload).getInt("number")} · ${it.title}")
                }
                ProgressBlock(play)
            }
        }
        item(key = "mission") {
            Hero {
                Heading("Aktuelle Mission")
                when {
                    !spoilers -> {
                        Caption("Missionstitel sind durch den Spoilerschutz verborgen.")
                        TextButton(onClick = { spoil(true) }) { Text("Story & Spoiler anzeigen") }
                    }
                    active.isEmpty() -> {
                        Caption("Keine aktive Hauptmission")
                        OutlinedButton(onClick = { go(Page.Story) }) { Text("Mission auswählen") }
                    }
                    else -> for (m in active) {
                        Tile(m.title, "▶ Aktuelle Hauptmission · " + missionLine(m.id, play), Group.Main, true) { open(m) }
                        val places = m.links("locations").mapNotNull(index::entry)
                        Row(horizontalArrangement = gap) {
                            if (hasHelp(m, index)) OutlinedButton(onClick = { open(m) }) { Text("Missionshilfe") }
                            places.firstOrNull()?.let { place -> OutlinedButton(onClick = { locate(place) }) { Text("Auf Karte") } }
                        }
                    }
                }
                if (spoilers) for (m in side.filter { progress[it.id] == Status.Aktiv }) {
                    Tile(m.title, "▶ Aktive Nebenmission", Group.Side, true) { open(m) }
                }
            }
        }
        item(key = "near") {
            Section(View.Nearby.label) {
                if (player.x == null) {
                    Caption("Position manuell auf der Karte setzen.")
                    OutlinedButton(onClick = { go(Page.Map) }) { Text("Position setzen") }
                } else {
                    val spots = rememberNearby(index, pins, player, marks, NearbyFilter())
                    if (spots == null) Caption("Wird berechnet …")
                    else {
                        var category by remember { mutableStateOf<Group?>(null) }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = gap) {
                            FilterChip(category == null, { category = null }, { Text("Alle") })
                            nearbyGroups.forEach { g ->
                                FilterChip(category == g, { category = g }, { Text(g.label) }, leadingIcon = { Badge(g) })
                            }
                        }
                        val list = spots.filter { category == null || it.group == category }.take(3)
                        if (list.isEmpty()) Caption("Keine offenen Einträge.")
                        list.forEach { spot ->
                            Tile(spot.title, closeness(spot.distance).label + if (spot.pin != null) " · ◆ Eigener Marker"
                                else " · " + spot.availability.mark, spot.group) {
                                spot.entry?.let(open) ?: spot.pin?.let(editPin)
                            }
                        }
                        Row {
                            TextButton(onClick = {
                                lib.nearby = category?.let { NearbyFilter(groups = setOf(it), pins = false) } ?: NearbyFilter()
                                show(View.Nearby)
                            }) { Text("Alle anzeigen ›") }
                            TextButton(onClick = { go(Page.Map) }) { Text("Position ändern") }
                        }
                    }
                }
            }
        }
        item(key = "collections") {
            Section("Meine Sammlungen") {
                val counts = remember(index, marks, spoilers) { collectionCounts(index, marks, spoilers) }
                Categories(counts.filter { (label, value) -> !label.startsWith("Aktivitäten") || value != "0" }.map { (label, value) ->
                    val group = collectionGroup(label)
                    CardLink(label, value, group) {
                        collection(when {
                            label.endsWith("im Besitz") -> "Besitz · ${group.label}"
                            label.startsWith("Sammelobjekte") -> "Sammelfortschritt · Fundorte"
                            group == Group.Activity -> "Abgeschlossene Aktivitäten"
                            else -> label
                        })
                    }
                } + CardLink(View.Pins.label, pins.size.toString(), Group.Activity) { show(View.Pins) })
            }
        }
        val recent = visits.mapNotNull { v -> index.entry(v.content) }.filter { spoilers || !it.hidden() }.take(3)
        if (recent.isNotEmpty()) item(key = "recent") {
            Section(View.History.label) {
                recent.forEach { Tile(it.title, index.section(it), index.group(it)) { open(it) } }
                TextButton(onClick = { show(View.History) }) { Text("Verlauf anzeigen ›") }
            }
        }
        if (spoilers) item(key = "completion") {
            val rows = remember(index) { index.entries.filter { it.id.startsWith("atlas:completion:") } }
            Section("Abschlusskriterien") {
                Meter(View.Completion.label, rows.count { completionDone(it, play, marks) }, rows.size)
                TextButton(onClick = { show(View.Completion) }) { Text("Kriterien ansehen") }
            }
        }
    }
}

fun hasHelp(mission: Entry, index: DiscoverIndex): Boolean {
    val data = JSONObject(mission.payload)
    if (data.strings("locations").isNotEmpty() || data.strings("unlocks").isNotEmpty()) return true
    return data.optJSONArray("matches")?.objects().orEmpty().filter { it.getString("status") == "exact" }
        .mapNotNull { index.entry(it.getString("id")) }.any { other ->
            val o = JSONObject(other.payload)
            o.has("objectives") || listOf("target", "location", "reward", "rewardContent").any(o::has)
        }
}

@Composable
fun HistoryView(index: DiscoverIndex, visits: List<Visit>, spoilers: Boolean, open: (Entry) -> Unit,
                forget: (String) -> Unit, clear: () -> Unit) {
    val rows = visits.mapNotNull { v -> index.entry(v.content) }
    val shown = rows.filter { spoilers || !it.hidden() }
    var confirm by remember { mutableStateOf(false) }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, containerColor = panel,
        title = { Text("Verlauf löschen?") }, text = { Text("Alle ${visits.size} Einträge dieses Profils werden entfernt.") },
        confirmButton = { TextButton(onClick = { clear(); confirm = false }) { Text("Löschen") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Abbrechen") } })
    LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Caption("Die letzten $HISTORY_LIMIT geöffneten Detailansichten dieses Profils, neueste zuerst.")
            if (rows.size > shown.size) Caption("${rows.size - shown.size} Einträge durch den Spoilerschutz verborgen.")
        }
        if (visits.isEmpty()) item { Caption("Noch nichts angesehen.") }
        items(shown, key = { it.id }) { row ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Tile(row.title, index.section(row), index.group(row)) { open(row) } }
                TextButton(onClick = { forget(row.id) }) { Text("Entfernen") }
            }
        }
        if (visits.isNotEmpty()) item { OutlinedButton(onClick = { confirm = true }) { Text("Verlauf löschen") } }
    }
}
