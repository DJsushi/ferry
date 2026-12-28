package dev.gaens.ferry.share

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import dev.gaens.ferry.R

/** The apps whose links Ferry reads, as the help screen lists them, each with the [color] of its brand and its [hosts] and their subdomains. The README names them too. */
enum class SupportedApp(val label: String, @param:DrawableRes val icon: Int, @param:StringRes val works: Int, val color: Color, vararg val hosts: String) {
    YOUTUBE("YouTube", R.drawable.site_youtube, R.string.works_youtube, Color(0xFFFF0000), "youtube.com", "youtu.be"),
    YOUTUBE_MUSIC("YouTube Music", R.drawable.site_youtubemusic, R.string.works_youtube_music, Color(0xFFFF0000), "music.youtube.com"),
    INSTAGRAM("Instagram", R.drawable.site_instagram, R.string.works_instagram, Color(0xFFFF0069), "instagram.com", "instagr.am"),
    X("X", R.drawable.site_x, R.string.works_x, Color(0xFF000000), "x.com", "twitter.com"),
    REDDIT("Reddit", R.drawable.site_reddit, R.string.works_reddit, Color(0xFFFF4500), "reddit.com", "redd.it"),
    TIKTOK("TikTok", R.drawable.site_tiktok, R.string.works_tiktok, Color(0xFF000000), "tiktok.com"),
    FACEBOOK("Facebook", R.drawable.site_facebook, R.string.works_facebook, Color(0xFF0866FF), "facebook.com", "fb.watch"),
    SOUNDCLOUD("SoundCloud", R.drawable.site_soundcloud, R.string.works_soundcloud, Color(0xFFFF5500), "soundcloud.com"),
    SPOTIFY("Spotify", R.drawable.site_spotify, R.string.works_spotify, Color(0xFF1DB954), "spotify.com");

    /** Whether the logo is a disc itself, with holes in it. */
    val disc get() = this == YOUTUBE_MUSIC || this == REDDIT || this == FACEBOOK || this == SPOTIFY

    companion object {
        /** The app with the longest matching host, as YouTube Music lies below youtube.com. */
        fun of(site: String): SupportedApp? =
            entries.flatMap { app -> app.hosts.map { it to app } }.filter { (host) -> site == host || site.endsWith(".$host") }.maxByOrNull { it.first.length }?.second
    }
}
