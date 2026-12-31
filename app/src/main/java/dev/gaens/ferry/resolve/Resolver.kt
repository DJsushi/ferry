package dev.gaens.ferry.resolve

import android.content.Context
import android.util.Log
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.YoutubeDLResponse
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Accounts
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.engine.Engine
import dev.gaens.ferry.engine.EngineError
import dev.gaens.ferry.engine.fastYouTube
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.resolve.instagram.InstagramPage
import dev.gaens.ferry.resolve.reddit.Reddit
import dev.gaens.ferry.resolve.reddit.RedditPost
import dev.gaens.ferry.resolve.reddit.RedditWebView
import dev.gaens.ferry.resolve.soundcloud.SoundCloudSet
import dev.gaens.ferry.resolve.spotify.Match
import dev.gaens.ferry.resolve.spotify.SpotifyList
import dev.gaens.ferry.resolve.spotify.SpotifyTrack
import dev.gaens.ferry.resolve.spotify.YtMusicSong
import dev.gaens.ferry.resolve.spotify.YtMusic
import dev.gaens.ferry.resolve.x.XPage
import dev.gaens.ferry.resolve.x.XPhotos
import dev.gaens.ferry.resolve.youtube.YouTubePost
import dev.gaens.ferry.share.SharedLink
import java.io.File
import java.io.IOException
import java.io.Serializable
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * One thing to fetch: the URL yt-dlp gets, what the sheet shows, and for a Spotify track its tags
 * and the YouTube Music song it was matched to. [cover] is set where yt-dlp finds none itself.
 */
data class MediaItem(
    val url: String,
    val info: MediaInfo,
    val spotify: SpotifyTrack? = null,
    val match: YtMusicSong? = null,
    val cover: String? = null,
    /** The same for every link that leads to this item, and for no other item. */
    val id: String = url,
    /** Its place among the videos of [url], which holds several. */
    val index: Int = 1,
    /** The title of the post or playlist it came with. */
    val post: String? = null,
    /** Known from a playlist only, so its formats are a guess until it is read by itself. */
    val listed: Boolean = false,
    /** Read with the user's account, so yt-dlp cannot read it, and only [Resolver.withAccount] can do it again. */
    val account: Boolean = false,
    /** How many its playlist holds, or [Listing.UNKNOWN], as long as Ferry has listed only the first ones. */
    val total: Int? = null,
    /** One of an artist's most played songs, which are all that Spotify lists. */
    val top: Boolean = false,
) : Serializable

/** Whether [titles] tell the items of a link apart. On Instagram all of a post share one, "Photo by" or "Video by" someone. */
fun tellApart(titles: List<String>): Boolean {
    val kinds = titles.asSequence().map { it.replaceFirst("Photo by", "Video by") }
    val first = kinds.firstOrNull()
    return kinds.any { it != first } // the second one mostly, and there may be thousands
}

/** Turns a shared link into items; the seam that lets tests give the sheet a fake. */
fun interface LinkResolver {
    suspend fun resolve(link: SharedLink): List<MediaItem>

    /** Where a playlist takes long, [onPart] gets all that is there so far, again and again. [known] are its items from the last time. */
    suspend fun resolve(link: SharedLink, known: List<MediaItem>, onPart: suspend (List<MediaItem>) -> Unit): List<MediaItem> = resolve(link)
}

/** A share that cannot go on, with the message the user sees. */
open class ShareFailure(val messageRes: Int, cause: Throwable? = null) : Exception(cause)

/** The link can only be read with an account, which Ferry has not, may not use, or has to ask for. */
class LoginNeeded(messageRes: Int = R.string.needs_sign_in, cause: Throwable? = null) : ShareFailure(messageRes, cause)

/** What reading or fetching [url] failed with, as [LoginNeeded] where Ferry can use an account. */
fun ShareFailure.at(url: String): ShareFailure =
    if (messageRes == R.string.login_required && Site.of(url) != null) LoginNeeded(cause = this) else this

/** Turns a shared link into its items: one, or all of a post or playlist. */
object Resolver {
    /**
     * The same item under an address that stays the same from share to share: no tracking parameters,
     * and a Reddit post instead of the share link that Reddit makes anew each time.
     */
    suspend fun canonical(link: SharedLink): SharedLink = withContext(Dispatchers.IO) {
        val reddit = Reddit.classify(link.url)
        if (reddit is Reddit.Link.Picture) return@withContext link.copy(url = Reddit.pictureUrl(reddit.id, reddit.extension))
        val post = reddit?.let { runCatching { Reddit.post(it) }.getOrNull() }
        if (post != null) link.copy(url = Reddit.postUrl(post)) else link.withoutTracking()
    }

