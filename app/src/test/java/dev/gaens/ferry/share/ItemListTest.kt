package dev.gaens.ferry.share

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.font.FontWeight
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The list of all items over the sheet, and picking many at once. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp")
class ItemListTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun song(title: String, artist: String?, total: Int? = null, top: Boolean = false) = MediaItem(
        "https://open.spotify.com/track/$title", MediaInfo(title, null, "open.spotify.com", false, emptySet(), null, null, 200, artist = artist),
        post = "Album", listed = true, total = total, top = top,
    )
    private fun video(n: Int) = MediaItem("https://youtu.be/$n", MediaInfo("Part $n", null, "youtube.com", true, setOf(720), null, null, 60 + n), post = "Series")
    private fun photo(n: Int, title: String = "Photo by someone") = Listing.photo("photo $n", "https://example.com/$n.jpg", null, title, "instagram.com", "Post by someone")

    private val album = listOf(song("Midnight Parade", "Paper Lanterns"), song("Golden Tide", "Mira Holt"), song("Halo", "Beyoncé"), song("Slow Rivers", "Mira Holt"))
    private var confirmed = emptyList<String>()

    @Composable private fun Sheet(items: List<MediaItem>) = FerryTheme {
        ShareSheet(ShareAction.SAVE, SheetState.Ready(items, Options.offer(items.map { it.info })), { picked, _, _ -> confirmed = picked.map { it.info.title } }, {}, {})
    }
    private fun share(items: List<MediaItem>) = compose.setContent { Sheet(items) }
    private fun openList(items: List<MediaItem>) { share(items); tap("Show all") }
    /** In the uppermost window: the sheet stays beneath the list. */
    private fun node(text: String) = compose.onAllNodesWithText(text).onLast()
    private fun tap(text: String) = node(text).performClick()
    private fun gone(text: String) = compose.onNodeWithText(text).assertDoesNotExist()
    private fun there(text: String) = node(text).assertIsDisplayed()
    /** The sheet's button, which also names the size. */
    private fun download(count: Int) = compose.onNode(hasText("Download $count - about", substring = true))
    private val field get() = compose.onNode(hasSetTextAction())
    private fun back() { compose.waitForIdle(); Espresso.pressBack(); compose.waitForIdle() } // Espresso does not wait for Compose

    @Test fun `songs have a list from two on, with their artists`() {
        openList(album)
        compose.onNode(hasText("Golden Tide") and hasText("Mira Holt · 03:20")).assertIsDisplayed()
        compose.onNodeWithText("Audio", substring = true).assertDoesNotExist()
    }

    @Test fun `other posts have one from seven on`() {
        share((1..6).map(::photo))
        gone("Show all")
        there("Pick all")
    }

    @Test fun `a mixed post says what each item is`() {
        openList((1..4).map { photo(it, "Photo $it") } + (5..8).map(::video))
        compose.onNode(hasText("Photo 1") and hasText("Photo")).assertIsDisplayed()
        compose.onNode(hasText("Part 5") and hasText("Video · 01:05")).assertIsDisplayed()
    }

    @Test fun `nothing is picked where there is a list`() {
        share(album)
        there("open.spotify.com · 0 of 4 picked")
        compose.onNodeWithText("Download").assertIsNotEnabled()
    }

    @Test fun `picks are kept by going back`() {
        openList(album)
        tap("Golden Tide")
        compose.onNodeWithText("Golden Tide").assertIsOn()
        back()
        gone("Midnight Parade")
        there("open.spotify.com · 1 of 4 picked")
        tap("Show all")
        compose.onNodeWithText("Golden Tide").assertIsOn()
        compose.onNodeWithContentDescription("Back").performClick()
        download(1).assertIsDisplayed()
    }

    @Test fun `a rotation keeps the list, the search, the place and the picks`() {
        // One place in the code for both: Compose finds the state by it.
        fun show() = compose.activityRule.scenario.onActivity { it.setContent { Sheet((1..80).map(::video)) } }
        show()
        tap("Show all")
        field.performTextInput("part")
        compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Part 60"))
        tap("Part 60")
        compose.activityRule.scenario.recreate()
        show()
        compose.onNodeWithText("Part 60").assertIsDisplayed().assertIsOn()
        compose.onNode(hasSetTextAction() and hasText("part")).assertExists()
        there("Done · 1")
    }

    // Search

    @Test fun `the search keeps what matches, and marks it`() {
        openList(album)
        field.assertIsNotFocused() // or the keyboard would cover half the list
        there("Search title or artist")
        field.performTextInput("beyonce")
        there("Halo")
        gone("Golden Tide")
        val artist = compose.onNodeWithText("Halo").fetchSemanticsNode().config[SemanticsProperties.Text].single { "Beyoncé" in it.text }
        val part = artist.spanStyles.single()
        assertEquals("Beyoncé", artist.text.substring(part.start, part.end))
        assertEquals(FontWeight.Bold, part.item.fontWeight)
        compose.onNodeWithContentDescription("Clear search").performClick()
        there("Golden Tide")
    }

    @Test fun `back clears the search first`() {
        openList(album)
        field.performTextInput("halo")
        gone("Golden Tide")
        back()
        there("Golden Tide")
        back()
        gone("Golden Tide")
        there("Show all")
    }

    @Test fun `a pick stays when the search hides it`() {
        openList(album)
        tap("Golden Tide")
        field.performTextInput("halo")
        tap("Halo")
        there("Done · 2")
    }

    @Test fun `a screen reader hears what was found once typing stops`() {
        val said = { text: String -> SemanticsMatcher("says $text") {
            it.config.getOrNull(SemanticsProperties.LiveRegion) == LiveRegionMode.Polite && it.config.getOrNull(SemanticsProperties.ContentDescription) == listOf(text)
        } }
        openList(album)
        field.assertExists()
        compose.mainClock.autoAdvance = false
        field.performTextInput("mira")
        compose.mainClock.advanceTimeBy(200)
        compose.onNode(said("2 found")).assertDoesNotExist()
        compose.mainClock.advanceTimeBy(1500)
        compose.onNode(said("2 found")).assertExists()
        field.performTextInput("xyz")
        compose.mainClock.advanceTimeBy(1700)
        compose.onNode(said("Nothing found")).assertExists()
    }

    @Test fun `items without names have no search`() {
        openList((1..10).map(::photo))
        field.assertDoesNotExist()
        there("Post by someone")
        there("1 of 10")
    }

    @Test fun `videos are searched by title only`() {
        openList((1..8).map(::video))
        there("Search title")
    }

    // Picking many at once

    /** Holds the row [from], moves over the rows [to] one after the other, and lifts the finger. */
    private fun drag(from: String, vararg to: String) {
        val start = node(from).getUnclippedBoundsInRoot().top
        val ways = to.map { node(it).getUnclippedBoundsInRoot().top - start }
        node(from).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            ways.forEach { moveTo(center + Offset(0f, it.toPx())) }
            up()
        }
    }
    private fun picked(vararg numbers: Int) = (1..6).forEach { if (it in numbers) node("Part $it").assertIsOn() else node("Part $it").assertIsOff() }

    @Test fun `dragging after a long press picks the rows on the way`() {
        openList((1..8).map(::video))
        drag("Part 2", "Part 3", "Part 5", "Part 4")
        picked(2, 3, 4)
        there("Done · 3")
        tap("Part 1") // a tap still picks one
        picked(1, 2, 3, 4)
        tap("Done · 4")
        there("youtube.com · 4 of 8 picked")
    }

    @Test fun `from a picked row the drag unpicks, and ends undo`() {
        openList((1..8).map(::video))
        tap("Pick all")
        drag("Part 2", "Part 4")
        picked(1, 5, 6)
        gone("Undo")
        there("Done · 5")
    }

    @Test fun `a long press alone picks its row`() {
        openList((1..8).map(::video))
        drag("Part 3")
        picked(3)
    }

    @Test fun `during a search the drag leaves hidden items alone`() {
        openList(album)
        field.performTextInput("mira")
        drag("Golden Tide", "Slow Rivers")
        compose.onNodeWithContentDescription("Clear search").performClick()
        node("Golden Tide").assertIsOn()
        node("Slow Rivers").assertIsOn()
        node("Halo").assertIsOff()
        there("Done · 2")
    }

    @Test fun `all and none`() {
        share(album)
        tap("Pick all")
        download(4).assertIsDisplayed()
        gone("Pick all")
        tap("Pick none")
        compose.onNodeWithText("Download").assertIsNotEnabled()
        there("Pick all")
    }

    @Test @Config(qualifiers = "w320dp-h470dp") fun `the button stays in reach on a tiny screen`() {
        share(album)
        tap("Pick all")
        download(4).assertIsDisplayed()
    }

    @Test fun `a post with two photos can be picked whole too`() {
        share(listOf(photo(1), photo(2)))
        tap("Pick all")
        there("Download 2") // the sizes of photos are not known here
    }

    @Test fun `not for a single item`() {
        share(album.take(1))
        gone("Pick all")
    }

    @Test fun `during a search only what was found`() {
        openList(album)
        field.performTextInput("mira")
        tap("Pick these 2")
        there("Done · 2")
        there("Unpick these 2")
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.onNodeWithText("Halo").assertIsOff()
        there("Pick all")
        field.performTextInput("golden")
        tap("Unpick this one")
        there("Done · 1")
        tap("Done · 1")
        download(1).performClick()
        assertEquals(listOf("Slow Rivers"), confirmed)
    }

    @Test fun `nothing found, nothing to pick`() {
        openList(album)
        field.performTextInput("zebra")
        there("Nothing found")
        gone("Pick these 0")
        compose.onAllNodesWithText("Pick all").assertCountEquals(1) // the sheet's own
    }

    @Test fun `undo brings back the picks made by hand`() {
        openList(album)
        tap("Golden Tide")
        tap("Halo")
        tap("Pick all")
        there("Done · 4")
        there("4 picked")
        tap("Undo")
        there("Done · 2")
        compose.onNodeWithText("Golden Tide").assertIsOn()
        compose.onNodeWithText("Midnight Parade").assertIsOff()
    }

    @Test fun `a later pick by hand ends undo, which would wipe it out`() {
        openList(album)
        tap("Pick all")
        tap("Halo")
        compose.waitForIdle()
        gone("Undo")
        there("Done · 3")
    }

    // What the list leaves out

    @Test fun `the sheet and the list say how many of a long playlist they hold`() {
        share(album.map { it.copy(total = 150) })
        there("The first 4 of 150")
        there("Songs come from YouTube Music. Some may be missing.")
        tap("Show all")
        compose.onNode(hasText("The first 4 of 150") and hasAnyAncestor(hasScrollToNodeAction())).assertIsDisplayed()
    }

    @Test fun `where the site does not tell how many there are, it says only how many are offered`() {
        share(album.map { it.copy(total = 0) })
        there("The first 4")
    }

    @Test fun `an artist's songs are the most played`() {
        share(album.map { it.copy(top = true) })
        there("The artist's most played songs")
    }

    @Test fun `complete lists of other sites say nothing`() {
        share((1..8).map(::video))
        gone("The first 8 of 8")
        gone("Songs come from YouTube Music. Some may be missing.")
        compose.onNodeWithText("Download").assertIsNotEnabled()
        compose.onNode(hasContentDescription("Part 1, Video · 01:01")).performClick()
        compose.onNodeWithText("Download 1", substring = true).assertIsEnabled()
    }
}
