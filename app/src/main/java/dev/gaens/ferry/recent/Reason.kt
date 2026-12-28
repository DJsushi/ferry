package dev.gaens.ferry.recent

import dev.gaens.ferry.R
import dev.gaens.ferry.recent.Offer.NOTHING
import dev.gaens.ferry.recent.Offer.RETRY
import dev.gaens.ferry.recent.Offer.SIGN_IN
import dev.gaens.ferry.resolve.ShareFailure

/** What the row of a failed download offers against it. */
enum class Offer { RETRY, SIGN_IN, /** Trying again would not change anything. */ NOTHING }

/**
 * Why a download failed. The list stores the names, so they must stay as they are: the number of a string changes with each build. [text] is what the
 * list says, where the [message] of the failure speaks of sharing the link again.
 */
enum class Reason(val message: Int, val offer: Offer, val text: Int = message) {
    NO_NETWORK(R.string.no_network, RETRY),
    NO_ANSWER(R.string.no_answer, RETRY),
    FAILED(R.string.fetch_failed, RETRY),
    LINK_UNREADABLE(R.string.link_unreadable, RETRY),
    SPOTIFY_UNREADABLE(R.string.spotify_unreadable, RETRY),
    PAGE_UNREADABLE(R.string.page_unreadable, RETRY),
    PAGE_TOO_SLOW(R.string.page_too_slow, RETRY, R.string.page_was_too_slow),
    BROKEN_EXTRACTOR(R.string.broken_extractor, RETRY),
    ADDRESS_EXPIRED(R.string.share_again, RETRY, R.string.read_again),
    REFUSED(R.string.refused, RETRY),
    NEEDS_SIGN_IN(R.string.needs_sign_in, SIGN_IN),
    SIGNED_OUT(R.string.signed_out_of, SIGN_IN),
    PAUSED(R.string.site_wants_you, SIGN_IN),
    NO_MATCH(R.string.no_matching_song, NOTHING),
    UNAVAILABLE(R.string.content_unavailable, NOTHING),
    PRIVATE(R.string.login_required, NOTHING),
    PRIVATE_PLAYLIST(R.string.spotify_private, NOTHING),
    NOT_SUPPORTED(R.string.link_not_supported, NOTHING),
    PODCAST(R.string.podcasts_not_supported, NOTHING),
    ACCOUNT_CANNOT_SEE(R.string.account_cannot_see, NOTHING),
    SEVERAL_ITEMS(R.string.several_items, NOTHING);

    companion object {
        /** What only a page opened with the account can lead to. */
        val WITH_ACCOUNT = setOf(PAGE_TOO_SLOW, PAGE_UNREADABLE, ADDRESS_EXPIRED)

        fun of(e: Exception): Reason = entries.find { it.message == (e as? ShareFailure)?.messageRes } ?: FAILED

        /** A newer version may have stored a [name] that this one does not know. */
        fun named(name: String): Reason = entries.find { it.name == name } ?: FAILED
    }
}
