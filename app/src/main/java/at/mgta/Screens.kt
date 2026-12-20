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
fun Heading(text: String) = Text(text, color = ink, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black,
    modifier = Modifier.padding(top = 8.dp))

@Composable
fun Tile(title: String, subtitle: String, group: Group? = null, active: Boolean = false, done: Boolean = false, click: () -> Unit) {
    Surface(onClick = click, shape = RoundedCornerShape(12.dp),
        color = if (done) Group.Cash.tint.copy(alpha = .09f).compositeOver(panel) else if (active) raised else Color.Transparent,
        border = if (active) BorderStroke(1.dp, accent) else null) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 6.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            group?.let { Badge(it) }
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = if (done) Group.Cash.tint else muted, style = MaterialTheme.typography.bodyMedium)
            }
            Text(if (done) "✓" else if (active) "▶" else "›", color = if (done) Tone.Done.color else accent, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

fun Profile.coordinates() = if (x == null) "Position nicht gesetzt" else "X %.1f   Y %.1f".format(x, y)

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
    val cheat = item.id.startsWith("atlas:cheats:")
    val completion = item.id.startsWith("atlas:completion:")
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp), gap) {
        val group = item.group()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Badge(group)
            Text(when {
                item.chapter != null -> group.label
                cheat -> "Cheat · " + (data.value("type") ?: "ohne Kategorie")
                else -> item.category
            }, color = group.tint)
        }
        Text(item.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black,
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
        if (item.x != null) {
            if (group !in acquisitionGroups) State("?", Availability.Unbekannt.label, Tone.Neutral)
            item.distance(player)?.let { State("◎", "${closeness(it).label} · Abstand %.1f (relativ)".format(it), Tone.Neutral) }
            Button(onClick = { locate(item) }) { Text("Auf Karte zeigen") }
        }
        if (!item.hidden() && group in acquisitionGroups) Section("Erwerbsmöglichkeiten") {
            val options = index.options.getValue(item.id)
            if (options.all { it.method == Method.UNKNOWN }) {
                Caption("Erwerbsart noch nicht dokumentiert.")
                Caption(options.first().state(play.progress).label)
            } else {
                Caption("Community-Angaben · nicht unabhängig im Spiel bestätigt")
                options.forEach { option ->
                    Field(option.variant ?: option.method.label, listOfNotNull(
                        option.price?.let { "${option.currency.orEmpty()}${it.toBigDecimal().stripTrailingZeros().toPlainString()}" },
                        option.state(play.progress).label, option.details(player.spoilers || reveal)
                    ).joinToString(" · "))
                }
                if (player.spoilers || reveal) options.flatMap { it.missions }.distinct().forEach { id ->
                    index.entry(id)?.let { mission -> TextButton({ open(mission) }) { Text(mission.title) } }
                }
                if (!player.spoilers && options.any { it.description != null || it.missions.isNotEmpty() || it.condition != null || it.place != null })
                    TextButton({ reveal = !reveal }) { Text(if (reveal) "Details verbergen" else "Details anzeigen · Spoiler") }
            }
        }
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
            if (completion && item.id != "atlas:completion:story-completion")
                FilterChip(mark.completed, { update(mark.copy(completed = !mark.completed)) },
                    { Text(if (mark.completed) "✓ Erfüllt (bestätigt)" else "Als erfüllt bestätigen") })
            if (cheat)
                FilterChip(mark.completed, { update(mark.copy(completed = !mark.completed)) },
                    { Text(if (mark.completed) "✓ Freischaltung bestätigt" else "Freischaltung bestätigen") })
        }
        if (item.x != null) {
            val facts = listOfNotNull(
                (data.value("typeDe") ?: data.value("type"))?.let { "Typ" to it },
                listOfNotNull(data.value("area"), data.value("region")).joinToString(", ").ifBlank { null }?.let { "Gebiet" to it },
                data.value("edition")?.replace("ultimate", "Ultimate Edition")?.let { "Edition" to it },
                data.value("reportedPrice")?.let { "Gemeldeter Preis" to it },
                data.value("reportedParkingSpots")?.let { "Gemeldete Stellplätze" to it })
            if (facts.isNotEmpty() || data.has("reportedSafeCodes")) Section("Fundort") {
                facts.forEach { (label, value) -> Field(label, value) }
                data.optJSONArray("reportedSafeCodes")?.let { codes ->
                    OutlinedButton(onClick = { reveal = !reveal }) {
                        Text(if (reveal) "Unbestätigt · " + (0 until codes.length()).joinToString { codes.getString(it) }
                            else "Gemeldete Codes anzeigen")
                    }
                }
            }
        }
        if (item.atlas() && !cheat && !completion) {
            val facts = listOfNotNull(data.value("manufacturer")?.let { "Hersteller" to it },
                data.value("type")?.let { "Typ" to it.fieldLabel() },
                data.value("price")?.let { "Gemeldeter Preis" to it },
                data.value("reportedParkingSpots")?.let { "Gemeldete Stellplätze" to it })
            if (facts.isNotEmpty()) Section("Informationen") { facts.forEach { (label, value) -> Field(label, value) } }
            val hints = mapOf("requires" to "Voraussetzungen",
                "location" to "Standort", "hint" to "Hinweis").filterKeys { data.value(it) != null }
            if (hints.isNotEmpty()) Section("Hinweise") {
                OutlinedButton(onClick = { reveal = !reveal }) {
                    Text(if (reveal) "Hinweise verbergen" else "Hinweise anzeigen · Spoiler")
                }
                if (reveal) hints.forEach { (key, title) -> Field(title, data.de(key)!!) }
            }
        }
        if (cheat) CheatInfo(item, index, play, marks)
        if (completion) CompletionInfo(item, index, play, marks)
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
        if (item.category == "Cheats") State("?", "Keine bestätigte Eingabe verfügbar.", Tone.Neutral)
        data.value("needed")?.let {
            Field("Ziel laut Quelle", "$it " + data.optString("unit").fieldLabel() +
                (data.value("total")?.let { total -> " von $total" } ?: ""))
        }
        data.value("groupDe")?.let { Text(it) }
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
            val originals = remember(item) { data.originals() }
            if (originals.isNotEmpty()) {
                Text("Originaltexte", fontWeight = FontWeight.SemiBold)
                originals.forEach { (key, text) -> Caption("${originalLabels[key] ?: key} · $text") }
                Caption(if (item.id.startsWith("open-map:")) "Deutsche Bezeichnungen laut Open GTA 6 Map."
                    else "Deutsche Texte: eigene Übersetzung als Bearbeitung der Quelle, CC BY-SA 4.0. Keine zusätzlichen Fakten.")
            }
            TextButton(onClick = info) { Text("Quellen & Lizenzen") }
        }
    }
}

