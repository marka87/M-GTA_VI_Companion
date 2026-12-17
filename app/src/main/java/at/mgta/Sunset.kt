package at.mgta

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.semantics.*

private fun DrawScope.palm(x: Float, y: Float, h: Float) {
    translate(x, y) {
        scale(h / 100, Offset.Zero) {
            drawPath(Path().apply {
                moveTo(-3f, 0f)
                quadraticTo(-5f, 50f, 20f, 120f)
                lineTo(32f, 120f)
                quadraticTo(0f, 50f, 2f, 0f)
            }, base)
            for (angle in listOf(-38f, -9f, 23f, 55f, 103f, 139f, 171f, 202f)) rotate(angle, Offset.Zero) {
                drawPath(Path().apply {
                    moveTo(0f, 0f)
                    quadraticTo(26f, -21f, 53f, 17f)
                    for (i in 12 downTo 1) {
                        val u = i * 4f
                        val v = u * u / 48 - u * .8f
                        lineTo(u, v)
                        lineTo(u + 1, v + 7)
                    }
                }, base)
            }
        }
    }
}

@Composable
fun Sunset(title: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).drawBehind {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(raised, rose, Group.Estate.tint, rose, raised)))
        val sun = w * (if (title == "Story") .64f else .73f)
        drawCircle(Group.Main.tint, h * .31f, Offset(sun, h * .51f))
        repeat(34) { i ->
            val x = i * w / 34
            val top = h * (.76f - ((i * 13 + title.length) % 17) / 45f)
            drawRect(raised, Offset(x, top), Size(w / 33, h * .84f - top))
            drawRect(panel, Offset(x + 2, top - 4), Size(w / 54, 5f))
            repeat(6) { j ->
                if (top + j * 7 < h * .78f) drawRect(accent, Offset(x + 4, top + j * 7 + 4), Size(3f, 3f))
            }
        }
        repeat(9) { drawLine(Group.Main.tint, Offset(sun - it * 2, h * (.85f + it * .015f)),
            Offset(sun + 25 - it, h * (.85f + it * .015f)), 2f) }
        palm(w * .88f, h * .17f, h)
        palm(w * .97f, h * .52f, h * .6f)
        drawRect(Brush.horizontalGradient(0f to base, .38f to base.copy(.9f), .8f to Color.Transparent))
    }.padding(12.dp)) {
        Text("M / VI   Companion", color = rose, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold)
        Text(title, Modifier.clearAndSetSemantics { heading(); contentDescription = title }, fontSize = 32.sp, lineHeight = 38.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Black)
        Spacer(Modifier.width(90.dp).height(3.dp).background(Brush.horizontalGradient(listOf(rose, accent))))
    }
}

@Composable
fun Hero(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(raised, panel, rose.copy(.22f))),
        RoundedCornerShape(16.dp)).padding(12.dp), gap, content = content)
}

data class CardLink(val title: String, val count: String, val group: Group, val click: () -> Unit)

@Composable
fun Categories(cards: List<CardLink>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth.value / (142 * androidx.compose.ui.platform.LocalDensity.current.fontScale)).toInt().coerceIn(1, 4)
        Column(verticalArrangement = gap) {
            cards.chunked(columns).forEach { batch ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = gap) {
                    batch.forEach { card ->
                        val tint = card.group.tint
                        Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(panel, tint.copy(.34f))))
                            .border(1.dp, tint.copy(.6f), RoundedCornerShape(12.dp))
                            .drawBehind {
                                val unit = 1.dp.toPx()
                                translate(size.width - 54 * unit, 6 * unit) {
                                    scale(unit, Offset.Zero) {
                                        when (card.group) {
                                            Group.Collect -> palm(40f, 9f, 32f)
                                            Group.Car -> {
                                                drawPath(Path().apply {
                                                    moveTo(0f, 27f)
                                                    lineTo(2f, 19f)
                                                    lineTo(14f, 17f)
                                                    lineTo(23f, 10f)
                                                    lineTo(39f, 10f)
                                                    lineTo(46f, 17f)
                                                    lineTo(51f, 18f)
                                                    lineTo(51f, 27f)
                                                    close()
                                                }, base)
                                                drawLine(tint, Offset(3f, 21f), Offset(10f, 21f), 2f)
                                                for (x in listOf(12f, 41f)) {
                                                    drawCircle(base, 6f, Offset(x, 27f))
                                                    drawCircle(tint, 3f, Offset(x, 27f), style = Stroke(1f))
                                                }
                                            }
                                            Group.Estate -> {
                                                for (i in 0..2) {
                                                    val at = Offset(18f - i * 6, 6f + i * 10)
                                                    drawRect(base, at, Size(32f, 10f))
                                                    drawLine(tint, at, at + Offset(32f, 0f), 1f)
                                                }
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                            .clickable(onClick = card.click).padding(10.dp)) {
                            Row(horizontalArrangement = gap) {
                                Badge(card.group)
                                Text(card.count, color = tint, style = MaterialTheme.typography.titleLarge)
                            }
                            Text(card.title, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressBlock(play: Play) {
    Hero {
        for (side in listOf(false, true)) {
            val rows = play.missions.filter { it.optional() == side }
            val done = rows.count { play.progress[it.id] == Status.Erledigt }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = gap) {
                Canvas(Modifier.size(28.dp)) {
                    drawCircle(line, style = Stroke(3.dp.toPx()))
                    drawArc(if (side) rose else Group.Main.tint, -90f, 360f * done / rows.size.coerceAtLeast(1),
                        false, style = Stroke(3.dp.toPx()))
                }
                Meter(if (side) "Nebenmissionen" else "Hauptmissionen", done, rows.size)
            }
        }
    }
}

fun collectionGroup(label: String) = when {
    "Fahrzeug" in label -> Group.Car
    "Waffen" in label -> Group.Weapon
    "Immobilien" in label -> Group.Estate
    "Aktivitäten" in label -> Group.Activity
    "Fundorte" in label && "Weitere" in label || label == "Gefunden" -> Group.Cash
    else -> Group.Collect
}
