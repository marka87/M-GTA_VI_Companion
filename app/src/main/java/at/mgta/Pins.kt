package at.mgta

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

enum class PinKind(val label: String, val group: Group?) {
    Ort("Interessanter Ort", null), Fahrzeug("Fahrzeug", Group.Car), Waffe("Waffe", Group.Weapon),
    Sammelobjekt("Sammelobjekt", Group.Collect), Geheimnis("Geheimnis", Group.Secret),
    Erinnerung("Erinnerung", null), Sonstiges("Sonstiges", null)
}

val pinColors = listOf("Orange" to accent, "Rosa" to rose, "Blau" to Color(0xFF60A5FA),
    "Grün" to Color(0xFF4ADE80), "Violett" to Color(0xFFA78BFA), "Weiß" to ink)

fun Pin.kindOf() = PinKind.entries.find { it.name == kind } ?: PinKind.Sonstiges
fun Pin.tint() = pinColors[color.coerceIn(0, pinColors.lastIndex)].second

/** Personal markers are diamonds; community points are circles. */
fun DrawScope.pinMark(pin: Pin, at: Offset, size: Float) {
    rotate(45f, at) {
        drawRoundRect(panel, Offset(at.x - size / 2, at.y - size / 2), Size(size, size), CornerRadius(size / 6))
        drawRoundRect(pin.tint(), Offset(at.x - size / 2, at.y - size / 2), Size(size, size), CornerRadius(size / 6),
            style = Stroke(size / 8))
    }
    val group = pin.kindOf().group
    if (group != null) symbol(group, at, size * .62f)
    else drawCircle(pin.tint(), size / 7, at)
}

@Composable
fun PinBadge(pin: Pin) {
    Canvas(Modifier.size(22.dp)) { pinMark(pin, center, size.width * .72f) }
}

fun Pin.dates(): String {
    val format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
    return "Erstellt ${format.format(Date(created))}" + if (updated != created) " · geändert ${format.format(Date(updated))}" else ""
}

/** Create or edit a marker as a full form (no stacked dialogs). Deleting asks for confirmation. */
@Composable
fun PinEditor(start: Pin, save: (Pin) -> Unit, delete: (Pin) -> Unit, move: ((Pin) -> Unit)?,
              focus: ((Pin) -> Unit)?, close: () -> Unit) {
    var name by rememberSaveable(start.id) { mutableStateOf(start.name) }
    var note by rememberSaveable(start.id) { mutableStateOf(start.note) }
    var kind by rememberSaveable(start.id) { mutableStateOf(start.kindOf()) }
    var color by rememberSaveable(start.id) { mutableIntStateOf(start.color) }
    var done by rememberSaveable(start.id) { mutableStateOf(start.done) }
    var confirm by remember { mutableStateOf(false) }
    val existing = start.id != 0L
    fun edited() = start.copy(name = name.trim(), note = note.trim(), kind = kind.name, color = color, done = done,
        updated = System.currentTimeMillis())
    BackHandler(onBack = close)
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, containerColor = panel,
        title = { Text("Marker löschen?") }, text = { Text("„${start.name}“ wird aus diesem Profil entfernt.") },
        confirmButton = { TextButton(onClick = { confirm = false; delete(start); close() }) { Text("Löschen") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Abbrechen") } })
    Column(Modifier.fillMaxSize().background(base).verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = gap) {
        Text(if (existing) "Eigener Marker" else "Neuer Marker", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true)
        OutlinedTextField(note, { note = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("Notiz (optional)") })
        Text("Kategorie", color = muted)
        FlowRow(horizontalArrangement = gap) {
            for (k in PinKind.entries) FilterChip(kind == k, { kind = k }, { Text(k.label) })
        }
        Text("Farbe", color = muted)
        FlowRow(horizontalArrangement = gap) {
            pinColors.forEachIndexed { i, (label, tint) ->
                FilterChip(color == i, { color = i }, { Text(label) },
                    leadingIcon = { Canvas(Modifier.size(14.dp)) { drawCircle(tint) } })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(done, { done = it })
            Text("Erledigt")
        }
        Caption("Grid · X %.1f   Y %.1f".format(start.x, start.y))
        if (existing) Caption(start.dates())
        Row(horizontalArrangement = gap) {
            Button(onClick = { save(edited()); close() }, enabled = name.isNotBlank()) { Text("Speichern") }
            OutlinedButton(onClick = close) { Text("Abbrechen") }
        }
        if (existing) FlowRow(horizontalArrangement = gap) {
            focus?.let { TextButton(onClick = { close(); it(start) }) { Text("Auf Karte fokussieren") } }
            move?.let { TextButton(onClick = { close(); it(edited()) }) { Text("Verschieben") } }
            TextButton(onClick = { confirm = true }) { Text("Löschen", color = rose) }
        }
    }
}

@Composable
fun PinsView(pins: List<Pin>, player: Profile, edit: (Pin) -> Unit, focus: (Pin) -> Unit) {
    LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Caption("Eigene Marker gehören zum Profil ${player.name} und ändern keine Spieldaten. Neue Marker auf der Karte gedrückt halten.")
        }
        if (pins.isEmpty()) item { Caption("Noch keine eigenen Marker.") }
        items(pins, key = { it.id }) { pin ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = gap) {
                PinBadge(pin)
                Column(Modifier.weight(1f)) {
                    Tile(pin.name, listOfNotNull(pin.kindOf().label, pin.note.takeIf { it.isNotBlank() },
                        if (pin.done) "✓ Erledigt" else null).joinToString(" · "), done = pin.done) { edit(pin) }
                }
                TextButton(onClick = { focus(pin) }) { Text("Karte") }
            }
        }
    }
}
