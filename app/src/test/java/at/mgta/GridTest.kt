package at.mgta

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import java.io.File
import kotlin.system.measureNanoTime
import org.junit.Assert.*
import org.junit.Test

class GridTest {
    @Test fun viewportAndFullSnapshot() {
        val points = Starter { File("../data", it).readText() }.parse().filter { it.x != null && it.alias == null }
        val camera = Camera(Offset(512f, 512f), 1f, IntSize(1080, 1920))
        assertEquals(Offset(0f, 420f), camera.screen(Offset.Zero))
        assertEquals(Offset(1080f, 1500f), camera.screen(Offset(1024f, 1024f)))
        val pivot = Offset(410f, 910f)
        val zoomed = camera.transform(pivot, Offset.Zero, 16f)
        assertTrue((camera.world(pivot) - zoomed.world(pivot)).getDistance() < .001f)
        for (row in points) {
            assertTrue((zoomed.world(zoomed.screen(row.point())) - row.point()).getDistance() < .001f)
        }
        val fitted = overview(points, camera.size, 108f)
        for (row in points) {
            val p = fitted.screen(row.point())
            assertTrue(p.x in 107.9f..972.1f && p.y in 107.9f..1812.1f)
        }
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
