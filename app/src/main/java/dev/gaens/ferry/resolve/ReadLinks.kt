package dev.gaens.ferry.resolve

import android.content.Context
import java.io.File
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.security.MessageDigest

/** What reading each link found, so that the next share of it need not wait. Losing it only costs time. */
class ReadLinks(private val dir: File) {
    /** Null too when another version of Ferry wrote it. */
    fun get(url: String): List<MediaItem>? = runCatching { file(url).inputStream().buffered().let(::ObjectInputStream).use { (it.readObject() as Array<*>).map { item -> item as MediaItem } } }.getOrNull()

    fun put(url: String, items: List<MediaItem>) {
        runCatching {
            dir.mkdirs()
            // Two may write at once: the reading that has just ended, and a download that begins with what is on screen.
            val new = File.createTempFile("new", null, dir)
            ObjectOutputStream(new.outputStream().buffered()).use { it.writeObject(items.toTypedArray()) }
            new.renameTo(file(url))
        }
    }

    fun deleteOlderThan(time: Long) {
        dir.listFiles().orEmpty().filter { it.lastModified() < time }.forEach { it.delete() }
    }

    private fun file(url: String) =
        File(dir, MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) })

    companion object {
        fun of(context: Context) = ReadLinks(File(context.cacheDir, "links"))
    }
}
