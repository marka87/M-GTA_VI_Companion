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

    @Config(qualifiers = "w320dp-h568dp")
    @Test fun compactScreenScrolls() {
        awaitText("Alles durchsuchen")
        ui.onNodeWithText("Alles durchsuchen").performScrollTo().performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Dienstleistungen"))
        ui.onNodeWithText("Dienstleistungen").assertIsDisplayed().performClick()
        ui.onNodeWithText("‹ Dienstleistungen").performScrollTo().performClick()
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNodeWithText("Quellen & Lizenzen").performScrollTo().performClick()
        ui.onNodeWithText("BSD 2-Clause License", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test fun linkedModelAndFavorites() {
        awaitText("Alles durchsuchen")
        ui.onNodeWithText("Alles durchsuchen").performClick()
        ui.onNodeWithText("Fahrzeuge").performClick()
        ui.onNodeWithText("Katalog · Boote").performClick()
        ui.onNodeWithText("Airgator Airboat 09").performClick()
        ui.onNodeWithText("☆ Zu Favoriten").performScrollTo().performClick()
        awaitText("★ Favorit entfernen")
        ui.onNodeWithText("Mögliche Fundorte", substring = true).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("‹ Zurück").performClick()
        ui.onNodeWithText("‹ Katalog · Boote").assertExists()
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNodeWithText("Favoriten").performScrollTo().performClick()
        ui.onNodeWithText("Airgator Airboat 09").performClick()
        ui.onNodeWithText("★ Favorit entfernen").assertExists()
    }

    @Test fun exploreAndTrack() {
        awaitText("Alles durchsuchen")
        ui.onNodeWithText("Alles durchsuchen").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Mitchel Auto")
        ui.onNodeWithText("Mitchel Auto Center").performClick()
        ui.onNodeWithText("Grid · X", substring = true).assertDoesNotExist()
        ui.onNodeWithText("Daten & Quellen anzeigen").performScrollTo().performClick()
        ui.onNodeWithText("Grid · X", substring = true).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Auf Karte zeigen").performScrollTo().performClick()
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

    @Test fun closeGapOnlyAfterConfirmation() {
        awaitText("Zur Story")
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Lückentest")
        ui.onNodeWithText("Profil anlegen").performClick()
        awaitText("Lückentest")
        ui.onNodeWithText("Story").performClick()
        ui.onNode(isToggleable()).performClick()
        ui.onNodeWithText("Gear Up").performScrollTo().performClick()
        ui.onNodeWithText("Aktiv").performClick()
        ui.onNodeWithText("Frühere Missionen offen").assertExists()
        ui.onNodeWithText("Abbrechen").performClick()
        ui.onNodeWithText("Offen").assertIsSelected()
        ui.onNodeWithText("Erledigt").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Frühere im aktuellen Kapitel", substring = true))
        ui.onNodeWithText("Frühere im aktuellen Kapitel", substring = true).performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Gone Fishing"))
        ui.onNodeWithText("Gone Fishing").performClick()
        awaitText("Bestätigen · 2 abschließen")
        ui.onNodeWithText("Bestätigen · 2 abschließen").performClick()
        ui.waitUntil(5000) { ui.onAllNodes(hasText("Erledigt") and isSelected()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("‹ Zurück").performClick()
        awaitText("Gesamt  ·  Haupt 2/91   ·   Neben 0/2")
        ui.onNodeWithText("Gear Up").performClick()
        ui.onNodeWithText("Aktiv").performClick()
        ui.onNodeWithText("0 von 1 ausgewählt").assertExists()
        ui.onNodeWithText("Abbrechen").performClick()
        ui.onNodeWithText("Erledigt").assertIsSelected()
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
        ui.onNodeWithText("Alle vorherigen Hauptmissionen auswählen").performClick()
        ui.onNodeWithText("Auswahl aufheben").performClick()
        ui.onNodeWithText("0 von ", substring = true).assertExists()
        ui.onNodeWithText("‹ Andere Mission").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Ambulance Chaser"))
        ui.onNodeWithText("Ambulance Chaser").performClick()
        ui.onNodeWithText("Alle früheren Kapitel auswählen").performScrollTo().performClick()
        ui.onNodeWithText("Bestätigen · 22 abschließen").assertExists()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Frühere im aktuellen Kapitel", substring = true))
        ui.onNodeWithText("Frühere im aktuellen Kapitel", substring = true).performClick()
        ui.onNodeWithText("Bestätigen · 23 abschließen").assertExists()
        ui.onNodeWithText("‹ Andere Mission").performClick()
        ui.onNodeWithText("Abbrechen").performClick()
        ui.onNodeWithText("Gesamt  ·  Haupt 0/91   ·   Neben 0/2").assertExists()
        ui.onNodeWithText("Spielstand übernehmen").performClick()
        ui.onNodeWithText("Gear Up").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Prologue"))
        ui.onNodeWithText("Prologue").performClick()
        ui.onNodeWithText("Bestätigen · 1 abschließen").performClick()
        awaitText("▶ Aktuelle Hauptmission")
        ui.onNodeWithText("Gesamt  ·  Haupt 1/91   ·   Neben 0/2").assertExists()
        ui.onNodeWithText("Prologue").performClick()
        ui.onNodeWithText("Offen").performClick()
        ui.onNodeWithText("Status ändern").performClick()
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
        ui.onNodeWithText("Filter · Fokus").performClick()
        ui.onNodeWithText("Fahrzeuge").performClick()
        awaitText("Fertig · 849 Orte")
        ui.onNodeWithText("Waffen").performScrollTo().performClick()
        ui.onNodeWithText("Fertig · 1211 Orte").performClick()
        ui.onNodeWithText("Gesamtansicht").performClick()
        awaitText("1211 Orte · unbestätigt")
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNodeWithText("Kartenverwaltung").performClick()
        ui.onNodeWithText("Kartenpaket importieren").assertExists()
        ui.onNodeWithText("Karte").performClick()
        awaitText("1211 Orte · unbestätigt")
        ui.onNodeWithText("Filter · 2/8").performClick()
        ui.onNodeWithText("Keine").performScrollTo().performClick()
        ui.onNodeWithText("Fertig · 0 Orte").performClick()
        awaitText("0 Orte · unbestätigt")
    }
}
