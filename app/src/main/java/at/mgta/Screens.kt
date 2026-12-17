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

private val gap = Arrangement.spacedBy(10.dp)

@Composable
fun Caption(text: String) = Text(text, color = muted, style = MaterialTheme.typography.bodyMedium)

@Composable
private fun Heading(text: String) = Text(text, color = mint, fontWeight = FontWeight.Bold,
    modifier = Modifier.padding(top = 8.dp))

@Composable
private fun Tile(title: String, subtitle: String, click: () -> Unit) {
    Surface(onClick = click, shape = RoundedCornerShape(16.dp), color = panel) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Caption(subtitle)
            }
            Text("›", color = mint, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

fun Profile.coordinates() = if (x == null) "Position nicht gesetzt" else "X %.1f   Y %.1f".format(x, y)

@Composable
fun Home(player: Profile, missions: List<Entry>, progress: Map<String, Status>,
         spoilers: Boolean, open: (Entry) -> Unit, go: (Page) -> Unit) {
    val done = missions.count { progress[it.id] == Status.Erledigt }
    LazyColumn(verticalArrangement = gap) {
        item {
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(
                Color(0xFF124E4C), Color(0xFF222448))), RoundedCornerShape(22.dp)).padding(20.dp), gap) {
                Text("M  /  VI     •     OFFLINE", color = mint, style = MaterialTheme.typography.labelLarge)
                Text(player.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("$done von ${missions.size} Missionen erledigt")
                LinearProgressIndicator(progress = { done.toFloat() / missions.size }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { go(Page.Story) }) { Text("Zur Story") }
            }
        }
        item { Tile("Karte öffnen", player.coordinates()) { go(Page.Map) } }
        item { Tile("Alles durchsuchen", "Fundorte, Kategorien und Story") { go(Page.Search) } }
        if (spoilers) items(missions.filter { progress[it.id] == Status.Aktiv }) { m ->
            Tile(m.title, "Aktive Mission") { open(m) }
        }
    }
}

fun filterEntries(rows: List<Entry>, query: String, category: String, spoilers: Boolean): List<Entry> {
    val words = query.lowercase().trim().split(Regex("\\s+"))
    return rows.filter { row ->
        (spoilers || row.id.startsWith("open-map:")) &&
            (category.isEmpty() || row.category == category) && words.all { it in row.search }
    }
}

@Composable
private fun SpoilerSwitch(enabled: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Story & Spoiler anzeigen", Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = change)
    }
}

@Composable
fun Discovery(results: List<Entry>, query: String, edit: (String) -> Unit, groups: List<String>,
              category: String, choose: (String) -> Unit, spoilers: Boolean, change: (Boolean) -> Unit,
              open: (Entry) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    OutlinedTextField(query, edit, Modifier.fillMaxWidth(), singleLine = true,
        placeholder = { Text("Name, Typ oder Gebiet") }, shape = RoundedCornerShape(16.dp),
        trailingIcon = { if (query.isNotEmpty()) TextButton(onClick = { edit("") }) { Text("Leeren") } })
    SpoilerSwitch(spoilers, change)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            OutlinedButton(onClick = { menu = true }) { Text(category.ifEmpty { "Alle Kategorien" } + " ▾") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                for (group in listOf("") + groups) {
                    DropdownMenuItem(text = { Text(group.ifEmpty { "Alle Kategorien" }) }, onClick = {
                        choose(group)
                        menu = false
                    })
                }
            }
        }
        Caption("${results.size} Treffer")
    }
    key(query, category, spoilers) {
        LazyColumn(verticalArrangement = gap) {
            items(results, key = { it.id }) { row ->
                val area = remember(row) { JSONObject(row.payload).value("area") }
                Tile(row.title, listOfNotNull(row.category, area).joinToString(" · ")) { open(row) }
            }
        }
    }
}

