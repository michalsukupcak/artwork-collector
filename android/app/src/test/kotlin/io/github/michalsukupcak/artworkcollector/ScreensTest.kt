package io.github.michalsukupcak.artworkcollector

import android.content.ClipboardManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PHONE = "w411dp-h891dp-420dpi"
private const val TABLET = "w1280dp-h800dp-land-xhdpi"

/** Walks through the app with the real collection. `./gradlew recordRoborazziDebug` also saves pictures of each step. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = TestApp::class, sdk = [36], qualifiers = PHONE)
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        // Pictures load on real threads, which the test clock doesn't wait for.
        repeat(25) { Thread.sleep(80); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("build/shots/$name.png")
    }

    private fun waitFor(text: String) = rule.waitUntil(20_000) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun list() = rule.onAllNodes(hasScrollToNodeAction()).onFirst()
    private fun tap(text: String) = rule.onAllNodesWithText(text).onFirst().performClick()

    private fun openMartin() {
        waitFor("Fourteen painters")
        list().performScrollToNode(hasText("John Martin"))
        tap("John Martin")
        waitFor("Browsing")
    }

    @Test fun home() {
        waitFor("Fourteen painters")
        shot("home")
        tap("Movement")
        waitFor("Academic art")
        shot("home-movement")
    }

    @Test fun search() {
        waitFor("Fourteen painters")
        tap("Search artists and titles")
        rule.onNodeWithText("Artists and titles, in any language").performTextInput("vesuv")
        waitFor("Works")
        shot("search")
    }

    @Test fun artistSelectionAndRequest() {
        openMartin()
        shot("artist")
        list().performScrollToNode(hasContentDescription("Select The Bard"))
        rule.onNodeWithContentDescription("Select The Bard").performClick()
        rule.onNodeWithText("1 selected").assertIsDisplayed()
        shot("artist-selected")
        rule.onNodeWithText("Copy").performClick()
        waitFor("Copied")
        val clip = rule.activity.getSystemService(ClipboardManager::class.java).primaryClip!!.getItemAt(0).text.lines()
        assertEquals("Artwork Collector: move to Gallery (follow claude/procedures/add-artwork-to-gallery.md)", clip[0])
        assertTrue(clip[1], Regex("- john-martin/the-bard[-a-z]* \\| The Bard \\(.+\\)").matches(clip[1]))
    }

    @Test fun viewer() {
        openMartin()
        list().performScrollToNode(hasContentDescription("Select The Bard"))
        tap("The Bard")
        waitFor("Open full-size original")
        shot("viewer")
        val picture = rule.onAllNodes(hasContentDescription("The Bard, John Martin", substring = true)).onFirst()
        picture.performTouchInput { doubleClick() }
        shot("viewer-zoomed")
        // While zoomed, a drag moves the picture instead of turning the page or closing it.
        picture.performTouchInput { swipeLeft() }
        rule.onNodeWithText("17 of 61").assertExists()
        picture.performTouchInput { doubleClick() }
        rule.waitForIdle()
        picture.performTouchInput { swipeLeft() }
        waitFor("18 of 61")
        rule.onNodeWithContentDescription("Close").assertIsDisplayed()
        rule.onNodeWithContentDescription("Close").performClick()
        rule.onNodeWithContentDescription("Select The Bard").assertIsDisplayed()
    }

    @Test fun galleryAndTimelines() {
        waitFor("Fourteen painters")
        rule.onNodeWithText("Gallery").performClick()
        waitFor("2 works from 1 artist")
        shot("gallery")
        rule.onNodeWithText("Timeline").performClick()
        waitFor("Lifespans")
        shot("timeline")
        tap("John Martin")
        waitFor("Browsing only")
        shot("artist-timeline")
        rule.onAllNodes(hasContentDescription("The Bard", substring = true)).onFirst().performClick()
        waitFor(" of 61")
        shot("artist-timeline-chosen")
    }

    @Test @Config(qualifiers = TABLET) fun tablet() {
        waitFor("Fourteen painters")
        shot("tablet-home")
        openMartin()
        shot("tablet-artist")
        list().performScrollToNode(hasContentDescription("Select The Bard"))
        tap("The Bard")
        waitFor("Open full-size original")
        shot("tablet-viewer")
        rule.onNodeWithContentDescription("Close").performClick()
        rule.onNodeWithContentDescription("Back").performClick()
        tap("Timeline")
        waitFor("Lifespans")
        shot("tablet-timeline")
        tap("John Martin")
        waitFor("Browsing only")
        shot("tablet-artist-timeline")
    }
}
