package dev.gaens.ferry.recent

import dev.gaens.ferry.R
import dev.gaens.ferry.resolve.LoginNeeded
import dev.gaens.ferry.resolve.ShareFailure
import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReasonTest {
    /** The strings that Ferry's code gives to a failure, by name. */
    private val messages = File("src/main/java").walk().filter { it.extension == "kt" }.flatMap { file ->
        file.readLines().filter { "ShareFailure(" in it || "LoginNeeded(" in it || file.name == "EngineError.kt" }.flatMap { STRING.findAll(it) }
    }.map { it.groupValues[1] }.toSet() - "update_failed" // of the engine, not of a download

    @Test fun `every message that a failure can carry has a reason of its own`() {
        assertTrue("$messages", messages.size >= 20)
        val known = Reason.entries.map { it.message }
        assertEquals(emptyList<String>(), messages.filter { R.string::class.java.getField(it).getInt(null) !in known })
        assertEquals(known.size, known.toSet().size)
    }

    @Test fun `each reason offers what can help`() {
        fun offer(message: Int) = Reason.of(ShareFailure(message)).offer
        for (message in listOf(
            R.string.no_network, R.string.no_answer, R.string.fetch_failed, R.string.link_unreadable, R.string.spotify_unreadable, R.string.page_unreadable,
            R.string.page_too_slow, R.string.broken_extractor, R.string.share_again, R.string.refused,
        )) assertEquals(Offer.RETRY, offer(message))
        for (message in listOf(R.string.needs_sign_in, R.string.signed_out_of, R.string.site_wants_you)) assertEquals(Offer.SIGN_IN, Reason.of(LoginNeeded(message)).offer)
        for (message in listOf(
            R.string.no_matching_song, R.string.content_unavailable, R.string.login_required, R.string.spotify_private, R.string.link_not_supported,
            R.string.podcasts_not_supported, R.string.account_cannot_see, R.string.several_items,
        )) assertEquals(Offer.NOTHING, offer(message))
    }

    @Test fun `any other failure is a failed download`() = assertEquals(Reason.FAILED, Reason.of(IOException("no space")))

    @Test fun `the stored names never change`() = assertEquals(
        "NO_NETWORK NO_ANSWER FAILED LINK_UNREADABLE SPOTIFY_UNREADABLE PAGE_UNREADABLE PAGE_TOO_SLOW BROKEN_EXTRACTOR ADDRESS_EXPIRED REFUSED NEEDS_SIGN_IN " +
            "SIGNED_OUT PAUSED NO_MATCH UNAVAILABLE PRIVATE PRIVATE_PLAYLIST NOT_SUPPORTED PODCAST ACCOUNT_CANNOT_SEE SEVERAL_ITEMS",
        Reason.entries.joinToString(" ") { it.name },
    )

    @Test fun `an unknown name reads as a failed download that can be tried again`() {
        assertEquals(Reason.NO_MATCH, Reason.named("NO_MATCH"))
        val unknown = Reason.named("FROM_A_LATER_VERSION")
        assertEquals(R.string.fetch_failed to Offer.RETRY, unknown.text to unknown.offer)
    }

    private companion object {
        val STRING = Regex("""R\.string\.(\w+)""")
    }
}
