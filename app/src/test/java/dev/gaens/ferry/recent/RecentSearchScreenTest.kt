package dev.gaens.ferry.recent

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.Tabs
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The search in the list of recent downloads. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp")
class RecentSearchScreenTest {
    @get:Rule val compose = createComposeRule()
    private val tester by lazy { StateRestorationTester(compose) }

    private val mp4 = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
    private val mp3 = Choice(MediaType.AUDIO, Quality.Bitrate(320), Format.MP3)
    private var jobs = 0
    private var time = 1_000_000L
    /** Each older than the one before. */
    private fun file(title: String, site: String = "youtube.com", choice: Choice = mp4, action: ShareAction = ShareAction.SEND, job: Int = ++jobs, post: String? = null, artist: String? = null) =
        Download(title, title, site, null, choice, action, time--, "$title.x", "", job, post, artist = artist, link = "https://$title", shared = "https://share/$job")
    private fun Download.gone() = copy(location = null)

    private val videos = (1..40).map { file("Video $it,") }
    private val harbour = file("Harbour Lights", "open.spotify.com", mp3, ShareAction.SAVE, artist = "Mira Holt")
    private val photos = (1..9).map { file("Boat $it", "instagram.com", Options.PHOTO, job = 90, post = "Harbour towns by natgeo") }
    private val songs = (1..50).map { file("Song $it,", "open.spotify.com", mp3, ShareAction.SAVE, job = 91, post = "A playlist") }

    private var downloads by mutableStateOf<List<Download>?>(null)
    private var grouped by mutableStateOf(true)
    private var asked by mutableStateOf<Int?>(null)
    private var direction by mutableStateOf(LayoutDirection.Ltr)
    private val events = mutableListOf<String>()

    private fun show(vararg files: List<Download>) {
        downloads = files.toList().flatten()
        tester.setContent {
            val scope = rememberCoroutineScope()
            CompositionLocalProvider(LocalLayoutDirection provides direction) { FerryTheme {
                Tabs(
                    recent = {
                        RecentScreen(
                            downloads, grouped, { grouped = it }, { events += "open ${it.item}" }, { files -> events += "send ${files.joinToString { it.item }}" },
                            onRemove = { files, undone ->
                                events += "remove ${files.joinToString { it.item }}"
                                val before = downloads
                                downloads = downloads!! - files.toSet()
                                scope.launch { if (undone()) downloads = before }
                            },
                            onAgain = { link, action -> events += "again $action $link" },
                            asked = asked, onAsked = { asked = null },
                        )
                    },
                    settings = { Text("the settings") }, asked = asked,
                )
            } }
        }
    }

