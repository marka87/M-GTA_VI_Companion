package at.mgta

import androidx.compose.ui.test.*
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp")
class NavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun awaitText(text: String) {
        ui.waitUntil(20000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun exploreAndTrack() {
        awaitText("Alles durchsuchen")
        ui.onNodeWithText("Alles durchsuchen").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Mitchel Auto")
        ui.onNodeWithText("Mitchel Auto Center").performClick()
        ui.onNodeWithText("Auf Karte zeigen").performClick()
        ui.onNodeWithContentDescription("Koordinatengrid", substring = true)
            .performTouchInput { longClick(center) }
        ui.waitUntil(5000) { ui.onAllNodes(hasText("Löschen") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Löschen").performClick()
        awaitText("Position nicht gesetzt")
        ui.onNodeWithText("Story").performClick()
        ui.onNodeWithText("Prologue").assertDoesNotExist()
        ui.onNode(isToggleable()).performClick()
        ui.onNodeWithText("Prologue").performClick()
        ui.onNodeWithText("Erledigt").performClick()
        ui.onNodeWithText("Home").performClick()
        awaitText("Haupt 1/91   ·   Neben 0/2")
    }

    @Test fun previewBeforeConfirming() {
        awaitText("Zur Story")
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Übernahme")
        ui.onNodeWithText("Profil anlegen").performClick()
        awaitText("Übernahme")
        ui.onNodeWithText("Story").performClick()
        ui.onNode(isToggleable()).performClick()
        ui.onNodeWithText("Spielstand übernehmen").performClick()
        ui.onNodeWithText("Gear Up").performClick()
        ui.onNodeWithText("Prologue").performClick()
        ui.onNodeWithText("‹ Andere Mission").performClick()
        ui.onNodeWithText("Abbrechen").performClick()
        ui.onNodeWithText("Gesamt  ·  Haupt 0/91   ·   Neben 0/2").assertExists()
        ui.onNodeWithText("Spielstand übernehmen").performClick()
        ui.onNodeWithText("Gear Up").performClick()
        ui.onNodeWithText("Prologue").performClick()
        ui.onNodeWithText("Bestätigen · 1 abschließen").performScrollTo().performClick()
        awaitText("▶ Aktuelle Hauptmission")
        ui.onNodeWithText("Gesamt  ·  Haupt 1/91   ·   Neben 0/2").assertExists()
        ui.onNodeWithText("Prologue").performClick()
        ui.onNodeWithText("Offen").performClick()
        ui.onNodeWithText("‹ Zurück").performClick()
        awaitText("Gesamt  ·  Haupt 0/91   ·   Neben 0/2")
    }

    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test fun mapSheet() {
        awaitText("Alles durchsuchen")
        ui.onNodeWithText("Alles durchsuchen").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Mitchel Auto")
        ui.onNodeWithText("Mitchel Auto Center").performClick()
        ui.onNodeWithText("Auf Karte zeigen").performClick()
        val grid = ui.onNodeWithContentDescription("Koordinatengrid", substring = true)
        val bounds = grid.fetchSemanticsNode().boundsInWindow
        val image = ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            Bitmap.createBitmap(bitmap, bounds.left.toInt(), bounds.top.toInt(),
                bounds.width.toInt(), bounds.height.toInt()).asImageBitmap().toPixelMap()
        }
        // Thin lines and icon edges are antialiased at mdpi.
        val colors = mutableSetOf<androidx.compose.ui.graphics.Color>()
        for (x in 0 until image.width) for (y in 0 until image.height) colors.add(image[x, y])
        for (expected in listOf(base, line, accent, Group.Estate.tint)) {
            org.junit.Assert.assertTrue("Missing $expected", colors.any {
                kotlin.math.abs(it.red - expected.red) + kotlin.math.abs(it.green - expected.green) +
                    kotlin.math.abs(it.blue - expected.blue) < 0.12f
            })
        }
        grid.performTouchInput { click(center) }
        awaitText("Mitchel Auto Center")
        ui.onNodeWithText("Mitchel Auto Center").performClick()
        ui.onNodeWithText("Auf Karte zeigen").performClick()
        ui.onNodeWithText("Fahrzeuge").performClick()
        awaitText("849 Orte · unbestätigt")
    }
}
