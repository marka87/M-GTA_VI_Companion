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

    /** Waits until the profile exists and is the selected one, not just typed into the field. */
    private fun awaitProfile(name: String) {
        try {
            ui.waitUntil(20000) { ui.onAllNodes(hasText(name) and hasText("Ausgewählt")).fetchSemanticsNodes().isNotEmpty() }
        } catch (e: Throwable) {
            val lib = androidx.lifecycle.ViewModelProvider(ui.activity)[Library::class.java]
            println("DEBUG error=${lib.error} selected=${lib.selected} profiles=" +
                kotlinx.coroutines.runBlocking { lib.players.allProfiles() })
            throw e
        }
    }

    @Config(qualifiers = "w320dp-h568dp")
    @Test fun compactScreenScrolls() {
        awaitText("Hauptmissionen")
        ui.onNodeWithText("Entdecken").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Dienstleistungen"))
        ui.onNodeWithText("Dienstleistungen").assertIsDisplayed().performClick()
        ui.onNodeWithText("‹ Dienstleistungen").performScrollTo().performClick()
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNodeWithText("Einstellungen").performScrollTo().performClick()
        // Data updates: installed version shown, nothing contacted until the user taps a button.
        ui.onNodeWithText("Paket 1 ·", substring = true).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Mitgeliefert", substring = true).assertExists()
        ui.onNodeWithText("noch nie").assertExists()
        ui.onNodeWithText("Nach Updates suchen").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Lokal importieren").assertExists()
        ui.onNodeWithText("Quellen & Lizenzen").performScrollTo().performClick()
        ui.onNodeWithText("BSD 2-Clause License", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Config(qualifiers = "w600dp-h960dp", fontScale = 1.3f)
    @Test fun mapCheckboxesRemainReachableOnWideScreen() {
        awaitText("Hauptmissionen")
        ui.onNodeWithText("Karte").performClick()
        ui.onNodeWithContentDescription("Kartenfilter").performClick()
        ui.onNodeWithText("Keine").performScrollTo().performClick()
        for (g in Group.entries.drop(2)) {
            ui.onNodeWithText(g.label).performScrollTo().assertIsDisplayed().assertIsOff().performClick()
            ui.onNodeWithText(g.label).assertIsOn()
        }
        ui.onNodeWithText("Fertig · 10322 Orte").performClick()
        ui.onNodeWithContentDescription("Gesamtansicht").performClick()
    }

    @Test fun linkedModelAndFavorites() {
        awaitText("Hauptmissionen")
        ui.onNodeWithText("Entdecken").performClick()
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
        awaitText("Hauptmissionen")
        ui.onNodeWithText("Entdecken").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Mitchel Auto")
        ui.onNodeWithText("Mitchel Auto Center").performClick()
        ui.onNodeWithText("Grid · X", substring = true).assertDoesNotExist()
        ui.onNodeWithText("Daten & Quellen anzeigen").performScrollTo().performClick()
        ui.onNodeWithText("Grid · X", substring = true).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Auf Karte zeigen").performScrollTo().performClick()
        ui.onNodeWithContentDescription("Koordinatengrid", substring = true)
            .performTouchInput { longClick(center) }
        ui.onNodeWithText("Spielerposition setzen").performClick()
        ui.waitUntil(5000) { ui.onAllNodes(hasText("Löschen") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Löschen").performClick()
        awaitText("Position nicht gesetzt")
        ui.onNodeWithText("Story").performClick()
        ui.onNodeWithText("Prologue").assertDoesNotExist()
        spoilersOn()
        ui.onNodeWithText("Prologue").performClick()
        ui.onNodeWithText("Erledigt").performClick()
        ui.onNodeWithText("Home").performClick()
        awaitText("1/91")
    }

    @Test fun closeGapOnlyAfterConfirmation() {
        awaitText("Hauptmissionen")
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNodeWithText("Profile verwalten").performScrollTo().performClick()
        ui.onNode(hasSetTextAction()).performScrollTo().performTextInput("Lückentest")
        ui.onNodeWithText("Profil anlegen").performScrollTo().performClick()
        awaitProfile("Lückentest")
        ui.onNodeWithText("Story").performClick()
        spoilersOn()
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
        awaitText("2/91")
        ui.onNodeWithText("0/2").assertExists()
        ui.onNodeWithText("Gear Up").performClick()
        ui.onNodeWithText("Aktiv").performClick()
        ui.onNodeWithText("0 von 1 ausgewählt").assertExists()
        ui.onNodeWithText("Abbrechen").performClick()
        ui.onNodeWithText("Erledigt").assertIsSelected()
    }

    @Test fun previewBeforeConfirming() {
        awaitText("Hauptmissionen")
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNodeWithText("Profile verwalten").performScrollTo().performClick()
        ui.onNode(hasSetTextAction()).performScrollTo().performTextInput("Übernahme")
        ui.onNodeWithText("Profil anlegen").performScrollTo().performClick()
        awaitProfile("Übernahme")
        ui.onNodeWithText("Story").performClick()
        spoilersOn()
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
        ui.onNodeWithText("0/91").assertExists()
        ui.onNodeWithText("0/2").assertExists()
        ui.onNodeWithText("Spielstand übernehmen").performClick()
        ui.onNodeWithText("Gear Up").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Prologue"))
        ui.onNodeWithText("Prologue").performClick()
        ui.onNodeWithText("Bestätigen · 1 abschließen").performClick()
        awaitText("▶ Aktuelle Hauptmission")
        ui.onNodeWithText("1/91").assertExists()
        ui.onNodeWithText("0/2").assertExists()
        ui.onNodeWithText("Prologue").performClick()
        ui.onNodeWithText("Offen").performClick()
        ui.onNodeWithText("Status ändern").performClick()
        ui.onNodeWithText("‹ Zurück").performClick()
        awaitText("0/91")
        ui.onNodeWithText("0/2").assertExists()
    }

    private fun newProfile(name: String) {
        awaitText("Hauptmissionen")
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNodeWithText("Profile verwalten").performScrollTo().performClick()
        ui.onNode(hasSetTextAction()).performScrollTo().performTextInput(name)
        ui.onNodeWithText("Profil anlegen").performScrollTo().performClick()
        awaitProfile(name)
        ui.onNodeWithText("Story").performClick()
        spoilersOn()
    }

    /** Spoilers are stored per profile and the test database outlives a single test, so only switch them on. */
    private fun spoilersOn() {
        ui.waitForIdle()
        if (ui.onAllNodes(isToggleable() and isOff()).fetchSemanticsNodes().isNotEmpty())
            ui.onNode(isToggleable()).performClick()
        ui.waitUntil(5000) { ui.onAllNodes(isToggleable() and isOn()).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun homeAndStoryShareProgress() {
        newProfile("Konsistenz")
        ui.onNodeWithText("Keine aktive Hauptmission").assertExists()
        ui.onNodeWithText("Spielstand übernehmen").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Welcome to Vice City"))
        ui.onNodeWithText("Welcome to Vice City").performClick()
        ui.onNodeWithText("Alle vorherigen Hauptmissionen auswählen").performClick()
        ui.onNodeWithText("Bestätigen · 33 abschließen").performClick()
        awaitText("▶ Aktuelle Hauptmission")
        ui.onNodeWithText("33/91").assertExists()
        ui.onNodeWithText("Home").performClick()
        awaitText("33/91")
        ui.onNodeWithText("▶ Aktuelle Hauptmission", substring = true).performScrollTo().assertExists()
        ui.onNodeWithText("Welcome to Vice City").performScrollTo().performClick()
        ui.onNodeWithText("Erledigt").performClick()
        ui.waitUntil(5000) { ui.onAllNodes(hasText("Erledigt") and isSelected()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("‹ Zurück").performClick()
        awaitText("34/91")
        ui.onNodeWithText("Keine aktive Hauptmission").performScrollTo().assertExists()
        ui.onNodeWithText("Welcome to Vice City").assertDoesNotExist()
        ui.onNodeWithText("Story").performClick()
        ui.onNodeWithText("34/91").assertExists()
        ui.onNode(isToggleable() and isOn()).performClick()
        ui.waitUntil(5000) { ui.onAllNodes(isToggleable() and isOff()).fetchSemanticsNodes().isNotEmpty() }
        for (page in listOf("Home", "Mein Spiel", "Story")) {
            ui.onNodeWithText(page).performClick()
            awaitText("34/91")
            ui.onNodeWithText("0/2").assertExists()
            ui.onNodeWithText("Welcome to Vice City").assertDoesNotExist()
        }
        spoilersOn()
        awaitText("34/91")
        ui.onNodeWithText("Keine aktive Hauptmission").assertExists()
    }

    @Test fun progressiveHelpAndMapReturn() {
        newProfile("Hilfe")
        ui.onNodeWithText("Gone Fishing").performScrollTo().performClick()
        ui.onNodeWithText("Auftraggeber · Cal Hampton").performScrollTo().assertExists()
        ui.onNodeWithText("Kingfishers").assertDoesNotExist()
        ui.onNodeWithText("Stufe 1 öffnen", substring = true).performScrollTo().performClick()
        ui.onNodeWithText("Kingfishers").performScrollTo().assertExists()
        ui.onNodeWithText("Hauptziele").assertDoesNotExist()
        ui.onNodeWithText("Stufe 2 öffnen", substring = true).performScrollTo().performClick()
        ui.onNodeWithText("Hauptziele").performScrollTo().assertExists()
        ui.onNodeWithText("⟶ Schaltet frei").assertDoesNotExist()
        ui.onNodeWithText("Stufe 3 öffnen", substring = true).performScrollTo().performClick()
        ui.onNodeWithText("⟶ Schaltet frei").performScrollTo().assertExists()
        ui.onNodeWithText("Gear Up").performScrollTo().performClick()
        ui.onNodeWithText("🔒 Noch gesperrt").performScrollTo().assertExists()
        ui.onNodeWithText("Gone Fishing").performScrollTo().assertExists()
        ui.onNodeWithText("‹ Zurück").performClick()
        ui.onNodeWithText("‹ Zurück").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Pipework"))
        ui.onNodeWithText("Pipework").performClick()
        ui.onNodeWithText("Freigeschaltet durch diese 4 Missionen", substring = true).performScrollTo().assertExists()
        ui.onNodeWithText("Stufe 2 öffnen", substring = true).performScrollTo().performClick()
        ui.onNodeWithText("Auf Karte zeigen").performScrollTo().performClick()
        awaitText("Fokus")
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
        awaitText("Missionshilfe")
        ui.onNodeWithText("Pipework").assertExists()
        ui.onNodeWithText("‹ Zurück").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Spielstand übernehmen"))
    }

    @Test fun cheatsAndCompletion() {
        awaitText("Hauptmissionen")
        newProfile("Cheattest")
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNodeWithText("Cheats").performScrollTo().performClick()
        ui.onNodeWithText("61 Cheats · 19 mit gemeldeter Eingabe · 42 unvollständig").assertExists()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("\$250,000"))
        ui.onNodeWithText("\$250,000").performClick()
        ui.onNodeWithText("Gibt dir sofort 250.000 \$").performScrollTo().assertExists()
        ui.onNodeWithText("Noch gesperrt").performScrollTo().assertExists()
        ui.onNodeWithText("Lesbar:", substring = true).assertDoesNotExist()
        ui.onNodeWithText("Gemeldete Eingabe anzeigen").performScrollTo().performClick()
        ui.onNodeWithText("Lesbar: hoch, rechts, runter, links, hoch, links, runter, rechts").performScrollTo().assertExists()
        ui.onNodeWithText("Xbox").performClick()
        ui.onNodeWithText("LB + RB", substring = true).assertExists()
        ui.onNodeWithText("Daten & Quellen anzeigen").performScrollTo().performClick()
        ui.onNodeWithText("Hinweis · Instantly gives you \$250,000").performScrollTo().assertExists()
        ui.onNodeWithText("‹ Zurück").performClick()
        ui.onNodeWithText("Mit Eingabe").performClick()
        ui.onNodeWithText("‹ Zurück").performClick()
        ui.onNodeWithText("100 % Spielfortschritt").performScrollTo().performClick()
        ui.onNodeWithText("Erfüllte 100-%-Kriterien · 0 von 35").assertExists()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Banküberfälle"))
        ui.onAllNodesWithText("Fundorte in der App als gefunden markiert").onFirst().assertExists()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Geknackte Tresorräume"))
        ui.onNodeWithText("Geknackte Tresorräume").performClick()
        ui.onNodeWithText("Als erfüllt bestätigen").performScrollTo().performClick()
        awaitText("✓ Erfüllt (bestätigt)")
        ui.onNodeWithText("‹ Zurück").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        awaitText("Erfüllte 100-%-Kriterien · 1 von 35")
    }

    @Config(qualifiers = "w320dp-h568dp", fontScale = 1.5f)
    @Test fun largeFontMissionDetails() {
        awaitText("Hauptmissionen")
        ui.onNodeWithText("Story").performClick()
        spoilersOn()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Prologue"))
        ui.onNodeWithText("Prologue").performClick()
        ui.onNodeWithText("Missionshilfe").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Stufe 2 öffnen", substring = true).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("☆ Zu Favoriten").performScrollTo().assertIsDisplayed()
    }

    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test fun mapSheet() {
        awaitText("Hauptmissionen")
        ui.onNodeWithText("Entdecken").performClick()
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
        ui.onNodeWithText("Fokus").performClick()
        ui.onNodeWithText("Fahrzeuge").performScrollTo().assertIsOff().performClick()
        ui.onNodeWithText("Fahrzeuge").assertIsOn()
        awaitText("Fertig · 849 Orte")
        ui.onNodeWithText("Waffen").performScrollTo().performClick()
        ui.onNodeWithText("Fertig · 1211 Orte").performClick()
        ui.onNodeWithContentDescription("Gesamtansicht").performClick()
        awaitText("1211 Orte · Community · unbestätigt")
        ui.onNodeWithText("Mein Spiel").performClick()
        ui.onNodeWithText("Einstellungen").performScrollTo().performClick()
        ui.onNodeWithText("Kartenverwaltung").performScrollTo().performClick()
        ui.onNodeWithText("Kartenpaket importieren").assertExists()
        ui.onNodeWithText("Karte").performClick()
        awaitText("1211 Orte · Community · unbestätigt")
        ui.onNodeWithText("2/8").performClick()
        ui.onNodeWithText("Keine").performScrollTo().performClick()
        ui.onNodeWithText("Fertig · 0 Orte").performClick()
        awaitText("0 Orte · Community · unbestätigt")
    }

    @Test fun dashboardMarkersNearbyAndHistory() {
        newProfile("Nähetest")
        ui.onNodeWithText("Home").performClick()
        awaitText("Hauptmissionen")
        ui.onNodeWithText("Position setzen").assertExists()
        ui.onNodeWithText("Alles durchsuchen").assertDoesNotExist()
        awaitText("Mission auswählen")
        ui.onNodeWithText("Keine aktive Hauptmission").assertExists()
        ui.onNodeWithText("Karte").performClick()
        val grid = ui.onNodeWithContentDescription("Koordinatengrid", substring = true)
        grid.performTouchInput { longClick(center) }
        ui.onNodeWithText("Eigenen Marker erstellen").performClick()
        ui.onNode(hasSetTextAction() and hasText("Name")).performTextInput("Testmarker")
        ui.onNodeWithText("Geheimnis").performClick()
        ui.onNodeWithText("Speichern").performClick()
        grid.performTouchInput { longClick(center) }
        ui.onNodeWithText("Spielerposition setzen").performClick()
        awaitText("Nähe")
        ui.onNodeWithText("Home").performClick()
        awaitText("Alle anzeigen ›")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Eigene Marker"))
        ui.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        ui.onAllNodesWithText("Alle anzeigen ›").onFirst().performScrollTo().performClick()
        awaitText("Erledigte ausblenden")
        ui.onNodeWithText("Alle").performClick()
        ui.onNodeWithText("◆ Eigene Marker").performScrollTo().performClick()
        ui.onNode(hasText("◆ Eigene Marker") and isNotSelected()).assertExists()
        ui.onNodeWithText("◆ Eigene Marker").performClick()
        ui.onNode(hasText("◆ Eigene Marker") and isSelected()).assertExists()
        // Ranking runs off the main thread, which Compose idling does not track; distance 0 puts the marker first.
        awaitText("Testmarker")
        ui.onNodeWithText("Testmarker").performClick()
        ui.onNodeWithText("Eigener Marker").assertExists()
        ui.onNodeWithText("Abbrechen").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        ui.onNodeWithText("‹ Zurück").performClick()
        ui.onNodeWithText("Entdecken").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Mitchel Auto")
        ui.onNodeWithText("Mitchel Auto Center").performClick()
        ui.onNodeWithText("Home").performClick()
        awaitText("Hauptmissionen")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Verlauf anzeigen ›"))
        ui.onNodeWithText("Verlauf anzeigen ›").performClick()
        ui.onNodeWithText("Mitchel Auto Center").assertExists()
        ui.onNodeWithText("Entfernen").performClick()
        awaitText("Noch nichts angesehen.")
    }
}