private val originalLabels = mapOf("hint" to "Hinweis", "requires" to "Freischaltung", "name" to "Name",
    "title" to "Titel", "objectives" to "Missionsziel", "target" to "Ziel", "location" to "Orte", "reward" to "Belohnung",
    "rewardContent" to "Freigeschaltete Inhalte", "rewardAbilities" to "Fähigkeiten", "rewardAchievements" to "Erfolge",
    "note" to "Hinweis", "acquisition" to "Erwerb", "type" to "Typ")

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
        Caption("Inoffizieller, unabhängiger Companion. Keine Verbindung zu Rockstar Games oder Take-Two. Community-Daten sind unbestätigt.")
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
fun PlayerScreen(lib: Library, play: Play, spoil: (Boolean) -> Unit, selected: String?,
                 selectCollection: (String?) -> Unit, profiles: List<Profile>, current: Profile, index: DiscoverIndex,
                 marks: Map<String, Mark>, pins: List<Pin>, spoilers: Boolean, open: (Entry) -> Unit,
                 manage: () -> Unit, show: (View) -> Unit, info: () -> Unit) {
    val collections = remember(index, marks, spoilers, selected) {
        val marked = index.entries.filter { it.id in marks && (spoilers || !it.hidden()) }
        val collectibles = index.entries.filter { it.x != null && index.group(it) == Group.Collect }
        buildMap {
            put("Favoriten", marked.filter { marks.getValue(it.id).favorite })
            put("Gefunden", marked.filter { marks.getValue(it.id).found })
            if (selected == "Weitere Fundorte gefunden") put(selected, marked.filter {
                it.x != null && marks.getValue(it.id).found && index.group(it) != Group.Collect
            })
            for (group in ownable) put("Besitz · ${group.label}",
                marked.filter { marks.getValue(it.id).owned && index.group(it) == group })
            put("Abgeschlossene Aktivitäten", marked.filter { marks.getValue(it.id).completed && index.group(it) == Group.Activity })
            put("Sammelfortschritt · Fundorte", collectibles)
        }
    }
    val list = collections[selected]
    if (list != null) {
        BackHandler { selectCollection(null) }
        TextButton(onClick = { selectCollection(null) }) { Text("‹ $selected") }
        if (list.isEmpty()) Caption("Noch keine Einträge.")
        LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
            items(list, key = { it.id }) { row -> ResultTile(row, current, marks[row.id], open) }
        }
        return
    }
    var name by rememberSaveable { mutableStateOf("") }
    var settings by rememberSaveable { mutableStateOf(false) }
    val overviewScroll = rememberScrollState()
    val settingsScroll = rememberScrollState()
    Column(Modifier.verticalScroll(if (settings) settingsScroll else overviewScroll).padding(bottom = 24.dp), gap) {
        var profilesOpen by rememberSaveable { mutableStateOf(false) }
        if (settings) {
            BackHandler { settings = false }
            TextButton(onClick = { settings = false }) { Text("‹ Einstellungen") }
            Heading("Allgemein")
            SpoilerSwitch(spoilers, spoil)
            Tile("Kartenverwaltung", "Offline-Karten und Grid", Group.Service, click = manage)
            BackupSection(lib)
            DataUpdates(lib)
            Heading("Quellen und Daten")
            Caption("M-GTA VI Companion · " + appVersion(androidx.compose.ui.platform.LocalContext.current))
            DataVersion(lib)
            OutlinedButton(onClick = info) { Text("Quellen & Lizenzen") }
            return@Column
        }
        Sunset("Mein Spiel")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Tile(current.name, "Ausgewählt", Group.Service, true) { profilesOpen = !profilesOpen }
            }
            TextButton(onClick = { profilesOpen = !profilesOpen }) { Text("Profile verwalten") }
        }
        if (profilesOpen) {
            Section("Lokale Profile") {
                for (profile in profiles.filter { it != current }) {
                    Tile(profile.name, "Wechseln") { lib.select(profile.id) }
                }
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Neues Profil") }, singleLine = true)
                Button(enabled = name.isNotBlank() && profiles.none { it.name == name.trim() }, onClick = {
                    val profile = Profile(name = name.trim())
                    lib.write { lib.select(create(profile)) }
                    profilesOpen = false
                    name = ""
                }) { Text("Profil anlegen") }
            }
        }
        ProgressBlock(play)
        Heading("Spielinformationen")
        if (spoilers) {
            Tile(View.Cheats.label, "Wirkung, Freischaltung und gemeldete Eingaben") { show(View.Cheats) }
            val criteria = remember(index) { index.entries.filter { it.id.startsWith("atlas:completion:") } }
            Meter("Dokumentierte Kriterien", criteria.count { completionDone(it, play, marks) }, criteria.size)
            Tile(View.Completion.label, "Kriterien laut Quelle und eigene Bestätigung") { show(View.Completion) }
        } else Caption("Cheats und 100-%-Kriterien sind bei aktivem Spoilerschutz verborgen.")
        Heading("Meine Sammlungen")
        if (!spoilers) Caption("Story-Favoriten sind bei aktivem Spoilerschutz verborgen.")
        Categories(collections.map { (title, rows) ->
            val count = if (title.startsWith("Sammelfortschritt"))
                "${rows.count { marks[it.id]?.found == true }}/${rows.size}" else rows.size.toString()
            CardLink(title.removePrefix("Besitz · "), count, collectionGroup(title)) { selectCollection(title) }
        } + CardLink(View.Pins.label, pins.size.toString(), Group.Activity) { show(View.Pins) })
        Tile(View.History.label, "Verlauf dieses Profils") { show(View.History) }
        HorizontalDivider()
        Tile("Einstellungen", "Karten, Sicherung, Updates & Quellen", Group.Service) { settings = true }
    }
}

/** Installed game data version and personal entries without matching game data. */
@Composable
fun DataVersion(lib: Library) {
    val s = lib.starter
    Expandable("Revisionen und Prüfsummen", "versions") {
        Caption("Open GTA 6 Map · ${s.map.getString("upstreamCommit").take(7)} · ${s.map.getString("retrievedDate")}")
        Caption("Shipmind · ${s.story.getString("upstreamCommit").take(7)} · ${s.story.getString("retrievedDate")}")
        Caption("GTA Atlas · ${s.atlas.getString("sha256").take(8)}")
        Caption("GTA 6 Databank · ${s.databank.getString("sha256").take(8)} · ${s.databank.getString("dataRefreshed")}")
        Caption("Übersetzungen · ${s.translationManifest.getInt("translated")}/${s.translationManifest.getInt("texts")} Texte · " +
            s.translationManifest.getString("sha256").take(8))
    }
    if (lib.orphans > 0) Caption("${lib.orphans} persönliche Einträge verweisen auf Spieldaten, die in dieser Version fehlen. Sie bleiben gespeichert.")
}
