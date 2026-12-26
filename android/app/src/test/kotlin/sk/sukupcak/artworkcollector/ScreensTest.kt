package sk.sukupcak.artworkcollector

import android.content.ClipboardManager
import android.content.Intent
import android.net.ConnectivityManager
import androidx.activity.ComponentDialog
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ActivityScenario
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowNetworkInfo

private const val PHONE = "w412dp-h892dp-port-420dpi"
private const val PHONE_TURNED = "w892dp-h412dp-land-420dpi"
private const val TABLET = "w1280dp-h800dp-land-xhdpi"
private const val TABLET_UPRIGHT = "w800dp-h1280dp-port-xhdpi"

/** Walks through the app with the real collection. `./gradlew recordRoborazziDebug` also saves a picture of each step. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = TestApp::class, sdk = [36], qualifiers = PHONE)
class ScreensTest {
    @get:Rule val rule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null

    /** With mobile data, the app doesn't load all small copies in the background, which would only take time here. */
    @Suppress("DEPRECATION") // Robolectric has no other way yet.
    @Before fun useMobileData() {
        val mobile = ShadowNetworkInfo.newInstance(android.net.NetworkInfo.DetailedState.CONNECTED, ConnectivityManager.TYPE_MOBILE, 0, true, android.net.NetworkInfo.State.CONNECTED)
        shadowOf(RuntimeEnvironment.getApplication().getSystemService(ConnectivityManager::class.java)).setActiveNetworkInfo(mobile)
    }

    private fun launch() { scenario = ActivityScenario.launch(MainActivity::class.java) }

    @OptIn(DelicateCoilApi::class)
    @After fun close() {
        scenario?.close()
        SingletonImageLoader.reset()
        TestApp.reset()
    }

    /** Pictures load on real threads, which the test clock doesn't wait for. */
    private fun settle() = repeat(12) { Thread.sleep(50); rule.mainClock.advanceTimeBy(100); rule.waitForIdle() }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun shot(name: String) {
        if (System.getProperty("roborazzi.test.record") != "true") return
        settle()
        // Pictures start to fade in when they are drawn for the first time.
        repeat(2) { captureScreenRoboImage("build/shots/$name.png"); Thread.sleep(250) }
    }

    private fun nodes(text: String) = rule.onAllNodesWithText(text, substring = true)
    private fun waitFor(text: String) = rule.waitUntil("“$text” shows", 20_000) { nodes(text).fetchSemanticsNodes().isNotEmpty() }
    private fun tap(text: String) = rule.onAllNodesWithText(text).onFirst().performClick()
    private fun press(description: String) = rule.onNodeWithContentDescription(description).performClick()
    private fun scrollTo(text: String) = grid().performScrollToNode(hasText(text))
    private fun grid() = rule.onAllNodes(hasScrollToNodeAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).onFirst()
    private fun back() { scenario!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle() }

    /** Back while a menu or sheet is open. */
    private fun close(what: String) {
        (ShadowDialog.getLatestDialog() as ComponentDialog).let { dialog -> dialog.window!!.decorView.post { dialog.onBackPressedDispatcher.onBackPressed() } }
        rule.waitUntil("“$what” closes", 5_000) { nodes(what).fetchSemanticsNodes().isEmpty() }
    }

    private fun openMartin() {
        launch()
        waitFor("14 painters")
        scrollTo("John Martin")
        tap("John Martin")
        waitFor("Browsing 58")
    }

    private fun hold(title: String) = rule.onAllNodesWithText(title).onFirst().performTouchInput { longClick() }

    @Test fun artists() {
        launch()
        waitFor("14 painters")
        shot("Artists")
        press("Sort by, now Birth year")
        shot("ArtistsSort")
        tap("Movement")
        waitFor("Academic art")
        shot("ArtistsMovement")
        press("Sort by, now Movement")
        tap("Birth year")
    }

    @Test fun search() {
        launch()
        waitFor("14 painters")
        tap("Search artists and titles")
        waitFor("Finds artists and paintings")
        shot("SearchOpen")
        val field = rule.onNodeWithContentDescription("Search artists and titles")
        field.performTextInput("church")
        waitFor("Frederic Edwin Church")
        shot("Search")
        press("Clear")
        field.performTextInput("vermeer")
        waitFor("Nothing found")
        shot("SearchNone")
        press("Clear")
        field.performTextInput("church")
        tap("Ruined Church by Moonlight")
        waitFor(" of ")
        rule.onNodeWithContentDescription("Select").assertDoesNotExist()
        back()
        waitFor("Paintings")
    }

    @Test fun artistPage() {
        openMartin()
        shot("Browsing")
        press("Sort")
        shot("BrowsingSort")
        tap("Title")
        press("Sort")
        tap("Year, oldest first")
        tap("About John Martin")
        waitFor("Read more")
        shot("About")
        close("Read more")
        tap("Biblical / apocalyptic")
        shot("BrowsingFilter")
        tap("Biblical / apocalyptic")
        rule.onAllNodesWithText("Clytie").onFirst().performTouchInput { swipeUp(startY = 0f, endY = -1500f) }
        shot("BrowsingScrolled")
        tap("Gallery 4")
        waitFor("The Plains of Heaven")
        shot("ArtistGallery")
        tap("Hidden 4")
        waitFor("Hyde Park")
        shot("Hidden")
    }

    @Test fun choosingAndTheRequest() {
        openMartin()
        hold("Adam's First Sight of Eve")
        waitFor("1 selected")
        tap("Clytie")
        waitFor("2 selected")
        shot("Selecting")
        // Turning the phone, or Android closing the app in the background, keeps the choice.
        scenario!!.recreate()
        waitFor("2 selected")
        rule.onNodeWithText("Hide").performClick()
        waitFor("Hide 2 works")
        shot("SendHide")
        close("Hide 2 works")
        tap("Move to Gallery")
        waitFor("Move 2 works to Gallery")
        shot("SendGallery")
        tap("Copy")
        waitFor("Copied")
        val expected = listOf(
            "Artwork Collector: move to Gallery (follow claude/procedures/add-artwork-to-gallery.md)",
            "- john-martin/adams-first-sight-of-eve | Adam's First Sight of Eve (1812)",
            "- john-martin/clytie | Clytie (1814)",
        )
        val clipboard = RuntimeEnvironment.getApplication().getSystemService(ClipboardManager::class.java)
        assertEquals(expected, clipboard.primaryClip!!.getItemAt(0).text.lines())
        tap("Share")
        val sent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(expected, sent.getStringExtra(Intent.EXTRA_TEXT)!!.lines())
        close("Move 2 works to Gallery")
        back()
        rule.onNodeWithText("2 selected").assertDoesNotExist()
        rule.onNodeWithContentDescription("Back").assertIsDisplayed()
    }

    @Test fun viewer() {
        openMartin()
        tap("Biblical / apocalyptic")
        grid().performScrollToNode(hasText("The Deluge"))
        tap("The Deluge")
        waitFor(" of 19")
        shot("Viewer")
        press("Select")
        waitFor(" · 1 selected")
        shot("ViewerSelected")
        press("Selected")
        press("Details")
        waitFor("Open the original")
        shot("ViewerDetails")
        close("Open the original")
        val position = rule.onAllNodesWithText(" of 19", substring = true).onFirst().fetchSemanticsNode().config.toString()
        val picture = rule.onNodeWithContentDescription("The Deluge, John Martin")
        picture.performTouchInput { doubleClick() }
        settle()
        shot("ViewerZoomed")
        // While zoomed, a drag moves the picture instead of turning the page.
        picture.performTouchInput { swipeLeft(startX = centerX + 100, endX = centerX) }
        assertEquals(position, rule.onAllNodesWithText(" of 19", substring = true).onFirst().fetchSemanticsNode().config.toString())
        picture.performTouchInput { doubleClick() }
        settle()
        rule.onAllNodes(isRoot()).onFirst().performTouchInput { swipeLeft() }
        settle()
        rule.onNodeWithText("The Deluge").assertIsNotDisplayed()
        back()
        waitFor("Browsing 58")
    }

    /** Zooming in on a Gallery work brings in the original, in the same place. */
    @Test fun zoomingLoadsTheOriginal() {
        openMartin()
        tap("Gallery 4")
        waitFor("The Plains of Heaven")
        tap("The Plains of Heaven")
        waitFor(" of 4")
        settle()
        shot("ViewerGallery")
        val picture = rule.onNodeWithContentDescription("The Plains of Heaven, John Martin")
        picture.performTouchInput { pinch(center + Offset(-40f, 0f), center + Offset(-400f, 0f), center + Offset(40f, 0f), center + Offset(400f, 0f)) }
        shot("ViewerZoomedBefore")
        rule.waitUntil("the original loads", 20_000) { Thread.sleep(50); TestApp.asked.any { it.startsWith("large/4000/") } }
        rule.waitUntil("the original shows", 20_000) { Thread.sleep(20); rule.onAllNodesWithContentDescription("Loading the large picture").fetchSemanticsNodes().isEmpty() }
        shot("ViewerZoomedAfter")
        rule.onNodeWithContentDescription("The Plains of Heaven, John Martin").assertIsDisplayed()
    }

    @Test fun turningThePhoneKeepsThePainting() {
        openMartin()
        tap("Gallery 4")
        waitFor("Pandemonium")
        tap("Pandemonium")
        waitFor("2 of 4")
        for (turn in listOf(PHONE_TURNED, PHONE, PHONE_TURNED)) {
            RuntimeEnvironment.setQualifiers(turn)
            scenario!!.recreate()
            waitFor("2 of 4")
        }
        shot("ViewerLandscape")
        back()
        waitFor("Gallery 4")
        shot("Landscape")
    }

    @Test fun galleryAndTimeline() {
        launch()
        waitFor("14 painters")
        tap("Gallery")
        waitFor("The Great Day of His Wrath")
        shot("Gallery")
        tap("Timeline")
        waitFor("1750")
        shot("Timeline")
        tap("John Martin")
        waitFor("1810s")
        shot("TimelineArtist")
        scrollTo("Year unknown")
        shot("TimelineArtistEnd")
        press("Artist page")
        waitFor("Browsing 58")
        back()
        waitFor("Year unknown")
        back()
        waitFor("1750")
        tap("Artists")
        waitFor("14 painters")
    }

    @Test fun withoutAConnection() {
        TestApp.offline = true
        launch()
        waitFor("Could not load the collection")
        shot("LoadError")
        TestApp.offline = false
        tap("Try again")
        waitFor("14 painters")
        // The next time it opens from the saved copy and says so.
        scenario!!.close()
        TestApp.offline = true
        launch()
        waitFor("14 painters")
        waitFor("You’re offline")
        shot("Offline")
    }

    @Test fun picturesThatDontLoad() {
        TestApp.missing = setOf("clytie", "large/1600")
        openMartin()
        waitFor("Picture didn’t load")
        shot("BrowsingPictures")
        tap("Clytie")
        waitFor("Check your connection.")
        shot("ViewerFailed")
        TestApp.missing = setOf("large/1600")
        tap("Try again")
        rule.waitUntil("the picture shows", 20_000) { Thread.sleep(50); nodes("Check your connection.").fetchSemanticsNodes().isEmpty() }
        back()
        grid().performScrollToNode(hasText("The Deluge"))
        tap("The Deluge")
        waitFor("The large picture didn’t load.")
        shot("ViewerLargeFailed")
    }

    @Test fun nothingThereYet() {
        TestApp.collection = """{"artists":[]}""".toByteArray()
        launch()
        waitFor("No artists yet")
        shot("ArtistsEmpty")
        tap("Gallery")
        waitFor("Nothing in Gallery yet")
        shot("GalleryEmpty")
        tap("Timeline")
        waitFor("No artists yet")
    }

    @Test fun anArtistWithoutWorks() {
        TestApp.collection = """{"artists":[{"id":"h","artist":{"name":"Heinrich Gogarten","sortName":"Gogarten","born":1850,"died":1911,"nationality":"German","movements":["Düsseldorf School"]}}]}""".toByteArray()
        launch()
        waitFor("Heinrich Gogarten")
        shot("ArtistsDetailsOnly")
        tap("Heinrich Gogarten")
        waitFor("Ask Claude in chat to add paintings by Heinrich Gogarten.")
        shot("ArtistEmpty")
        back()
        tap("Timeline")
        waitFor("no works yet")
        tap("Heinrich Gogarten")
        waitFor("Born 1850")
        shot("TimelineEmpty")
    }

    @Test fun theLargestTextFits() {
        RuntimeEnvironment.setFontScale(2f)
        openMartin()
        shot("LargeText")
        back()
        shot("LargeTextArtists")
        tap("Timeline")
        waitFor("1750")
        shot("LargeTextTimeline")
    }

    @Test @Config(qualifiers = TABLET) fun tablet() {
        launch()
        waitFor("14 painters")
        shot("TabArtists")
        openMartinOnTablet()
        shot("TabBrowsing")
        hold("Clytie")
        waitFor("1 selected")
        shot("TabSelecting")
        back()
        tap("Gallery")
        waitFor("The Great Day of His Wrath")
        shot("TabGallery")
        tap("The Great Day of His Wrath")
        waitFor("Oil on canvas")
        shot("TabViewer")
        back()
        tap("Timeline")
        waitFor("1750")
        tap("John Martin")
        waitFor("1810s")
        shot("TabTimeline")
    }

    @Test @Config(qualifiers = TABLET_UPRIGHT) fun tabletUpright() {
        launch()
        waitFor("14 painters")
        shot("TabArtistsUp")
        openMartinOnTablet()
        shot("TabBrowsingUp")
    }

    private fun openMartinOnTablet() {
        tap("John Martin")
        waitFor("Browsing 58")
    }
}
