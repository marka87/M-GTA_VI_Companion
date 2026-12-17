package at.mgta

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
fun Sunset(title: String, search: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).drawBehind {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(raised, rose, Group.Estate.tint, rose, raised)))
        val sun = w * (if (title == "Story") .64f else .73f)
        drawCircle(Group.Main.tint, h * .31f, Offset(sun, h * .51f))
        val coast = title == "Entdecken"
        val boulevard = title == "Home"
        val towers = if (coast) 18 else 34
        repeat(24) { i ->
            val y = h * (.72f - (i * 7 % 13) * .029f)
            drawRect(rose.copy(.55f), Offset(i * w / 24, y), Size(w / 23, h * .82f - y))
        }
        repeat(towers) { i ->
            val x = i * w / towers
            val top = h * (.76f - ((i * 13 + title.length) % 17) / 45f)
            if (coast && i < 13) return@repeat
            drawRect(raised, Offset(x, top), Size(w / towers + 1, h * .84f - top))
            drawRect(panel, Offset(x + 2, top - 4), Size(w / 54, 5f))
            repeat(6) { j ->
                if (top + j * 7 < h * .78f) drawRect(accent, Offset(x + 4, top + j * 7 + 4), Size(3f, 3f))
            }
        }
        repeat(9) { drawLine(Group.Main.tint, Offset(sun - it * 2, h * (.85f + it * .015f)),
            Offset(sun + 25 - it, h * (.85f + it * .015f)), 2f) }
        if (boulevard || title == "Mein Spiel") {
            val x = w * if (boulevard) .68f else .82f
            repeat(5) { floor ->
                val origin = Offset(x - floor * h * .035f, h * (.28f + floor * .115f))
                val width = h * (.33f + floor * .07f)
                drawRect(panel, origin, Size(width, h * .12f))
                drawLine(accent, origin, origin + Offset(width, 0f), h * .015f)
                drawLine(rose, origin + Offset(0f, h * .04f), origin + Offset(width, h * .04f), h * .009f)
            }
        }
        if (boulevard) {
            drawPath(Path().apply {
                moveTo(w * .7f, h * .84f)
                lineTo(w * .78f, h * .84f)
                lineTo(w, h)
                lineTo(w * .41f, h)
            }, panel)
            drawLine(accent, Offset(w * .73f, h * .84f), Offset(w * .56f, h), 1.dp.toPx())
        }
        when (title) {
            "Entdecken" -> {
                palm(w * .87f, h * .13f, h)
                palm(w * .77f, h * .54f, h * .5f)
            }
            "Story" -> palm(w * .94f, h * .26f, h * .88f)
            "Home" -> palm(w * .57f, h * .23f, h * .7f)
            else -> palm(w * .63f, h * .38f, h * .74f)
        }
        drawRect(Brush.horizontalGradient(0f to base, .38f to base.copy(.9f), .8f to Color.Transparent))
    }.padding(horizontal = 10.dp, vertical = 7.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (search == null) "M / VI   Companion" else "Community · unbestätigt", style = MaterialTheme.typography.labelMedium, color = rose, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold)
                Text(title, Modifier.clearAndSetSemantics { heading(); contentDescription = title }, fontSize = 32.sp, lineHeight = 38.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(90.dp).height(3.dp).background(Brush.horizontalGradient(listOf(rose, accent))))
            }
            if (search != null) IconButton(onClick = search, modifier = Modifier.background(base.copy(.8f), RoundedCornerShape(14.dp))) {
                Icon(Icons.Default.Search, "Suche", tint = ink)
            }
        }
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
                        val favorite = card.title == "Favoriten"
                        val pin = card.title == View.Pins.label
                        val tint = if (favorite) Group.Secret.tint else card.group.tint
                        Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(panel, tint.copy(.34f))))
                            .border(1.dp, tint.copy(.6f), RoundedCornerShape(12.dp))
                            .clickable(onClick = card.click).padding(8.dp)) {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = gap) {
                                when {
                                    favorite -> Icon(Icons.Default.Favorite, null, tint = tint)
                                    pin -> Icon(Icons.Default.LocationOn, null, tint = tint)
                                    else -> Badge(card.group)
                                }
                                Text(card.count, color = tint, style = MaterialTheme.typography.titleMedium)
                                if (!favorite && !pin) Canvas(Modifier.weight(1f).height(28.dp).clipToBounds()) {
                                    val unit = minOf(size.width / 54, size.height / 36)
                                    if (unit <= 0f) return@Canvas
                                    translate(size.width - 54 * unit, 0f) {
                                        scale(unit, Offset.Zero) { vignette(card.group, tint) }
                                    }
                                }
                            }
                            Text(card.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.vignette(group: Group, tint: Color) {
    when (group) {
        Group.Collect -> {
            rotate(-12f, Offset(28f, 18f)) { drawRoundRect(base, Offset(10f, 3f), Size(21f, 29f), CornerRadius(3f)) }
            rotate(10f, Offset(28f, 18f)) {
                drawRoundRect(panel, Offset(23f, 2f), Size(22f, 30f), CornerRadius(3f))
                symbol(group, Offset(34f, 17f), 16f)
            }
        }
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
        Group.Cash -> {
            drawRoundRect(base, Offset(10f, 2f), Size(40f, 32f), CornerRadius(4f))
            drawCircle(tint, 9f, Offset(28f, 18f), style = Stroke(2f))
            repeat(3) { rotate(it * 120f, Offset(28f, 18f)) { drawLine(tint, Offset(28f, 18f), Offset(28f, 10f), 2f) } }
            drawLine(tint, Offset(44f, 10f), Offset(44f, 22f), 3f)
        }
        Group.Weapon -> {
            drawPath(androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M4 5H51V14H25L21 19H13L11 32H1L7 14H4Z").toPath(), base)
            drawLine(tint, Offset(11f, 8f), Offset(40f, 8f), 1f)
        }
        Group.Activity -> {
            drawLine(base, Offset(10f, 35f), Offset(15f, 2f), 3f)
            repeat(15) { i ->
                drawRect(if (i % 2 == 0) base else tint, Offset(15f + i % 5 * 6, 3f + i / 5 * 6), Size(6f, 6f))
            }
        }
        else -> {
            drawCircle(base, 16f, Offset(33f, 18f))
            symbol(group, Offset(33f, 18f), 22f)
        }
    }
}

@Composable
fun ProgressBlock(play: Play) {
    Hero {
        for (side in listOf(false, true)) {
            val rows = play.missions.filter { it.optional() == side }
            val done = rows.count { play.progress[it.id] == Status.Erledigt }
            Meter(if (side) "Nebenmissionen" else "Hauptmissionen", done, rows.size,
                tint = if (side) rose else Group.Main.tint)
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
