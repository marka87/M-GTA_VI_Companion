package at.mgta

import org.json.JSONObject

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import kotlinx.coroutines.*
import java.io.*
import java.util.UUID

class MapPackages(context: Context) {
    private val dir = File(context.filesDir, "maps")
    private val prefs = context.getSharedPreferences("maps", Context.MODE_PRIVATE)
    private val resolver = context.contentResolver
    val installed = mutableStateListOf<MapPackage>()
    var active by mutableStateOf<MapPackage?>(null)
        private set

    init {
        dir.listFiles()?.forEach { file ->
            if (file.extension == "part") file.delete()
            if (file.extension == "pmtiles") {
                val name = prefs.getString(file.name, null) ?: "Offline-Karte"
                installed.add(runCatching { inspectArchive(file, name, full = false) }
                    .getOrElse { MapPackage(file, name, -1, -1) })
            }
        }
        active = installed.find { it.minZoom >= 0 && it.file.name == prefs.getString("active", null) }
    }

    var view by mutableStateOf(prefs.getString("view", null)?.let { runCatching { MapViewPrefs.parse(JSONObject(it)) }.getOrNull() }
        ?: MapViewPrefs())
        private set

    fun saveView(next: MapViewPrefs) {
        if (next == view) return
        view = next
        prefs.edit { putString("view", next.json().toString()) }
    }

    fun restoreView(saved: MapViewPrefs) {
        saveView(saved)
        select(installed.find { it.file.name == saved.layer && it.minZoom >= 0 })
    }

    fun select(map: MapPackage?) {
        active = map
        prefs.edit { putString("active", map?.file?.name) }
    }

    fun rename(map: MapPackage, name: String) {
        val updated = map.copy(name = name.trim())
        prefs.edit { putString(map.file.name, updated.name) }
        installed[installed.indexOf(map)] = updated
        if (active == map) active = updated
    }

    fun delete(map: MapPackage): Boolean {
        if (map.file.exists() && !map.file.delete()) return false
        if (active == map) select(null)
        prefs.edit { remove(map.file.name) }
        installed.remove(map)
        return true
    }

    suspend fun importUri(uri: Uri, progress: (String) -> Unit) {
        val (name, size) = withContext(Dispatchers.IO) {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) to cursor.getLong(1) else null
                } ?: ("Offline-Karte" to 0L)
        }
        install(name?.removeSuffix(".pmtiles")?.take(80)?.ifBlank { null } ?: "Offline-Karte", size, progress) {
            resolver.openInputStream(uri) ?: throw IOException()
        }
    }

    internal suspend fun install(name: String, size: Long, progress: (String) -> Unit, source: () -> InputStream) {
        val id = UUID.randomUUID().toString()
        val tmp = File(dir, "$id.part")
        try {
            val inspected = withContext(Dispatchers.IO) {
                dir.mkdirs()
                fun space(required: Long) {
                    check(required <= dir.usableSpace - 1_048_576) { "Zu wenig freier Speicherplatz." }
                }
                space(size.coerceAtLeast(0))
                var copied = 0L
                val buffer = ByteArray(128 * 1024)
                source().use { input ->
                    tmp.outputStream().use { output ->
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            space(count.toLong())
                            output.write(buffer, 0, count)
                            copied += count
                            progress(if (size > 0) "Import · ${100 * copied / size} %" else "Import · ${copied / 1024} KiB")
                        }
                    }
                }
                check(size <= 0 || size == copied) { "Datei unvollständig." }
                progress("Prüfe Kartenpaket …")
                try {
                    inspectArchive(tmp, name) { ensureActive() }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    error("Beschädigt oder inkompatibel. Erwartet wird Leonida PMTiles v3 mit WebP und Kachelgröße 512.")
                }
            }
            currentCoroutineContext().ensureActive()
            val map = inspected.copy(file = File(dir, "$id.pmtiles"))
            if (!tmp.renameTo(map.file)) throw IOException()
            prefs.edit { putString(map.file.name, name) }
            installed.add(map)
            select(map)
        } finally {
            tmp.delete()
        }
    }
}

