package at.mgta

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import androidx.activity.compose.BackHandler

val gap = Arrangement.spacedBy(6.dp)

@Composable
fun Caption(text: String) = Text(text, color = muted, style = MaterialTheme.typography.bodyMedium)

@Composable
fun Heading(text: String) = Text(text, color = accent, fontWeight = FontWeight.Bold,
    modifier = Modifier.padding(top = 8.dp))

@Composable
fun Tile(title: String, subtitle: String, group: Group? = null, active: Boolean = false, done: Boolean = false, click: () -> Unit) {
    Surface(onClick = click, shape = RoundedCornerShape(12.dp),
        color = if (done) Group.Cash.tint.copy(alpha = .09f).compositeOver(panel) else panel,
        border = if (active) BorderStroke(1.dp, accent) else null) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            group?.let { Badge(it) }
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = if (done) Group.Cash.tint else muted, style = MaterialTheme.typography.bodyMedium)
            }
            Text("›", color = accent, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

fun Profile.coordinates() = if (x == null) "Position nicht gesetzt" else "X %.1f   Y %.1f".format(x, y)

@Composable
fun Home(player: Profile, play: Play, spoilers: Boolean, open: (Entry) -> Unit, go: (Page) -> Unit) {
    val missions = play.missions
    val progress = play.progress
    val main = missions.filterNot { it.optional() }
    val done = main.count { progress[it.id] == Status.Erledigt }
    LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 12.dp)) {
        item {
            Column(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(22.dp)).padding(20.dp), gap) {
                Text("M  /  VI     •     OFFLINE", color = accent, style = MaterialTheme.typography.labelLarge)
                Text(player.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(summary(missions, progress))
                LinearProgressIndicator(progress = { done.toFloat() / main.size }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { go(Page.Story) }) { Text("Zur Story") }
            }
        }
        item { Tile("Karte öffnen", player.coordinates()) { go(Page.Map) } }
        item { Tile("Alles durchsuchen", "Fundorte, Kategorien und Story") { go(Page.Search) } }
        if (spoilers) {
            val active = activeMain(missions, progress)
            if (active.isEmpty()) item { Caption("Keine aktive Hauptmission") }
            items(active, key = { it.id }) { m -> Tile(m.title, "▶ Aktuelle Hauptmission", m.group(), true) { open(m) } }
            items(missions.filter { it.optional() && progress[it.id] == Status.Aktiv }, key = { it.id }) { m ->
                Tile(m.title, "▶ Aktive Nebenmission", m.group(), true) { open(m) }
            }
        }
    }
}

@Composable
fun SpoilerSwitch(enabled: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Story & Spoiler anzeigen", Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = change)
    }
}

@Composable
fun Source(source: JSONObject) {
    Heading(source.getString("source") + " · " + source.getString("license"))
    Caption(source.getString("retrievedDate") + " · " + source.getString("upstreamCommit"))
    val url = source.getString("upstreamRepo")
    Text(androidx.compose.ui.text.buildAnnotatedString {
        pushLink(androidx.compose.ui.text.LinkAnnotation.Url(url))
        append(url)
        pop()
    }, color = accent)
    source.value("licenseUrl")?.let { Caption(it) }
}

private val fieldLabels = mapOf(
    "clothing" to "Kleidung", "bar" to "Bar", "mall" to "Einkaufszentrum",
    "strip-club" to "Stripclub", "barber" to "Friseur", "restaurant" to "Restaurant",
    "motel" to "Motel", "souvenir" to "Souvenirgeschäft", "market" to "Markt",
    "liquor-store" to "Spirituosengeschäft", "electronics" to "Elektronik",
    "footwear" to "Schuhe", "pawn-shop" to "Pfandhaus", "gun-shop" to "Waffenladen",
    "shooting-range" to "Schießstand", "car-dealer" to "Autohändler",
    "bowling-alley" to "Bowlingbahn", "mod-shop" to "Tuningwerkstatt",
    "illegal-goods" to "Illegale Waren", "club" to "Club", "tattoo" to "Tattoo",
    "Exploration and Activities" to "Erkundung und Aktivitäten", "Discoveries" to "Entdeckungen",
    "Story and Tasks" to "Story und Aufgaben", "animals" to "Tiere", "decks" to "Decks",
    "discoveries" to "Entdeckungen", "flamingos" to "Flamingos", "items" to "Gegenstände",
    "jobs" to "Aufträge", "medals" to "Medaillen", "operations" to "Operationen",
    "playlists" to "Playlists", "scans" to "Scans", "sets" to "Sets", "spots" to "Orte",
    "styles" to "Stile", "trials" to "Prüfungen", "usd" to "US-Dollar", "vaults" to "Tresore",
    "vehicles" to "Fahrzeuge", "weapons" to "Waffen"
)

