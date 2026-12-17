package at.mgta

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.selection.toggleable

fun Entry.optional() = chapter != null && JSONObject(payload).getBoolean("optional")

fun orderedMissions(rows: List<Entry>): List<Entry> {
    val chapters = rows.filter { it.category == "Kapitel" }
        .associate { it.id to JSONObject(it.payload).getInt("number") }
    return rows.filter { it.chapter != null }
        .sortedWith(compareBy({ chapters.getValue(it.chapter!!) }, { JSONObject(it.payload).getInt("order") }))
}

fun summary(list: List<Entry>, progress: Map<String, Status>): String {
    val (side, main) = list.partition { it.optional() }
    fun count(rows: List<Entry>) = "${rows.count { progress[it.id] == Status.Erledigt }}/${rows.size}"
    return "Haupt ${count(main)}" + if (side.isEmpty()) "" else "   ·   Neben ${count(side)}"
}

@Composable
fun ColumnScope.Story(rows: List<Entry>, play: Play,
          spoilers: Boolean, change: (Boolean) -> Unit, open: (Entry) -> Unit,
          transfer: (String, Set<String>) -> Unit) {
    val missions = play.missions
    val progress = play.progress
    var wizard by rememberSaveable { mutableStateOf(false) }
    val main = remember(missions) { missions.filterNot { it.optional() } }
    val active = activeMain(missions, progress)
    if (wizard && spoilers) {
        Takeover(main, progress, { wizard = false }) { current, previous ->
            transfer(current, previous)
            wizard = false
        }
        return
    }
    val chapters = remember(rows) { rows.filter { it.category == "Kapitel" } }
    var expanded by rememberSaveable {
        mutableStateOf(listOfNotNull(chapters.firstOrNull()?.id, active.firstOrNull()?.chapter))
    }
    LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
        item { Sunset("Story") }
        item { SpoilerSwitch(spoilers, change) }
        item { ProgressBlock(play) }
        if (!spoilers) {
            item { Caption("Für Missionstitel und Spielstandübernahme die Story freigeben.") }
            return@LazyColumn
        }
        if (active.isEmpty()) item { Caption("Keine aktive Hauptmission") }
        items(active, key = { "active-" + it.id }) { m -> Hero { Tile(m.title, "▶ Aktuelle Hauptmission", Group.Main, true) { open(m) } } }
        item {
            Button(onClick = { wizard = true }) { Text("Spielstand übernehmen") }
        }
        chapters.forEachIndexed { index, chapter ->
            val list = missions.filter { it.chapter == chapter.id }
            val shown = chapter.id in expanded
            item(key = chapter.id) {
                val done = list.count { progress[it.id] == Status.Erledigt }
                val complete = list.isNotEmpty() && done == list.size
                val current = list.any { progress[it.id] == Status.Aktiv }
                val tint = when {
                    complete -> Tone.Done.color
                    current -> accent
                    else -> Group.Main.tint
                }
                Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    color = if (shown || current) raised else panel, onClick = {
                        expanded = if (shown) expanded - chapter.id else expanded + chapter.id
                    }) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), gap) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1} · ${chapter.title}", Modifier.weight(1f), color = Group.Main.tint,
                                fontWeight = FontWeight.Bold)
                            if (complete || current) Text(if (complete) "✓  " else "▶  ", color = tint)
                            Text(if (shown) "▴" else "▾", color = ink)
                        }
                        Caption(summary(list, progress))
                        when {
                            complete -> Text("Kapitel abgeschlossen", color = Tone.Done.color, style = MaterialTheme.typography.labelMedium)
                            storyComplete(list, progress) -> Text("Hauptmissionen erledigt · Nebenmissionen offen",
                                color = Group.Main.tint, style = MaterialTheme.typography.labelMedium)
                        }
                        ProgressTrack(done, list.size, tint)
                    }
                }
            }
            if (shown) for ((optional, section) in list.groupBy { it.optional() }.toSortedMap()) {
                item { Heading(if (optional) "Nebenmissionen" else "Hauptmissionen") }
                items(section, key = { it.id }) { m ->
                    val group = if (m.optional()) Group.Side else Group.Main
                    val status = progress[m.id] ?: Status.Offen
                    val done = status == Status.Erledigt
                    val activeRow = status == Status.Aktiv
                    val availability = play.graph.availability(m.id, progress)
                    val label = when {
                        done -> "✓ Erledigt"
                        activeRow -> "▶ Aktiv"
                        else -> "${availability.mark} $status"
                    }
                    val tint = if (done) Tone.Done.color else if (activeRow) accent else muted
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .background(tint.copy(alpha = if (done || activeRow) .12f else 0f))
                        .clickable { open(m) }.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = gap) {
                        Text(JSONObject(m.payload).getInt("order").toString(), Modifier.widthIn(min = 24.dp), color = muted)
                        Badge(group)
                        Text(m.title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text(label, Modifier.widthIn(max = 94.dp), color = tint, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

fun gaps(main: List<Entry>, target: Entry, progress: Map<String, Status>) =
    main.takeWhile { it.id != target.id }.filter { progress[it.id] != Status.Erledigt }

@Composable
fun ColumnScope.Takeover(main: List<Entry>, progress: Map<String, Status>, cancel: () -> Unit,
             fixed: Entry? = null, state: Status = Status.Aktiv,
             confirm: (String, Set<String>) -> Unit) {
    var current by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by rememberSaveable { mutableStateOf(listOf<String>()) }
    val target = fixed ?: main.find { it.id == current }
    fun back() {
        if (fixed != null || target == null) cancel() else current = null
    }
    BackHandler { back() }
    TextButton(onClick = ::back) { Text(if (fixed != null || target == null) "Abbrechen" else "‹ Andere Mission") }
    if (target == null) {
        Text("Aktuelle Hauptmission wählen", fontWeight = FontWeight.Bold)
        LazyColumn(verticalArrangement = gap) {
            itemsIndexed(main, key = { _, m -> m.id }) { index, m ->
                Tile(m.title, "${index + 1} · ${progress[m.id] ?: Status.Offen}", Group.Main) {
                    selected = emptyList()
                    current = m.id
                }
            }
        }
        return
    }
    val earlier = gaps(main, target, progress)
    val priorChapters = earlier.filter { it.chapter != target.chapter }.map { it.id }
    val chapters = main.map { it.chapter }.distinct()
    key(target.id) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = gap) {
            item {
                Heading("${target.title} → $state")
                if (progress[target.id] == Status.Erledigt && state == Status.Aktiv)
                    Text("Diese Mission wird erneut aktiv und zählt dann nicht mehr als erledigt.", color = rose)
                if (earlier.isNotEmpty()) Heading("Frühere Missionen offen")
                Caption("Bisher ${progress[target.id] ?: Status.Offen}. Die Quellenreihenfolge belegt keine Voraussetzungen. Nur markierte Hauptmissionen werden erledigt. Unklare Zweige auslassen.")
                for (m in main.filter { it != target && progress[it.id] == Status.Aktiv && (state == Status.Aktiv || it.id in selected) }) {
                    Text("${m.title} → " + if (m.id in selected) "Erledigt" else "Offen", color = rose)
                }
                Caption("Bereits erledigte Vorgänger und alle Nebenmissionen bleiben unverändert.")
            }
            if (earlier.isNotEmpty()) item {
                Column {
                    TextButton(onClick = { selected = earlier.map { it.id } }) {
                        Text("Alle vorherigen Hauptmissionen auswählen")
                    }
                    if (priorChapters.isNotEmpty()) TextButton(onClick = {
                        selected = (selected + priorChapters).distinct()
                    }) { Text("Alle früheren Kapitel auswählen") }
                    TextButton(onClick = { selected = emptyList() }) { Text("Auswahl aufheben") }
                    Caption("${selected.size} von ${earlier.size} ausgewählt")
                }
            }
            val sections = earlier.groupBy { it.chapter }
            for ((chapter, group) in sections) {
                val ids = group.map { it.id }
                val all = selected.containsAll(ids)
                val label = if (chapter == target.chapter) "Frühere im aktuellen Kapitel"
                    else "Kapitel ${chapters.indexOf(chapter) + 1}"
                item {
                    Row(Modifier.fillMaxWidth().toggleable(all) {
                        selected = if (it) (selected + ids).distinct() else selected - ids.toSet()
                    }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(all, null)
                        Heading("$label · ${ids.count { it in selected }}/${ids.size}")
                    }
                }
            }
            for ((chapter, group) in sections) {
                if (sections.size > 1) item { Heading("Kapitel ${chapters.indexOf(chapter) + 1}") }
                items(group, key = { it.id }) { m ->
                    val checked = m.id in selected
                    Row(Modifier.fillMaxWidth().toggleable(checked) {
                        selected = if (it) selected + m.id else selected - m.id
                    }.padding(start = 16.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, null)
                        Text(m.title, Modifier.padding(start = 10.dp))
                    }
                }
            }
        }
        Button(onClick = { confirm(target.id, selected.toSet()) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (state == Status.Aktiv) "Bestätigen · ${selected.size} abschließen"
                else "Bestätigen · ${selected.size + 1} abschließen")
        }
    }
}
