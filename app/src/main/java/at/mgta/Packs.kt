package at.mgta

import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

const val PACK_SCHEMA = 1
/** Layout of the data files Starter reads; a pack with another value is never installed. */
const val DATA_SCHEMA = 1
const val UPDATE_INDEX = "https://raw.githubusercontent.com/marka87/M-GTA_VI_Companion/main/updates/latest.json"
/** Only these HTTPS hosts are contacted, and only after the user taps a button. */
val UPDATE_HOSTS = setOf("raw.githubusercontent.com")
const val MAX_PACK = 20L shl 20
const val MAX_UNPACKED = 64L shl 20
const val MAX_FILE = 16L shl 20
const val MAX_ENTRIES = 200
const val MAX_INDEX = 256 * 1024
private val NAME = Regex("[a-z0-9-]+/[a-zA-Z0-9-]+\\.(json|txt)|pack\\.json")
val LICENSE_FILES = setOf("open-map/LICENSE.txt", "story/LICENSE.txt", "databank/LICENSE.txt", "atlas/LICENSE.txt",
    "translations/LICENSE.txt")
private val SHA = Regex("[a-f0-9]{64}")

class PackError(message: String) : Exception(message)

private fun need(ok: Boolean, message: String) { if (!ok) throw PackError(message) }

fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

/** pack.json (inside a pack and bundled in the APK) or latest.json (the published index). */
class PackInfo(val json: JSONObject) {
    val version = json.getInt("packVersion")
    val released: String = json.getString("released")
    val minApp = json.getLong("minAppVersion")
    val dataSchema = json.getInt("dataSchema")
    val changes = json.getJSONArray("changes").let { a -> List(a.length()) { a.getString(it) } }
    val sources = json.getJSONArray("sources").objects()
    val translations: JSONObject = json.getJSONObject("translations")
    fun compatible(app: Long) = dataSchema == DATA_SCHEMA && minApp <= app
    fun problem(app: Long) = when {
        dataSchema != DATA_SCHEMA -> "Datenformat $dataSchema wird von dieser App nicht unterstützt (erwartet $DATA_SCHEMA)."
        minApp > app -> "Erfordert eine neuere App-Version (mindestens $minApp, installiert $app)."
        else -> null
    }

    companion object {
        fun parse(text: String, format: String): PackInfo = try {
            val json = JSONObject(text)
            need(json.optString("format") == format, "Unbekanntes Dateiformat.")
            need(json.getInt("schemaVersion") == PACK_SCHEMA, "Unbekannte Manifestversion ${json.optInt("schemaVersion")}.")
            PackInfo(json).also {
                need(it.version > 0 && it.sources.isNotEmpty(), "Unvollständiges Manifest.")
                need(it.sources.all { s -> s.optString("license").isNotBlank() && s.optString("revision").isNotBlank() },
                    "Quellen ohne Lizenz oder Revision.")
            }
        } catch (e: org.json.JSONException) {
            throw PackError("Manifest ist kein gültiges JSON (${e.message?.take(60)}).")
        }
    }
}

/** Published update index: pack metadata plus size, checksum and download location. */
class UpdateIndex(val info: PackInfo, val size: Long, val sha256: String, val url: String) {
    companion object {
        fun parse(text: String, base: String = UPDATE_INDEX): UpdateIndex {
            val info = PackInfo.parse(text, "mgta-gamedata-index")
            val size = info.json.getLong("size")
            val sha = info.json.getString("sha256")
            need(size in 1..MAX_PACK, "Paketgröße $size außerhalb der Grenze.")
            need(SHA.matches(sha), "Ungültige Prüfsumme im Manifest.")
            val url = URI(base).resolve(info.json.getString("url")).toString()
            checkUrl(url)
            return UpdateIndex(info, size, sha, url)
        }
    }
}

fun checkUrl(url: String) {
    val uri = try { URI(url) } catch (_: Exception) { throw PackError("Ungültige Adresse.") }
    need(uri.scheme == "https", "Nur HTTPS-Verbindungen sind erlaubt.")
    need(uri.host in UPDATE_HOSTS, "Adresse ${uri.host} ist nicht freigegeben.")
}

