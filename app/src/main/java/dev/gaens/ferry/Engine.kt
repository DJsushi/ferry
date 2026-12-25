package dev.gaens.ferry

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** yt-dlp + ffmpeg, initialised once, off the main thread, on first use. */
object Engine {
    private val lock = Mutex()
    @Volatile private var ready = false

    /** The first call unpacks the bundled Python and ffmpeg, which takes a few seconds. */
    suspend fun ready(context: Context): YoutubeDL = withContext(Dispatchers.IO) {
        if (!ready) lock.withLock {
            if (!ready) {
                YoutubeDL.init(context.applicationContext)
                FFmpeg.init(context.applicationContext)
                ready = true
            }
        }
        YoutubeDL
    }

    /** One `--dump-json` call; it drives the preview, the offered qualities and the notice. */
    suspend fun info(context: Context, link: SharedLink): MediaInfo {
        val dl = ready(context)
        return withContext(Dispatchers.IO) {
            MediaInfo.from(dl.getInfo(YoutubeDLRequest(link.url).addOption("--no-playlist")), link.site)
        }
    }

    /** Asks yt-dlp itself: the library only records a version after an update. */
    suspend fun version(context: Context): String {
        val dl = ready(context)
        return withContext(Dispatchers.IO) {
            dl.execute(YoutubeDLRequest(emptyList<String>()).addOption("--version")).out.trim()
        }
    }
}
