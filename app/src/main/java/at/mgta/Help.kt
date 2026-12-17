package at.mgta

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

/** Story state shared by Home, Story, details and Mein Spiel so every view counts the same progress. */
class Play(val missions: List<Entry>, val progress: Map<String, Status>, val graph: StoryGraph, val notes: JSONObject) {
    val storyDone = storyComplete(missions, progress)
}

fun Status.mark() = when (this) {
    Status.Aktiv -> "▶"
    Status.Erledigt -> "✓"
    Status.Offen -> "○"
    Status.Verfügbar -> "◇"
}

/** Status plus documented availability; availability is only added while the mission is still open. */
fun missionLine(id: String, play: Play): String {
    val status = play.progress[id] ?: Status.Offen
    val availability = play.graph.availability(id, play.progress)
    return "${status.mark()} $status" +
        if (status != Status.Aktiv && status != Status.Erledigt && availability != Availability.Unbekannt)
            " · ${availability.mark} ${availability.label}" else ""
}

@Composable
private fun MissionLinks(ids: List<String>, index: DiscoverIndex, play: Play, open: (Entry) -> Unit) {
    for (mission in ids.mapNotNull(index::entry)) {
        Tile(mission.title, missionLine(mission.id, play), mission.group(), play.progress[mission.id] == Status.Aktiv,
            play.progress[mission.id] == Status.Erledigt) { open(mission) }
    }
}

@Composable
private fun Bold(text: String) = Text(text, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))

