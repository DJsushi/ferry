package dev.gaens.ferry.delivery

import android.content.Context
import java.io.File
import java.io.IOException

/** Files handed to another app: kept in the cache for a day, so that app can finish reading them. */
object SentFiles {
    private const val MAX_AGE_MS = 24 * 3_600_000L

    fun dir(context: Context) = File(context.cacheDir, "sent")

    /** Moves [file] into [dir] under the name [name] picks, given which names are taken. */
    @Synchronized // two jobs with one title must not pick the same name
    fun add(dir: File, file: File, now: Long = System.currentTimeMillis(), name: (taken: (String) -> Boolean) -> String): File {
        dir.mkdirs()
        val target = File(dir, name { File(dir, it).exists() })
        if (!file.renameTo(target)) throw IOException("cannot move to $target")
        target.setLastModified(now) // yt-dlp may leave the source's own date
        return target
    }

    fun deleteOld(dir: File, now: Long = System.currentTimeMillis()) {
        dir.listFiles()?.filter { now - it.lastModified() > MAX_AGE_MS }?.forEach { it.delete() }
    }
}
