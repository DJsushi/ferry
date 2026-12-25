package dev.gaens.ferry.defaults

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction.SAVE
import dev.gaens.ferry.share.ShareAction.SEND
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SiteDefaultsTest {
    @get:Rule val folder = TemporaryFolder()
    private val video720 = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
    private val mp3 = Choice(MediaType.AUDIO, Quality.Bitrate(192), Format.MP3)

    /** A freshly opened store on the same file, as after an app restart. */
    private fun <T> reopened(block: suspend (SiteDefaults) -> T): T = runBlocking {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { File(folder.root, "d.preferences_pb") }
        try { block(SiteDefaults(store)) } finally { job.cancelAndJoin() }
    }

    @Test fun `a save default does not apply to send`() = reopened {
        it.set(SiteDefault("reddit.com", SAVE, video720))
        assertEquals(video720, it.get("reddit.com", SAVE))
        assertNull(it.get("reddit.com", SEND))
        assertNull(it.get("youtube.com", SAVE))
    }

    @Test fun `defaults survive a reload, listed by site with save first`() {
        reopened {
            it.set(SiteDefault("youtube.com", SAVE, mp3))
            it.set(SiteDefault("reddit.com", SEND, mp3))
            it.set(SiteDefault("reddit.com", SAVE, video720))
        }
        assertEquals(
            listOf(SiteDefault("reddit.com", SAVE, video720), SiteDefault("reddit.com", SEND, mp3), SiteDefault("youtube.com", SAVE, mp3)),
            reopened { it.all.first() },
        )
    }

    @Test fun `setting again replaces, removing forgets only that action`() = reopened {
        it.set(SiteDefault("reddit.com", SAVE, video720))
        it.set(SiteDefault("reddit.com", SAVE, mp3))
        it.set(SiteDefault("reddit.com", SEND, mp3))
        it.remove("reddit.com", SAVE)
        assertEquals(listOf(SiteDefault("reddit.com", SEND, mp3)), it.all.first())
    }
}
