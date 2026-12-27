package dev.gaens.ferry.engine

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import dev.gaens.ferry.R
import dev.gaens.ferry.resolve.ShareFailure
import java.io.File
import java.io.IOException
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
    /**
     * Only the readers of the sites in `SharedLink`, because loading those of all sites takes longer than the link. The generic
     * one follows short links and reads Reddit's videos.
     */
    val READERS = listOf("--ies", """youtube.*,instagram.*,twitter.*,tiktok.*,vm\.tiktok,facebook.*,soundcloud.*,generic""")

    private const val SLOTS = 8
    private val lock = Mutex()
    private val updating = Mutex()
    /** Each yt-dlp run holds one slot, [alone] takes all of them: the file a run reads from must not change. */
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
        try {
            // shortcut: the library sets no timeout on the version check, so shares wait while it hangs; own updater if that shows up
            alone { dl.updateYoutubeDL(context.applicationContext) } == YoutubeDL.UpdateStatus.DONE
        } catch (e: YoutubeDLException) {
            throw ShareFailure(R.string.update_failed, e)
        }
    }

    /** Runs [block] while no yt-dlp does. */
    private suspend fun <T> alone(block: () -> T): T {
        var held = 0
        try {
            repeat(SLOTS) { slots.acquire(); held++ }
            return runInterruptible(Dispatchers.IO) { block() }
        } finally {
            repeat(held) { slots.release() }
        }
    }

    suspend fun isPrepared(context: Context): Boolean {
        ready(context)
        return withContext(Dispatchers.IO) { file(context).isPrepared() }
    }

    /**
     * Compiles yt-dlp, so that no run has to do it again; false when that was done before. A failure
     * throws a [ShareFailure], and the engine works on as it was.
     */
    suspend fun prepare(context: Context): Boolean = updating.withLock {
        ready(context)
        try {
            withContext(Dispatchers.IO) { file(context).prepare({ from, to -> compile(context, from, to) }, ::alone) }
        } catch (e: IOException) {
            throw ShareFailure(R.string.update_failed, e)
        }
    }

    private fun home(context: Context) = File(context.noBackupFilesDir, YoutubeDL.baseName)
    private fun python(context: Context) = File(home(context), "packages/python")
    private fun file(context: Context) = EngineFile(File(home(context), "${YoutubeDL.ytdlpDirName}/${YoutubeDL.ytdlpBin}"), python(context))

    /** Runs Ferry's own script with the library's Python, in the environment the library sets for it. */
    private suspend fun compile(context: Context, from: File, to: File) {
        val script = context.resources.openRawResource(R.raw.prepare_engine).bufferedReader().use { it.readText() }
        val python = python(context).path
        val process = ProcessBuilder("${context.applicationInfo.nativeLibraryDir}/libpython.so", "-c", script, from.path, to.path).redirectErrorStream(true).apply {
            environment() += mapOf("LD_LIBRARY_PATH" to "$python/usr/lib", "PYTHONHOME" to "$python/usr", "HOME" to "$python/usr", "TMPDIR" to context.cacheDir.path)
        }.start()
        try {
            // Not the output first: a cancel cannot interrupt reading it.
            if (runInterruptible { process.waitFor() } != 0) throw IOException("preparing the engine failed: ${process.inputStream.bufferedReader().readText()}")
        } finally {
            process.destroy()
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
