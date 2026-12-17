package at.mgta

import androidx.compose.ui.test.*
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
        awaitText("1 von 93 Missionen erledigt")
    }
}
