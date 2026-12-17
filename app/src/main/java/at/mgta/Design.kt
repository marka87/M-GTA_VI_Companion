package at.mgta

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

val base = Color(0xFF11101B)
val panel = Color(0xFF201C2D)
val accent = Color(0xFFFF6B78)
val rose = Color(0xFFF34F9B)
val ink = Color(0xFFFFF2DF)
val muted = Color(0xFFB9B2C5)
val line = Color(0xFF3D3549)
val raised = Color(0xFF30263C)
val appColors = darkColorScheme(
    background = base, surface = panel, onBackground = ink, onSurface = ink,
    primary = accent, onPrimary = base, secondary = rose, onSecondary = base,
    secondaryContainer = line, onSecondaryContainer = accent, onSurfaceVariant = muted,
    surfaceContainer = panel, surfaceContainerHigh = raised, error = Color(0xFFFF5965), primaryContainer = raised, onPrimaryContainer = ink, surfaceVariant = raised, surfaceContainerLow = panel, surfaceContainerHighest = line,
    outlineVariant = line, outline = muted, surfaceTint = Color.Transparent
)

enum class Group(val label: String, val tint: Color, path: String) {
    Main("Hauptmission", Color(0xFFFFD166), "M5 22V3H20L16 8L20 13H5"),
    Side("Nebenmission", Color(0xFFFFD166), "M12 2L22 12L12 22L2 12Z M8 12H16 M12 8V16"),
    Car("Fahrzeuge", Color(0xFF56C7F5), "M3 17V11L6 5H18L21 11V17Z M3 11H21 M6 17V20 M18 17V20 M6 14H8 M16 14H18"),
    Weapon("Waffen", Color(0xFFFF6574), "M12 4A8 8 0 1 1 11.99 4 M12 1V8 M12 16V23 M1 12H8 M16 12H23"),
    Estate("Immobilien & Garagen", Color(0xFFFFA65C), "M3 21V9L12 3L21 9V21H3 M7 21V12H17V21 M7 16H17"),
    Cash("Safes & Geld", Color(0xFF77D98B), "M2 5H22V19H2Z M12 9A3 3 0 1 1 11.99 9 M5 12H6 M18 12H19"),
    Collect("Sammelobjekte", Color(0xFFF472B6), "M12 2L15 9L22 10L17 15L18 22L12 18L6 22L7 15L2 10L9 9Z"),
    Secret("Geheimnisse", Color(0xFFB78AFF), "M6 8A6 6 0 1 1 15 13L12 15V17 M12 20V22"),
    Activity("Aktivitäten", Color(0xFF45D9C8), "M14 2L4 14H11L10 22L20 10H13Z"),
    Service("Dienstleistungen", Color(0xFFA1A1B5), "M2 9L5 3H19L22 9H2 M4 9V21H20V9 M9 21V14H15V21");

    val symbol by lazy { PathParser().parsePathString(path).toPath() }
}

fun groupFor(kind: String) = when (kind) {
    "vehicle" -> Group.Car
    "weapon" -> Group.Weapon
    "safehouse" -> Group.Estate
    "safe", "bank", "payday", "towatm", "loot", "smash" -> Group.Cash
    "easteregg", "treasure", "meteorite" -> Group.Secret
    "flamingo", "card", "scoop", "waink", "magazine", "underwater", "kenton", "playlist",
    "doubloon", "watch", "clothing", "package", "bottle", "bookswap", "mural", "streetart" -> Group.Collect
    "meditation", "hoop", "bret", "stunt", "race", "drone", "range", "arcade", "gang",
    "kittylab", "bridge", "knife", "basejump", "fishing", "hunting", "event", "leisure" -> Group.Activity
    else -> Group.Service
}

fun DrawScope.symbol(group: Group, at: Offset, width: Float) {
    translate(at.x - width / 2, at.y - width / 2) {
        scale(width / 24, Offset.Zero) {
            drawPath(group.symbol, group.tint, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun Badge(group: Group) {
    Canvas(Modifier.size(22.dp)) { symbol(group, center, size.width) }
}

val pinColors = listOf("Koralle" to accent, "Rosa" to rose, "Blau" to Group.Car.tint,
    "Grün" to Group.Cash.tint, "Violett" to Group.Secret.tint, "Weiß" to ink)

const val communityNotice = "Community · unbestätigt"