@Composable
fun MissionGuide(item: Entry, index: DiscoverIndex, play: Play, open: (Entry) -> Unit, locate: (Entry) -> Unit) {
    val data = remember(item) { JSONObject(item.payload) }
    val matches = remember(item) { data.optJSONArray("matches")?.objects().orEmpty() }
    val exact = matches.filter { it.getString("status") == "exact" }.mapNotNull { index.entry(it.getString("id")) }
    val bank = exact.find { it.id.startsWith("databank:") }?.let { JSONObject(it.payload) }
    val atlas = exact.find { it.atlas() }?.let { JSONObject(it.payload) }
    fun fact(key: String) = bank?.value(key)

    Heading("Allgemein")
    item.chapter?.let(index::entry)?.let { Text("Kapitel ${JSONObject(it.payload).getInt("number")} · ${it.title}") }
    Text(if (item.optional()) "Nebenmission · optional" else "Hauptmission")
    fact("protagonists")?.let { Text("Spielbare Charaktere · $it") }
    fact("giver")?.let { Text("Auftraggeber · $it") }
    data.de("note")?.let { Field("Quellenhinweis", it) }
    if (fact("protagonists") != null || fact("giver") != null) Caption("Laut GTA 6 Databank nach GTA Wiki")

    Heading("⟵ Voraussetzungen")
    val availability = play.graph.availability(item.id, play.progress)
    Text("${availability.mark} ${availability.label}")
    val needed = play.graph.requires[item.id].orEmpty()
    when {
        item.id in play.graph.cyclic -> Caption("Zyklische Angaben in den Quellen. Keine automatische Berechnung.")
        needed.isEmpty() -> Caption("Keine belegten Voraussetzungen. Die Listenreihenfolge gilt nicht als Voraussetzung.")
        else -> {
            Caption(if (needed.size == 1) "Freigeschaltet durch diese Mission · GTA 6 Databank nach GTA Wiki"
                else "Freigeschaltet durch diese ${needed.size} Missionen · GTA 6 Databank nach GTA Wiki")
            MissionLinks(needed, index, play, open)
        }
    }
    val disputed = data.strings("disputed")
    if (disputed.isNotEmpty()) {
        Text("Widersprüchliche Angaben · ohne automatische Berechnung", color = rose)
        MissionLinks(disputed, index, play, open)
    }

    val target = bank?.de("target")
    val objectives = atlas?.optJSONArray("objectives")?.objects().orEmpty()
    val places = data.strings("locations").mapNotNull(index::entry)
    val rewards = listOf("reward" to "Belohnung", "rewardContent" to "Freigeschaltete Inhalte",
        "rewardAbilities" to "Fähigkeiten", "rewardAchievements" to "Erfolge")
        .mapNotNull { (key, label) -> bank?.de(key)?.let { label to it } }
    val unlocks = play.graph.unlocks[item.id].orEmpty()
    val levels = listOf(target != null, objectives.isNotEmpty() || fact("location") != null || places.isNotEmpty(),
        rewards.isNotEmpty() || unlocks.isNotEmpty())
    val names = listOf("Kleiner Hinweis", "Konkrete Hilfe", "Vollständige Hilfe")
    var level by rememberSaveable(item.id) { mutableIntStateOf(0) }
    Heading("Missionshilfe")
    if (levels.none { it }) {
        Caption("Für diese Mission liegen keine Hilfen vor.")
    } else {
        Caption("Stufe 0 · spoilerfrei: Allgemeines, Status und Voraussetzungen.")
        if (level >= 1 && levels[0]) {
            Bold("Stufe 1 · ${names[0]}")
            Field("Ziel", target!!)
            Caption("GTA 6 Databank nach GTA Wiki")
        }
        if (level >= 2 && levels[1]) {
            Bold("Stufe 2 · ${names[1]}")
            for ((optional, group) in objectives.groupBy { it.getBoolean("optional") }.toSortedMap()) {
                Text(if (optional) "Optionale Ziele" else "Hauptziele", fontWeight = FontWeight.SemiBold)
                group.forEach { Text("• " + it.de("text")) }
            }
            if (objectives.isNotEmpty()) Caption("GTA Atlas · Ziele aus Videoquellen, deutsche Übersetzung")
            bank?.de("location")?.let {
                Field("Orte", it)
                Caption("GTA 6 Databank nach GTA Wiki")
            }
            for (place in places) {
                Tile(place.title, "Möglicher Kartenpunkt nach Ortsname · unbestätigt", index.group(place)) { open(place) }
                TextButton(onClick = { locate(place) }) { Text("Auf Karte zeigen") }
            }
        }
        if (level >= 3 && levels[2]) {
            Bold("Stufe 3 · ${names[2]}")
            if (rewards.isNotEmpty()) {
                Text("Belohnungen", fontWeight = FontWeight.SemiBold)
                rewards.forEach { (label, value) -> Field(label, value) }
                Caption("GTA 6 Databank nach GTA Wiki. Fehlende Angaben bedeuten nicht, dass es keine Belohnung gibt.")
            }
            if (unlocks.isNotEmpty()) {
                Text("⟶ Schaltet frei", fontWeight = FontWeight.SemiBold)
                MissionLinks(unlocks, index, play, open)
            }
        }
        val next = (level + 1..3).firstOrNull { levels[it - 1] }
        if (next != null) OutlinedButton(onClick = { level = next }) { Text("Stufe $next öffnen · ${names[next - 1]} · Spoiler") }
        if (level > 0) TextButton(onClick = { level = 0 }) { Text("Hilfe verbergen") }
    }

    for (m in matches.filter { it.getString("status") == "uncertain" }) {
        index.entry(m.getString("id"))?.let { other ->
            Tile(other.title, "Mögliche Entsprechung · unsicher · ${other.category}", Group.Main) { open(other) }
        }
    }
    var sources by rememberSaveable(item.id) { mutableStateOf(false) }
    TextButton(onClick = { sources = !sources }) { Text(if (sources) "Quellenabgleich ausblenden" else "Quellenabgleich anzeigen") }
    if (sources) {
        exact.forEach { Caption("✓ Eindeutig zugeordnet · ${it.category} · ${it.id}") }
        data.strings("conflicts").forEach { Caption("Hinweis · $it") }
    }
}

/** Story mission that an Atlas or Databank entry belongs to, in both directions. */
@Composable
fun Counterpart(item: Entry, index: DiscoverIndex, open: (Entry) -> Unit) {
    val data = remember(item) { JSONObject(item.payload) }
    data.optInt("chapterNumber", 0).takeIf { it > 0 }?.let { Text("Kapitel $it") }
    data.value("giver")?.let { Text("Auftraggeber · $it") }
    val pair = index.counterparts[item.id]
    if (pair == null) Caption("Keiner Story-Mission zugeordnet. Wird getrennt geführt.")
    else Tile(pair.first.title, if (pair.second == "exact") "Zugeordnete Story-Mission"
        else "Mögliche Entsprechung · unsicher", Group.Main) { open(pair.first) }
}