    fun of(context: Context) = object : LinkResolver {
        override suspend fun resolve(link: SharedLink) = resolve(context, link)
        override suspend fun resolve(link: SharedLink, known: List<MediaItem>, onPart: suspend (List<MediaItem>) -> Unit) = resolve(context, link, known, onPart)
    }

    /** As [LinkResolver] says. */
    suspend fun resolve(context: Context, link: SharedLink, known: List<MediaItem> = emptyList(), onPart: suspend (List<MediaItem>) -> Unit = {}): List<MediaItem> = withContext(Dispatchers.IO) {
        when (val kind = link.kind) {
            is SharedLink.Kind.SpotifyTrack -> listOf(spotify(context, link.site, kind.id))
            is SharedLink.Kind.SpotifyList -> reporting(onPart) { SpotifyList.read(kind, known, it) }.let { songs ->
                // An album of one: read it like any other song.
                songs.singleOrNull()?.let { listOf(item(context, it.url, link.site)) } ?: songs
            }
            SharedLink.Kind.SpotifyPodcast -> throw ShareFailure(R.string.podcasts_not_supported)
            SharedLink.Kind.Other -> {
                val reddit = Reddit.classify(link.url)
                when {
                    reddit != null -> reddit(context).read(link, reddit)
                    YouTubePost.covers(link.url) -> YouTubePost.read(link.url, link.site, YouTubePost::fetch) { item(context, it, link.site) }
                    else -> reporting(onPart) { list(context, link.url, link.site, it) }
                }
            }
        }
    }

    /** Hands on what [read] reports, from any thread, but at most once a second. */
    private suspend fun <T> reporting(onPart: suspend (List<MediaItem>) -> Unit, read: suspend (report: (List<MediaItem>) -> Unit) -> T): T = coroutineScope {
        val parts = Channel<List<MediaItem>>(Channel.CONFLATED)
        val reporter = launch {
            for (part in parts) {
                onPart(part)
                delay(1000)
            }
        }
        read { parts.trySend(it) }.also { reporter.cancel() }
    }

    private suspend fun spotify(context: Context, site: String, id: String): MediaItem {
        val track = try {
            askTwice { SpotifyTrack.fetch(id) }
        } catch (e: IOException) {
            throw ShareFailure(R.string.spotify_unreadable, e)
        }
        val songs = askTwice { YtMusic.search(Match.query(track)) }
        val song = Match.best(track, songs)
            ?: throw ShareFailure(R.string.no_matching_song)
        val item = item(context, "https://music.youtube.com/watch?v=${song.videoId}", site)
        // Not the song's own id: the file gets the track's tags.
        return item.copy(spotify = track, match = song, id = "spotify $id")
    }

    private fun reddit(context: Context) = RedditPost(
        page = { link, url -> embed(link) ?: RedditWebView.page(context, url) },
        video = { item(context, it, "reddit.com") },
        there = { Reddit.isThere(it) },
        other = { resolve(context, it) },
    )

    private val turn = Mutex()

