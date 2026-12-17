package at.mgta

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import java.io.File
import java.text.DateFormat
import java.util.Date

/** Change counts by stable id, grouped; never titles, so the preview cannot spoil story content. */
fun packChanges(old: List<Entry>, new: List<Entry>): List<String> {
    fun group(id: String) = when {
        id.startsWith("open-map:category:") -> "Kategorien"
        id.startsWith("open-map:") -> "Fundorte"
        id.startsWith("atlas:vehicles:") -> "Fahrzeuge"
        id.startsWith("atlas:weapons:") -> "Waffen"
        ":cheats:" in id -> "Cheats"
        ":completion:" in id -> "Spielziele"
        ":chapter:" in id -> "Kapitel"
        ":missions:" in id || id.startsWith("shipmind:") -> "Missionen"
        else -> "Katalog"
    }
    val before = old.associateBy { it.id }
    val after = new.filter { it.alias == null }.associateBy { it.id }
    val counts = sortedMapOf<String, IntArray>()
    fun count(id: String, kind: Int) { counts.getOrPut(group(id)) { IntArray(3) }[kind]++ }
    for ((id, row) in after) before[id].let { if (it == null) count(id, 0) else if (it != row) count(id, 1) }
    for (id in before.keys - after.keys) count(id, 2)
    return counts.map { (group, c) ->
        "$group: " + listOf("neu", "geändert", "entfernt").zip(c.toList()).filter { it.second > 0 }
            .joinToString { "${it.second} ${it.first}" }
    }
}

/** User-triggered data updates. Nothing here runs on its own: no background work, no polling. */
class Updates(private val lib: Library, context: Context) {
    private val prefs = context.getSharedPreferences("local", 0)
    var index by mutableStateOf<UpdateIndex?>(null)
    var checked by mutableLongStateOf(prefs.getLong("updateChecked", 0))
    var busy by mutableStateOf<String?>(null)
    /** Only downloads and checks can be cancelled; installing and switching are short and must not stop halfway. */
    var cancellable by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var retry by mutableStateOf<(() -> Unit)?>(null)
    var staged by mutableStateOf<Pair<Staged, String>?>(null)
    var preview by mutableStateOf<List<String>>(emptyList())
    private var job: Job? = null

    private fun run(label: String, again: (() -> Unit)?, stoppable: Boolean = true, block: suspend () -> Unit) {
        if (job?.isActive == true) return
        busy = label
        cancellable = stoppable
        message = null
        retry = null
        job = lib.viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: CancellationException) {
                lib.packs.cleanup()
                message = "Abgebrochen. Die installierten Spieldaten sind unverändert."
            } catch (e: Exception) {
                message = networkMessage(e)
                retry = again
            } finally {
                busy = null
            }
        }
    }

    fun cancel() { job?.cancel() }

    fun check() = run("Suche nach Updates …", ::check) {
        val found = fetchIndex()
        checked = System.currentTimeMillis()
        prefs.edit { putLong("updateChecked", checked) }
        index = found
        message = when {
            found.info.problem(lib.packs.app) != null -> found.info.problem(lib.packs.app)
            found.info.version <= lib.pack.version -> "Die installierten Spieldaten sind aktuell."
            else -> null
        }
    }

    fun download() {
        val target = index ?: return
        run("Lade Datenpaket …", ::download) {
            discardStaged()
            download(target.url, target.size, target.sha256, lib.packs.download) { done ->
                busy = "Lade Datenpaket … ${done / 1024} / ${target.size / 1024} KB"
            }
            busy = "Prüfe Datenpaket …"
            stage(lib.packs.download, "Download")
        }
    }

    /** Same checks, preview and installation as a download; only the source of the ZIP differs. */
    fun import(context: Context, uri: Uri) = run("Lese Datei …", null) {
        discardStaged()
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readLimited(MAX_PACK, "Datei zu groß für ein Datenpaket.") }
            ?: throw PackError("Kein Zugriff auf die Datei.")
        if (bytes.firstOrNull() == '{'.code.toByte())
            throw PackError("Das ist eine JSON-Datei (z. B. eine Sicherung), kein Spieldatenpaket. Sicherungen unter „Sicherung → Wiederherstellen“ einspielen.")
        lib.packs.root.mkdirs()
        lib.packs.download.writeBytes(bytes)
        busy = "Prüfe Datenpaket …"
        stage(lib.packs.download, "Lokaler Import")
    }

    private suspend fun stage(zip: File, origin: String) {
        val result = lib.packs.stage(zip)
        val changes = packChanges(lib.entries.orEmpty(), result.rows)
        withContext(Dispatchers.Main) {
            staged = result to origin
            preview = changes
        }
    }

    private fun discardStaged() {
        staged = null
        preview = emptyList()
        lib.packs.staging.deleteRecursively()
    }

    fun discard() {
        discardStaged()
        lib.packs.download.delete()
        message = "Verworfen. Die installierten Spieldaten sind unverändert."
    }

    fun install() {
        val (pack, origin) = staged ?: return
        run("Installiere …", null, false) {
            lib.packs.install(pack.info, origin)
            withContext(Dispatchers.Main) { discardStaged() }
            lib.reload()
            message = "Datenpaket ${pack.info.version} installiert."
        }
    }

    fun restorePrevious() = run("Stelle wieder her …", null, false) {
        lib.packs.restorePrevious()
        lib.reload()
        message = "Vorherige Datenversion ${lib.pack.version} aktiv."
    }

    fun useBundled() = run("Stelle wieder her …", null, false) {
        lib.packs.useBundled()
        lib.reload()
        message = "Mitgelieferte Spieldaten ${lib.pack.version} aktiv."
    }
}

