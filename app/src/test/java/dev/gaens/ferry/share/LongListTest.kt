package dev.gaens.ferry.share

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.Options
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
    private fun ready(items: List<MediaItem>, loading: Boolean = false) = SheetState.Ready(items, Options.offer(items.map { it.info }), loading = loading)
    private var state by mutableStateOf<SheetState>(SheetState.Loading)
    private var confirmed = emptyList<String>()

    private fun share(items: List<MediaItem>, loading: Boolean = false) {
        state = ready(items, loading)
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
}
