package at.mgta

import androidx.compose.foundation.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.IntSize
import kotlin.math.*

fun Entry.point() = Offset(x!!.toFloat(), y!!.toFloat())

data class Camera(val origin: Offset, val zoom: Float, val size: IntSize) {
    val scale = min(size.width, size.height).coerceAtLeast(1) * zoom / 1024f
    private val middle = Offset(size.width / 2f, size.height / 2f)
    fun screen(pos: Offset) = middle + (pos - origin) * scale
    fun world(pos: Offset) = origin + (pos - middle) / scale

    fun transform(pivot: Offset, pan: Offset, factor: Float): Camera {
        val next = copy(zoom = (zoom * factor).coerceIn(1f, 256f))
        val center = origin + world(pivot) - next.world(pivot + pan)
        fun clamp(value: Float, length: Int): Float {
            val edge = min(512f, length / (2 * next.scale))
            return value.coerceIn(edge, 1024f - edge)
        }
        return next.copy(origin = Offset(clamp(center.x, size.width), clamp(center.y, size.height)))
    }
}

fun overview(points: List<Entry>, size: IntSize, margin: Float): Camera {
    val world = Camera(Offset(512f, 512f), 1f, size)
    if (points.isEmpty()) return world
    val left = points.minOf { it.x!! }.toFloat()
    val right = points.maxOf { it.x!! }.toFloat()
    val top = points.minOf { it.y!! }.toFloat()
    val bottom = points.maxOf { it.y!! }.toFloat()
    val scale = min((size.width - margin * 2) / max(1f, right - left),
        (size.height - margin * 2) / max(1f, bottom - top))
    return Camera(Offset((left + right) / 2, (top + bottom) / 2),
        (scale / world.scale).coerceIn(1f, 32f), size)
}

class Cluster(val members: List<Entry>, anchor: Offset? = null) {
    fun tint(groups: Map<String, Group>): Color {
        val group = groups.getValue(members.first().category)
        return if (members.all { groups[it.category] == group }) group.tint else muted
    }
    val center = anchor ?: members.fold(Offset.Zero) { sum, row -> sum + row.point() } / members.size.toFloat()
    val count = members.size.toString()
}

class Clusters(points: List<Entry>, val step: Int) {
    private fun key(x: Int, y: Int) = x * 2048 + y
    private val cells: Map<Int, Cluster>

    init {
        // Merge close neighbours across cell edges, keeping the anchor inside its indexed cell.
        val buckets = points.groupBy { key(it.x!!.toInt() / step, it.y!!.toInt() / step) }
        val anchors = mutableMapOf<Int, Offset>()
        val merged = mutableMapOf<Int, MutableList<Entry>>()
        for ((id, rows) in buckets) {
            val center = Cluster(rows).center
            val x = id / 2048
            val y = id % 2048
            var owner = id
            for (i in x-1..x+1) for (j in y-1..y+1) {
                val neighbor = anchors[key(i,j)] ?: continue
                if ((neighbor - center).getDistance() < step * .7f) owner = key(i,j)
            }
            if (owner == id) anchors[id] = center
            merged.getOrPut(owner) { mutableListOf() }.addAll(rows)
        }
        cells = merged.mapValues { (id, rows) -> Cluster(rows, anchors.getValue(id)) }
    }

    fun visible(camera: Camera, margin: Float, draw: (Cluster, Offset) -> Unit) {
        val start = camera.world(Offset(-margin, -margin))
        val end = camera.world(Offset(camera.size.width + margin, camera.size.height + margin))
        fun range(a: Float, b: Float) = max(0, a.toInt() / step)..min(1024 / step, b.toInt() / step)
        val ys = range(start.y, end.y)
        for (x in range(start.x, end.x)) for (y in ys) {
            val cell = cells[key(x, y)] ?: continue
            draw(cell, camera.screen(cell.center))
        }
    }
}

