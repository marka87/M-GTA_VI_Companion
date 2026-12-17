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
import androidx.compose.ui.geometry.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

private fun Entry.point() = Offset(x!!.toFloat(), y!!.toFloat())

@Composable
fun ColumnScope.GridMap(results: List<Entry>, category: String, query: String, target: String?, player: Profile,
            reset: () -> Unit, move: (Profile) -> Unit, open: (Entry) -> Unit) {
    val points = remember(results) { results.filter { it.x != null } }
    val focus = remember(points, target) { points.find { it.id == target } }
    val middle = Offset(512f, 512f)
    var centerX by rememberSaveable(focus) { mutableFloatStateOf(focus?.point()?.x ?: middle.x) }
    var centerY by rememberSaveable(focus) { mutableFloatStateOf(focus?.point()?.y ?: middle.y) }
    fun origin() = Offset(centerX, centerY)
    var zoom by rememberSaveable(focus) { mutableFloatStateOf(if (focus == null) 1f else 16f) }
    var hits by remember(points, focus) { mutableStateOf(listOfNotNull(focus)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Caption("${points.size} Orte · ${category.ifEmpty { "Alle" }}")
        Spacer(Modifier.weight(1f))
        TextButton(onClick = {
            reset()
            centerX = middle.x
            centerY = middle.y
            zoom = 1f
            hits = emptyList()
        }) { Text("Gesamt") }
    }
    if (query.isNotBlank()) Caption("Suche · $query")
    Caption("Ziehen & zoomen · Tippen für Orte · Halten für Position")
    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.aspectRatio(1f).background(Color(0xFF101F2D))
            .semantics { contentDescription = "Koordinatengrid mit ${points.size} Orten" }
            .pointerInput(focus) {
                detectTransformGestures { centroid, pan, scale, _ ->
                    val old = zoom
                    zoom = (zoom * scale).coerceIn(1f, 128f)
                    val pivot = centroid - Offset(size.width / 2f, size.height / 2f)
                    val next = origin() + (pivot / old - (pivot + pan) / zoom) * (1024f / size.width)
                    val edge = 512f / zoom
                    centerX = next.x.coerceIn(edge, 1024f - edge)
                    centerY = next.y.coerceIn(edge, 1024f - edge)
                }
            }.pointerInput(points, player) {
                fun world(p: Offset) = origin() + (p - Offset(size.width / 2f, size.height / 2f)) *
                    (1024f / (size.width * zoom))
                detectTapGestures(onLongPress = { tap ->
                    val pos = world(tap)
                    move(player.copy(x = pos.x.toDouble(), y = pos.y.toDouble()))
                }, onTap = { tap ->
                    val pos = world(tap)
                    val radius = 20.dp.toPx() * 1024 / (size.width * zoom)
                    hits = points.filter { (it.point() - pos).getDistance() <= radius }
                        .sortedBy { (it.point() - pos).getDistanceSquared() }
                })
            }) {
            val scale = size.width * zoom / 1024
            fun screen(pos: Offset) = size.center + (pos - origin()) * scale
            val step = when {
                zoom >= 32 -> 4
                zoom >= 8 -> 16
                else -> 64
            }
            for (i in 0..1024 step step) {
                val p = screen(Offset(i.toFloat(), i.toFloat()))
                val line = if (i % (step * 4) == 0) Color(0xFF35556A) else Color(0xFF203649)
                drawLine(line, Offset(p.x, 0f), Offset(p.x, size.height))
                drawLine(line, Offset(0f, p.y), Offset(size.width, p.y))
            }
            val radius = zoom.coerceIn(1.3f, 4f).dp.toPx()
            for (row in points) {
                val pos = screen(row.point())
                if (pos.x in 0f..size.width && pos.y in 0f..size.height) drawCircle(mint.copy(alpha = .7f), radius, pos)
            }
            focus?.let { drawCircle(coral, 8.dp.toPx(), screen(it.point())) }
            if (player.x != null && player.y != null) {
                val pos = screen(Offset(player.x.toFloat(), player.y.toFloat()))
                drawCircle(Color.White, 9.dp.toPx(), pos)
                drawCircle(Color(0xFF4352EF), 6.dp.toPx(), pos)
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(player.coordinates(), Modifier.weight(1f))
        TextButton(onClick = { move(player.copy(x = null, y = null)) }, enabled = player.x != null) {
            Text("Löschen")
        }
    }
    Caption("Open GTA 6 Map · CC BY 4.0 · Grid 0–1024")
    if (hits.isNotEmpty()) {
        LazyColumn(Modifier.heightIn(max = 132.dp)) {
            items(hits, key = { it.id }) { row ->
                TextButton(onClick = { open(row) }, modifier = Modifier.fillMaxWidth()) {
                    Text("${row.title} · ${row.category} ›")
                }
            }
        }
    }
}