/** Story gate (Shipmind and GTA Atlas) and the individual challenge (GTA Atlas after one guide) are separate. */
fun cheatState(item: Entry, play: Play, marks: Map<String, Mark>): Availability {
    val requires = JSONObject(item.payload).value("requires")
    return when {
        !play.storyDone -> Availability.Gesperrt
        requires == null || requires == "Complete the story" || marks[item.id]?.completed == true -> Availability.Verfügbar
        else -> Availability.Teilweise
    }
}

private val platforms = listOf("PlayStation" to "L1 + R1", "Xbox" to "LB + RB")

/** Reported D-pad sequence as symbols plus a readable text for screen readers. */
@Composable
fun Sequence(sequence: String) {
    var platform by rememberSaveable { mutableIntStateOf(0) }
    Row(horizontalArrangement = gap) {
        platforms.forEachIndexed { i, (name, _) -> FilterChip(platform == i, { platform = i }, { Text(name) }) }
    }
    Text("Handy öffnen, ${platforms[platform].second} halten, dann Steuerkreuz:")
    FlowRow(Modifier.clearAndSetSemantics { contentDescription = "Steuerkreuz: " + spoken(sequence) },
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        arrows(sequence).split(' ').forEach { arrow ->
            Surface(shape = RoundedCornerShape(8.dp), color = line) {
                Text(arrow, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
    Caption("Lesbar: " + spoken(sequence))
}

@Composable
fun CheatInfo(item: Entry, index: DiscoverIndex, play: Play, marks: Map<String, Mark>) {
    val data = remember(item) { JSONObject(item.payload) }
    var reveal by rememberSaveable(item.id) { mutableStateOf(false) }
    data.de("hint")?.let { Section("Wirkung") { Text(it) } }
    val requires = data.value("requires")
    val challenge = requires != null && requires != "Complete the story"
    val confirmed = marks[item.id]?.completed == true
    Section("Freischaltung") {
        if (play.storyDone) State("✓", "Story-Voraussetzung erfüllt", Tone.Done)
        else State("⊘", "Story-Voraussetzung offen · Hauptstory laut Spielstand nicht abgeschlossen", Tone.Warn)
        Caption("Cheat-Menü erst nach der Hauptstory laut Shipmind und GTA Atlas.")
        if (challenge) {
            Field("Herausforderung", data.de("requires")!!)
            if (confirmed) State("✓", "Freischaltung selbst bestätigt", Tone.Done)
            else State("?", "Herausforderung wird nicht erfasst · selbst bestätigen", Tone.Neutral)
            Caption("Laut GTA Atlas nach einem einzelnen Guide (GamesRadar).")
        }
    }
    val state = cheatState(item, play, marks)
    Section("Persönlicher Status") {
        State(state.mark, if (state == Availability.Gesperrt) "Noch gesperrt" else state.label, when (state) {
            Availability.Verfügbar -> Tone.Done
            Availability.Gesperrt -> Tone.Warn
            else -> Tone.Neutral
        })
    }
    Section("Eingabe") {
        val sequence = data.value("sequence")
        if (sequence == null) State("?", "Eingabe unbekannt · Eintrag unvollständig", Tone.Neutral)
        else {
            OutlinedButton(onClick = { reveal = !reveal }) {
                Text(if (reveal) "Eingabe verbergen" else "Gemeldete Eingabe anzeigen")
            }
            if (reveal) {
                Sequence(sequence)
                State("!", "Gemeldet von GamesRadar, übernommen von GTA Atlas, nicht unabhängig bestätigt.", Tone.Warn)
            }
        }
        Field("Plattform", "PlayStation 5 und Xbox Series X|S, gleiche Richtungen. Keine PC-Eingaben.")
    }
    index.entries.find { it.category == "Cheats" && it.title.norm() == item.title.norm() }?.let { other ->
        Section("Quellenabgleich") {
            Caption("Shipmind führt diesen Cheat ohne Eingabe, weil sich Launch-Guides widersprechen.")
            if (JSONObject(other.payload).value("unlock") == "story-complete" && challenge)
                State("!", "Quellenwiderspruch · Shipmind nennt den Story-Abschluss als Freischaltung.", Tone.Warn)
        }
    }
    Expandable("Hinweise und Auswirkungen", item.id + "notes") { CheatNotes(play.notes) }
}

@Composable
private fun CheatNotes(notes: JSONObject) {
    for (note in notes.getJSONArray("cheats").objects()) Field(note.getString("label"), note.getString("text"))
}

@Composable
fun CheatList(index: DiscoverIndex, play: Play, marks: Map<String, Mark>, open: (Entry) -> Unit) {
    val cheats = remember(index) {
        index.entries.filter { it.id.startsWith("atlas:cheats:") }
            .sortedWith(compareBy({ JSONObject(it.payload).optString("type") }, { it.title }))
    }
    val known = cheats.count { "\"sequence\"" in it.payload }
    val types = remember(cheats) { cheats.mapNotNull { JSONObject(it.payload).value("type") }.distinct() }
    var query by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf("Alle") }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = cheats.filter { c ->
        val data = JSONObject(c.payload)
        (query.isBlank() || query.lowercase() in c.search) && (type == null || data.value("type") == type) && when (mode) {
            "Mit Eingabe" -> data.has("sequence")
            "Ohne Eingabe" -> !data.has("sequence")
            "★ Favoriten" -> marks[c.id]?.favorite == true
            "Verfügbar" -> cheatState(c, play, marks) == Availability.Verfügbar
            else -> true
        }
    }
    LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Column(verticalArrangement = gap) {
                Text("${cheats.size} Cheats · $known mit gemeldeter Eingabe · ${cheats.size - known} unvollständig")
                if (play.storyDone) State("✓", "Hauptstory abgeschlossen · ${cheats.count { cheatState(it, play, marks) == Availability.Verfügbar }} freigeschaltet laut Quelle und eigener Bestätigung", Tone.Done)
                else State("⊘", "Hauptstory laut Spielstand nicht abgeschlossen · Cheats noch gesperrt", Tone.Warn)
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("Cheat suchen") }, shape = RoundedCornerShape(16.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = gap) {
                    for (m in listOf("Alle", "Mit Eingabe", "Ohne Eingabe", "★ Favoriten", "Verfügbar"))
                        FilterChip(mode == m, { mode = m }, { Text(m) })
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = gap) {
                    FilterChip(type == null, { type = null }, { Text("Alle Kategorien") })
                    for (t in types) FilterChip(type == t, { type = if (type == t) null else t }, { Text(t) })
                }
                Expandable("Allgemeine Hinweise zu Eingabe, Freischaltung und Quellen", "cheat-notes") { CheatNotes(play.notes) }
            }
        }
        if (shown.isEmpty()) item { Caption("Keine passenden Cheats.") }
        shown.groupBy { JSONObject(it.payload).value("type") ?: "Ohne Kategorie" }.forEach { (name, rows) ->
            item(key = "type-$name") { Heading("$name · ${rows.size}") }
            items(rows, key = { it.id }) { cheat ->
                val data = JSONObject(cheat.payload)
                val state = cheatState(cheat, play, marks)
                Tile(cheat.title, listOfNotNull(data.de("hint"),
                    if (data.has("sequence")) "Eingabe gemeldet" else "Eingabe unbekannt",
                    "${state.mark} " + if (state == Availability.Gesperrt) "gesperrt" else state.label,
                    if (marks[cheat.id]?.favorite == true) "★" else null).joinToString(" · "),
                    Group.Secret, done = state == Availability.Verfügbar) { open(cheat) }
            }
        }
    }
}

