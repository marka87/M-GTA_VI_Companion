package at.mgta

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.*
import org.maplibre.android.tile.TileOperation
import java.io.File
import kotlin.math.*

internal fun Offset.mercator(): LatLng = LatLng(
    Math.toDegrees(atan(sinh(PI * (1 - 2 * (y + 3072.0) / 8192)))),
    (x + 3072.0) * 360 / 8192 - 180
)

// One MapLibre world is 512 logical pixels at zoom zero.
internal fun Camera.nativeZoom(pixelRatio: Float) = log2(scale * 8192.0 / (512 * pixelRatio))

internal fun rasterStyle(file: File) = """
    {"version":8,"sources":{"local":{"type":"raster","tileSize":512,
    "url":${org.json.JSONObject.quote("pmtiles://file://" + file.absolutePath)}}},
    "layers":[{"id":"map","type":"raster","source":"local","paint":{"raster-fade-duration":0}}]}
""".trimIndent()

@Composable
internal fun RasterBackground(file: File, camera: Camera, fallback: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val error by rememberUpdatedState(fallback)
    val ratio = min(1f, min(camera.size.width, camera.size.height).coerceAtLeast(1) / 512f)
    key(file, ratio) {
        var map by remember { mutableStateOf<MapLibreMap?>(null) }
        val view = remember {
            try {
                MapLibre.getInstance(context)
                MapView(context, MapLibreMapOptions.createFromAttributes(context)
                    .textureMode(true).pixelRatio(ratio)
                    .compassEnabled(false).logoEnabled(false).attributionEnabled(false))
            } catch (_: LinkageError) {
                null
            } catch (_: RuntimeException) {
                null
            }
        }
        if (view == null) {
            LaunchedEffect(Unit) { error() }
        } else {
            DisposableEffect(view, owner) {
                var alive = true
                fun fail() { view.post { if (alive) error() } }
                view.addOnDidFailLoadingMapListener { fail() }
                view.addOnRenderErrorListener { fail() }
                view.addOnTileActionListener { action, _, _, _, _, _, _ ->
                    if (action == TileOperation.Error) fail()
                }
                view.onCreate(null)
                view.getMapAsync { ready ->
                    if (alive) {
                        ready.uiSettings.setAllGesturesEnabled(false)
                        ready.setStyle(Style.Builder().fromJson(rasterStyle(file)))
                        map = ready
                    }
                }
                val observer = object : DefaultLifecycleObserver {
                    override fun onStart(owner: LifecycleOwner) = view.onStart()
                    override fun onResume(owner: LifecycleOwner) = view.onResume()
                    override fun onPause(owner: LifecycleOwner) = view.onPause()
                    override fun onStop(owner: LifecycleOwner) = view.onStop()
                }
                owner.lifecycle.addObserver(observer)
                onDispose {
                    alive = false
                    owner.lifecycle.removeObserver(observer)
                    if (owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) view.onPause()
                    if (owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) view.onStop()
                    view.onDestroy()
                }
            }
            AndroidView(factory = { view }, modifier = Modifier.fillMaxSize()) {
                map?.moveCamera(CameraUpdateFactory.newLatLngZoom(camera.origin.mercator(), camera.nativeZoom(ratio)))
            }
        }
    }
}
