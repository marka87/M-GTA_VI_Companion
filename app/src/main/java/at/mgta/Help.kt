package at.mgta

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
    data.value("note")?.let { Caption("Quellenhinweis (englisch) · $it") }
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

    val target = fact("target")
    val objectives = atlas?.optJSONArray("objectives")?.objects().orEmpty()
    val places = data.strings("locations").mapNotNull(index::entry)
    val rewards = listOf("reward" to "Belohnung", "rewardContent" to "Freigeschaltete Inhalte",
        "rewardAbilities" to "Fähigkeiten", "rewardAchievements" to "Erfolge")
        .mapNotNull { (key, label) -> fact(key)?.let { label to it } }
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
            Text("Ziel (englisch) · $target")
            Caption("GTA 6 Databank nach GTA Wiki")
        }
        if (level >= 2 && levels[1]) {
            Bold("Stufe 2 · ${names[1]}")
            for ((optional, group) in objectives.groupBy { it.getBoolean("optional") }.toSortedMap()) {
                Text(if (optional) "Optionale Ziele" else "Hauptziele", fontWeight = FontWeight.SemiBold)
                group.forEach { Text("• " + it.getString("text")) }
            }
            if (objectives.isNotEmpty()) Caption("GTA Atlas · Ziele englisch, aus Videoquellen")
            fact("location")?.let {
                Text("Orte (englisch) · $it")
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
                rewards.forEach { (label, value) -> Text("$label (englisch) · $value") }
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

@Composable
fun CheatInfo(item: Entry, index: DiscoverIndex, play: Play) {
    val data = remember(item) { JSONObject(item.payload) }
    var reveal by rememberSaveable(item.id) { mutableStateOf(false) }
    var notes by rememberSaveable(item.id) { mutableStateOf(false) }
    data.value("hint")?.let { Text("Wirkung (englisch) · $it") }
    val requires = data.value("requires")
    requires?.let { Text("Freischaltung (englisch) · $it") }
    val state = when {
        !play.storyDone -> Availability.Gesperrt
        requires == "Complete the story" -> Availability.Verfügbar
        else -> Availability.Teilweise
    }
    Text("${state.mark} ${state.label}")
    Caption(when (state) {
        Availability.Gesperrt -> "Hauptstory laut Spielstand nicht abgeschlossen."
        Availability.Teilweise -> "Story abgeschlossen. Die eigene Herausforderung wird nicht erfasst."
        else -> "Laut Spielstand und Quelle freigeschaltet."
    })
    val sequence = data.value("sequence")
    if (sequence == null) Text("Eingabe unbekannt · Eintrag unvollständig", color = rose)
    else {
        OutlinedButton(onClick = { reveal = !reveal }) {
            Text(if (reveal) "Eingabe verbergen" else "Gemeldete Eingabe anzeigen")
        }
        if (reveal) {
            Text(arrows(sequence), style = MaterialTheme.typography.titleLarge)
            Caption("Steuerkreuz: " + spoken(sequence))
            Caption("Gemeldet von GamesRadar, übernommen von GTA Atlas, nicht getestet.")
        }
    }
    index.entries.find { it.category == "Cheats" && it.title.norm() == item.title.norm() }?.let { other ->
        Caption("Shipmind führt diesen Cheat ohne Eingabe, weil sich Launch-Guides widersprechen.")
        if (JSONObject(other.payload).value("unlock") == "story-complete" && requires != "Complete the story")
            Text("Quellenwiderspruch · Shipmind nennt den Story-Abschluss als Freischaltung.", color = rose)
    }
    TextButton(onClick = { notes = !notes }) { Text(if (notes) "Cheat-Hinweise ausblenden" else "Cheat-Hinweise anzeigen") }
    if (notes) CheatNotes(play.notes)
}

@Composable
private fun CheatNotes(notes: JSONObject) {
    for (note in notes.getJSONArray("cheats").objects()) Caption(note.getString("label") + " · " + note.getString("text"))
}

@Composable
fun CheatList(index: DiscoverIndex, play: Play, open: (Entry) -> Unit) {
    val cheats = remember(index) {
        index.entries.filter { it.id.startsWith("atlas:cheats:") }
            .sortedWith(compareBy({ JSONObject(it.payload).optString("type") }, { it.title }))
    }
    val known = cheats.count { "\"sequence\"" in it.payload }
    LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Column(verticalArrangement = gap) {
                Text("${cheats.size} Cheats · $known mit gemeldeter Eingabe · ${cheats.size - known} unvollständig")
                Text(if (play.storyDone) "Hauptstory laut Spielstand abgeschlossen" else "⊘ Hauptstory laut Spielstand nicht abgeschlossen")
                CheatNotes(play.notes)
            }
        }
        items(cheats, key = { it.id }) { cheat ->
            val data = JSONObject(cheat.payload)
            Tile(cheat.title, listOfNotNull(data.value("type"),
                if (data.has("sequence")) "Eingabe gemeldet · unbestätigt" else "Eingabe unbekannt").joinToString(" · "),
                Group.Secret) { open(cheat) }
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

fun completionAuto(item: Entry, play: Play, counts: CompletionCounts, marks: Map<String, Mark>): String? {
    val main = play.missions.filterNot { it.optional() }
    return if (item.id == "atlas:completion:story-completion")
        "Story ${main.count { play.progress[it.id] == Status.Erledigt }}/${main.size} Hauptmissionen"
    else counts.found(item.id, marks)?.let { "App ${it}/${JSONObject(item.payload).getInt("targetTotal")} als gefunden markiert" }
}

fun completionLine(item: Entry, play: Play, counts: CompletionCounts, marks: Map<String, Mark>): String {
    val data = JSONObject(item.payload)
    return listOfNotNull(data.value("hint"), "Gewicht laut Quelle ${data.getInt("weightPercent")} %",
        completionAuto(item, play, counts, marks),
        if (completionDone(item, play, marks)) "✓ Erfüllt" else "○ Nicht bestätigt").joinToString(" · ")
}

@Composable
fun CompletionInfo(item: Entry, index: DiscoverIndex, play: Play, marks: Map<String, Mark>) {
    val counts = remember(index) { CompletionCounts(index, play.notes) }
    val data = remember(item) { JSONObject(item.payload) }
    data.value("hint")?.let { Text("Ziel (englisch) · $it") }
    Text("Gewicht laut Quelle · ${data.getInt("weightPercent")} %")
    if (data.optBoolean("requiresAll")) Text("Alle Einträge erforderlich")
    completionAuto(item, play, counts, marks)?.let { Text(it) }
    Text(if (completionDone(item, play, marks)) "✓ Erfüllt" else "○ Nicht bestätigt")
    if (item.id in counts.kinds) Caption(play.notes.getJSONObject("completion").getString("linkRule"))
}

@Composable
fun CompletionList(index: DiscoverIndex, play: Play, marks: Map<String, Mark>, open: (Entry) -> Unit) {
    val counts = remember(index) { CompletionCounts(index, play.notes) }
    val rows = remember(index) {
        index.entries.filter { it.id.startsWith("atlas:completion:") }.sortedBy { JSONObject(it.payload).getInt("order") }
    }
    val confirmed = rows.count { completionDone(it, play, marks) }
    val main = play.missions.filterNot { it.optional() }
    LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Column(verticalArrangement = gap) {
                Text("Erfüllte 100-%-Kriterien · $confirmed von ${rows.size}", fontWeight = FontWeight.Bold)
                Text("Story-Fortschritt · Haupt ${main.count { play.progress[it.id] == Status.Erledigt }}/${main.size}")
                Caption(play.notes.getJSONObject("completion").getString("text"))
                Caption("Manuell bestätigte Kriterien und App-Sammlungen sind getrennt vom Spielstand des Spiels.")
            }
        }
        items(rows, key = { it.id }) { row ->
            Tile(row.title, completionLine(row, play, counts, marks), Group.Collect,
                done = completionDone(row, play, marks)) { open(row) }
        }
    }
}