/** Reads at most [limit] bytes; more means the file is rejected, whatever it claims about itself. */
fun InputStream.readLimited(limit: Long, message: String): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(64 * 1024)
    while (true) {
        val n = read(buf)
        if (n < 0) break
        need(out.size() + n <= limit, message)
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

/** A checked pack in the staging directory with its parsed rows, ready for preview and installation. */
class Staged(val info: PackInfo, val starter: Starter, val rows: List<Entry>)

/**
 * Checks a pack ZIP and extracts it into [dir], replacing whatever was there. Nothing outside [dir]
 * is touched; on any problem [dir] is removed. The full import (ids, relations, coordinates,
 * translations) runs on the extracted files, so an installable pack is one the app can load.
 */
fun unpack(zip: File, dir: File, app: Long): Staged {
    dir.deleteRecursively()
    try {
        need(zip.length() in 1..MAX_PACK, "Datei zu groß oder leer.")
        val seen = mutableMapOf<String, String>()
        var total = 0L
        var info: PackInfo? = null
        ZipInputStream(zip.inputStream().buffered()).use { z ->
            while (true) {
                val entry = z.nextEntry ?: break
                val name = entry.name
                need(seen.size < MAX_ENTRIES, "Zu viele Dateien im Paket.")
                need(!entry.isDirectory && NAME.matches(name) && ".." !in name, "Unzulässiger Dateipfad: ${name.take(60)}")
                need(name !in seen, "Doppelte Datei: $name")
                need((seen.isEmpty()) == (name == "pack.json"), "pack.json muss die erste Datei sein.")
                val bytes = z.readLimited(minOf(MAX_FILE, MAX_UNPACKED - total), "Entpackte Daten überschreiten die Grenze.")
                total += bytes.size
                seen[name] = sha256(bytes)
                if (name == "pack.json") {
                    info = PackInfo.parse(bytes.toString(Charsets.UTF_8), "mgta-gamedata")
                    info!!.problem(app)?.let { throw PackError(it) }
                }
                File(dir, name).apply { parentFile!!.mkdirs() }.writeBytes(bytes)
            }
        }
        val pack = info ?: throw PackError("Keine Spieldaten-Datei (pack.json fehlt).")
        val files = pack.json.getJSONObject("files")
        val listed = files.keys().asSequence().toSet()
        need(listed == seen.keys - "pack.json", "Paket unvollständig oder mit unerwarteten Dateien.")
        for (name in listed) need(files.getString(name) == seen[name], "Prüfsumme falsch: $name")
        need(listed.containsAll(LICENSE_FILES), "Lizenzdateien fehlen.")
        return try {
            val used = mutableSetOf<String>()
            val starter = Starter { used += it; File(dir, it).readText() }
            val rows = starter.parse()
            val unused = listed - used - LICENSE_FILES
            need(unused.isEmpty(), "Unerwartete Dateien im Paket: ${unused.take(3).joinToString()}")
            Staged(pack, starter, rows)
        } catch (e: PackError) {
            throw e
        } catch (e: Exception) {
            throw PackError("Spieldaten ungültig: ${e.message?.take(120) ?: e.javaClass.simpleName}")
        }
    } catch (e: Exception) {
        dir.deleteRecursively()
        throw when (e) {
            is PackError -> e
            is ZipException, is java.io.EOFException -> PackError("Archiv beschädigt oder unvollständig.")
            else -> PackError("Paket konnte nicht gelesen werden: ${e.message?.take(80) ?: e.javaClass.simpleName}")
        }
    }
}

/** Downloads [url] to [target] only if size and SHA-256 match; partial files never become [target]. */
suspend fun download(url: String, size: Long, sha: String, target: File, progress: (Long) -> Unit = {}) {
    checkUrl(url)
    val connection = java.net.URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 20_000
        connection.instanceFollowRedirects = false
        need(connection.responseCode == 200, "Server antwortet mit ${connection.responseCode}.")
        connection.inputStream.use { save(it, size, sha, target, progress) }
    } finally {
        connection.disconnect()
    }
}

/** Streams into target.part and renames only after size and checksum match; cancellable between chunks. */
suspend fun save(input: InputStream, size: Long, sha: String, target: File, progress: (Long) -> Unit = {}) {
    val part = File(target.path + ".part")
    try {
        val digest = MessageDigest.getInstance("SHA-256")
        var done = 0L
        part.outputStream().use { out ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                coroutineContext.ensureActive()
                val n = input.read(buf)
                if (n < 0) break
                done += n
                need(done <= size, "Download größer als angekündigt.")
                digest.update(buf, 0, n)
                out.write(buf, 0, n)
                progress(done)
            }
        }
        need(done == size, "Download unvollständig ($done von $size Bytes).")
        need(digest.digest().joinToString("") { "%02x".format(it) } == sha, "Prüfsumme des Downloads stimmt nicht.")
        Files.move(part.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
    } finally {
        part.delete()
    }
}