@Composable
fun DataUpdates(lib: Library) {
    val u = lib.updates
    val context = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) u.import(context, uri)
    }
    val active = lib.pack
    Section("Datenupdates") {
        Field("Installierte Datenversion", "Paket ${active.version} · ${active.released} · ${lib.packOrigin}")
        Field("Letzte Update-Prüfung", if (u.checked == 0L) "noch nie" else
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(u.checked)))
        u.index?.let { found ->
            val newer = found.info.version > active.version
            Field("Verfügbar", "Paket ${found.info.version} · ${found.info.released} · ${found.size / 1024} KB")
            val problem = found.info.problem(lib.packs.app)
            State(if (problem == null) "✓" else "!", problem ?: "Kompatibel mit dieser App",
                if (problem == null) Tone.Done else Tone.Warn)
            if (newer) found.info.changes.forEach { Caption("• $it") }
            if (newer && problem == null && u.busy == null && u.staged == null)
                Button(onClick = u::download) { Text("Update herunterladen (${found.size / 1024} KB)") }
        }
        u.busy?.let { label ->
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = accent)
            Text(label)
            if (u.cancellable) OutlinedButton(onClick = u::cancel) { Text("Abbrechen") }
        }
        u.message?.let { Text(it, color = if (u.retry != null) rose else accent) }
        u.retry?.let { again -> if (u.busy == null) OutlinedButton(onClick = again) { Text("Erneut versuchen") } }
        u.staged?.let { (pack, origin) ->
            Text("Geprüftes Paket ${pack.info.version} · ${pack.info.released} · $origin", color = accent)
            Caption("Änderungen gegenüber der installierten Version (Anzahl nach stabilen IDs):")
            if (u.preview.isEmpty()) Caption("Keine inhaltlichen Änderungen.")
            u.preview.forEach { Caption("• $it") }
            pack.info.changes.forEach { Caption("• $it") }
            val t = pack.info.translations
            Caption("Übersetzungen: ${t.optInt("translated")}/${t.optInt("texts")} Texte")
            Caption("Profile, Fortschritt, Marker, Verlauf, Position, Spoiler-Einstellung und Kartenpakete bleiben unverändert.")
            if (u.busy == null) Row(horizontalArrangement = gap) {
                Button(onClick = u::install) { Text("Installieren") }
                OutlinedButton(onClick = u::discard) { Text("Verwerfen") }
            }
        }
        if (u.busy == null && u.staged == null) {
            Row(horizontalArrangement = gap) {
                Button(onClick = u::check) { Text("Nach Updates suchen") }
                OutlinedButton(onClick = { pick.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }) {
                    Text("Lokal importieren")
                }
            }
            Caption("Nur auf Knopfdruck · keine persönlichen Daten")
            Expandable("Verbindung und Prüfsumme", "network") {
                Caption("HTTPS über raw.githubusercontent.com. Die Prüfsumme schützt vor beschädigten Downloads, ist aber keine Herausgeber-Signatur.")
            }
            val previous = lib.packs.previous()
            if (previous != null) {
                val older = previous.info.version < lib.packs.bundled.version
                TextButton(onClick = u::restorePrevious) { Text("Vorherige Version wiederherstellen (Paket ${previous.info.version})") }
                if (older) Caption("Paket ${previous.info.version} ist älter als die mitgelieferten Daten (${lib.packs.bundled.version}); dann werden die mitgelieferten Daten verwendet.")
            }
            if (lib.packs.active() != null) TextButton(onClick = u::useBundled) {
                Text("Mitgelieferte Daten verwenden (Paket ${lib.packs.bundled.version})")
            }
        }
        lib.dataNote?.let { Text(it, color = rose) }
    }
}
