package at.mgta

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MapPackagesTest {
    private fun fixture(): ByteArray {
        fun gzip(bytes: ByteArray) = ByteArrayOutputStream().apply {
            GZIPOutputStream(this).use { it.write(bytes) }
        }.toByteArray()
        // Synthetic single tile. Pixel rendering is outside this archive reader test.
        val tile = Base64.getDecoder().decode("UklGRhoAAABXRUJQVlA4TA0AAAAvAAAAEAcQERGIiP4HAA==")
        val root = gzip(byteArrayOf(1, 21, 1, tile.size.toByte(), 1))
        val meta = gzip("""{"tileSize":512,"type":"baselayer"}""".toByteArray())
        val header = ByteBuffer.allocate(127).order(ByteOrder.LITTLE_ENDIAN)
        val start = 127L + root.size + meta.size
        header.put("PMTiles".toByteArray()).put(3)
        header.putLong(127).putLong(root.size.toLong()).putLong(127L + root.size).putLong(meta.size.toLong())
        header.putLong(start).putLong(0).putLong(start).putLong(tile.size.toLong())
        header.putLong(1).putLong(1).putLong(1).putInt(0x04010201).put(3).put(3)
        return header.array() + root + meta + tile
    }

    @Test fun mapControlsAndLayerSurviveRestartAndRestore() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val maps = MapPackages(app)
        maps.install("Day", 0, {}) { fixture().inputStream() }
        val day = maps.active!!
        val view = MapViewPrefs(listOf(Group.Weapon), true, false, 120f, 880f, 12f)
        maps.saveView(view)
        val restarted = MapPackages(app)
        assertEquals(view, restarted.view)
        assertEquals(day, restarted.active)
        restarted.select(null)
        restarted.restoreView(MapViewPrefs.parse(view.copy(layer = day.file.name).json()))
        assertEquals(day, restarted.active)
        restarted.restoreView(view.copy(layer = "missing"))
        assertNull(MapPackages(app).active)
        assertEquals(1, restarted.installed.size)
    }

    @Test fun importSwitchRestartAndDelete() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val maps = MapPackages(app)
        val bytes = fixture()
        maps.install("Day", 0, {}) { bytes.inputStream() }
        val day = maps.active!!
        maps.install("Night", bytes.size.toLong(), {}) { bytes.inputStream() }
        val night = maps.active!!
        assertEquals(2, maps.installed.size)
        assertEquals(night, MapPackages(app).active)
        maps.select(day)
        maps.rename(day, "Tag")
        val restart = MapPackages(app)
        assertEquals("Tag", restart.active?.name)
        assertTrue(restart.delete(night))
        assertTrue(restart.delete(restart.active!!))
        assertNull(MapPackages(app).active)
        assertFalse(day.file.exists())
    }

    @Test fun failedOrCancelledImportKeepsMap() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val maps = MapPackages(app)
        val bytes = fixture()
        maps.install("Day", 0, {}) { bytes.inputStream() }
        val day = maps.active
        for (index in listOf(0, 7, 24, 99, 127, bytes.size - 34)) {
            val damaged = bytes.clone().apply { set(index, 0) }
            assertTrue(runCatching { maps.install("Invalid", 0, {}) { damaged.inputStream() } }.isFailure)
        }
        assertTrue(runCatching { maps.install("Short", 0, {}) { bytes.take(50).toByteArray().inputStream() } }.isFailure)
        assertTrue(runCatching { maps.install("Huge", Long.MAX_VALUE, {}) { bytes.inputStream() } }.isFailure)
        val job = launch {
            maps.install("Cancelled", 0, { cancel() }) { bytes.inputStream() }
        }
        job.join()
        assertTrue(job.isCancelled)
        assertEquals(day, MapPackages(app).active)
        assertEquals(1, File(app.filesDir, "maps").listFiles()!!.size)
        assertTrue(maps.delete(day!!))
    }
}