    /**
     * Reads a post from its own page with the user's account, which must have agreed: every call opens one page, and never
     * a second one. Calls wait for each other, so that one that finds trouble keeps the next from using the account.
     */
    suspend fun withAccount(
        context: Context, link: SharedLink,
        open: suspend (url: String, signedIn: () -> Boolean) -> Seen = { url, signedIn -> SignedInPage.open(context, url, if (Site.of(url) == Site.X) XPage.scripts(url) else InstagramPage.SCRIPTS, signedIn) },
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val site = Site.of(link.url) ?: throw ShareFailure(R.string.login_required)
        val accounts = Accounts.of(context)
        turn.withLock {
            if (!accounts.signedIn(site)) throw LoginNeeded()
            if (accounts.paused(site)) throw LoginNeeded(R.string.site_wants_you)
            val address = when (site) { Site.INSTAGRAM -> InstagramPage.address(link.url); Site.X -> XPage.address(link.url) }
            val seen = open(address) { accounts.signedIn(site) }
            val agent = SignedInPage.agent(context)
            val answer = when (site) { Site.INSTAGRAM -> InstagramPage.read(link.url, seen, agent); Site.X -> XPage.read(link.url, seen, agent) }
            Log.i("FerryShare", "read with the account: ${answer.javaClass.simpleName}")
            when (answer) {
                is Answer.Post -> {
                    if (answer.lines.isEmpty()) throw ShareFailure(R.string.link_not_supported) // a post of text only
                    Readings.of(context).put(link.url, answer.lines)
                    Listing.parse(answer.lines, link.url, link.site).map { it.copy(account = true) }
                }
                Answer.SignedOut -> {
                    accounts.signOut(site)
                    throw LoginNeeded(R.string.signed_out_of)
                }
                Answer.Trouble -> {
                    accounts.pause(site)
                    throw LoginNeeded(R.string.site_wants_you)
                }
                Answer.Gone -> throw ShareFailure(R.string.content_unavailable)
                Answer.CannotSee -> throw ShareFailure(R.string.account_cannot_see)
                Answer.Unreadable -> throw ShareFailure(R.string.page_unreadable)
            }
        }
    }

    /** Null on any failure of the embed route, so the WebView gets its turn. */
    private fun embed(link: Reddit.Link): Reddit.Page? = runCatching { Reddit.post(link)?.let(Reddit::fetchEmbed) }
        .onFailure { Log.w("FerryShare", "embed page failed", it) }.getOrNull()

    /** The one item behind [url], with its formats; for a Spotify song with its match. */
    suspend fun item(context: Context, url: String, site: String): MediaItem = withContext(Dispatchers.IO) {
        val song = SharedLink.parse(url)?.kind as? SharedLink.Kind.SpotifyTrack
        if (song != null) spotify(context, site, song.id) else list(context, url, site).first()
    }

    private suspend fun list(context: Context, url: String, site: String, report: (List<MediaItem>) -> Unit = {}): List<MediaItem> {
        if (InstagramPage.part(url) != null) throw LoginNeeded() // Instagram shows stories to nobody without a login
        val onX = site in XPhotos.SITES
        val onSoundCloud = SoundCloudSet.covers(site)
        val cache = File(context.cacheDir, "yt-dlp")
        var playlist: Playlist? = null
        val answer = try { fastYouTube(url) { options ->
            playlist = if (Listing.inParts(site)) Playlist(url, site, { if (onSoundCloud) SoundCloudSet.add(SoundCloudSet.clientId(cache), it) else it }, report) else null
            Engine.run(context) {
                val request = YoutubeDLRequest(url).addCommands(Listing.limit(site) + options + Engine.READERS)
                Listing.OPTIONS.forEach(request::addOption)
                // Photos have no formats. Elsewhere that is an error whose reason the user should see.
                if (site == "instagram.com") request.addOption("--ignore-no-formats-error")
                if (onX) XPhotos.OPTIONS.forEach(request::addOption)
                // Also spares every run two downloads.
                if (onSoundCloud) request.addOption("--cache-dir", cache.path)
                playlist?.let { list -> it.read(request, list) } ?: it.execute(request)
            }
        } } catch (e: ShareFailure) {
            throw e.at(url)
        }
        val items = playlist?.end(complete = answer.exitCode == 0) ?: Listing.parse(answer.out, url, site).let { if (onX) XPhotos.add(answer.out, it, site) else it }
        if (items.any { !it.listed }) Readings.of(context).put(url, answer.out)
        if (items.isEmpty()) {
            val hidden = onX && XPhotos.hidden(answer.out)
            throw ShareFailure(if (hidden) R.string.login_required else EngineError.from(answer.err).messageRes).at(url)
        }
        // A playlist of one: read it like any other video.
        return items.singleOrNull()?.takeIf { it.listed && it.url != url }?.let { list(context, it.url, site) } ?: items
    }

    /** Ends yt-dlp once the [list] is full: a channel holds several lists, each with an end of its own. */
    private fun YoutubeDL.read(request: YoutubeDLRequest, list: Playlist): YoutubeDLResponse {
        val process = UUID.randomUUID().toString()
        return try {
            execute(request, process) { _, _, line ->
                list.add(line)
                if (list.full) destroyProcessById(process)
            }
        } catch (e: YoutubeDL.CanceledException) {
            YoutubeDLResponse(emptyList(), 0, 0, "", "")
        }
    }
}
