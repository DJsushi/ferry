package dev.gaens.ferry.share

import android.net.Uri
import android.os.Looper
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.R
import dev.gaens.ferry.defaults.SiteDefault
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.fetch.FetchState
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.media.Stream
import dev.gaens.ferry.resolve.LinkResolver
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.resolve.ShareFailure
import dev.gaens.ferry.resolve.spotify.SpotifyTrack
import dev.gaens.ferry.resolve.spotify.YtMusicSong
import dev.gaens.ferry.ui.theme.FerryTheme
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class ShareSheetTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private val spotifyLink = SharedLink.parse("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC")!!
    private val rickItem = MediaItem(
        url = "https://music.youtube.com/watch?v=lYBUbBu4W08",
        info = MediaInfo(
            title = "Never Gonna Give You Up", thumbnail = null, site = "open.spotify.com", hasVideo = true,
            heights = setOf(1080), audioCodec = "opus", videoCodec = "vp9",
        ),
        spotify = SpotifyTrack("Never Gonna Give You Up", listOf("Rick Astley"), "Whenever You Need Somebody", "1987-11-12", 214, null),
        match = YtMusicSong("lYBUbBu4W08", "Never Gonna Give You Up", listOf("Rick Astley"), "Whenever You Need Somebody", 214),
    )

    /** The sheet as ShareActivity shows it, driven by a view model with the given resolver. */
    private fun showSheet(model: ShareViewModel, action: ShareAction = ShareAction.SAVE, onConfirm: (Choice, Boolean) -> Unit = { _, _ -> }, onCancel: () -> Unit = {}, onDismiss: () -> Unit = {}) {
        compose.setContent {
            val state by model.state.collectAsState()
            FerryTheme { if (state != SheetState.Closed) ShareSheet(action, state, { _, choice, remember -> onConfirm(choice, remember) }, onCancel, onDismiss) }
        }
    }

    private val defaults by lazy {
        SiteDefaults(PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.Unconfined)) { File(folder.root, "d.preferences_pb") })
    }

    @Test fun `spotify track previews the matched youtube music song, audio only`() {
        val model = ShareViewModel(defaults) { listOf(rickItem) }
        model.start(spotifyLink, ShareAction.SAVE)
        showSheet(model)

        compose.onNodeWithText("Never Gonna Give You Up").assertExists()
        compose.onNodeWithText("Rick Astley · YouTube Music").assertExists()
        compose.onNodeWithText("Video").assertDoesNotExist()
        compose.onNodeWithText("Download").assertIsEnabled()
    }

    @Test fun `button stays disabled while the link is read`() {
        val answer = CompletableDeferred<List<MediaItem>>()
        val model = ShareViewModel(defaults) { answer.await() }
        model.start(spotifyLink, ShareAction.SAVE)
        showSheet(model)

        compose.onNodeWithText("Download").assertIsNotEnabled()
        answer.complete(listOf(rickItem))
        compose.onNodeWithText("Download").assertIsEnabled()
    }

    private val sizedItem = rickItem.copy(info = rickItem.info.copy(site = "youtube.com", heights = setOf(1080, 480), streams = listOf(
        Stream(true, true, 480, "avc1", "mp4a", 0, 20_000_000, null),
        Stream(true, true, 1080, "avc1", "mp4a", 0, 60_000_000, null),
    )))

    @Test fun `the button's size follows the quality`() {
        showSheet(ShareViewModel(defaults) { listOf(sizedItem) }.apply { start(spotifyLink, ShareAction.SEND) }, ShareAction.SEND)

        compose.onNodeWithText("Send - about 60 MB").assertIsEnabled()
        compose.onNodeWithText("480p").performClick()
        compose.onNodeWithText("Send - about 20 MB").assertIsEnabled()
    }

    @Test fun `already downloaded follows the choice`() {
        val have = Choice(MediaType.VIDEO, Quality.Height(480), Format.MP4)
        val model = ShareViewModel(defaults, downloaded = { mapOf(sizedItem.id to setOf(have)) }) { listOf(sizedItem) }
        model.start(spotifyLink, ShareAction.SEND)
        showSheet(model, ShareAction.SEND)

        compose.onNodeWithText("Already downloaded").assertDoesNotExist()
        compose.onNodeWithText("480p").performClick()
        compose.onNodeWithText("Already downloaded").assertExists()
        compose.onNodeWithText("1080p").performClick()
        compose.onNodeWithText("Already downloaded").assertDoesNotExist()
    }

    private val links by lazy { ReadLinks(File(folder.root, "links")) }

    /** For work that hops to a background thread and back. */
    private fun await(condition: () -> Boolean) = compose.waitUntil(5_000) { shadowOf(Looper.getMainLooper()).idle(); condition() }

    @Test fun `a known link is ready at once and gains what is new, keeping the choice`() {
        links.put(spotifyLink.url, listOf(sizedItem.copy(info = sizedItem.info.copy(heights = setOf(480)))))
        val answer = CompletableDeferred<List<MediaItem>>()
        val model = ShareViewModel(defaults, links = links) { answer.await() }
        model.start(spotifyLink, ShareAction.SEND)
        await { model.state.value is SheetState.Ready }
        showSheet(model, ShareAction.SEND)

        compose.onNodeWithText("Send - about 60 MB").assertIsEnabled()
        compose.onNodeWithText("480p").performClick()
        compose.onNodeWithText("1080p").assertDoesNotExist()
        answer.complete(listOf(sizedItem))
        await { (model.state.value as SheetState.Ready).item == sizedItem }
        compose.onNodeWithText("1080p").assertExists()
        compose.onNodeWithText("Send - about 20 MB").assertIsEnabled()
        assertEquals(listOf(sizedItem), links.get(spotifyLink.url))
    }

    @Test fun `a known link stays usable when reading it again fails`() {
        links.put(spotifyLink.url, listOf(sizedItem))
        var failed = false
        val model = ShareViewModel(defaults, links = links) { failed = true; throw ShareFailure(R.string.no_network) }
        model.start(spotifyLink, ShareAction.SEND)
        await { failed }
        showSheet(model, ShareAction.SEND)
        compose.onNodeWithText("Send - about 60 MB").assertIsEnabled()
        assertNull(model.end.value)
    }

    @Test fun `a send default trusts a known link only when the file is there`() {
        val stored = Choice(MediaType.VIDEO, Quality.Height(480), Format.MP4)
        runBlocking { defaults.set(SiteDefault(spotifyLink.site, ShareAction.SEND, stored)) }
        links.put(spotifyLink.url, listOf(sizedItem))
        fun readings(have: Set<Choice>): Int {
            var reads = 0
            val sent = mutableListOf<FetchRequest>()
            val model = ShareViewModel(defaults, { _, r -> sent += r; flowOf(FetchState.Running(null)) }, downloaded = { ids -> ids.associateWith { have } }, links = links) { reads++; listOf(sizedItem) }
            model.start(spotifyLink, ShareAction.SEND)
            await { sent.isNotEmpty() }
            assertEquals(stored, sent.single().choice)
            return reads
        }
        assertEquals(0, readings(setOf(stored)))
        assertEquals(1, readings(emptySet()))
    }

    private val preview = rickItem.copy(id = "soundcloud 1", spotify = null, match = null, info = rickItem.info.copy(site = "soundcloud.com", hasVideo = false, preview = true))
    private val full = preview.copy(id = "soundcloud 2", info = preview.info.copy(title = "Whole song", preview = false))

    @Test fun `a preview is named one, and can be downloaded`() {
        showSheet(ShareViewModel(defaults) { listOf(preview) }.apply { start(spotifyLink, ShareAction.SAVE) })
        compose.onNodeWithText("Only a preview of this track is available.").assertExists()
        compose.onNodeWithText("Download").assertIsEnabled()
    }

    @Test fun `previews among the picked tracks are counted`() {
        showSheet(ShareViewModel(defaults) { listOf(full, preview) }.apply { start(spotifyLink, ShareAction.SAVE) })
        compose.onNodeWithText("previews", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Never Gonna", substring = true).performClick()
        compose.onNodeWithContentDescription("Whole song", substring = true).performClick()
        compose.onNodeWithText("Only previews are available of 1 of the 2 picked tracks.").assertExists()
    }

    @Test fun `a default does not hide that there is only a preview`() {
        val stored = Choice(MediaType.AUDIO, Quality.Best, Format.ORIGINAL)
        for (action in ShareAction.entries) {
            runBlocking { defaults.set(SiteDefault(spotifyLink.site, action, stored)) }
            // Not a Spotify link, whose saves with a default never open the sheet.
            val link = spotifyLink.copy(url = "https://soundcloud.com/a/b", kind = SharedLink.Kind.Other)
            val links = ReadLinks(File(folder.root, "previews $action"))
            repeat(2) { // the second time Ferry knows the link
                val model = ShareViewModel(defaults, links = links) { listOf(preview) }.apply { start(link, action) }
                await { model.state.value is SheetState.Ready || model.end.value != null }
                assertEquals(stored, (model.state.value as SheetState.Ready).offer.initial)
                assertNull(model.end.value)
            }
        }
    }

    @Test fun `the button works before its size is known`() {
        val answer = CompletableDeferred<MediaInfo>()
        val unsized = sizedItem.copy(info = sizedItem.info.copy(streams = emptyList()))
        showSheet(ShareViewModel(defaults, askSizes = { answer.await() }) { listOf(unsized) }.apply { start(spotifyLink, ShareAction.SAVE) })

        compose.onNodeWithText("Download").assertIsEnabled()
        compose.onNodeWithText("480p").performClick()
        answer.complete(sizedItem.info)
        compose.onNodeWithText("Download - about 20 MB").assertIsEnabled() // and the choice stays
    }

    @Test fun `a size that arrives after the button was pressed changes nothing`() {
        val answer = CompletableDeferred<MediaInfo>()
        val model = ShareViewModel(defaults, { _, _ -> flowOf(FetchState.Running(40)) }, { answer.await() }) { listOf(sizedItem) }
        model.start(spotifyLink, ShareAction.SEND)
        model.confirm(listOf(sizedItem), Choice(MediaType.VIDEO, Quality.Best, Format.MP4), remember = false)
        answer.complete(sizedItem.info)
        assertEquals(SheetState.Fetching(sizedItem, 40), model.state.value)
    }

    @Test fun `the sheet of a send says that it waits for the connection, until that is back`() {
        val states = MutableStateFlow<FetchState>(FetchState.Running(40, waiting = true))
        val model = ShareViewModel(defaults, { _, _ -> states }) { listOf(sizedItem) }
        showSheet(model.apply { start(spotifyLink, ShareAction.SEND) }, ShareAction.SEND)
        model.confirm(listOf(sizedItem), Choice(MediaType.VIDEO, Quality.Best, Format.MP4), remember = false)
        compose.onNodeWithText("Waiting for connection").assertExists()
        states.value = FetchState.Running(41)
        compose.waitForIdle()
        compose.onNodeWithText("Waiting for connection").assertDoesNotExist()
    }

    private fun assertDismissStartsNoFetch(dismiss: () -> Unit) {
        var confirmed: Choice? = null
        var dismissed = 0
        showSheet(ShareViewModel(defaults) { listOf(rickItem) }.apply { start(spotifyLink, ShareAction.SAVE) }, ShareAction.SAVE, { c, _ -> confirmed = c }, onDismiss = { dismissed++ })
        compose.onNodeWithText("Download").assertIsEnabled()

        dismiss()
        compose.waitForIdle()

        assertEquals(1, dismissed)
        assertNull(confirmed)
    }

    @Test fun `back dismisses without starting a fetch`() = assertDismissStartsNoFetch { Espresso.pressBack() }

    @Test fun `swipe down dismisses without starting a fetch`() =
        assertDismissStartsNoFetch { compose.onNodeWithText("Rick Astley · YouTube Music").performTouchInput { swipeDown() } }

    @Test fun `a send shows only progress and cancel, then hands the file on`() {
        val states = MutableStateFlow<FetchState>(FetchState.Running(40))
        val model = ShareViewModel(defaults, { _, _ -> states }) { listOf(rickItem) }
        model.start(spotifyLink, ShareAction.SEND)
        showSheet(model, ShareAction.SEND)
        model.confirm(listOf(rickItem), Choice(MediaType.AUDIO, Quality.Best, Format.MP3), remember = false)

        compose.onNodeWithText("Never Gonna Give You Up").assertExists()
        compose.onNodeWithText("Cancel").assertIsEnabled()
        compose.onNodeWithText("Send").assertDoesNotExist()
        compose.onNodeWithText("MP3").assertDoesNotExist()

        val song = Uri.parse("content://dev.gaens.ferry.sent/song.mp3")
        states.value = FetchState.Done("Song", listOf(song), "audio/mpeg")
        compose.waitForIdle()
        assertEquals(ShareEnd.Send("Song", listOf(song), "audio/mpeg"), model.end.value)
    }

    @Test fun `cancel in a send closes the sheet`() {
        var dismissed = 0
        val model = ShareViewModel(defaults, { _, _ -> flowOf(FetchState.Running(null)) }) { listOf(rickItem) }
        model.start(spotifyLink, ShareAction.SEND)
        showSheet(model, ShareAction.SEND, onCancel = { dismissed++ })
        model.confirm(listOf(rickItem), Choice(MediaType.AUDIO, Quality.Best, Format.MP3), remember = false)

        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test fun `a send default opens a progress-only sheet and fetches with the stored choice`() {
        val stored = Choice(MediaType.AUDIO, Quality.Bitrate(192), Format.MP3)
        runBlocking { defaults.set(SiteDefault("open.spotify.com", ShareAction.SEND, stored)) }
        val answer = CompletableDeferred<List<MediaItem>>()
        val sent = mutableListOf<FetchRequest>()
        val model = ShareViewModel(defaults, { _, request -> sent += request; flowOf(FetchState.Running(10)) }) { answer.await() }
        model.start(spotifyLink, ShareAction.SEND)
        showSheet(model, ShareAction.SEND)

        compose.onNodeWithText("Cancel").assertIsEnabled()
        compose.onNodeWithText("Send").assertDoesNotExist()
        answer.complete(listOf(rickItem))
        compose.waitForIdle()
        compose.onNodeWithText("Never Gonna Give You Up").assertExists()
        compose.onNodeWithText("MP3").assertDoesNotExist()
        assertEquals(listOf(stored), sent.map { it.choice })
    }

    @Test fun `leaving a send default while the link is read lets the job read it`() {
        val stored = Choice(MediaType.AUDIO, Quality.Bitrate(192), Format.MP3)
        runBlocking { defaults.set(SiteDefault("open.spotify.com", ShareAction.SEND, stored)) }
        val sent = mutableListOf<FetchRequest>()
        val model = ShareViewModel(defaults, { _, request -> sent += request; flowOf(FetchState.Running(null)) }) { CompletableDeferred<List<MediaItem>>().await() }
        model.start(spotifyLink, ShareAction.SEND)
        showSheet(model, ShareAction.SEND)
        compose.onNodeWithText("Cancel").assertIsEnabled()

        model.leave()
        model.leave()
        assertEquals(listOf(FetchRequest(ShareAction.SEND, stored, spotifyLink.url)), sent)
    }

    @Test fun `closing the sheet hands a send on only once it has begun`() {
        val stored = Choice(MediaType.AUDIO, Quality.Best, Format.MP3)
        fun model(action: ShareAction, resolver: LinkResolver) = ShareViewModel(defaults, resolver = resolver).apply { start(spotifyLink, action) }
        val unread = LinkResolver { CompletableDeferred<List<MediaItem>>().await() }
        assertNull(model(ShareAction.SEND) { listOf(rickItem) }.close()) // still choosing

        runBlocking { defaults.set(SiteDefault("open.spotify.com", ShareAction.SEND, stored)) }
        val reading = model(ShareAction.SEND, unread)
        assertEquals(FetchRequest(ShareAction.SEND, stored, spotifyLink.url), reading.close())
        assertNull(reading.close())
        assertNull(model(ShareAction.SEND) { listOf(rickItem) }.close()) // its job runs already
    }

    @Test fun `leaving starts nothing when the job already runs or nothing was chosen`() {
        val sent = mutableListOf<FetchRequest>()
        fun model() = ShareViewModel(defaults, { _, request -> sent += request; flowOf(FetchState.Running(null)) }) { listOf(rickItem) }
            .apply { start(spotifyLink, ShareAction.SEND) }
        val asking = model()
        showSheet(asking, ShareAction.SEND)
        compose.onNodeWithText("Send").assertIsEnabled()
        asking.leave()
        assertEquals(emptyList<FetchRequest>(), sent)

        runBlocking { defaults.set(SiteDefault("open.spotify.com", ShareAction.SEND, Choice(MediaType.AUDIO, Quality.Best, Format.MP3))) }
        val running = model()
        compose.waitForIdle()
        running.leave()
        assertEquals(listOf(rickItem.url), sent.map { it.target?.url })
    }

    @Test fun `remember stores the choice for this site and action only`() {
        val model = ShareViewModel(defaults) { listOf(rickItem) }
        model.start(spotifyLink, ShareAction.SAVE)
        showSheet(model, onConfirm = { choice, remember -> model.confirm(listOf(rickItem), choice, remember) })

        compose.onNodeWithText("192k").performClick()
        compose.onNodeWithText("Remember for this site").performClick()
        compose.onNodeWithText("Download").performClick()
        compose.waitForIdle()

        val choice = Choice(MediaType.AUDIO, Quality.Bitrate(192), Format.MP3)
        assertEquals(listOf(SiteDefault("open.spotify.com", ShareAction.SAVE, choice)), runBlocking { defaults.all.first() })
        assertEquals(choice, (model.end.value as ShareEnd.Save).request.choice)
    }

    @Test fun `without the tick nothing is remembered`() {
        val model = ShareViewModel(defaults) { listOf(rickItem) }
        model.start(spotifyLink, ShareAction.SAVE)
        showSheet(model, onConfirm = { choice, remember -> model.confirm(listOf(rickItem), choice, remember) })
        compose.onNodeWithText("Download").performClick()
        compose.waitForIdle()
        assertEquals(emptyList<SiteDefault>(), runBlocking { defaults.all.first() })
    }

    @Test fun `a post without a video ends in not supported`() {
        val model = ShareViewModel(defaults) { throw ShareFailure(R.string.link_not_supported) }
        model.start(SharedLink.parse("https://www.reddit.com/r/AskReddit/comments/ablzuq/")!!, ShareAction.SAVE)
        compose.waitUntil { model.end.value != null }
        assertEquals(ShareEnd.Message(R.string.link_not_supported), model.end.value)
    }

    // Links that hold several items.

    private val postLink = SharedLink.parse("https://www.instagram.com/p/abc/")!!
    private fun video(n: Int, title: String = "Video by someone") = MediaItem(
        postLink.url, sizedItem.info.copy(title = title, site = postLink.site), id = "Instagram $n", index = n, post = "Post by someone",
    )
    private fun photo(n: Int) = Listing.photo("Instagram $n", "https://example.com/$n.jpg", null, "Photo by someone", postLink.site, "Post by someone")
        .let { it.copy(info = it.info.copy(streams = it.info.streams.map { s -> s.copy(size = 1_000_000) })) }

    private var dismissed = 0

    /** What was fetched, once the button is pressed. */
    private fun sharePost(items: List<MediaItem>, sent: MutableList<FetchRequest> = mutableListOf(), downloaded: (String) -> Set<Choice> = { emptySet() }): MutableList<FetchRequest> {
        val model = ShareViewModel(defaults, { _, r -> sent += r; flowOf(FetchState.Running(null)) }, downloaded = { ids -> ids.associateWith(downloaded) }) { items }
        model.start(postLink, ShareAction.SEND)
        compose.setContent {
            val state by model.state.collectAsState()
            FerryTheme { if (state != SheetState.Closed) ShareSheet(ShareAction.SEND, state, model::confirm, {}, { dismissed++ }) }
        }
        return sent
    }
    private fun ids(vararg items: MediaItem) = items.map { it.id.hashCode() }

    @Test fun `a post with five items shows them all, the first picked`() {
        val items = listOf(video(1), photo(2), video(3), video(4), video(5))
        sharePost(items)
        compose.onNodeWithText("instagram.com · 1 of 5 picked").assertExists()
        compose.onNodeWithContentDescription("1 of 5, Video").assertIsOn()
        compose.onNodeWithContentDescription("2 of 5, Photo").assertIsOff()
        compose.onNodeWithText("Send 1 - about 60 MB").assertIsEnabled()
        compose.onNodeWithText("Show all").assertDoesNotExist()
    }

    private fun showStory(parts: Int, shared: Int) = (1..parts).map(::photo).let { items ->
        val state = SheetState.Ready(items, Options.offer(items.map { it.info }), shared = items[shared - 1].id)
        compose.setContent { FerryTheme { ShareSheet(ShareAction.SAVE, state, { _, _, _ -> }, {}, {}) } }
    }

    @Test fun `of a story the shared part is picked`() {
        showStory(5, shared = 3)
        compose.onNodeWithText("instagram.com · 1 of 5 picked").assertExists()
        compose.onNodeWithContentDescription("3 of 5, Photo").assertIsOn().assertIsDisplayed()
        // Tells that there are others before it.
        compose.onNodeWithContentDescription("2 of 5, Photo").assertIsOff().assertIsDisplayed()
    }

    @Test fun `also of a long story, and it is in view`() {
        showStory(20, shared = 15)
        compose.onNodeWithText("Show all").assertExists()
        compose.onNodeWithText("instagram.com · 1 of 20 picked").assertExists()
        compose.onNodeWithContentDescription("15 of 20, Photo").assertIsOn().assertIsDisplayed()
    }

    @Test fun `two of five are fetched with one choice`() {
        val items = listOf(video(1), photo(2), video(3), video(4), video(5))
        val sent = sharePost(items)
        compose.onNodeWithContentDescription("2 of 5, Photo").performClick()
        compose.onNodeWithText("480p").performClick()
        compose.onNodeWithText("Send 2 - about 21 MB").performClick()
        compose.waitForIdle()
        val request = sent.single()
        assertEquals(ids(items[0], items[1]), request.picks)
        assertNull(request.target)
        assertEquals(Quality.Height(480), request.choice.quality)
        compose.onNodeWithText("2 items").assertExists()
    }

    @Test fun `nothing picked disables the button`() {
        sharePost(listOf(video(1), video(2)))
        compose.onNodeWithContentDescription("1 of 2, Video").performClick()
        compose.onNodeWithText("Send").assertIsNotEnabled()
    }

    @Test fun `only photos picked leave nothing to choose or remember`() {
        sharePost(listOf(photo(1), video(2)))
        compose.onNodeWithText("Quality").assertDoesNotExist()
        compose.onNodeWithText("MP4").assertDoesNotExist()
        compose.onNodeWithText("Remember for this site").assertDoesNotExist()
        compose.onNodeWithText("Send 1 - about 1.0 MB").assertIsEnabled()
        compose.onNodeWithContentDescription("2 of 2, Video").performClick()
        compose.onNodeWithText("MP4").assertExists()
    }

    @Test fun `a single photo has no choices`() {
        val sent = sharePost(listOf(photo(1)))
        compose.onNodeWithText("MP4").assertDoesNotExist()
        compose.onNodeWithText("Send - about 1.0 MB").performClick()
        compose.waitForIdle()
        assertEquals(Options.PHOTO, sent.single().choice)
        assertEquals("https://example.com/1.jpg", sent.single().target?.url)
    }

    @Test fun `the title comes first, then the buttons, then the thumbnails`() {
        sharePost((1..80).map { video(it, "Part $it") })
        val count = compose.onNodeWithText("instagram.com · 0 of 80 picked").getUnclippedBoundsInRoot()
        val pick = compose.onNodeWithText("Pick all").getUnclippedBoundsInRoot()
        val show = compose.onNodeWithText("Show all").getUnclippedBoundsInRoot()
        val tile = compose.onNodeWithContentDescription("Part 1, Video").getUnclippedBoundsInRoot()
        assertTrue(count.bottom <= pick.top && pick.bottom <= tile.top)
        assertEquals(pick.top, show.top)
    }

    @Test fun `show all lists titles, keeping the picks both ways`() {
        sharePost((1..80).map { video(it, "Part $it") })
        compose.onNodeWithContentDescription("Part 2, Video").performClick()
        compose.onNodeWithText("Show all").performClick()
        compose.onNodeWithText("Part 1").assertIsOff()
        compose.onNodeWithText("Part 2").assertIsOn()
        compose.onNodeWithText("Part 3").assertIsOff().performClick()
        compose.onNodeWithText("Done · 2").performClick()
        compose.onNodeWithText("Send 2 - about 120 MB").assertIsEnabled()
        compose.onNodeWithContentDescription("Part 3, Video").assertIsOn()
        compose.onNodeWithText("instagram.com · 2 of 80 picked").assertExists()
    }

    private fun swipeAway() = compose.onNodeWithText("Post by someone").performTouchInput { swipeDown(startY = 0f, endY = 3000f) }
    private fun tapBeside() = compose.onNodeWithContentDescription("Close sheet").performTouchInput { click(topCenter) }

    @Test fun `closing asks once something was picked, and stay keeps it`() {
        sharePost(listOf(video(1), photo(2)))
        compose.onNodeWithContentDescription("2 of 2, Photo").performClick()
        compose.waitForIdle() // Espresso does not wait for Compose
        for (close in listOf({ Espresso.pressBack() }, { swipeAway(); Unit }, { tapBeside(); Unit })) {
            close()
            compose.onNodeWithText("Leave without sending?").assertExists()
            compose.onNodeWithText("Stay").performClick()
            compose.onNodeWithText("Leave without sending?").assertDoesNotExist()
            compose.onNodeWithText("instagram.com · 2 of 2 picked").assertIsDisplayed()
        }
        assertEquals(0, dismissed)
        Espresso.pressBack()
        compose.onNodeWithText("Leave").performClick()
        compose.waitForIdle()
        assertEquals(1, dismissed)
        compose.onNodeWithText("Leave without sending?").assertDoesNotExist()
    }

    @Test fun `a changed quality or a ticked remember is asked about too`() {
        for (change in listOf("480p", "Remember for this site")) assertTrue(change, asksAfter { compose.onNodeWithText(change).performClick() })
    }

    @Test fun `nothing changed is not asked about, nor a send under way`() {
        assertFalse(asksAfter {})
        assertFalse(asksAfter { compose.onNodeWithText("MP4").performClick() }) // chosen already
        assertFalse(asksAfter {
            compose.onNodeWithText("480p").performClick()
            compose.onNodeWithText("Send - about 20 MB").performClick()
        })
    }

    private var shared by mutableStateOf<ShareViewModel?>(null)
    /** Whether the back button leads to the question after [action] in a new sheet. */
    private fun asksAfter(action: () -> Unit): Boolean {
        val first = shared == null
        shared = ShareViewModel(defaults, { _, _ -> flowOf(FetchState.Running(null)) }) { listOf(sizedItem) }.apply { start(spotifyLink, ShareAction.SEND) }
        if (first) compose.setContent {
            key(shared) {
                val model = shared!!
                val state by model.state.collectAsState()
                FerryTheme { ShareSheet(ShareAction.SEND, state, model::confirm, {}, { dismissed++ }) }
            }
        }
        compose.waitForIdle()
        action()
        compose.waitForIdle()
        val before = dismissed
        Espresso.pressBack()
        compose.waitForIdle()
        val asks = compose.onAllNodesWithText("Leave without sending?").fetchSemanticsNodes().isNotEmpty()
        assertEquals(if (asks) before else before + 1, dismissed)
        return asks
    }

    @Test fun `scrolling the list past its top keeps the sheet`() {
        sharePost((1..80).map { video(it, "Part $it") })
        compose.onNodeWithText("Show all").performClick()
        compose.onNodeWithText("Part 1").performTouchInput { swipeDown(startY = 0f, endY = 3000f) }
        compose.waitForIdle()
        assertEquals(0, dismissed)
        compose.onNodeWithText("Part 1").assertIsDisplayed()
        compose.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test fun `already downloaded needs all picks`() {
        val best = Choice(MediaType.VIDEO, Quality.Best, Format.MP4)
        sharePost(listOf(video(1), video(2)), downloaded = { if (it == "Instagram 1") setOf(best) else emptySet() })
        compose.onNodeWithText("Already downloaded").assertExists()
        compose.onNodeWithContentDescription("2 of 2, Video").performClick()
        compose.onNodeWithText("Already downloaded").assertDoesNotExist()
    }

    @Test fun `several items open the sheet in spite of a default, with it filled in`() {
        for (action in ShareAction.entries) runBlocking { defaults.set(SiteDefault(postLink.site, action, Choice(MediaType.VIDEO, Quality.Height(480), Format.MP4))) }
        val sent = sharePost(listOf(video(1), video(2)))
        compose.onNodeWithText("Send 1 - about 20 MB").assertIsEnabled()
        assertEquals(emptyList<FetchRequest>(), sent)

        val save = ShareViewModel(defaults) { listOf(video(1), video(2)) }
        save.start(postLink, ShareAction.SAVE)
        assertEquals(Quality.Height(480), (save.state.value as SheetState.Ready).offer.initial.quality)
        assertNull(save.end.value)
        assertNull(save.leave())
    }

    @Test fun `one item with a save default is saved without choices once that is known`() {
        val stored = Choice(MediaType.VIDEO, Quality.Height(480), Format.MP4)
        runBlocking { defaults.set(SiteDefault(postLink.site, ShareAction.SAVE, stored)) }
        val answer = CompletableDeferred<List<MediaItem>>()
        val model = ShareViewModel(defaults) { answer.await() }
        model.start(postLink, ShareAction.SAVE)
        assertEquals(SheetState.Loading, model.state.value)
        answer.complete(listOf(video(1)))
        val request = (model.end.value as ShareEnd.Save).request
        assertEquals(stored, request.choice)
        assertEquals("Instagram 1", request.target?.id)

        val left = ShareViewModel(defaults) { CompletableDeferred<List<MediaItem>>().await() }
        left.start(postLink, ShareAction.SAVE)
        assertEquals(FetchRequest(ShareAction.SAVE, stored, postLink.url), left.leave())
    }

    @Test fun `a closed sheet slides away before it is gone`() {
        var state by mutableStateOf<SheetState>(SheetState.Loading)
        val onScreen = mutableListOf<Boolean>()
        compose.setContent { FerryTheme { ShareSheet(ShareAction.SAVE, state, { _, _, _ -> }, {}, {}, { onScreen += it }) } }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        state = SheetState.Closed
        compose.mainClock.advanceTimeBy(80)
        compose.onNodeWithText("Reading the link…").assertExists()
        assertEquals(listOf(true), onScreen)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Reading the link…").assertDoesNotExist()
        assertEquals(listOf(true, false), onScreen)
    }

    @Test fun `with a save default a Reddit picture is saved without questions, and a gallery opens the picker`() {
        fun picture(i: Int) = Listing.photo("https://i.redd.it/$i.png", "https://i.redd.it/$i.png", null, "Title", "reddit.com", null)
        val link = SharedLink.parse("https://www.reddit.com/r/x/comments/1/")!!
        val stored = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
        runBlocking { defaults.set(SiteDefault("reddit.com", ShareAction.SAVE, stored)) }

        val one = ShareViewModel(defaults) { listOf(picture(1)) }.apply { start(link, ShareAction.SAVE) }
        compose.waitUntil { one.end.value != null }
        assertEquals(FetchRequest.of(ShareAction.SAVE, Options.PHOTO, link.url, listOf(picture(1)), listOf(picture(1))), (one.end.value as ShareEnd.Save).request)

        val five = ShareViewModel(defaults) { List(5, ::picture) }.apply { start(link, ShareAction.SAVE) }
        compose.waitUntil { five.state.value is SheetState.Ready }
        assertEquals(5, (five.state.value as SheetState.Ready).items.size)
        assertEquals(null, five.end.value)
    }
}