/** App counts for 100 % criteria whose map category has the documented total. */
class CompletionCounts(index: DiscoverIndex, notes: JSONObject) {
    val kinds = notes.getJSONObject("completion").getJSONArray("links").objects()
        .associate { it.getString("completion") to it.getString("kind") }
    private val points = index.entries.filter { it.x != null }
        .groupBy { JSONObject(it.payload).getString("kind") }.filterKeys { it in kinds.values }

    fun found(completion: String, marks: Map<String, Mark>) =
        kinds[completion]?.let { kind -> points[kind].orEmpty().count { marks[it.id]?.found == true } }
}

fun completionDone(item: Entry, play: Play, marks: Map<String, Mark>) =
    marks[item.id]?.completed == true || item.id == "atlas:completion:story-completion" && play.storyDone

/** Documented target: "X von Y" from the structured fields, otherwise the translated source text. */
fun completionTarget(data: JSONObject): String {
    val count = data.optInt("targetCount", 0)
    val total = data.optInt("targetTotal", 0)
    return when {
        count > 0 && total > 0 -> "$count von $total" + if (count == total) " · alle" else ""
        else -> data.de("hint") ?: "nicht angegeben"
    }
}

private val completionGroups = listOf("Story and Tasks", "Exploration and Activities", "Discoveries")

