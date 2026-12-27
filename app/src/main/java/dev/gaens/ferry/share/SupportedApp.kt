package dev.gaens.ferry.share

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import dev.gaens.ferry.R

/** The apps whose links Ferry reads, as the help screen lists them, each with its [hosts] and their subdomains. The README names them too. */
enum class SupportedApp(val label: String, @param:DrawableRes val icon: Int, @param:StringRes val works: Int, vararg val hosts: String) {
    YOUTUBE("YouTube", R.drawable.site_youtube, R.string.works_youtube, "youtube.com", "youtu.be"),
    YOUTUBE_MUSIC("YouTube Music", R.drawable.site_youtubemusic, R.string.works_youtube_music, "music.youtube.com"),
    INSTAGRAM("Instagram", R.drawable.site_instagram, R.string.works_instagram, "instagram.com", "instagr.am"),
    X("X", R.drawable.site_x, R.string.works_x, "x.com", "twitter.com"),
    REDDIT("Reddit", R.drawable.site_reddit, R.string.works_reddit, "reddit.com", "redd.it"),
    TIKTOK("TikTok", R.drawable.site_tiktok, R.string.works_tiktok, "tiktok.com"),
    FACEBOOK("Facebook", R.drawable.site_facebook, R.string.works_facebook, "facebook.com", "fb.watch"),
    SOUNDCLOUD("SoundCloud", R.drawable.site_soundcloud, R.string.works_soundcloud, "soundcloud.com"),
    SPOTIFY("Spotify", R.drawable.site_spotify, R.string.works_spotify, "spotify.com");

    companion object {
        /** The app with the longest matching host, as YouTube Music lies below youtube.com. */
        fun of(site: String): SupportedApp? =
            entries.flatMap { app -> app.hosts.map { it to app } }.filter { (host) -> site == host || site.endsWith(".$host") }.maxByOrNull { it.first.length }?.second
    }
}
