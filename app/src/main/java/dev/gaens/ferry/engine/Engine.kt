package dev.gaens.ferry.engine

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import dev.gaens.ferry.R
import dev.gaens.ferry.resolve.ShareFailure
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** yt-dlp + ffmpeg, initialised once, off the main thread, on first use. */
object Engine {
    private const val SLOTS = 8
    private val lock = Mutex()
    private val updating = Mutex()
    /** Each yt-dlp run holds one slot, an update all of them: it replaces the file a run reads from. */
    private val slots = Semaphore(SLOTS)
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

    /**
     * Runs one yt-dlp call off the main thread. Cancelling the coroutine kills the process; a
     * failure comes out as a [ShareFailure] with the message for its error kind.
     */
    suspend fun <T> run(context: Context, call: (YoutubeDL) -> T): T {
        val dl = ready(context)
        return try {
            slots.withPermit { runInterruptible(Dispatchers.IO) { call(dl) } }
        } catch (e: YoutubeDLException) {
            throw ShareFailure(EngineError.from(e.message.orEmpty()).messageRes, e)
        }
    }

    /**
     * Installs yt-dlp's newest stable release; false when it is already there. A failure throws a
     * [ShareFailure] and keeps the current version.
     */
    suspend fun update(context: Context): Boolean = updating.withLock {
        val dl = ready(context)
        var held = 0
        try {
            repeat(SLOTS) { slots.acquire(); held++ }
            // shortcut: the library sets no timeout on the version check, so shares wait while it hangs; own updater if that shows up
            runInterruptible(Dispatchers.IO) { dl.updateYoutubeDL(context.applicationContext) } == YoutubeDL.UpdateStatus.DONE
        } catch (e: YoutubeDLException) {
            throw ShareFailure(R.string.update_failed, e)
        } finally {
            repeat(held) { slots.release() }
        }
    }

    /** yt-dlp's newest stable version; null when GitHub does not tell. */
    suspend fun newest(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("https://github.com/yt-dlp/yt-dlp/releases/latest").openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = false
                connectTimeout = 5_000
                readTimeout = 5_000
            }
            try { versionIn(conn.getHeaderField("Location")) } finally { conn.disconnect() }
        }.getOrNull()
    }

    internal fun versionIn(releaseUrl: String?): String? = releaseUrl?.substringAfter("/releases/tag/", "")?.ifEmpty { null }

    /** yt-dlp's versions are dates with leading zeros, so they sort as text. */
    fun isNewer(version: String, than: String) = version > than

    /** Asks yt-dlp itself: the library only records a version after an update. */
    suspend fun version(context: Context): String =
        run(context) { it.execute(YoutubeDLRequest(emptyList<String>()).addOption("--version")).out.trim() }
}
