package dev.gaens.ferry.resolve

import android.content.Context
import android.util.Log
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoInfo
import dev.gaens.ferry.R
import dev.gaens.ferry.engine.Engine
import dev.gaens.ferry.engine.fastYouTube
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.resolve.reddit.Reddit
import dev.gaens.ferry.resolve.reddit.RedditWebView
import dev.gaens.ferry.resolve.spotify.Match
import dev.gaens.ferry.resolve.spotify.SpotifyTrack
import dev.gaens.ferry.resolve.spotify.YtMusicSong
import dev.gaens.ferry.resolve.spotify.YtMusic
import dev.gaens.ferry.share.SharedLink
import java.io.IOException
import java.io.Serializable
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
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
) : Serializable

/** Turns a shared link into items; the seam that lets tests give the sheet a fake. */
fun interface LinkResolver {
    suspend fun resolve(link: SharedLink): List<MediaItem>
}

/** A share that cannot go on, with the message the user sees. */
class ShareFailure(val messageRes: Int, cause: Throwable? = null) : Exception(cause)

/**
 * Turns a shared link into items. A list from the start, so albums and playlists later add a
 * resolver, not a new flow; v1 always returns one item.
 */
object Resolver {
    /**
     * The same item under an address that stays the same from share to share: no tracking parameters,
     * and a Reddit post instead of the share link that Reddit makes anew each time.
     */
    suspend fun canonical(link: SharedLink): SharedLink = withContext(Dispatchers.IO) {
        val post = when (val reddit = Reddit.classify(link.url)) {
            is Reddit.Link.Post -> reddit
            is Reddit.Link.Share -> runCatching { Reddit.resolveShare(reddit) }.getOrNull()
            else -> null
        }
        if (post != null) link.copy(url = Reddit.postUrl(post)) else link.withoutTracking()
    }

    suspend fun resolve(context: Context, link: SharedLink): List<MediaItem> = withContext(Dispatchers.IO) {
        when (val kind = link.kind) {
            is SharedLink.Kind.SpotifyTrack -> listOf(spotify(context, link, kind.id))
            SharedLink.Kind.SpotifyCollection -> throw ShareFailure(R.string.collections_not_supported)
            SharedLink.Kind.Other -> {
                val reddit = Reddit.classify(link.url)
                listOf(if (reddit != null) reddit(context, link, reddit) else item(context, link.url, link.site))
            }
        }
    }

    private suspend fun spotify(context: Context, link: SharedLink, id: String): MediaItem {
        val track = try {
            SpotifyTrack.fetch(id)
        } catch (e: IOException) {
            throw ShareFailure(R.string.spotify_unreadable, e)
        }
        val songs = try {
            YtMusic.search(Match.query(track))
        } catch (e: UnknownHostException) {
            throw ShareFailure(R.string.no_network, e)
        }
        val song = Match.best(track, songs)
            ?: throw ShareFailure(R.string.no_matching_song)
        val item = item(context, "https://music.youtube.com/watch?v=${song.videoId}", link.site)
        // Not the song's own id: the file gets the track's tags.
        return item.copy(spotify = track, match = song, id = "spotify $id")
    }

    private suspend fun reddit(context: Context, link: SharedLink, reddit: Reddit.Link): MediaItem {
        val video = when (reddit) {
            is Reddit.Link.Video -> Reddit.Video(reddit.id, null, null)
            is Reddit.Link.Post -> embed(reddit)
            is Reddit.Link.Share -> runCatching { Reddit.resolveShare(reddit) }.getOrNull()?.let { embed(it) }
        } ?: RedditWebView.video(context, link.url) ?: throw ShareFailure(R.string.link_not_supported)
        val item = item(context, Reddit.manifestUrl(video.videoId), link.site)
        return item.copy(info = item.info.copy(title = video.title ?: item.info.title, thumbnail = video.thumbnail ?: item.info.thumbnail), cover = video.thumbnail)
    }

    /** Null on any failure of the embed route, so the WebView gets its turn. */
    private fun embed(post: Reddit.Link.Post): Reddit.Video? = runCatching { Reddit.fetchEmbed(post) }
        .onFailure { Log.w("FerryShare", "embed page failed", it) }.getOrNull()

    private suspend fun item(context: Context, url: String, site: String): MediaItem {
        val info = fastYouTube(url) { options ->
            Engine.run(context) { it.getInfo(YoutubeDLRequest(url).addOption("--no-playlist").addCommands(options)) }
        }
        return MediaItem(url, MediaInfo.from(info, site), id = itemId(url, info))
    }

    /** The generic extractor takes the id from the URL's end, which is the same for every Reddit video. */
    internal fun itemId(url: String, info: VideoInfo) =
        if (info.extractor == null || info.extractor == "generic" || info.id == null) url else "${info.extractor} ${info.id}"
}
