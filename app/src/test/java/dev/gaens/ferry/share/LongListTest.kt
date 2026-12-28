package dev.gaens.ferry.share

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A playlist with more than 100 items in the sheet, also while it is still loading. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp")
class LongListTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun items(numbers: IntRange, total: Int? = null) = numbers.map {
        MediaItem("https://youtu.be/$it", MediaInfo("Part $it", null, "youtube.com", true, setOf(720), null, null, 60), id = "youtube $it", post = "Series", listed = true, total = total)
    }
    private fun ready(items: List<MediaItem>, loading: Boolean = false, done: Map<String, Set<Choice>> = emptyMap()) =
        SheetState.Ready(items, Options.offer(items.map { it.info }), loading = loading, done = done)
    private var state by mutableStateOf<SheetState>(SheetState.Loading)
    private var confirmed = emptyList<String>()

    private fun share(items: List<MediaItem>, loading: Boolean = false, done: Map<String, Set<Choice>> = emptyMap()) {
        state = ready(items, loading, done)
        compose.setContent { FerryTheme { ShareSheet(ShareAction.SAVE, state, { picked, _, _ -> confirmed = picked.map { it.info.title } }, {}, {}) } }
    }
    /** In the uppermost window: the sheet stays beneath the list. */
    private fun node(text: String) = compose.onAllNodesWithText(text).onLast()
    private fun tap(text: String) = node(text).performClick()
    private fun there(text: String) = node(text).assertIsDisplayed()
    private fun gone(text: String) = compose.onNodeWithText(text).assertDoesNotExist()
    private fun scrollTo(text: String) = compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText(text))
    private fun top(text: String): Dp = node(text).getUnclippedBoundsInRoot().top
    private val field get() = compose.onNode(hasSetTextAction())

    // While it is loading

    @Test fun `the sheet says how many are loaded, and at the end nothing`() {
        share(items(1..100, 2000), loading = true)
        there("100 of 2,000 loaded")
        gone("The first 100 of 2,000")
        state = ready(items(1..500, 2000), loading = true)
        there("500 of 2,000 loaded")
        state = ready(items(1..2000))
        compose.onNodeWithText("loaded", substring = true).assertDoesNotExist()
    }

    @Test fun `where the site tells no total it says only how many are loaded`() {
        share(items(1..100, 0), loading = true)
        there("100 loaded")
    }

    @Test fun `a list that broke off says how much of it there is`() {
        share(items(1..100, 2000), loading = true)
        state = ready(items(1..700, 2000))
        there("The first 700 of 2,000")
        tap("Show all")
        node("The first 700 of 2,000").assertIsDisplayed()
    }

    @Test fun `picks, choices and the place in the list stay when items come in`() {
        share(items(1..100, 300), loading = true)
        tap("480p")
        tap("Show all")
        scrollTo("Part 60")
        for (n in 58..60) tap("Part $n")
        val before = top("Part 60")
        state = ready(items(1..200, 300), loading = true)
        there("200 of 300 loaded")
        assertEquals(before, top("Part 60"))
        state = ready(items(1..300))
        compose.waitForIdle()
        assertEquals(before, top("Part 60"))
        for (n in 58..60) node("Part $n").assertIsOn()
        scrollTo("Part 250")
        node("Part 250").assertIsOff()
        tap("Done · 3")
        node("480p").assertIsSelected()
    }

    @Test fun `picks and choices stay when a known list gets a new item on top`() {
        share(items(1..200))
        tap("480p")
        tap("Show all")
        tap("Part 2")
        state = ready(items(0..200))
        tap("Done · 1")
        node("480p").assertIsSelected()
        compose.onNodeWithText("Download 1", substring = true).performClick()
        assertEquals(listOf("Part 2"), confirmed)
    }

    @Test fun `a search goes on in what comes in, and says that it is not all yet`() {
        share(items(1..100, 300), loading = true)
        tap("Show all")
        field.performTextInput("part 99")
        there("Part 99")
        there("Not all searched yet · 100 of 300 loaded")
        gone("Part 199")
        state = ready(items(1..200, 300), loading = true)
        there("Part 199")
        there("Not all searched yet · 200 of 300 loaded")
        state = ready(items(1..300))
        there("Part 299")
        compose.onNode(hasSetTextAction() and hasText("part 99")).assertExists()
        compose.onNodeWithText("Not all searched", substring = true).assertDoesNotExist()
    }

    @Test fun `a list too long to be searched at once shows the finds from the top`() {
        share(items(1..2000))
        tap("Show all")
        scrollTo("Part 1500")
        field.performTextInput("part 19")
        compose.waitUntil(5000) { compose.onAllNodesWithText("Part 19").fetchSemanticsNodes().isNotEmpty() }
        there("Part 19")
        there("Part 190")
        gone("Part 1500")
    }

    @Test fun `two taps in the same moment both count`() {
        share(items(1..200))
        tap("Show all")
        val taps = (1..2).map { node("Part $it").fetchSemanticsNode().config[SemanticsActions.OnClick].action!! }
        compose.runOnUiThread { taps.forEach { it() } }
        there("Done · 2")
    }

    @Test fun `a picked item that is not in the list any more does not count`() {
        share(items(1..200))
        tap("Show all")
        for (n in 1..3) tap("Part $n")
        state = ready(items(2..200))
        there("Done · 2")
    }

    // At most 100

    private val most = "100 is the most at a time"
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

    @Test fun `a long playlist says how many it holds and how many of the 100 are picked`() {
        share(items(1..500))
        compose.onNodeWithText("youtube.com · 500 items · 0 of 100 picked").assertExists()
        tap("Pick next 100")
        compose.onNodeWithText("youtube.com · 500 items · 100 of 100 picked").assertExists()
        compose.onNodeWithText("Download 100", substring = true).assertIsEnabled()
    }

    @Test fun `with 100 picks a tap on another item changes nothing and says why`() {
        share(items(1..200))
        tap("Pick next 100")
        tap("Show all")
        scrollTo("Part 103")
        tap("Part 102")
        node("Part 102").assertIsOff()
        there(most)
        there("Done · 100")
        tap("Part 100")
        there("Done · 99")
        tap("Part 102")
        node("Part 102").assertIsOn()
        there("Done · 100")
    }

    /** Leaves Part 1 to 95 picked and shows Part 98 to 103. */
    private fun with95() {
        share(items(1..200))
        tap("Pick next 100")
        tap("Show all")
        for (n in 96..100) { scrollTo("Part $n"); tap("Part $n") }
        scrollTo("Part 98")
        there("Done · 95")
    }

    @Test fun `a drag down picks the nearest rows until there are 100`() {
        with95()
        drag("Part 98", "Part 103")
        for (n in 98..102) node("Part $n").assertIsOn()
        node("Part 103").assertIsOff()
        there("Done · 100")
        there(most)
    }

    @Test fun `a drag up picks the nearest rows until there are 100`() {
        with95()
        drag("Part 103", "Part 98")
        for (n in 99..103) { scrollTo("Part $n"); node("Part $n").assertIsOn() }
        scrollTo("Part 98")
        node("Part 98").assertIsOff()
        there("Done · 100")
    }

    @Test fun `a drag that goes back and forth over the limit says it once`() {
        with95()
        drag("Part 98", "Part 103", "Part 100", "Part 103", "Part 99", "Part 103")
        there("Done · 100")
        there(most)
        compose.mainClock.advanceTimeBy(5000)
        gone(most) // no second one was waiting
        drag("Part 103", "Part 102")
        there(most)
    }

    // "Pick next 100"

    private val mp4 = Choice(MediaType.VIDEO, Quality.Best, Format.MP4)
    private val p1080 = mp4.copy(quality = Quality.Height(1080))
    private fun done(numbers: IntRange, vararg choices: Choice) = numbers.associate { "youtube $it" to choices.toSet() }

    @Test fun `the button goes on after what is downloaded in the chosen quality, and Undo brings the picks back`() {
        share(items(1..500), done = done(1..100, mp4))
        tap("Show all")
        for (n in 1..3) tap("Part $n")
        tap("Pick next 97")
        there("97 picked")
        node("Part 4").assertIsOff()
        there("Done · 100")
        there("Pick none")
        tap("Undo")
        there("Done · 3")
        tap("Done · 3")
        tap("480p")
        tap("Pick next 97")
        compose.onNodeWithText("Download 100", substring = true).performClick()
        assertEquals((1..100).map { "Part $it" }, confirmed)
    }

    @Test fun `a video that has less than the chosen quality counts as downloaded in both`() {
        val p720 = mp4.copy(quality = Quality.Height(720))
        share(items(1..500), done = done(1..100, p720, p1080))
        tap("720p")
        tap("Pick next 100")
        compose.onNodeWithText("Download 100", substring = true).performClick()
        assertEquals((101..200).map { "Part $it" }, confirmed)
    }

    @Test fun `songs without a match are left out, others that failed are not, and each can be picked by hand`() {
        share(items(1..500), done = done(4..100, mp4))
        state = (state as SheetState.Ready).copy(hopeless = setOf("youtube 1", "youtube 2"))
        tap("Pick next 100")
        compose.onNodeWithText("Download 100", substring = true).performClick()
        assertEquals((listOf(3) + (101..199)).map { "Part $it" }, confirmed)
        state = (state as SheetState.Ready).copy(hopeless = setOf("youtube 2")) // the user removed the row of the first
        tap("Pick none")
        tap("Pick next 100")
        compose.onNodeWithText("Download 100", substring = true).performClick()
        assertEquals((listOf(1, 3) + (101..198)).map { "Part $it" }, confirmed)
        tap("Pick none")
        tap("Show all")
        tap("Part 2")
        there("Done · 1")
    }

    @Test fun `with everything downloaded there is no button, but single items can be picked`() {
        share(items(1..150), done = done(1..150, mp4))
        compose.onNodeWithText("Pick", substring = true).assertDoesNotExist()
        tap("Show all")
        tap("Part 2")
        there("Done · 1")
        there("Pick none")
    }

    @Test fun `while the first 100 of more are there, the button does not say all`() {
        share(items(1..100, 500), loading = true)
        there("Pick next 100")
        gone("Pick all")
    }

    @Test fun `a search that finds more than fit offers what fits`() {
        share(items(1..200))
        tap("Pick next 100")
        tap("Show all")
        for (n in 1..4) tap("Part $n")
        field.performTextInput("part 1")
        there("Pick next 4")
    }
}
