package dev.gaens.ferry.resolve.reddit

import dev.gaens.ferry.R
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.LoginNeeded
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ShareFailure
import dev.gaens.ferry.share.SharedLink
import dev.gaens.ferry.share.SupportedApp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Turns a Reddit link into its items. [page] reads the page of a post, whose address it gets too, [video] the item behind a manifest,
 * [there] tells whether a picture on another server still exists, and [other] reads a link to another site.
 */
class RedditPost(
    private val page: suspend (Reddit.Link, url: String) -> Reddit.Page?,
    private val video: suspend (url: String) -> MediaItem,
    private val there: suspend (url: String) -> Boolean,
    private val other: suspend (SharedLink) -> List<MediaItem>,
) {
    suspend fun read(link: SharedLink, reddit: Reddit.Link): List<MediaItem> {
        Reddit.media(reddit)?.let { return items(listOf(it), null, link.site) }
        val post = page(reddit, link.url) ?: throw unsupported()
        if (post.media.isNotEmpty()) return items(post.media, post.title, link.site)
        val target = Reddit.classify(post.address)
        val linked = SharedLink.parse(post.address)
        return when {
            // A crosspost. What that post links to is not followed again.
            target != null -> {
                val first = if (post.leadsTo(target)) page(target, post.address) else null
                items(first?.media.orEmpty().ifEmpty { throw unsupported() }, post.title ?: first?.title, link.site)
            }
            PICTURE_FILE.containsMatchIn(post.address) -> listOf(elsewhere(post, link.site))
            linked != null && linked.supported && linked.app != SupportedApp.REDDIT -> try {
                other(linked)
            } catch (e: LoginNeeded) {
                throw ShareFailure(R.string.login_required, e) // Ferry would offer the sign-in for the shared link, not for this one
            }
            else -> throw unsupported()
        }
    }

    /** A post without a link has its own address. */
    private fun Reddit.Page.leadsTo(target: Reddit.Link) = when (target) {
        is Reddit.Link.Post -> target.id != id
        is Reddit.Link.Short -> target.id != id
        else -> true
    }

    private suspend fun items(media: List<Reddit.Media>, title: String?, site: String): List<MediaItem> = coroutineScope {
        val post = title.takeIf { media.size > 1 }
        media.map { async {
            val picture = it.extension?.let { extension -> Reddit.pictureUrl(it.id, extension) }
            if (picture != null) Listing.photo(picture, picture, it.thumbnail ?: picture, title ?: it.id, site, post)
            else video(it, title, site, alone = media.size == 1).copy(post = post)
        } }.awaitAll()
    }

    private suspend fun video(media: Reddit.Media, title: String?, site: String, alone: Boolean): MediaItem {
        val url = Reddit.manifestUrl(media.id)
        val item = try {
            video(url)
        } catch (e: ShareFailure) {
            if (alone) throw e
            // It fails when it is downloaded, and does not hide the others now. Its qualities are a guess.
            MediaItem(url, MediaInfo(media.id, null, site, hasVideo = true, heights = Options.HEIGHTS.toSet(), audioCodec = null, videoCodec = null))
        }
        return item.copy(info = item.info.copy(title = title ?: item.info.title, site = site, thumbnail = media.thumbnail ?: item.info.thumbnail), cover = media.thumbnail)
    }

    private suspend fun elsewhere(post: Reddit.Page, site: String): MediaItem {
        val original = post.address.replaceFirst("http://", "https://")
        val url = if (there(original)) original else post.copy ?: throw unsupported()
        return Listing.photo(original, url, post.copy ?: original, post.title ?: site, site, null)
    }

    private fun unsupported() = ShareFailure(R.string.link_not_supported)

    private companion object {
        val PICTURE_FILE = Regex("""^https?://[^?#]+\.(jpe?g|png|gif|webp)([?#]|$)""", RegexOption.IGNORE_CASE)
    }
}
