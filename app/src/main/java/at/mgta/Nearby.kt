package at.mgta

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot

/**
 * Relative proximity on the 0–1024 grid of the community map. The map has no confirmed scale,
 * so there are no meters, travel times or routes; the limits are grid units.
 */
enum class Closeness(val label: String, val limit: Double) {
    Direkt("Direkt in der Nähe", 12.0), Nah("In der Nähe", 40.0),
    Mittel("Mittlere Entfernung", 120.0), Weit("Weit entfernt", Double.MAX_VALUE)
}

fun closeness(distance: Double) = Closeness.entries.first { distance < it.limit }

val nearbyGroups = Group.entries.drop(2).toSet()

data class NearbyFilter(val groups: Set<Group> = nearbyGroups, val hideDone: Boolean = true,
                        val favoritesFirst: Boolean = false, val favoritesOnly: Boolean = false,
                        val hideLocked: Boolean = false, val pins: Boolean = true)

/** A community point or a personal marker with its relative distance to the player. */
class Spot(val entry: Entry?, val pin: Pin?, val group: Group?, val distance: Double, val availability: Availability) {
    val id = entry?.id ?: "pin:${pin!!.id}"
    val title = entry?.title ?: pin!!.name
}

/**
 * Ranking: filter by category, progress, favorites and documented availability, then favorites first
 * (when chosen) and otherwise by relative distance. Unknown availability is neither locked nor available.
 */
fun rankNearby(points: List<Entry>, group: (Entry) -> Group, pins: List<Pin>, player: Profile,
               marks: Map<String, Mark>, filter: NearbyFilter,
               availability: (Entry) -> Availability = { Availability.Unbekannt }): List<Spot> {
    val px = player.x ?: return emptyList()
    val py = player.y ?: return emptyList()
    val spots = ArrayList<Spot>()
    for (row in points) {
        val x = row.x ?: continue
        val y = row.y ?: continue
        val g = group(row)
        if (g !in filter.groups) continue
        val mark = marks[row.id]
        if (filter.hideDone && (mark?.found == true || mark?.completed == true || mark?.owned == true)) continue
        if (filter.favoritesOnly && mark?.favorite != true) continue
        val state = availability(row)
        if (filter.hideLocked && state == Availability.Gesperrt) continue
        spots += Spot(row, null, g, hypot(x - px, y - py), state)
    }
    if (filter.pins && !filter.favoritesOnly) for (pin in pins) {
        if (filter.hideDone && pin.done) continue
        spots += Spot(null, pin, null, hypot(pin.x - px, pin.y - py), Availability.Unbekannt)
    }
    return spots.sortedWith(compareBy<Spot>({
        if (filter.favoritesFirst && it.entry != null && marks[it.entry.id]?.favorite == true) 0 else 1
    }, { it.distance }))
}

fun filteredNearby(index: DiscoverIndex, points: List<Entry>, pins: List<Pin>, player: Profile,
                   marks: Map<String, Mark>, filter: NearbyFilter, acquisition: AcquisitionFilter?,
                   progress: Map<String, Status>): List<Spot> {
    val active = acquisition?.takeUnless { it == AcquisitionFilter() }
    val selected = if (active == null) points else points.filter {
        active.matches(index.options.getValue(it.id), marks[it.id], progress)
    }
    return rankNearby(selected, index::group, if (active != null) emptyList() else pins, player, marks, filter) { row ->
        val options = index.options.getValue(row.id)
        if (options.size == 1) return@rankNearby options.first().state(progress)
        options.filter { acquisition == null ||
            acquisition.matches(listOf(it), marks[row.id], progress) }
            .map { it.state(progress) }.minBy { it.ordinal }
    }
}

/** Ranks off the main thread; over 10 000 points stay responsive. */
@Composable
fun rememberNearby(index: DiscoverIndex, pins: List<Pin>, player: Profile, marks: Map<String, Mark>,
                   filter: NearbyFilter, acquisition: AcquisitionFilter? = null,
                   progress: Map<String, Status> = emptyMap()): List<Spot>? {
    val points = remember(index) { index.entries.filter { it.x != null } }
    val result by produceState<List<Spot>?>(null, points, pins, player.x, player.y, marks, filter, acquisition, progress) {
        value = withContext(Dispatchers.Default) {
            filteredNearby(index, points, pins, player, marks, filter, acquisition, progress)
        }
    }
    return result
}