    private fun button(name: String) = compose.onNodeWithContentDescription(name)
    private fun text(text: String) = compose.onNodeWithText(text, substring = true)
    private val field get() = compose.onNode(hasSetTextAction())
    private fun list() = compose.onNode(hasScrollToIndexAction())
    private fun top(text: String) = text(text).getUnclippedBoundsInRoot().top
    private fun back() { compose.waitForIdle(); Espresso.pressBack(); compose.waitForIdle() }
    /** The finding runs beside the drawing. */
    private fun appears(text: String) = compose.waitUntil(5000) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun leaves(text: String) = compose.waitUntil(5000) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isEmpty() }
    private fun search(text: String) {
        button("Search").performClick()
        field.performTextInput(text)
    }

    // Opening and leaving

    @Test fun `the icon stands in the corner at the end, and the arrow at the start`() {
        show(videos)
        for ((direction, right) in listOf(LayoutDirection.Ltr to true, LayoutDirection.Rtl to false)) {
            this.direction = direction
            assertEquals(right, button("Search").getUnclippedBoundsInRoot().left > 180.dp)
            button("How Ferry works").assertDoesNotExist() // it is in the settings
            button("Search").performClick()
            button("Search").assertDoesNotExist()
            assertEquals(right, button("Back").getUnclippedBoundsInRoot().left < 180.dp)
            back()
        }
    }

    @Test fun `the search opens ready to type in, over the whole list where it is, and leaves it there`() {
        show(videos, listOf(harbour))
        for (mode in listOf("Groups", "Files")) {
            text(mode).performClick()
            list().performScrollToIndex(20)
            val place = top("Video 22,")
            button("Search").performClick()
            field.assertIsFocused()
            text("Groups").assertDoesNotExist()
            button("Paste link").assertDoesNotExist()
            button("How Ferry works").assertDoesNotExist()
            text("Video 22,").assertExists()
            field.performTextInput("harbour")
            leaves("Video 22,")
            text("Harbour Lights").assertExists()
            back()
            field.assertDoesNotExist()
            text(mode).assertExists()
            button("Paste link").assertExists()
            text("Harbour Lights").assertDoesNotExist()
            assertEquals(place, top("Video 22,"))
        }
    }

    @Test fun `also when only the open search was scrolled`() {
        show(videos)
        list().performScrollToIndex(20)
        val place = top("Video 22,")
        button("Search").performClick()
        list().performTouchInput { swipeDown() }
        field.assertIsNotFocused() // which closes the keyboard
        text("Video 22,").assertDoesNotExist()
        button("Back").performClick()
        assertEquals(place, top("Video 22,"))
    }

    @Test fun `a new search starts empty`() {
        show(videos, listOf(harbour))
        search("harbour")
        leaves("Video 1,")
        button("Back").performClick()
        button("Search").performClick()
        text("Video 1,").assertExists()
        text("harbour").assertDoesNotExist()
    }

    @Test fun `an empty list has no search, but a share's page has`() {
        show(emptyList())
        button("Search").assertDoesNotExist()
        downloads = photos + videos
        button("Search").assertExists()
        text("Harbour towns").performClick()
        button("Search").assertExists()
    }

    @Test fun `each letter leads to the top of the results`() {
        show(videos, songs)
        grouped = false
        search("video")
        leaves("Song 1,")
        list().performScrollToIndex(30)
        field.performTextInput(" 3")
        appears("Video 3,")
        list().performScrollToIndex(9)
        field.performTextClearance()
        text("Video 1,").assertExists()
    }

    @Test fun `a file or a share's page leads back to the same results`() {
        show(videos, photos, listOf(harbour))
        search("harbour")
        leaves("Video 1,")
        text("Harbour Lights").performClick()
        assertEquals(listOf("open Harbour Lights"), events)
        text("Harbour towns").performClick()
        text("Boat 9").assertExists()
        text("Harbour Lights").assertDoesNotExist()
        back()
        field.assertIsNotFocused()
        compose.onNode(hasSetTextAction()).assertExists()
        text("Harbour Lights").assertExists()
        text("Harbour towns").assertExists()
        text("Video 1,").assertDoesNotExist()
        back()
        text("Video 1,").assertExists()
    }

    @Test fun `a turned screen keeps the search, the place in the results and that in the list`() {
        show(videos, songs)
        grouped = false
        list().performScrollToIndex(20)
        val place = top("Video 22,")
        search("song")
        leaves("Video 22,")
        list().performScrollToIndex(30)
        val found = top("Song 32,")
        val files = downloads
        downloads = null // as it is read again
        tester.emulateSavedInstanceStateRestore()
        downloads = files
        appears("Song 32,")
        assertEquals(found, top("Song 32,"))
        field.assertExists()
        back()
        assertEquals(place, top("Video 22,"))
    }

    @Test fun `a notification ends the search, whether its share has a page or not`() {
        show(videos, photos, listOf(harbour))
        for (job in listOf(90, harbour.job)) {
            search("video 7")
            leaves("Harbour")
            asked = job
            compose.waitForIdle()
            if (job == 90) {
                text("Boat 9").assertExists()
                back()
            }
            field.assertDoesNotExist()
            text("Groups").assertExists()
            text("Video 1,").assertExists()
        }
    }

    // The settings

    @Test fun `the settings lead back to the search, the place in the results and that in the list`() {
        show(videos, songs)
        grouped = false
        list().performScrollToIndex(20)
        val place = top("Video 22,")
        search("song")
        leaves("Video 22,")
        list().performScrollToIndex(30)
        val found = top("Song 32,")
        text("Settings").performClick()
        text("the settings").assertExists()
        text("Recent").performClick()
        appears("Song 32,")
        assertEquals(found, top("Song 32,"))
        field.assertIsNotFocused()
        text("song").assertExists()
        back()
        assertEquals(place, top("Video 22,"))
    }

    @Test fun `the settings lead back to a selection, which back ends`() {
        show(videos)
        list().performScrollToIndex(20)
        val place = top("Video 22,")
        longPress("Video 22,")
        text("Settings").performClick()
        text("the settings").assertExists()
        text("Recent").performClick()
        compose.onNodeWithText("1 selected").assertExists()
        assertEquals(place, top("Video 22,"))
        back()
        text("selected").assertDoesNotExist()
        text("Groups").assertExists()
    }

    @Test fun `a notification in the settings ends a search that was left open, whether its share has a page or not`() {
        show(videos, photos, listOf(harbour))
        for (job in listOf(90, harbour.job)) {
            search("video 7")
            leaves("Harbour")
            text("Settings").performClick()
            asked = job
            compose.waitForIdle()
            if (job == 90) {
                text("Boat 9").assertExists()
                back()
            }
            field.assertDoesNotExist()
            text("Groups").assertExists()
            text("Video 1,").assertExists()
        }
    }

    // Chips

    private fun chip(name: String) = compose.onNode(hasText(name) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
    /** Opens the search and waits for its chips. */
    private fun openChips(one: String) {
        button("Search").performClick()
        compose.waitUntil(5000) { compose.onAllNodes(hasText(one) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun choose(name: String) = chip(name).performScrollTo().performClick()
    private val mixed get() = videos.take(2) + photos + harbour + file("Thunder", "reddit.com", mp3) + file("Lightning", "reddit.com", Options.PHOTO) + file("Rain", "reddit.com").gone()

    @Test fun `chips of one kind widen, of different kinds narrow`() {
        show(mixed)
        openChips("Reddit")
        choose("Audio")
        appears("Thunder")
        leaves("Video 1,")
        text("Harbour Lights").assertExists()
        choose("Photo")
        appears("Lightning")
        choose("Reddit")
        leaves("Harbour")
        for (title in listOf("Thunder", "Lightning")) text(title).assertExists()
        text("Rain").assertDoesNotExist()
        choose("Audio")
        leaves("Thunder")
        back()
        openChips("Reddit")
        chip("Photo").assertIsNotSelected() // forgotten with the search
        text("Video 1,").assertExists()
    }

    @Test fun `deleted ones without text, and what was done`() {
        show(mixed)
        openChips("Deleted")
        choose("Deleted")
        leaves("Thunder")
        button("Download again").performClick()
        assertEquals(listOf("again SEND https://Rain"), events)
        choose("Deleted")
        choose("Saved")
        appears("Harbour Lights")
        leaves("Video 1,")
        text("Thunder").assertDoesNotExist()
    }

    @Test fun `text and chip`() {
        show(mixed)
        openChips("Spotify")
        choose("Spotify")
        field.performTextInput("harbour")
        leaves("Harbour towns")
        text("Harbour Lights").assertExists()
    }

    @Test fun `a screen reader tells which chips are chosen`() {
        show(mixed)
        openChips("Video")
        chip("Video").assertIsNotSelected().assertHasClickAction()
        chip("Video").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        choose("Video")
        chip("Video").assertIsSelected()
        chip("Audio").assertIsNotSelected()
    }

    @Test fun `only what can tell the entries apart is offered`() {
        show(videos, listOf(file("Snow", "reddit.com")))
        openChips("YouTube")
        for (name in listOf("Video", "Audio", "Sent", "Deleted")) chip(name).assertDoesNotExist()
        assertTrue(chip("YouTube").getUnclippedBoundsInRoot().left < chip("Reddit").getUnclippedBoundsInRoot().left)
    }

    @Test fun `a chip in the way can be cleared`() {
        show(mixed)
        openChips("Photo")
        choose("Photo")
        field.performTextInput("video 1")
        appears("Nothing found")
        text("Clear filters").performClick()
        appears("Video 1,")
        chip("Photo").assertIsNotSelected()
        text("Clear filters").assertDoesNotExist()
        field.performTextInput("zebra")
        appears("Nothing found")
        text("Clear filters").assertDoesNotExist()
    }

    @Test fun `a turned screen keeps the chips`() {
        show(mixed)
        openChips("Reddit")
        choose("Reddit")
        leaves("Video 1,")
        tester.emulateSavedInstanceStateRestore()
        appears("Thunder")
        chip("Reddit").assertIsSelected()
        text("Video 1,").assertDoesNotExist()
    }

    // Results

    /** The marked parts of the row's first text that contains [title]. */
    private fun marks(title: String) = compose.onAllNodesWithText(title, substring = true).fetchSemanticsNodes().flatMap { it.config[SemanticsProperties.Text] }.first { title in it.text }
        .let { text -> text.spanStyles.map { text.text.substring(it.start, it.end) to it.item.fontWeight } }

    @Test fun `the title of a post finds its row, a song only itself`() {
        show(videos, photos, songs)
        search("natgeo towns")
        leaves("Video 1,")
        compose.onAllNodesWithTag("count", useUnmergedTree = true).assertCountEquals(1)
        text("Boat").assertDoesNotExist()
        assertEquals(listOf("towns", "natgeo").map { it to FontWeight.Bold }.toSet(), marks("Harbour towns").toSet())
        field.performTextReplacement("song 17")
        appears("Song 17,")
        compose.onAllNodesWithTag("count", useUnmergedTree = true).assertCountEquals(0)
        text("A playlist").assertDoesNotExist()
        assertEquals(listOf("Song" to FontWeight.Bold, "17" to FontWeight.Bold), marks("Song 17,"))
        text("Song 17,").performClick()
        assertEquals(listOf("open Song 17,"), events)
    }

    @Test fun `with files on, all are single rows`() {
        grouped = false
        show(videos, photos)
        search("natgeo")
        leaves("Video 1,")
        for (i in 1..7) text("Boat $i").assertExists()
        text("Harbour towns").assertDoesNotExist()
        assertEquals("only the title is marked", emptyList<Any>(), marks("Boat 1"))
    }

    @Test fun `results have their dates and can be sent`() {
        show(videos, listOf(harbour))
        val heading = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        val header = heading.fetchSemanticsNodes().single().config[SemanticsProperties.Text]
        search("mira")
        leaves("Video 1,")
        assertEquals(header, heading.fetchSemanticsNodes().single().config[SemanticsProperties.Text])
        button("Send").performClick()
        assertEquals(listOf("send Harbour Lights"), events)
    }

    @Test fun `a grey entry is found too, and can be downloaded again`() {
        show(videos, listOf(harbour.gone()))
        search("harbor") // a typo
        leaves("Video 1,")
        text("MP3 · Deleted").assertExists()
        button("Download again").performClick()
        assertEquals(listOf("again SAVE https://Harbour Lights"), events)
    }

    @Test fun `a download that finishes meanwhile appears if it fits`() {
        show(videos, listOf(harbour))
        search("harbour")
        leaves("Video 1,")
        val before = top("Harbour Lights")
        downloads = listOf(harbour.copy(item = "new", title = "Harbour at night", used = 2_000_000, job = 500), videos[0].copy(item = "newer", title = "Snow", used = 2_000_001, job = 501)) + downloads!!
        appears("Harbour at night")
        text("Snow").assertDoesNotExist()
        assertTrue(top("Harbour at night") < top("Harbour Lights") && before <= top("Harbour Lights"))
        field.performTextClearance()
        appears("Snow")
    }

    @Test fun `a screen reader hears how many were found once typing stops`() {
        fun said(text: String) = compose.onAllNodes(SemanticsMatcher("says $text") {
            it.config.getOrNull(SemanticsProperties.LiveRegion) == LiveRegionMode.Polite && it.config.getOrNull(SemanticsProperties.ContentDescription) == listOf(text)
        })
        show(videos, photos)
        search("video")
        leaves("Harbour")
        compose.mainClock.autoAdvance = false
        field.performTextInput(" 2")
        compose.mainClock.advanceTimeBy(200)
        said("13 found").assertCountEquals(0)
        compose.waitUntil(5000) { compose.mainClock.advanceTimeBy(100); said("13 found").fetchSemanticsNodes().isNotEmpty() }
        field.performTextInput("xyz")
        compose.waitUntil(5000) { compose.mainClock.advanceTimeBy(100); said("Nothing found").fetchSemanticsNodes().isNotEmpty() }
    }

    // Selecting

    private fun longPress(title: String) = text(title).performTouchInput { longClick() }

    @Test fun `all deleted ones are removed by dragging over them, and come back with undo`() {
        val old = (1..4).map { file("Old $it", "reddit.com").gone() }
        show(old.take(2) + videos.take(3) + old.drop(2))
        openChips("Deleted")
        choose("Deleted")
        leaves("Video 1,")
        val way = top("Old 4") - top("Old 1")
        text("Old 1").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveBy(Offset(0f, way.toPx()))
            up()
        }
        compose.onNodeWithText("4 selected").assertExists()
        button("Remove").performClick()
        assertEquals(listOf("remove Old 1, Old 2, Old 3, Old 4"), events)
        appears("Nothing found")
        chip("Deleted").assertIsSelected()
        compose.onNodeWithText("Undo").performClick()
        appears("Old 4")
        text("Video 1,").assertDoesNotExist()
        back()
        for (i in 1..4) text("Old $i").assertExists()
        for (i in 1..3) text("Video $i,").assertExists()
    }

    @Test fun `while selecting neither the text nor the chips can change, and back leads to the results`() {
        show(mixed)
        openChips("Spotify")
        choose("Spotify")
        field.performTextInput("harbour")
        leaves("Harbour towns")
        for (end in listOf({ back() }, { button("Stop selecting").performClick(); Unit })) {
            longPress("Harbour Lights")
            compose.onNodeWithText("1 selected").assertExists()
            field.assertDoesNotExist()
            chip("Spotify").assertIsNotEnabled().assertIsSelected()
            chip("Video").assertIsNotEnabled()
            end()
            compose.onNodeWithText("harbour").assertExists()
            field.assertIsNotFocused()
            chip("Spotify").assertIsEnabled().assertIsSelected()
            text("Harbour Lights").assertExists()
            text("Harbour towns").assertDoesNotExist()
        }
    }

    @Test fun `a selection of results is sent, a whole share and a single file`() {
        show(videos, photos, songs)
        search("harbour")
        leaves("Video 1,")
        longPress("Harbour towns")
        compose.onNodeWithText("1 selected · 9 files").assertExists()
        button("Send 9").performClick()
        assertEquals(listOf("send ${photos.joinToString { it.item }}"), events)
        field.performTextReplacement("song 17")
        appears("Song 17,")
        longPress("Song 17,")
        button("Send 1").performClick()
        assertEquals("send Song 17,", events.last())
    }

    @Test fun `files selected on a share's page lead back to the results too`() {
        show(videos, photos)
        search("natgeo")
        leaves("Video 1,")
        text("Harbour towns").performClick()
        longPress("Boat 2")
        compose.onNodeWithText("1 selected").assertExists()
        back()
        text("Boat 2").assertExists()
        back()
        compose.onNodeWithText("natgeo").assertExists()
        text("Video 1,").assertDoesNotExist()
    }

    @Test fun `a turned screen keeps the selection in the results`() {
        show(videos, listOf(harbour))
        search("harbour")
        leaves("Video 1,")
        longPress("Harbour Lights")
        tester.emulateSavedInstanceStateRestore()
        appears("1 selected")
        back()
        compose.onNodeWithText("harbour").assertExists()
        text("Video 1,").assertDoesNotExist()
    }

    @Test fun `a row that left the results is not selected when it comes back`() {
        val old = file("Harbour", job = 70)
        show(videos, listOf(old))
        search("harbour")
        leaves("Video 1,")
        longPress("Harbour")
        compose.onNodeWithText("1 selected").assertExists()
        downloads = downloads!! + old.copy(item = "more", title = "Snow", place = 1) // the share is no longer one row
        leaves("1 selected")
        field.performTextClearance()
        appears("Video 1,")
        text("selected").assertDoesNotExist()
        list().performScrollToIndex(41)
        text("2 items").assertExists()
        text("selected").assertDoesNotExist()
    }

    // On the page of a share

    @Test fun `one song of a playlist is found on its page, and a tap plays it`() {
        show(videos.take(3), songs)
        text("A playlist").performClick()
        button("Search").performClick()
        field.assertIsFocused()
        compose.onNodeWithText("Search title", substring = true).assertExists()
        button("Search").assertDoesNotExist()
        text("Song 1,").assertExists() // all of them, until something is typed
        text("1970").assertExists() // when the share was used
        field.performTextInput("song 17")
        leaves("Song 1,")
        assertEquals(listOf("Song" to FontWeight.Bold, "17" to FontWeight.Bold), marks("Song 17,"))
        text("1970").assertDoesNotExist()
        text("Song 17,").performClick()
        assertEquals(listOf("open Song 17,"), events)
    }

    @Test fun `leaving the search shows the page where it was, and the next page starts without one`() {
        show(photos, songs)
        text("A playlist").performClick()
        list().performScrollToIndex(20)
        val place = top("Song 22,")
        search("song 3")
        leaves("Song 22,")
        for (n in 1..2) { // first the search, then the page
            back()
            field.assertDoesNotExist()
            if (n == 1) assertEquals(place, top("Song 22,"))
        }
        text("Groups").assertExists()
        text("Harbour towns").performClick()
        field.assertDoesNotExist()
        text("Boat 9").assertExists()
        button("Search").performClick()
        text("song").assertDoesNotExist()
    }

    @Test fun `three found songs are selected and sent, and no others`() {
        show(videos.take(3), songs)
        text("A playlist").performClick()
        search("song 2") // 2 and 20 to 29
        leaves("Song 1,")
        longPress("Song 2,")
        text("Song 20,").performClick()
        text("Song 21,").performClick()
        compose.onNodeWithText("3 selected").assertExists()
        button("Send 3").performClick()
        assertEquals(listOf("send Song 2,, Song 20,, Song 21,"), events)
        text("Song 22,").assertExists() // the results stay
        text("Song 1,").assertDoesNotExist()
    }

    @Test fun `what is removed among the results of a page comes back with undo`() {
        show(videos.take(3), songs)
        text("A playlist").performClick()
        search("song 17")
        leaves("Song 1,")
        longPress("Song 17,")
        button("Remove").performClick()
        assertEquals(listOf("remove Song 17,"), events)
        appears("Nothing found")
        compose.onNodeWithText("Undo").performClick()
        appears("Song 17,")
        text("Song 1,").assertDoesNotExist()
    }

    @Test fun `a page offers only chips that tell its files apart`() {
        val post = listOf("Gulls" to Options.PHOTO, "Waves" to mp4, "Old harbour" to Options.PHOTO).map { (title, choice) -> file(title, "instagram.com", choice, job = 92, post = "Harbour walk") }
        show(videos.take(3), post)
        text("Harbour walk").performClick()
        openChips("Video")
        for (name in listOf("Audio", "Sent", "Saved", "Instagram")) chip(name).assertDoesNotExist()
        choose("Photo")
        leaves("Waves")
        text("Gulls").assertExists()
        field.performTextInput("harbour") // which is also in the title of the post
        leaves("Gulls")
        text("Old harbour").assertExists()
        field.performTextReplacement("waves")
        appears("Nothing found")
        text("Clear filters").performClick()
        appears("Waves")
    }

    @Test fun `going back leads from the search on a page to the page and then to the results of the list`() {
        show(videos, photos, listOf(harbour))
        search("natgeo")
        leaves("Video 1,")
        text("Harbour towns").performClick()
        search("boat 3")
        leaves("Boat 4")
        button("Back").performClick()
        for (i in 1..9) text("Boat $i").assertExists()
        field.assertDoesNotExist()
        back()
        compose.onNodeWithText("natgeo").assertExists()
        text("Harbour towns").assertExists()
        text("Video 1,").assertDoesNotExist()
        back()
        text("Video 1,").assertExists()
    }

    @Test fun `a turned screen and the settings keep the search on a page, the results behind it and where both were`() {
        val list = songs.map { if (it.title == "Song 30,") it.gone() else it }
        show(videos, list)
        search("playlist")
        leaves("Video 1,")
        text("A playlist").performClick()
        list().performScrollToIndex(20)
        val place = top("Song 22,")
        openChips("Deleted")
        field.performTextInput("song")
        list().performScrollToIndex(30)
        appears("Song 32,")
        val found = top("Song 32,")
        val leave = listOf(
            { text("Settings").performClick(); text("the settings").assertExists(); text("Recent").performClick(); Unit },
            { downloads = null; tester.emulateSavedInstanceStateRestore(); downloads = videos + list }, // read again
        )
        for (way in leave) {
            way()
            appears("Song 32,")
            assertEquals(found, top("Song 32,"))
            compose.onNodeWithText("song").assertExists()
            field.assertIsNotFocused()
        }
        choose("Deleted")
        leaves("Song 1,")
        for (way in leave) {
            way()
            appears("Song 30,")
            chip("Deleted").assertIsSelected()
            text("Song 1,").assertDoesNotExist()
        }
        back()
        assertEquals(place, top("Song 22,"))
        back()
        compose.onNodeWithText("playlist").assertExists()
        appears("A playlist")
        text("Video 1,").assertDoesNotExist()
    }

    @Test fun `a notification ends the search on a page, also when it asks for the same one`() {
        show(videos.take(3), photos, songs, listOf(harbour))
        text("Harbour towns").performClick()
        for ((job, there) in listOf(90 to "Boat 1", 91 to "Song 1,", harbour.job to "Video 1,")) {
            if (job == harbour.job) search("song 17") else search("boat 3")
            compose.waitForIdle()
            if (job != harbour.job) leaves("Boat 4") else leaves("Song 1,")
            asked = job
            compose.waitForIdle()
            field.assertDoesNotExist()
            text(there).assertExists()
        }
        text("Groups").assertExists()
    }

    @Test fun `a page without a search keeps its place over the settings and a turned screen too`() {
        show(videos.take(3), songs)
        text("A playlist").performClick()
        list().performScrollToIndex(20)
        val place = top("Song 22,")
        text("Settings").performClick()
        text("Recent").performClick()
        assertEquals(place, top("Song 22,"))
        downloads = null // as it is read again
        tester.emulateSavedInstanceStateRestore()
        downloads = videos.take(3) + songs
        assertEquals(place, top("Song 22,"))
    }
}
