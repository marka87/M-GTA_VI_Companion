package at.mgta

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

const val BACKUP_FORMAT = "m-gta-vi-companion-backup"
const val BACKUP_VERSION = 1
private const val MAX_BACKUP = 20L * 1024 * 1024

/** Validated backup content; nothing is written before the user confirms. */
class Backup(val data: UserData, val selected: Long?, val created: String, val app: String, val gameData: String, val mapView: MapViewPrefs? = null) {
    fun unknown(known: Set<String>) = (data.progress.map { it.mission } + data.marks.map { it.content } +
        data.visits.map { it.content }).count { it !in known }
}

private fun iso(time: Long) = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT)
    .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(time))

/** Personal data only: no map packages, credentials or game data. */
fun exportBackup(data: UserData, selected: Long, app: String, gameData: String, now: Long, mapView: MapViewPrefs? = null): String {
    val profiles = JSONArray()
    for (p in data.profiles) {
        profiles.put(JSONObject().put("id", p.id).put("name", p.name).put("x", p.x ?: JSONObject.NULL)
            .put("y", p.y ?: JSONObject.NULL).put("spoilers", p.spoilers)
            .put("progress", JSONArray(data.progress.filter { it.profile == p.id }.map {
                JSONObject().put("mission", it.mission).put("status", it.status.name) }))
            .put("marks", JSONArray(data.marks.filter { it.profile == p.id }.map {
                JSONObject().put("content", it.content).put("favorite", it.favorite).put("found", it.found)
                    .put("owned", it.owned).put("completed", it.completed) }))
            .put("pins", JSONArray(data.pins.filter { it.profile == p.id }.map {
                JSONObject().put("id", it.id).put("name", it.name).put("note", it.note).put("kind", it.kind)
                    .put("color", it.color).put("x", it.x).put("y", it.y).put("created", it.created)
                    .put("updated", it.updated).put("done", it.done) }))
            .put("history", JSONArray(data.visits.filter { it.profile == p.id }.map {
                JSONObject().put("content", it.content).put("time", it.time) })))
    }
    return JSONObject().put("format", BACKUP_FORMAT).put("formatVersion", BACKUP_VERSION).put("appVersion", app)
        .put("created", iso(now)).put("gameData", gameData).put("selectedProfile", selected)
        .put("mapPackages", "nicht enthalten · nach Neuinstallation erneut importieren")
        .put("mapView", mapView?.json()).put("profiles", profiles).toString(2)
}

