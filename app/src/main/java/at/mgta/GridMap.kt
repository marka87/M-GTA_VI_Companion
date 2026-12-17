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

class Cluster(val members: List<Entry>) {
    val center = members.fold(Offset.Zero) { sum, row -> sum + row.point() } / members.size.toFloat()
    val count = members.size.toString()
}

class Clusters(points: List<Entry>, val step: Int) {
    private fun key(x: Int, y: Int) = x * 2048 + y
    private val cells = points.groupBy { key(it.x!!.toInt() / step, it.y!!.toInt() / step) }
        .mapValues { Cluster(it.value) }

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
fun ColumnScope.GridMap(results: List<Entry>, category: String, query: String, target: String?, player: Profile,
            filter: Group?, reset: (Group?) -> Unit, move: (Profile) -> Unit, open: (Entry) -> Unit, info: () -> Unit) {
    val all = remember(results) { results.filter { it.x != null } }
    val groups = remember(all) { all.distinctBy { it.category }.associate { it.category to it.group() } }
    val points = remember(all, filter) { all.filter { filter == null || groups[it.category] == filter } }
    val focus = remember(points, target) { points.find { it.id == target } }
    var x by rememberSaveable { mutableFloatStateOf(focus?.point()?.x ?: 512f) }
    var y by rememberSaveable { mutableFloatStateOf(focus?.point()?.y ?: 512f) }
    var zoom by rememberSaveable { mutableFloatStateOf(if (focus == null) 0f else 32f) }
    var hits by remember(points) { mutableStateOf<List<Entry>>(emptyList()) }
    var nearby by remember { mutableStateOf(false) }
    val position = if (player.x == null || player.y == null) null else Offset(player.x.toFloat(), player.y.toFloat())
    val density = LocalDensity.current
    val paint = remember(density) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = ink.toArgb()
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = with(density) { 12.dp.toPx() }
            isFakeBoldText = true
        }
    }
    fun resetAll() {
        reset(null)
        x = 512f
        y = 512f
        zoom = 0f
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
        item { FilterChip(filter == null && category.isBlank() && query.isBlank(), ::resetAll, { Text("Gesamt") }) }
        if (category.isNotBlank() || query.isNotBlank()) item {
            FilterChip(true, ::resetAll, { Text(listOf(category, query).filter { it.isNotBlank() }.joinToString(" · ") + " ×") })
        }
        items(Group.entries.drop(2)) { group ->
            FilterChip(filter == group, {
                reset(if (filter == group) null else group)
            }, { Text(group.label) }, leadingIcon = { Badge(group) })
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clipToBounds().background(base)) {
        val size = IntSize(constraints.maxWidth, constraints.maxHeight)
        val fit = remember(points, size, density) { overview(points, size, 36 * density.density) }
        fun camera() = if (zoom == 0f) fit else Camera(Offset(x, y), zoom, size)
        val level by remember(size, density, fit) {
            derivedStateOf { (log2(48 * density.density / camera().scale).roundToInt()).coerceIn(0, 9) }
        }
        val clustered = remember(points, focus) { if (focus == null) points else points - focus }
        val cells = remember(clustered, level) { Clusters(clustered, 1 shl level) }
        val latest by rememberUpdatedState(cells)
        Canvas(Modifier.fillMaxSize()
            .semantics { contentDescription = "Koordinatengrid · ${points.size} Orte. Halten für Position." }
            .pointerInput(size, fit) {
                detectTransformGestures { centroid, pan, scale, _ ->
                    val next = camera().transform(centroid, pan, scale)
                    x = next.origin.x
                    y = next.origin.y
                    zoom = next.zoom
                }
            }.pointerInput(size, player, focus, fit) {
                detectTapGestures(onLongPress = { tap ->
                    val p = camera().world(tap)
                    if (p.x in 0f..1024f && p.y in 0f..1024f) move(player.copy(x = p.x.toDouble(), y = p.y.toDouble()))
                }, onTap = { tap ->
                    val cam = camera()
                    var best = 23.dp.toPx()
                    var found = emptyList<Entry>()
                    latest.visible(cam, best) { cell, at ->
                        val distance = (tap - at).getDistance()
                        if (distance < best) {
                            best = distance
                            found = cell.members
                        }
                    }
                    hits = if (focus != null && (cam.screen(focus.point()) - tap).getDistance() <= 16.dp.toPx())
                        listOf(focus) + found else found
                })
            }) {
            val cam = camera()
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
            val radius = 16.dp.toPx()
            latest.visible(cam, radius) { cell, at ->
                val single = cell.members.singleOrNull()
                drawCircle(panel, radius, at)
                drawCircle(if (single == null) muted else groups.getValue(single.category).tint,
                    radius, at, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                if (single != null) symbol(groups.getValue(single.category), at, 19.dp.toPx())
                else drawContext.canvas.nativeCanvas.drawText(cell.count, at.x, at.y + paint.textSize * .36f, paint)
            }
            focus?.let {
                val at = cam.screen(it.point())
                drawCircle(accent, radius + 3.dp.toPx(), at)
                drawCircle(base, radius, at)
                symbol(groups.getValue(it.category), at, 20.dp.toPx())
            }
            position?.let {
                val at = cam.screen(it)
                drawCircle(ink, 9.dp.toPx(), at)
                drawCircle(rose, 6.dp.toPx(), at)
                drawCircle(base, 3.dp.toPx(), at)
            }
        }
        Text("${points.size} Orte · unbestätigt", Modifier.background(panel).padding(5.dp),
            color = ink, style = MaterialTheme.typography.labelSmall)
        Text("Open GTA 6 Map · CC BY 4.0 ⓘ", Modifier.align(Alignment.BottomStart)
            .background(panel).clickable(onClick = info).padding(7.dp), color = accent,
            style = MaterialTheme.typography.labelMedium)
    }
    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clickable(enabled = position != null) {
            position?.let {
                x = it.x
                y = it.y
                zoom = max(zoom, 16f)
            }
        }) {
            Caption(player.coordinates())
            if (position == null) Caption("Zum Setzen gedrückt halten")
        }
        if (position != null) {
            TextButton(onClick = { nearby = true }, enabled = points.isNotEmpty()) { Text("Nähe") }
            TextButton(onClick = { move(player.copy(x = null, y = null)) }) { Text("Löschen") }
        }
    }
    if (hits.isNotEmpty() || nearby) {
        fun dismiss() {
            hits = emptyList()
            nearby = false
        }
        ModalBottomSheet(onDismissRequest = ::dismiss, containerColor = panel) {
            val list = remember(hits, position, nearby) {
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
                    Tile(row.title, fields.distinct().joinToString(" · "), groups[row.category]) {
                        dismiss()
                        open(row)
                    }
                }
            }
        }
    }
}