@Composable
fun MapManagement(maps: MapPackages) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    var message by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<MapPackage?>(null) }
    var removing by remember { mutableStateOf<MapPackage?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            message = "Öffne Datei …"
            job = scope.launch {
                try {
                    maps.importUri(uri) { message = it }
                    message = "Karte importiert und aktiviert."
                } catch (e: CancellationException) {
                    message = "Import abgebrochen."
                    throw e
                } catch (e: IllegalStateException) {
                    message = e.message ?: "Import fehlgeschlagen."
                } catch (_: Exception) {
                    message = "Datei konnte nicht gelesen oder gespeichert werden. Zugriff und Speicherplatz prüfen."
                } finally {
                    job = null
                }
            }
        }
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {

            Text("Nur mit Nutzungsrechten importieren. Der Import ist keine Rechtefreigabe. Die App speichert eine eigene Kopie für alle Profile.")
            Text("Leonida Day / Night · Open GTA 6 Map, fbritoferreira & Mitwirkende · eigene Daten CC BY 4.0, fremde Spielgrafik ausgenommen.\nhttps://github.com/fbritoferreira/gta6\nhttps://creativecommons.org/licenses/by/4.0/", style = MaterialTheme.typography.bodySmall)
            if (job != null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                TextButton(onClick = { job?.cancel() }) { Text("Import abbrechen") }
            } else {
                Button(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Kartenpaket importieren") }
            }
            if (message.isNotBlank()) Text(message, color = accent)
            OutlinedButton(onClick = { maps.select(null) }, enabled = maps.active != null) {
                Text(if (maps.active == null) "✓ Koordinatengrid aktiv" else "Zum Koordinatengrid")
            }
        }
        items(maps.installed, key = { it.file.name }) { map ->
            HorizontalDivider()
            Text(map.displayName, style = MaterialTheme.typography.titleMedium)
            Text(Formatter.formatFileSize(context, map.file.length()))
            if (map.minZoom < 0) Text("Datei beschädigt. Bitte löschen und erneut importieren.", color = rose)
            FlowRow {
                TextButton(onClick = { maps.select(map) }, enabled = map.minZoom >= 0 && maps.active != map) {
                    Text(if (maps.active == map) "✓ Aktiv" else "Aktivieren")
                }
                TextButton(onClick = { editing = map }) { Text("Umbenennen") }
                TextButton(onClick = { removing = map }) { Text("Löschen") }
            }
        }
    }
    editing?.let { map ->
        var name by remember(map) { mutableStateOf(map.name) }
        AlertDialog(onDismissRequest = { editing = null }, text = {
            OutlinedTextField(name, { name = it.take(80) }, label = { Text("Kartenname") }, singleLine = true)
        }, confirmButton = {
            TextButton(onClick = { maps.rename(map, name); editing = null }, enabled = name.isNotBlank()) { Text("Speichern") }
        }, dismissButton = { TextButton(onClick = { editing = null }) { Text("Abbrechen") } })
    }
    removing?.let { map ->
        AlertDialog(onDismissRequest = { removing = null }, text = { Text("Lokale Kopie von „${map.displayName}“ für alle Profile löschen?") },
            confirmButton = {
                TextButton(onClick = {
                    message = if (maps.delete(map)) "Kopie gelöscht." else "Löschen fehlgeschlagen."
                    removing = null
                }) { Text("Löschen") }
            }, dismissButton = { TextButton(onClick = { removing = null }) { Text("Abbrechen") } })
    }
}

/** Global map controls. The layer is a local package ID, never a path to open. */
data class MapViewPrefs(
    val groups: List<Group> = Group.entries.drop(2), val hide: Boolean = false, val pins: Boolean = true,
    val x: Float = 512f, val y: Float = 512f, val zoom: Float = 0f, val layer: String? = null,
    val filters: Map<String, AcquisitionFilter> = emptyMap()
) {
    fun json() = JSONObject().put("groups", org.json.JSONArray(groups.map { it.name }))
        .put("hide", hide).put("pins", pins).put("x", x).put("y", y).put("zoom", zoom).put("layer", layer)
        .put("filters", JSONObject(filters.mapValues { it.value.json() }))

    companion object {
        fun parse(o: JSONObject): MapViewPrefs {
            val names = o.getJSONArray("groups")
            val groups = List(names.length()) { Group.valueOf(names.getString(it)) }
            require(groups.all { it in Group.entries.drop(2) } && groups.distinct() == groups) { "Ungültige Kartenfilter" }
            val x = o.getDouble("x").toFloat()
            val y = o.getDouble("y").toFloat()
            val zoom = o.getDouble("zoom").toFloat()
            require(x in 0f..1024f && y in 0f..1024f && (zoom == 0f || zoom in 1f..256f)) { "Ungültige Kartenansicht" }
            return MapViewPrefs(groups, o.getBoolean("hide"), o.getBoolean("pins"), x, y, zoom, o.optString("layer").ifBlank { null },
                o.optJSONObject("filters")?.let { filters ->
                    filters.keys().asSequence().associateWith { AcquisitionFilter.parse(filters.getJSONObject(it)) }
                }.orEmpty())
        }
    }
}

val MapPackage.displayName: String
    get() = when (name.lowercase().removeSuffix(".pmtiles")) {
        "leonida-day", "day" -> "Tag"
        "leonida-night", "night" -> "Nacht"
        else -> name
    }