fun String.fieldLabel() = fieldLabels[this] ?: this

private fun confidence(value: String?) = when (value) {
    "confirmed" -> "laut Quelle bestätigt"
    "likely" -> "wahrscheinlich"
    "tbc", "unverified" -> "unbestätigt"
    "reported" -> "gemeldet"
    "community" -> "Community-Meldung"
    "press" -> "Pressebericht"
    else -> "unbekannt"
}

@Composable
fun Details(item: Entry, info: () -> Unit, index: DiscoverIndex, player: Profile, play: Play,
            marks: Map<String, Mark>, update: (Mark) -> Unit, status: Status, save: (Status) -> Unit,
            open: (Entry) -> Unit, locate: (Entry) -> Unit) {
    val data = remember(item) { JSONObject(item.payload) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var reveal by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp), gap) {
        val group = item.group()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Badge(group)
            Text(if (item.chapter != null) group.label else item.category, color = group.tint)
        }
        Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (item.x != null) {
            Text(listOfNotNull(data.value("typeDe") ?: data.value("type"), data.value("area"),
                data.value("region"), data.value("edition")?.replace("ultimate", "Ultimate Edition")).joinToString(" · "))
            Caption("Verfügbarkeit unbekannt")
            item.distance(player)?.let { Caption("Relative Entfernung · %.2f".format(it)) }
            Button(onClick = { locate(item) }) { Text("Auf Karte zeigen") }
            data.value("reportedPrice")?.let { Text("Gemeldeter Preis · $it") }
            data.value("reportedParkingSpots")?.let { Text("Gemeldete Stellplätze · $it") }
            data.optJSONArray("reportedSafeCodes")?.let { codes ->
                OutlinedButton(onClick = { reveal = !reveal }) {
                    Text(if (reveal) "Unbestätigt · " + (0 until codes.length()).joinToString { codes.getString(it) }
                        else "Gemeldete Codes anzeigen")
                }
            }
        }
        if (item.atlas()) {
            data.value("manufacturer")?.let { Text(it) }
            data.value("type")?.let { Text(it.fieldLabel()) }
            data.value("price")?.let { Text("Gemeldeter Preis · $it") }
            data.value("reportedParkingSpots")?.let { Text("Gemeldete Stellplätze · $it") }
            val hints = mapOf("acquisition" to "Erwerb", "requires" to "Voraussetzungen",
                "location" to "Standort", "hint" to "Hinweis").filterKeys { data.value(it) != null }
                .takeUnless { item.id.startsWith("atlas:cheats:") || item.id.startsWith("atlas:completion:") }.orEmpty()
            if (hints.isNotEmpty()) {
                OutlinedButton(onClick = { reveal = !reveal }) {
                    Text(if (reveal) "Hinweise verbergen" else "Hinweise anzeigen · Spoiler")
                }
                if (reveal) hints.forEach { (key, title) -> Text("$title · ${data.value(key)}") }
            }
            if (item.id.startsWith("atlas:cheats:")) CheatInfo(item, index, play)
            if (item.id.startsWith("atlas:completion:")) CompletionInfo(item, index, play, marks)
        }
        if (item.id.startsWith("atlas:missions:") || item.id.startsWith("databank:")) Counterpart(item, index, open)
        if (item.category == "Kapitel") {
            orderedMissions(index.entries).filter { it.chapter == item.id }.forEach { mission ->
                Tile(mission.title, mission.group().label, mission.group()) { open(mission) }
            }
        }
        if (item.chapter != null) {
            var correction by rememberSaveable { mutableStateOf<Status?>(null) }
            correction?.let { next ->
                AlertDialog(onDismissRequest = { correction = null },
                    title = { Text("Abschluss zurücknehmen?") },
                    text = { Text("${item.title} wird auf „$next“ gesetzt.") },
                    confirmButton = { TextButton(onClick = { correction = null; save(next) }) { Text("Status ändern") } },
                    dismissButton = { TextButton(onClick = { correction = null }) { Text("Abbrechen") } })
            }
            Heading("Missionsstatus")
            if (!item.optional()) Caption("Aktiv setzt andere aktive Hauptmissionen auf offen.")
            Status.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = gap) {
                    pair.forEach { state ->
                        FilterChip(status == state, {
                                if (status == Status.Erledigt && state != status &&
                                    (state != Status.Aktiv || item.optional())) correction = state
                                else save(state)
                            }, { Text(state.name) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp))
                    }
                }
            }
            MissionGuide(item, index, play, open, locate)
        }
        if (item.category == "Cheats") Caption("Keine bestätigte Eingabe verfügbar.")
        data.value("needed")?.let { Text("Gemeldetes Ziel · $it " + data.optString("unit").fieldLabel()) }
        data.value("groupDe")?.let { Text(it) }
        val mark = marks[item.id] ?: Mark(player.id, item.id)
        FlowRow(horizontalArrangement = gap) {
            FilterChip(mark.favorite, { update(mark.copy(favorite = !mark.favorite)) },
                { Text(if (mark.favorite) "★ Favorit entfernen" else "☆ Zu Favoriten") })
            if (item.x != null || (item.atlas() && group == Group.Collect && !item.hidden()))
                FilterChip(mark.found, { update(mark.copy(found = !mark.found)) },
                    { Text(if (mark.found) "✓ Gefunden" else "Als gefunden markieren") })
            if (group in ownable && (item.atlas() || index.models(item).isEmpty()))
                FilterChip(mark.owned, { update(mark.copy(owned = !mark.owned)) },
                    { Text(if (mark.owned) "✓ Im Besitz" else "Als besessen markieren") })
            if (group == Group.Activity)
                FilterChip(mark.completed, { update(mark.copy(completed = !mark.completed)) },
                    { Text(if (mark.completed) "✓ Abgeschlossen" else "Als abgeschlossen markieren") })
            if (item.id.startsWith("atlas:completion:") && item.id != "atlas:completion:story-completion")
                FilterChip(mark.completed, { update(mark.copy(completed = !mark.completed)) },
                    { Text(if (mark.completed) "✓ Erfüllt (bestätigt)" else "Als erfüllt bestätigen") })
        }
        for (model in index.models(item)) {
            Tile(model.title, "Atlas · möglicher Treffer nach Name und Kategorie", group) { open(model) }
        }
        val places = index.places(item)
        if (places.isNotEmpty()) {
            Heading("Mögliche Fundorte · ${places.size}")
            Caption("Namens- und Kategorietreffer aus Open GTA 6 Map. Unbestätigt, mögliche Abweichungen von Atlas.")
            var near by rememberSaveable { mutableStateOf(true) }
            if (player.x != null && places.size > 1)
                FilterChip(near, { near = !near }, { Text("Nach Nähe") })
            for (place in if (near) places.sortedBy { it.distance(player) } else places) {
                ResultTile(place, player, marks[place.id], open)
                TextButton(onClick = { locate(place) }) { Text("Auf Karte zeigen") }
            }
        }
        HorizontalDivider()
        Caption(when {
            item.atlas() -> "GTA Atlas · CC BY-SA 4.0"
            item.id.startsWith("open-map:") -> "Open GTA 6 Map · CC BY 4.0"
            item.id.startsWith("databank:") -> "GTA 6 Databank · CC BY-SA 4.0"
            else -> "Shipmind Labs · MIT"
        })
        TextButton(onClick = { expanded = !expanded }) {
            Text(if (expanded) "Details ausblenden" else "Daten & Quellen anzeigen")
        }
        if (expanded) {
            if (item.x != null) Caption("Grid · X ${item.x}   Y ${item.y}")
            if (item.x != null || item.atlas())
                Caption("Quellenstatus · " + confidence(data.value("sourceConfidence") ?: data.value("confidence")))
            data.value("last_verified")?.let { Caption("Prüfdatum der Quelle · $it") }
            TextButton(onClick = info) { Text("Quellen & Lizenzen") }
        }
    }
}