/** Separate rows: documented target, app progress (found map points or story), and the own confirmation. */
@Composable
private fun CompletionProgress(item: Entry, play: Play, counts: CompletionCounts, marks: Map<String, Mark>) {
    val data = JSONObject(item.payload)
    Field("Ziel laut Quelle", completionTarget(data))
    if (item.id == "atlas:completion:story-completion") {
        val main = play.missions.filterNot { it.optional() }
        Meter("Hauptmissionen erledigt", main.count { play.progress[it.id] == Status.Erledigt }, main.size)
    }
    counts.found(item.id, marks)?.let { Meter("Fundorte in der App als gefunden markiert", it, data.getInt("targetTotal"), Tone.Neutral) }
    if (completionDone(item, play, marks)) State("✓", if (item.id == "atlas:completion:story-completion")
        "Erfüllt laut Story-Fortschritt" else "Erfüllt (bestätigt)", Tone.Done)
    else State("○", "Nicht bestätigt", Tone.Neutral)
}

@Composable
fun CompletionInfo(item: Entry, index: DiscoverIndex, play: Play, marks: Map<String, Mark>) {
    val counts = remember(index) { CompletionCounts(index, play.notes) }
    val data = remember(item) { JSONObject(item.payload) }
    Section("Fortschritt") { CompletionProgress(item, play, counts, marks) }
    if (item.id in counts.kinds) Caption("Ein als gefunden markierter Fundort gilt nicht als abgeschlossene Aktivität. Das Kriterium wird erst durch die eigene Bestätigung erfüllt.")
    Expandable("Gewichtung und Quellenangabe", item.id) {
        Field("Gewicht laut Quelle", "${data.getInt("weightPercent")} %")
        Field("Quellentext", data.value("hint") ?: "–")
        if (data.optBoolean("requiresAll")) Caption("Laut Quelle sind alle Einträge erforderlich.")
        if (item.id in counts.kinds) Caption(play.notes.getJSONObject("completion").getString("linkRule"))
    }
}

@Composable
fun CompletionList(index: DiscoverIndex, play: Play, marks: Map<String, Mark>, open: (Entry) -> Unit) {
    val counts = remember(index) { CompletionCounts(index, play.notes) }
    val rows = remember(index) {
        index.entries.filter { it.id.startsWith("atlas:completion:") }.sortedBy { JSONObject(it.payload).getInt("order") }
    }
    val confirmed = rows.count { completionDone(it, play, marks) }
    LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Column(verticalArrangement = gap) {
                Text("Erfüllte 100-%-Kriterien · $confirmed von ${rows.size}", fontWeight = FontWeight.Bold)
                Caption("Kein Gesamtprozentwert: Kriterien, Ziele und Gewichtung stammen aus Guides und sind nicht vollständig geprüft. App-Fortschritt ist nicht der Spielstand des Spiels.")
                Expandable("Quellen und Zählweise", "completion-notes") {
                    Caption(play.notes.getJSONObject("completion").getString("text"))
                    Caption(play.notes.getJSONObject("completion").getString("linkRule"))
                }
            }
        }
        for (type in completionGroups) {
            val group = rows.filter { JSONObject(it.payload).value("type") == type }
            if (group.isEmpty()) continue
            item(key = type) { Heading("${type.fieldLabel()} · ${group.count { completionDone(it, play, marks) }}/${group.size}") }
            items(group, key = { it.id }) { row ->
                Surface(onClick = { open(row) }, shape = RoundedCornerShape(12.dp),
                    color = if (completionDone(row, play, marks)) Tone.Done.color.copy(alpha = .09f).compositeOver(panel) else panel) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(row.title, fontWeight = FontWeight.SemiBold)
                        CompletionProgress(row, play, counts, marks)
                    }
                }
            }
        }
    }
}