@Composable
fun Story(rows: List<Entry>, missions: List<Entry>, progress: Map<String, Status>,
          spoilers: Boolean, change: (Boolean) -> Unit, open: (Entry) -> Unit) {
    SpoilerSwitch(spoilers, change)
    if (!spoilers) {
        Caption("Kapitel- und Missionstitel sind ausgeblendet. Aktiviere die Anzeige, um deinen Fortschritt zu bearbeiten.")
        return
    }
    Caption("Reihenfolge laut Quelle. Keine bestätigten Freischaltbedingungen.")
    LazyColumn(verticalArrangement = gap) {
        rows.filter { it.category == "Kapitel" }.forEach { chapter ->
            val list = missions.filter { it.chapter == chapter.id }
            val done = list.count { progress[it.id] == Status.Erledigt }
            item { Heading("${chapter.title}   ·   $done / ${list.size}") }
            items(list, key = { it.id }) { m ->
                val optional = remember(m) { JSONObject(m.payload).getBoolean("optional") }
                Tile(m.title, (progress[m.id] ?: Status.Offen).name + if (optional) " · Optional" else "") { open(m) }
            }
        }
    }
}

@Composable
fun Source(source: JSONObject) {
    Heading(source.getString("source") + " · " + source.getString("license"))
    Caption(source.getString("retrievedDate") + " · " + source.getString("upstreamCommit"))
    Caption(source.getString("upstreamRepo"))
    source.value("licenseUrl")?.let { Caption(it) }
}

@Composable
fun Details(item: Entry, lib: Library, status: Status, save: (Status) -> Unit, locate: () -> Unit) {
    val data = remember(item) { JSONObject(item.payload) }
    var reveal by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp), gap) {
        Heading(item.category)
        Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (item.x != null) {
            Text(listOfNotNull(data.value("typeDe") ?: data.value("type"), data.value("area"),
                data.value("region"), data.value("edition")).joinToString(" · "))
            Caption("X ${item.x}   Y ${item.y} · Verfügbarkeit unbekannt")
            Button(onClick = locate) { Text("Auf Karte zeigen") }
            data.value("reportedPrice")?.let { Text("Gemeldeter Preis · $it") }
            data.value("reportedParkingSpots")?.let { Text("Gemeldete Stellplätze · $it") }
            data.optJSONArray("reportedSafeCodes")?.let { codes ->
                OutlinedButton(onClick = { reveal = !reveal }) {
                    Text(if (reveal) "Unbestätigt · " + (0 until codes.length()).joinToString { codes.getString(it) }
                        else "Gemeldete Codes anzeigen")
                }
            }
            Caption("Quellenstatus · " + (data.value("sourceConfidence") ?: "unbekannt"))
        }
        if (item.chapter != null) {
            Heading("Missionsstatus")
            Status.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = gap) {
                    pair.forEach { state ->
                        FilterChip(status == state, { save(state) }, { Text(state.name) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp))
                    }
                }
            }
        }
        if (item.category == "Cheats") Caption("Keine bestätigte Eingabe verfügbar.")
        data.value("needed")?.let { Text("Gemeldetes Ziel · $it " + data.optString("unit")) }
        data.value("groupDe")?.let { Text(it) }
        HorizontalDivider()
        val map = item.id.startsWith("open-map:")
        Source(if (map) lib.starter.map else lib.starter.story)
        Caption(item.id)
        if (map) Caption("public/data/" + (data.value("sourceFile") ?: "categories.json"))
        data.optJSONArray("sources")?.objects()?.forEach { Caption(it.getString("url")) }
        data.optJSONArray("sourceUrls")?.let { urls ->
            for (i in 0 until urls.length()) Caption(urls.getString(i))
        }
    }
}

@Composable
fun PlayerScreen(lib: Library, profiles: List<Profile>, current: Profile) {
    var name by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp), gap) {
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
        Source(lib.starter.map)
        Caption("Faktenauszug mit deutschen Labels, stabilen IDs und extrahierten Zahlenangaben.")
        Source(lib.starter.story)
        Caption("Zusammengeführter Story-Index mit stabilen IDs.")
        OutlinedButton(onClick = { show = !show }) { Text("Lizenztexte") }
        if (show) Text(lib.licenses, style = MaterialTheme.typography.bodySmall)
    }
}