fun Entry.group(): Group = when {
    atlas() -> when (id.substringAfter(":").substringBefore(":")) {
        "vehicles" -> Group.Car
        "weapons" -> Group.Weapon
        "properties" -> Group.Estate
        "missions" -> Group.Main
        "cheats" -> Group.Secret
        "completion", "collectibles" -> Group.Collect
        else -> Group.Service
    }
    id.startsWith("databank:") -> Group.Main
    optional() -> Group.Side
    chapter != null || category == "Kapitel" -> Group.Main
    category == "Spielziele" -> Group.Collect
    category == "Cheats" -> Group.Secret
    else -> groupFor(JSONObject(payload).optString("kind", id.substringAfterLast(":")))
}

@Composable
fun Information(lib: Library, item: Entry?) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp), gap) {
        if (item != null) {
            val data = JSONObject(item.payload)
            val map = item.id.startsWith("open-map:")
            if (item.atlas()) {
                Heading("GTA Atlas · CC BY-SA 4.0")
                Caption("https://atlasgta.com/data/")
                data.value("confidence")?.let { Caption("Quellenstatus · ${confidence(it)}") }
                data.value("last_verified")?.let { Caption("Prüfdatum der Quelle · $it") }
            } else if (item.id.startsWith("databank:")) {
                Heading("GTA 6 Databank · CC BY-SA 4.0")
                Caption(lib.starter.databank.getString("api") + " · Stand " + lib.starter.databank.getString("dataRefreshed"))
                data.value("sourceLicense")?.let { Caption("Herkunft · GTA Wiki · $it") }
            } else Source(if (map) lib.starter.map else lib.starter.story)
            Caption(item.id)
            data.value("sourceUrl")?.let { Caption(it) }
            if (map) Caption("public/data/" + (data.value("sourceFile") ?: "categories.json"))
            data.optJSONArray("sources")?.let { sources ->
                for (i in 0 until sources.length()) Caption(sources.optJSONObject(i)?.optString("url") ?: sources.getString(i))
            }
            data.optJSONArray("sourceUrls")?.let { urls ->
                for (i in 0 until urls.length()) Caption(urls.getString(i))
            }
            data.optJSONArray("matches")?.objects()?.forEach { match ->
                val other = lib.index.entry(match.getString("id")) ?: return@forEach
                val extra = JSONObject(other.payload)
                Heading(other.category + if (match.getString("status") == "exact") " · eindeutig" else " · unsicher")
                Caption(other.id)
                extra.value("sourceUrl")?.let { Caption(it) }
                extra.optJSONArray("sources")?.let { urls -> for (i in 0 until urls.length()) Caption(urls.getString(i)) }
            }
        } else {
            Source(lib.starter.map)
            Source(lib.starter.story)
        }
        Caption("Faktenauszug mit deutschen Labels und extrahierten Zahlen. Story-Index mit stabilen IDs.")
        lib.licenses.lines().chunked(40).map { it.joinToString("\n") }.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
fun PlayerScreen(lib: Library, profiles: List<Profile>, current: Profile, index: DiscoverIndex, play: Play,
                 marks: Map<String, Mark>, spoilers: Boolean, open: (Entry) -> Unit,
                 manage: () -> Unit, info: () -> Unit) {
    var selected by rememberSaveable(current.id) { mutableStateOf<String?>(null) }
    val guides = listOf("Cheats", "100 % Spielfortschritt")
    if (selected in guides && spoilers) {
        BackHandler { selected = null }
        TextButton(onClick = { selected = null }) { Text("‹ $selected") }
        if (selected == guides[0]) CheatList(index, play, open) else CompletionList(index, play, marks, open)
        return
    }
    val collections = remember(index, marks, spoilers) {
        val marked = index.entries.filter { it.id in marks && (spoilers || !it.hidden()) }
        val collectibles = index.entries.filter { it.x != null && index.group(it) == Group.Collect }
        buildMap {
            put("Favoriten", marked.filter { marks.getValue(it.id).favorite })
            put("Gefunden", marked.filter { marks.getValue(it.id).found })
            for (group in ownable) put("Besitz · ${group.label}",
                marked.filter { marks.getValue(it.id).owned && index.group(it) == group })
            put("Abgeschlossene Aktivitäten", marked.filter { marks.getValue(it.id).completed })
            put("Sammelfortschritt · Fundorte", collectibles)
        }
    }
    val list = collections[selected]
    if (list != null) {
        BackHandler { selected = null }
        TextButton(onClick = { selected = null }) { Text("‹ $selected") }
        LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
            items(list, key = { it.id }) { row -> ResultTile(row, current, marks[row.id], open) }
        }
        return
    }
    var name by rememberSaveable { mutableStateOf("") }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp), gap) {
        Tile("Kartenverwaltung", "Offline-Karten und Grid", click = manage)
        Heading("Lokale Profile")
        for (profile in profiles) {
            Tile(profile.name, if (profile == current) "Ausgewählt" else "Wechseln") { lib.select(profile.id) }
        }
        OutlinedTextField(name, { name = it.take(40) }, label = { Text("Neues Profil") }, singleLine = true)
        Button(enabled = name.isNotBlank() && profiles.none { it.name == name.trim() }, onClick = {
            val profile = Profile(name = name.trim())
            lib.write { lib.select(create(profile)) }
            name = ""
        }) { Text("Profil anlegen") }
        Heading("Spielinformationen")
        if (spoilers) {
            Tile(guides[0], "Wirkung, Freischaltung und gemeldete Eingaben") { selected = guides[0] }
            Tile(guides[1], "Kriterien laut Quelle und eigene Bestätigung") { selected = guides[1] }
        } else Caption("Cheats und 100-%-Kriterien sind bei aktivem Spoilerschutz verborgen.")
        Heading("Meine Sammlungen")
        if (!spoilers) Caption("Story-Favoriten sind bei aktivem Spoilerschutz verborgen.")
        collections.forEach { (title, rows) ->
            val count = if (title.startsWith("Sammelfortschritt"))
                "${rows.count { marks[it.id]?.found == true }}/${rows.size}" else rows.size.toString()
            if (rows.isEmpty()) Caption("$title · 0")
            else Tile(title, count) { selected = title }
        }
        OutlinedButton(onClick = info) { Text("Quellen & Lizenzen") }
    }
}
