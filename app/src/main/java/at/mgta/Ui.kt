package at.mgta

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Semantic state colors: green done, coral active, neutral unknown, rose real restrictions. */
enum class Tone(val color: Color) { Done(Group.Cash.tint), Active(accent), Neutral(muted), Warn(rose) }

/** Grouped block with a heading and its content below; keeps headings and long texts apart. */
@Composable
fun Section(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Heading(title)
        content()
    }
}

/** Label above value instead of "Label · long text" on one line. */
@Composable
fun Field(label: String, value: String) {
    Column {
        Text(label, color = muted, style = MaterialTheme.typography.labelMedium)
        Text(value)
    }
}

/** Status with symbol and text, so it never depends on color alone. */
@Composable
fun State(symbol: String, text: String, tone: Tone) {
    Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(symbol, Modifier.clearAndSetSemantics {}, color = tone.color, fontWeight = FontWeight.Bold)
        Text(text, color = if (tone == Tone.Neutral) muted else ink)
    }
}

/** Secondary information, collapsed by default. */
@Composable
fun Expandable(title: String, key: String, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(key) { mutableStateOf(false) }
    TextButton(onClick = { open = !open }) { Text((if (open) "▾ " else "▸ ") + title) }
    if (open) Column(verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
}

/** Progress row for numeric values with a known total. */
@Composable
fun Meter(label: String, done: Int, total: Int, tone: Tone = Tone.Active, tint: Color = tone.color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row {
            Text(label, Modifier.weight(1f))
            Text("$done/$total", style = MaterialTheme.typography.titleMedium, color = if (total in 1..done) Tone.Done.color else ink)
        }
        ProgressTrack(done, total, if (total in 1..done) Tone.Done.color else tint)
    }
}

@Composable
fun ProgressTrack(done: Int, total: Int, tint: Color) {
    Box(Modifier.fillMaxWidth().height(4.dp).background(line)) {
        if (total > 0 && done > 0) Spacer(Modifier.fillMaxHeight()
            .fillMaxWidth(done.coerceAtMost(total).toFloat() / total).background(tint))
    }
}