/** GET of the small update index; nothing is sent except the request itself. */
fun fetchIndex(url: String = UPDATE_INDEX): UpdateIndex {
    checkUrl(url)
    val connection = java.net.URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 20_000
        connection.instanceFollowRedirects = false
        connection.useCaches = false
        need(connection.responseCode == 200, "Server antwortet mit ${connection.responseCode}.")
        val text = connection.inputStream.use { it.readLimited(MAX_INDEX.toLong(), "Update-Manifest zu groß.") }
        return UpdateIndex.parse(text.toString(Charsets.UTF_8), url)
    } finally {
        connection.disconnect()
    }
}

fun networkMessage(e: Exception) = when (e) {
    is PackError -> e.message!!
    is java.net.UnknownHostException, is java.net.ConnectException, is java.net.NoRouteToHostException ->
        "Keine Internetverbindung oder Server nicht erreichbar. Die installierten Spieldaten bleiben nutzbar."
    is java.net.SocketTimeoutException -> "Zeitüberschreitung. Bitte später erneut versuchen."
    is IOException -> "Verbindungsfehler: ${e.message?.take(80) ?: e.javaClass.simpleName}"
    else -> e.message ?: e.javaClass.simpleName
}

/**
 * Installed game data under filesDir/gamedata. state.json names the active and the previous pack
 * directory and is replaced atomically, so a crash at any point leaves either the old or the new
 * state; directories it does not name are leftovers and are removed on the next start.
 *
 * Rules: an installed pack is used when it is compatible and not older than the data bundled in the
 * APK; otherwise the bundled data is used. So a newer APK with older bundled data keeps a newer
 * download, and an APK with newer bundled data wins over an older download (which stays restorable).
 */
class PackStore(val root: File, val bundled: PackInfo, val app: Long) {
    private val packs = File(root, "packs")
    private val state = File(root, "state.json")
    val staging = File(root, "staging")
    val download = File(root, "download.zip")

    class Installed(val dir: File, val info: PackInfo, val origin: String)

    private fun read(): JSONObject = try { JSONObject(state.readText()) } catch (_: Exception) { JSONObject() }

    private fun installed(name: String?): Installed? {
        if (name == null) return null
        val dir = File(packs, name)
        return try {
            Installed(dir, PackInfo.parse(File(dir, "pack.json").readText(), "mgta-gamedata"),
                read().optJSONObject("origins")?.optString(name) ?: "Download")
        } catch (_: Exception) { null }
    }

    fun active() = installed(read().optString("active").ifEmpty { null })
    fun previous() = installed(read().optString("previous").ifEmpty { null })

    /** The installed pack to load, or null for the bundled data. */
    fun selected() = active()?.takeIf { it.info.compatible(app) && it.info.version >= bundled.version }

    private fun write(active: String?, previous: String?, origins: Map<String, String>) {
        root.mkdirs()
        val tmp = File(root, "state.tmp")
        tmp.writeText(JSONObject().put("active", active ?: "").put("previous", previous ?: "")
            .put("origins", JSONObject(origins.filterKeys { it == active || it == previous })).toString())
        Files.move(tmp.toPath(), state.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun origins() = read().optJSONObject("origins")?.let { o -> o.keys().asSequence().associateWith(o::getString) }.orEmpty()

    /** Removes interrupted downloads, extractions and installations. */
    fun cleanup() {
        staging.deleteRecursively()
        File(download.path + ".part").delete()
        val keep = setOf(read().optString("active"), read().optString("previous"))
        packs.listFiles()?.filter { it.name !in keep }?.forEach { it.deleteRecursively() }
    }

    /** Validates [zip] into the staging directory; the installed data is not touched. */
    fun stage(zip: File) = unpack(zip, staging, app)

    /** Makes the staged pack active; the current one becomes the previous version. */
    fun install(info: PackInfo, origin: String) {
        need(File(staging, "pack.json").isFile, "Kein geprüftes Paket vorhanden.")
        val name = "pack-${info.version}-${System.currentTimeMillis()}"
        packs.mkdirs()
        Files.move(staging.toPath(), File(packs, name).toPath(), StandardCopyOption.ATOMIC_MOVE)
        val current = read().optString("active").ifEmpty { null }
        write(name, current ?: read().optString("previous").ifEmpty { null }, origins() + (name to origin))
        download.delete()
        cleanup()
    }

    /** Swaps active and previous pack; with no active pack the previous one becomes active. */
    fun restorePrevious() {
        val s = read()
        val prev = s.optString("previous").ifEmpty { null } ?: throw PackError("Keine vorherige Version vorhanden.")
        need(previous()?.info?.compatible(app) == true, "Die vorherige Version ist mit dieser App nicht kompatibel.")
        write(prev, s.optString("active").ifEmpty { null }, origins())
    }

    /** Uses the bundled data; the installed pack is kept as previous version. */
    fun useBundled() {
        val s = read()
        val current = s.optString("active").ifEmpty { null } ?: return
        write(null, current, origins())
    }
}