/** Checks everything up front; any problem rejects the whole file. */
fun parseBackup(text: String): Backup {
    fun check(ok: Boolean, message: String) { if (!ok) throw IllegalArgumentException(message) }
    check(!text.startsWith("PK"), "Das ist ein Spieldatenpaket (ZIP), keine Sicherung. Datenpakete unter „Datenupdates → Lokal importieren“ einspielen.")
    val root = try { JSONObject(text) } catch (_: Exception) { throw IllegalArgumentException("Keine gültige JSON-Datei.") }
    check(root.optString("format") == BACKUP_FORMAT, "Keine Sicherung dieser App.")
    val version = root.optInt("formatVersion", 0)
    check(version >= 1, "Unbekanntes Sicherungsformat.")
    check(version <= BACKUP_VERSION, "Sicherung stammt aus einer neueren App-Version. Bitte die App aktualisieren.")
    try {
        val profiles = mutableListOf<Profile>()
        val progress = mutableListOf<Progress>()
        val marks = mutableListOf<Mark>()
        val pins = mutableListOf<Pin>()
        val visits = mutableListOf<Visit>()
        val pinIds = mutableSetOf<Long>()
        fun coordinate(o: JSONObject, key: String): Double? =
            if (o.isNull(key)) null else o.getDouble(key).also { check(it in 0.0..1024.0, "Koordinate außerhalb der Karte.") }
        val list = root.getJSONArray("profiles").objects()
        check(list.isNotEmpty(), "Die Sicherung enthält kein Profil.")
        for (p in list) {
            val id = p.getLong("id")
            val name = p.getString("name").trim()
            check(id > 0 && profiles.none { it.id == id }, "Doppelte oder ungültige Profil-ID.")
            check(name.isNotEmpty() && name.length <= 40 && profiles.none { it.name == name }, "Ungültiger Profilname.")
            val x = coordinate(p, "x")
            val y = coordinate(p, "y")
            check((x == null) == (y == null), "Unvollständige Spielerposition.")
            check(!p.has("spoilers") || p.get("spoilers") is Boolean, "Ungültiger Spoilerschutz.")
            profiles += Profile(id, name, x, y, p.optBoolean("spoilers", false))
            val missionIds = mutableSetOf<String>()
            val markedIds = mutableSetOf<String>()
            val visitedIds = mutableSetOf<String>()
            for (r in p.getJSONArray("progress").objects()) {
                val mission = r.getString("mission")
                val status = Status.entries.find { it.name == r.getString("status") }
                check(mission.isNotBlank() && status != null, "Ungültiger Missionsstatus.")
                check(missionIds.add(mission), "Doppelter Missionsfortschritt.")
                progress += Progress(id, mission, status!!)
            }
            for (r in p.getJSONArray("marks").objects()) {
                val content = r.getString("content")
                check(content.isNotBlank() && markedIds.add(content), "Doppelte Markierung.")
                marks += Mark(id, content, r.getBoolean("favorite"), r.getBoolean("found"), r.getBoolean("owned"), r.getBoolean("completed"))
            }
            if (p.has("pins")) for (r in p.getJSONArray("pins").objects()) {
                check(!r.isNull("x") && !r.isNull("y"), "Unvollständige Markerposition.")
                val pin = Pin(r.getLong("id"), id, r.getString("name").trim(), r.optString("note"), r.getString("kind"),
                    r.getInt("color"), coordinate(r, "x")!!, coordinate(r, "y")!!, r.getLong("created"), r.getLong("updated"),
                    r.getBoolean("done"))
                check(pin.id > 0 && pinIds.add(pin.id), "Doppelte Marker-ID.")
                check(pin.name.length in 1..60 && pin.note.length <= 500 && PinKind.entries.any { it.name == pin.kind } && pin.color in pinColors.indices,
                    "Ungültiger Marker.")
                pins += pin
            }
            if (p.has("history")) for (r in p.getJSONArray("history").objects()) {
                val content = r.getString("content")
                check(content.isNotBlank() && visitedIds.add(content), "Doppelter Verlaufseintrag.")
                visits += Visit(id, content, r.getLong("time"))
            }
        }
        val selected = if (root.isNull("selectedProfile")) null else root.getLong("selectedProfile")
        return Backup(UserData(profiles, progress, marks, pins, visits), selected?.takeIf { s -> profiles.any { it.id == s } },
            root.optString("created"), root.optString("appVersion"), root.optString("gameData"),
            if (root.has("mapView")) MapViewPrefs.parse(root.getJSONObject("mapView")) else null)
    } catch (e: org.json.JSONException) {
        throw IllegalArgumentException("Unvollständige oder beschädigte Sicherung.")
    }
}

fun appVersion(context: Context): String = context.packageManager.getPackageInfo(context.packageName, 0).let {
    "${it.versionName} (${PackageInfoCompat.getLongVersionCode(it)})"
}

/** Copies of the state before each restore, inside the app; the five newest are kept. */
private fun safetyDir(context: Context) = File(context.filesDir, "backups")

suspend fun Library.backupText(context: Context) =
    exportBackup(players.dump(), selected, appVersion(context), starter.version, System.currentTimeMillis(),
        maps.view.copy(layer = maps.active?.file?.name)).also {
        require(it.toByteArray().size <= MAX_BACKUP) { "Sicherung überschreitet 20 MiB." }
    }