fun nearest(points: List<Entry>, pos: Offset) = points.sortedBy { (it.point() - pos).getDistanceSquared() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColumnScope.GridMap(index: DiscoverIndex, progress: Map<String, Status>, results: List<Entry>, search: Set<String>?, target: String?, request: Int,
            player: Profile, marks: Map<String, Mark>, maps: MapPackages, reset: () -> Unit,
            move: (Profile) -> Unit, open: (Entry) -> Unit, info: () -> Unit,
            updateMark: (Mark) -> Unit, pins: List<Pin> = emptyList(), savePin: (Pin) -> Unit = {}, deletePin: (Pin) -> Unit = {}) {
    val all = remember(results) { results.filter { it.x != null } }
    val groups = remember(all) { all.distinctBy { it.category }.associate { it.category to it.group() } }
    val available = Group.entries.drop(2)
    var selected by remember { mutableStateOf(maps.view.groups) }
    var hide by remember { mutableStateOf(maps.view.hide) }
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(request) { if (target != null) query = "" }
    val acquisition = maps.view.filters["map"]
    val points = remember(acquisition, index, progress, all, selected, hide, marks, search, target, query) {
        all.filter { row ->
            val mark = marks[row.id]
            row.id == target || (acquisition == null || acquisition.matches(index.options[row.id].orEmpty(), mark, progress)) && row.title.contains(query.trim(), ignoreCase = true) && (if (search != null && target == null) row.id in search
                else groups[row.category] in selected) && (!hide || mark?.found != true && mark?.completed != true)
        }
    }
    val focus = remember(points, target) { points.find { it.id == target } }
    var showPins by remember { mutableStateOf(maps.view.pins) }
    val focusPin = remember(pins, target) { pins.find { "pin:${it.id}" == target } }
    var editing by remember { mutableStateOf<Pin?>(null) }
    var moving by remember { mutableStateOf<Pin?>(null) }
    var pressed by remember { mutableStateOf<Offset?>(null) }
    var x by remember { mutableFloatStateOf(maps.view.x) }
    var y by remember { mutableFloatStateOf(maps.view.y) }
    var zoom by remember { mutableFloatStateOf(maps.view.zoom) }
    var applied by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(request) {
        if (focus != null && applied != request) {
            x = focus.point().x
            y = focus.point().y
            zoom = 32f
            applied = request
        }
        if (focusPin != null && applied != request) {
            x = focusPin.x.toFloat()
            y = focusPin.y.toFloat()
            zoom = 32f
            showPins = true
            applied = request
        }
    }
    var hits by remember(points) { mutableStateOf<List<Entry>>(emptyList()) }
    var nearby by remember { mutableStateOf(false) }
    val position = if (player.x == null || player.y == null) null else Offset(player.x.toFloat(), player.y.toFloat())
    val density = LocalDensity.current
    val paint = remember(density) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = ink.toArgb()
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = with(density) { 11.dp.toPx() }
            isFakeBoldText = true
        }
    }
    val mapsContext = androidx.compose.ui.platform.LocalContext.current
    val active = maps.active
    val custom = search != null || target != null
    var filters by rememberSaveable { mutableStateOf(false) }
    // A detail focus or a search is temporary and must not overwrite the normal map.
    DisposableEffect(custom) {
        onDispose { if (!custom) maps.saveView(MapViewPrefs(selected, hide, showPins, x, y, zoom, filters = maps.view.filters)) }
    }
    LaunchedEffect(custom, selected, hide, showPins, x, y, zoom) {
        if (!custom) {
            kotlinx.coroutines.delay(250)
            maps.saveView(MapViewPrefs(selected, hide, showPins, x, y, zoom, filters = maps.view.filters))
        }
    }
    fun choose(next: List<Group>) {
        selected = next
        reset()
    }
    var searching by rememberSaveable { mutableStateOf(false) }
    if (searching) OutlinedTextField(query, { query = it; if (custom) reset() }, Modifier.fillMaxWidth(),
        singleLine = true, placeholder = { Text("Fundort suchen") })
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconButton(onClick = { searching = !searching; query = "" }) {
            Icon(if (searching) Icons.Default.Close else Icons.Default.Search, if (searching) "Schließen" else "Suche")
        }
        var layers by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { layers = true }) {
                Icon(Icons.AutoMirrored.Filled.List, "Kartenebene")
                Text(active?.displayName ?: "Grid", maxLines = 1, modifier = Modifier.widthIn(max = 94.dp),
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            DropdownMenu(layers, { layers = false }) {
                DropdownMenuItem({ Text("Koordinatengrid") }, { maps.select(null); layers = false })
                maps.installed.filter { it.minZoom >= 0 }.forEach { map ->
                    DropdownMenuItem({ Text(map.displayName) }, { maps.select(map); layers = false })
                }
            }
        }
        TextButton(onClick = { filters = true }) {
            val label = when {
                target != null -> "Fokus"
                search != null -> "Suche"
                else -> "${selected.size}/${available.size}"
            }
            Icon(androidx.compose.ui.res.painterResource(R.drawable.filter), "Kartenfilter")
            Text(label + if (hide) " · offen" else "")
        }
        IconButton(onClick = { zoom = 0f }) { Icon(androidx.compose.ui.res.painterResource(R.drawable.overview), "Gesamtansicht") }
    }
    if (!filters) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = gap) {
        FilterChip(!custom && selected == available, { choose(available) }, { Text("Alle") })
        available.forEach { g ->
            FilterChip(!custom && selected == listOf(g), { choose(listOf(g)) }, { Text(g.label) }, leadingIcon = { Badge(g) })
        }
    }
    if (filters) {
        AlertDialog(onDismissRequest = { filters = false }, containerColor = panel,
            title = { Text("Kartenfilter") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    AcquisitionControls(maps, "map") { if (target != null) reset() }
                    Caption("Karte gedrückt halten, um die Position oder einen Marker zu setzen.")
                    FlowRow(horizontalArrangement = gap) {
                        FilterChip(!custom && selected.size == available.size, { choose(available) }, { Text("Alle") })
                        FilterChip(!custom && selected.isEmpty(), { choose(emptyList()) }, { Text("Keine") })
                        FilterChip(hide, { hide = !hide; if (target != null) reset() }, { Text("Nur offene") })
                        FilterChip(showPins, { showPins = !showPins }, { Text("◆ Eigene Marker · ${pins.size}") })
                        if (custom) FilterChip(true, { choose(available) },
                            { Text(if (target != null) "Fokus ×" else "Suche ×") })
                    }
                    for (group in available) {
                        val checked = !custom && group in selected
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(checked, role = Role.Checkbox) { on ->
                                choose(when {
                                    custom -> listOf(group)
                                    on -> selected + group
                                    else -> selected - group
                                })
                            }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = gap) {
                            Badge(group)
                            Text(group.label, Modifier.weight(1f))
                            Checkbox(checked, onCheckedChange = null)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { filters = false }) { Text("Fertig · ${points.size} Orte") } })
    }
    val pinForm = editing
    if (pinForm != null) Box(Modifier.fillMaxWidth().weight(1f)) {
        PinEditor(pinForm, savePin, deletePin, move = { moving = it }, focus = null, close = { editing = null })
    } else BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clipToBounds().background(base)) {
        val size = IntSize(constraints.maxWidth, constraints.maxHeight)
        val fit = remember(points, size, density) { overview(points, size, 36 * density.density) }
        fun camera() = if (zoom == 0f) fit else Camera(Offset(x, y), zoom, size)
        val level by remember(size, density, fit) {
            derivedStateOf { (ceil(log2(47 * density.density / camera().scale)).toInt()).coerceIn(0, 9) }
        }
        val clustered = remember(points, focus) { if (focus == null) points else points - focus }
        val cells = remember(clustered, level) { Clusters(clustered, 1 shl level) }
        val latest by rememberUpdatedState(cells)
        if (active != null) RasterBackground(active.file, camera()) {
            if (maps.active == active) {
                maps.select(null)
                android.widget.Toast.makeText(mapsContext, "Kartenfehler · Grid aktiviert", android.widget.Toast.LENGTH_LONG).show()
            }
        }
        Canvas(Modifier.fillMaxSize()
            .semantics { contentDescription = "${active?.displayName ?: "Koordinatengrid"} · ${points.size} Orte. Halten für Position." }
            .pointerInput(size, fit) {
                detectTransformGestures { centroid, pan, scale, _ ->
                    val next = camera().transform(centroid, pan, scale)
                    x = next.origin.x
                    y = next.origin.y
                    zoom = next.zoom
                }
            }.pointerInput(size, player, focus, fit, points, pins, showPins, moving) {
                detectTapGestures(onLongPress = { tap ->
                    val p = camera().world(tap)
                    if (p.x in 0f..1024f && p.y in 0f..1024f) pressed = p
                }, onTap = { tap ->
                    val cam = camera()
                    moving?.let { pin ->
                        val p = cam.world(tap)
                        if (p.x in 0f..1024f && p.y in 0f..1024f)
                            savePin(pin.copy(x = p.x.toDouble(), y = p.y.toDouble(), updated = System.currentTimeMillis()))
                        moving = null
                        return@detectTapGestures
                    }
                    if (showPins) pins.minByOrNull { (cam.screen(Offset(it.x.toFloat(), it.y.toFloat())) - tap).getDistance() }
                        ?.takeIf { (cam.screen(Offset(it.x.toFloat(), it.y.toFloat())) - tap).getDistance() < 24.dp.toPx() }
                        ?.let { editing = it; return@detectTapGestures }
                    var best = 24.dp.toPx()
                    var found = emptyList<Entry>()
                    latest.visible(cam, best) { cell, at ->
                        val distance = (tap - at).getDistance()
                        if (distance < best) {
                            best = distance
                            found = cell.members
                        }
                    }
                    if (found.size > 1 && cam.zoom < 256f &&
                        (focus == null || (cam.screen(focus.point()) - tap).getDistance() > 16.dp.toPx())) {
                        val center = Cluster(found).center
                        x = center.x
                        y = center.y
                        zoom = min(256f, cam.zoom * 4)
                        return@detectTapGestures
                    }
                    hits = if (focus != null && (cam.screen(focus.point()) - tap).getDistance() <= 16.dp.toPx())
                        (listOf(focus) + found).distinctBy { it.id } else found
                })
            }) {
            val cam = camera()
            if (active == null) {
                val spacing = latest.step
                val start = cam.screen(Offset.Zero)
                val end = cam.screen(Offset(1024f, 1024f))
                val bounds = cam.world(Offset.Zero)
                val limit = cam.world(Offset(size.width.toFloat(), size.height.toFloat()))
                fun ticks(a: Float, b: Float) = (max(0, a.toInt() / spacing) * spacing)..min(b.toInt(), 1024) step spacing
                for (i in ticks(bounds.x, limit.x)) {
                    val px = start.x + i * cam.scale
                    drawLine(line, Offset(px, start.y), Offset(px, end.y))
                }
                for (i in ticks(bounds.y, limit.y)) {
                    val py = start.y + i * cam.scale
                    drawLine(line, Offset(start.x, py), Offset(end.x, py))
                }
            }
            val radius = 14.dp.toPx()
            latest.visible(cam, radius) { cell, at ->
                val single = cell.members.singleOrNull()
                if (single != null && hits.singleOrNull()?.id == single.id) drawCircle(accent, radius + 5.dp.toPx(), at)
                val finished = single != null && marks[single.id]?.let { it.found || it.completed } == true
                if (finished) {
                    drawCircle(Tone.Done.color, radius + 3.dp.toPx(), at)
                }
                drawCircle(panel, radius, at)
                drawCircle(cell.tint(groups),
                    radius, at, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                if (single != null) symbol(groups.getValue(single.category), at, 17.dp.toPx())
                else drawContext.canvas.nativeCanvas.drawText(cell.count, at.x, at.y + paint.textSize * .36f, paint)
                if (finished) {
                    val tick = at + Offset(radius, -radius)
                    drawCircle(Tone.Done.color, radius * .56f, tick)
                    drawLine(base, tick - Offset(4.dp.toPx(), 0f), tick + Offset(0f, 3.dp.toPx()), 2.dp.toPx())
                    drawLine(base, tick + Offset(0f, 3.dp.toPx()), tick + Offset(4.dp.toPx(), -4.dp.toPx()), 2.dp.toPx())
                }
            }
            focus?.let {
                val at = cam.screen(it.point())
                drawCircle(accent, radius + 3.dp.toPx(), at)
                drawCircle(base, radius, at)
                symbol(groups.getValue(it.category), at, 18.dp.toPx())
            }
            if (showPins) for (pin in pins) {
                val at = cam.screen(Offset(pin.x.toFloat(), pin.y.toFloat()))
                if (at.x in -40f..size.width + 40f && at.y in -40f..size.height + 40f)
                    pinMark(pin, at, (if (focusPin == pin) 26 else 20).dp.toPx())
            }
            position?.let {
                val at = cam.screen(it)
                // Highlights the "In der Nähe" radius of Smart Nearby, in grid units.
                drawCircle(rose.copy(alpha = .5f), (Closeness.Nah.limit * cam.scale).toFloat(), at,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                drawCircle(ink, 9.dp.toPx(), at)
                drawCircle(rose, 6.dp.toPx(), at)
                drawCircle(base, 3.dp.toPx(), at)
            }
        }
        Column(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).background(panel, RoundedCornerShape(14.dp))) {
            IconButton(onClick = {
                if (position == null) pressed = camera().origin
                else {
                    x = position.x
                    y = position.y
                    zoom = max(zoom, 16f)
                }
            }) { Icon(Icons.Default.LocationOn, if (position == null) "Position in Kartenmitte setzen" else "Zu meiner Position", tint = accent) }
            for (factor in listOf(2f, .5f)) IconButton(onClick = {
                val current = camera()
                x = current.origin.x
                y = current.origin.y
                zoom = (current.zoom * factor).coerceIn(1f, 256f)
            }) { Text(if (factor > 1) "+" else "−", style = MaterialTheme.typography.titleLarge) }
        }
        Text(if (moving != null) "Neue Position für „${moving?.name}“ antippen" else "${points.size} Orte · $communityNotice",
            Modifier.background(panel).padding(5.dp), color = if (moving != null) accent else ink,
            style = MaterialTheme.typography.labelSmall)
        Text("Open GTA 6 Map · CC BY 4.0 ⓘ", Modifier.align(Alignment.BottomStart)
            .clickable(onClick = info).heightIn(min = 48.dp).wrapContentHeight(Alignment.Bottom).background(panel).padding(6.dp), color = accent,
            style = MaterialTheme.typography.labelMedium)
    }
    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (position == null) {
            Text("Position nicht gesetzt", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = { filters = true }) { Text("Hilfe & Filter") }
        } else Text("Position gesetzt", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
        if (position != null) {
            TextButton(onClick = { nearby = true }, enabled = points.isNotEmpty()) { Text("Nähe") }
            TextButton(onClick = { move(player.copy(x = null, y = null)) }) { Text("Löschen") }
        }
    }
    pressed?.let { p ->
        AlertDialog(onDismissRequest = { pressed = null }, containerColor = panel,
            title = { Text("An dieser Stelle") }, text = { Caption("Grid · X %.1f   Y %.1f".format(p.x, p.y)) },
            confirmButton = {
                Column {
                    TextButton(onClick = {
                        move(player.copy(x = p.x.toDouble(), y = p.y.toDouble()))
                        pressed = null
                    }) { Text("Spielerposition setzen") }
                    TextButton(onClick = {
                        val now = System.currentTimeMillis()
                        editing = Pin(profile = player.id, name = "", x = p.x.toDouble(), y = p.y.toDouble(), created = now, updated = now)
                        pressed = null
                    }) { Text("Eigenen Marker erstellen") }
                    TextButton(onClick = { pressed = null }) { Text("Abbrechen") }
                }
            })
    }
    if (hits.isNotEmpty() || nearby) {
        fun dismiss() {
            hits = emptyList()
            nearby = false
        }
        ModalBottomSheet(onDismissRequest = ::dismiss, containerColor = panel) {
            val list = remember(hits, position, nearby, points) {
                val selected = if (nearby) points else hits
                if (position != null) nearest(selected, position) else selected
            }
            LazyColumn(Modifier.padding(horizontal = 14.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    Text(if (position == null) "Fundorte · ${list.size}" else "Nach Nähe · relative Grid-Einheiten")
                    if (!nearby && hits.size > 1 && zoom < 256f) {
                        Button(onClick = {
                            val center = Cluster(hits).center
                            x = center.x
                            y = center.y
                            zoom = min(256f, max(zoom, 2f) * 4)
                            dismiss()
                        }) { Text("Gruppe vergrößern") }
                    }
                }
                items(list, key = { it.id }) { row ->
                    val data = remember(row) { JSONObject(row.payload) }
                    val distance = position?.let { "Δ %.2f".format((row.point() - it).getDistance()) }
                    val fields = listOfNotNull(row.category, data.value("typeDe") ?: data.value("type"),
                        data.value("area"), distance, data.value("reportedPrice")?.let { "Preis $it" })
                    val mark = marks[row.id] ?: Mark(player.id, row.id)
                    Tile(row.title, fields.distinct().joinToString(" · "), groups[row.category], done = mark.found) {
                        dismiss()
                        open(row)
                    }
                    if (list.size == 1) Row {
                        Button(onClick = { dismiss(); open(row) }) { Text("Details") }
                        TextButton(onClick = { updateMark(mark.copy(found = !mark.found)) }) {
                            Text(if (mark.found) "✓ Gefunden" else "○ Offen")
                        }
                    }
                }
            }
        }
    }
}