fun Spot.line(marks: Map<String, Mark>): String = listOfNotNull(
    if (pin != null) "◆ Eigener Marker · " + pin.kindOf().label else group?.label,
    "${closeness(distance).label} · Abstand %.1f".format(distance),
    if (entry != null) "${availability.mark} ${availability.label}" else null,
    entry?.let { marks[it.id] }?.let { m -> listOfNotNull(if (m.favorite) "★" else null, if (m.found) "✓ Gefunden" else null)
        .joinToString(" ").ifBlank { null } },
    if (pin?.done == true) "✓ Erledigt" else null
).joinToString(" · ")

@Composable
fun SpotTile(spot: Spot, marks: Map<String, Mark>, open: (Entry) -> Unit, pin: (Pin) -> Unit) {
    Tile(spot.title, spot.line(marks), spot.group, done = spot.pin?.done == true) {
        spot.entry?.let(open) ?: pin(spot.pin!!)
    }
}

@Composable
fun NearbyView(progress: Map<String, Status>, lib: Library, index: DiscoverIndex, pins: List<Pin>, player: Profile, marks: Map<String, Mark>,
               open: (Entry) -> Unit, pin: (Pin) -> Unit, position: () -> Unit, map: (Set<String>) -> Unit) {
    val acquisition = lib.maps.view.filters["nearby"]
    val showDone = acquisition?.personal in setOf(Personal.Found, Personal.Owned, Personal.Done)
    val filter = if (showDone) lib.nearby.copy(hideDone = false) else lib.nearby
    fun set(next: NearbyFilter) { lib.nearby = next }
    if (player.x == null) {
        Column(verticalArrangement = gap) {
            Caption("Für Smart Nearby zuerst die eigene Position auf der Karte setzen. Die App nutzt kein GPS und keine Verbindung zur Konsole.")
            Button(onClick = position) { Text("Position auf Karte setzen") }
        }
        return
    }
    val spots = rememberNearby(index, pins, player, marks, filter, acquisition, progress)
    LazyColumn(verticalArrangement = gap, contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Column(verticalArrangement = gap) {
                AcquisitionControls(lib.maps, "nearby")
                Caption("Position ${player.coordinates()} · relative Grid-Einheiten, keine Meter oder Fahrzeiten.")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = gap) {
                    if (!showDone) FilterChip(filter.hideDone, { set(filter.copy(hideDone = !filter.hideDone)) }, { Text("Erledigte ausblenden") })
                    FilterChip(filter.favoritesFirst, { set(filter.copy(favoritesFirst = !filter.favoritesFirst)) }, { Text("★ zuerst") })
                    FilterChip(filter.favoritesOnly, { set(filter.copy(favoritesOnly = !filter.favoritesOnly)) }, { Text("Nur ★") })
                    FilterChip(filter.pins, { set(filter.copy(pins = !filter.pins)) }, { Text("◆ Eigene Marker") })
                    FilterChip(filter.hideLocked, { set(filter.copy(hideLocked = !filter.hideLocked)) }, { Text("Gesperrte ausblenden") })
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = gap) {
                    FilterChip(filter.groups == nearbyGroups, { set(filter.copy(groups = nearbyGroups)) }, { Text("Alle") })
                    for (g in nearbyGroups) FilterChip(g in filter.groups && filter.groups != nearbyGroups, {
                        set(filter.copy(groups = when {
                            filter.groups == nearbyGroups -> setOf(g)
                            g in filter.groups -> (filter.groups - g).ifEmpty { nearbyGroups }
                            else -> filter.groups + g
                        }))
                    }, { Text(g.label) }, leadingIcon = { Badge(g) })
                }
                Caption("Für Fundorte sind keine Freischaltbedingungen belegt. Ihre Verfügbarkeit bleibt unbekannt und wird weder als gesperrt noch als verfügbar gewertet.")
                Row(horizontalArrangement = gap) {
                    OutlinedButton(onClick = position) { Text("Position ändern") }
                    if (!spots.isNullOrEmpty()) Button(onClick = {
                        map(spots.take(200).mapNotNullTo(mutableSetOf()) { it.entry?.id })
                    }) { Text("Auf Karte zeigen") }
                }
            }
        }
        when {
            spots == null -> item { Caption("Wird berechnet …") }
            spots.isEmpty() -> item { Caption("Keine passenden Einträge.") }
            else -> {
                item { Caption("${spots.size} Treffer · sortiert nach " + if (filter.favoritesFirst) "Favoriten, dann Abstand" else "Abstand") }
                spots.take(300).groupBy { closeness(it.distance) }.forEach { (near, list) ->
                    item(key = near.name) { Heading("${near.label} · ${list.size}") }
                    items(list, key = { it.id }) { SpotTile(it, marks, open, pin) }
                }
                if (spots.size > 300) item { Caption("Die nächsten 300 von ${spots.size} Treffern. Filter eingrenzen für weitere.") }
            }
        }
    }
}
