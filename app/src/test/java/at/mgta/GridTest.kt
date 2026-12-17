package at.mgta

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import java.io.File
import kotlin.system.measureNanoTime
import org.junit.Assert.*
import org.junit.Test

class GridTest {
    @Test fun localRasterAndGridAgree() {
        val camera = Camera(Offset(512f, 512f), 1f, IntSize(1024, 1920))
        assertEquals(4.0, camera.nativeZoom(1f), 1e-8)
        assertEquals(3.0, camera.nativeZoom(2f), 1e-8)
        assertEquals(-45.0, Offset.Zero.mercator().longitude, 1e-8)
        assertEquals(40.97989807, Offset.Zero.mercator().latitude, 1e-7)
        val style = org.json.JSONObject(rasterStyle(File("/maps/test.pmtiles")))
        assertFalse(style.has("glyphs") || style.has("sprite"))
        val source = style.getJSONObject("sources").getJSONObject("local")
        assertEquals("pmtiles://file://" + File("/maps/test.pmtiles").absolutePath, source.getString("url"))
        assertEquals(512, source.getInt("tileSize"))
    }

    @Test fun viewportAndFullSnapshot() {
        val points = Starter { File("../data", it).readText() }.parse().filter { it.x != null && it.alias == null }
        val camera = Camera(Offset(512f, 512f), 1f, IntSize(1080, 1920))
        assertEquals(Offset(0f, 420f), camera.screen(Offset.Zero))
        assertEquals(Offset(1080f, 1500f), camera.screen(Offset(1024f, 1024f)))
        val pivot = Offset(410f, 910f)
        val zoomed = camera.transform(pivot, Offset.Zero, 16f)
        assertTrue((camera.world(pivot) - zoomed.world(pivot)).getDistance() < .001f)
        for (row in points) {
            val ll = row.point().mercator()
            val x = (ll.longitude + 180) * 8192 / 360 - 3072
            val y = 1024 - 4096 * kotlin.math.asinh(kotlin.math.tan(Math.toRadians(ll.latitude))) / Math.PI
            assertEquals(row.x!!, x, .001)
            assertEquals(row.y!!, y, .001)
            assertTrue((zoomed.world(zoomed.screen(row.point())) - row.point()).getDistance() < .001f)
        }
        val fitted = overview(points, camera.size, 108f)
        for (row in points) {
            val p = fitted.screen(row.point())
            assertTrue(p.x in 107.9f..972.1f && p.y in 107.9f..1812.1f)
        }
        val vehicle = points.first { it.group() == Group.Car }
        val weapon = points.first { it.group() == Group.Weapon }
        val colors = mapOf(vehicle.category to Group.Car, weapon.category to Group.Weapon)
        assertEquals(Group.Car.tint, Cluster(listOf(vehicle, vehicle)).tint(colors))
        assertEquals(muted, Cluster(listOf(vehicle, weapon)).tint(colors))
        val groups = Clusters(points, 128)
        var count = 0
        var markers = 0
        groups.visible(camera, 0f) { cell, _ ->
            count += cell.members.size
            markers++
        }
        assertEquals(10322, count)
        assertTrue(markers in 1..64)
        val sorted = nearest(points, pivot)
        assertTrue(sorted.zipWithNext().all { (a,b) -> (a.point()-pivot).getDistance() <= (b.point()-pivot).getDistance() })
        val detail = Clusters(points, 8)
        var hits = 0
        val nanos = measureNanoTime {
            repeat(1000) { i ->
                val view = zoomed.copy(origin = Offset(300f + (i % 500), 450f))
                detail.visible(view, 48f) { _, _ -> hits++ }
            }
        }
        assertTrue(hits in 1..300000)
        println("Overview $markers clusters, 1000 viewport queries ${nanos / 1000000.0} ms, $hits cells")
    }
}