/** Saves the current state first, then replaces all personal data in one transaction. */
suspend fun Library.restore(context: Context, backup: Backup) {
    withContext(Dispatchers.IO) {
        val dir = safetyDir(context).apply { mkdirs() }
        File(dir, "vor-wiederherstellung-${System.currentTimeMillis()}.json").writeText(backupText(context))
        dir.listFiles()?.sortedByDescending { it.name }?.drop(5)?.forEach { it.delete() }
        players.replaceAll(backup.data)
    }
    backup.mapView?.let(maps::restoreView)
    select(backup.selected ?: backup.data.profiles.first().id)
}

@Composable
fun BackupSection(lib: Library) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<Backup?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun run(block: suspend () -> Unit) {
        busy = true
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: PackError) {
                message = e.message ?: "Sicherung zu groß."
            } catch (e: IllegalArgumentException) {
                message = e.message ?: "Sicherung ungültig."
            } catch (_: Exception) {
                message = "Datei konnte nicht gelesen oder geschrieben werden. Es wurde nichts verändert."
            } finally {
                busy = false
            }
        }
    }
    fun load(read: () -> java.io.InputStream) = run {
        pending = withContext(Dispatchers.IO) {
            val text = read().use {
                it.readLimited(MAX_BACKUP, "Datei zu groß für eine Sicherung.").toString(Charsets.UTF_8)
            }
            parseBackup(text)
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) run {
            val text = lib.backupText(context)
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } ?: error("Kein Zugriff")
            }
            message = "Sicherung gespeichert."
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) load {
            context.contentResolver.openInputStream(uri) ?: error("Kein Zugriff")
        }
    }
    Heading("Sicherung")
    Caption("Alle Profile und Kartenansicht · ohne Kartenpakete")
    Expandable("Was wird gesichert?", "backup-content") {
        Caption("Fortschritt, Favoriten, Marker, Verlauf, Position, Spoilerschutz und Kartenfilter. Kartenpakete nach Neuinstallation erneut importieren.")
    }
    Row(horizontalArrangement = gap) {
        Button(enabled = !busy, onClick = {
            save.launch("m-gta-vi-sicherung-" + SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()) + ".json")
        }) { Text("Exportieren") }
        OutlinedButton(enabled = !busy, onClick = { pick.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
            Text("Wiederherstellen")
        }
    }
    val previous = safetyDir(context).listFiles()?.maxByOrNull { it.name }
    if (previous != null) TextButton(enabled = !busy, onClick = { load { previous.inputStream() } }) {
        Text("Stand vor der letzten Wiederherstellung zurückholen")
    }
    if (message.isNotBlank()) Text(message, color = accent)
    pending?.let { backup ->
        val known = remember(backup) { lib.entries.orEmpty().mapTo(HashSet()) { it.id } }
        val d = backup.data
        AlertDialog(onDismissRequest = { pending = null }, containerColor = panel,
            title = { Text("Sicherung wiederherstellen?") },
            text = {
                Column(verticalArrangement = gap) {
                    Text("Erstellt ${backup.created} · App ${backup.app}")
                    Text("${d.profiles.size} " + (if (d.profiles.size == 1) "Profil" else "Profile") + " · " + d.profiles.joinToString { it.name })
                    Text("${d.progress.size} Missionsstände · ${d.marks.size} Markierungen · ${d.pins.size} eigene Marker · ${d.visits.size} Verlaufseinträge")
                    backup.unknown(known).takeIf { it > 0 }?.let {
                        Caption("$it Einträge verweisen auf Spieldaten, die diese Version nicht kennt. Sie werden unverändert übernommen.")
                    }
                    if (backup.gameData != lib.starter.version) Caption("Die Sicherung stammt von einem anderen Spieldatenstand. Stabile IDs bleiben gültig.")
                    Text("Ersetzt alle Profile und persönlichen Daten auf diesem Gerät. Der aktuelle Stand wird vorher automatisch gesichert.", color = rose)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    run {
                        lib.restore(context, backup)
                        message = "Wiederhergestellt · ${d.profiles.size} " + if (d.profiles.size == 1) "Profil" else "Profile"
                    }
                }) { Text("Wiederherstellen") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Abbrechen") } })
    }
}
