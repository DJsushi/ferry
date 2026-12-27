package dev.gaens.ferry.resolve

import android.content.Context
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import java.io.File
import java.security.MessageDigest

/** All that yt-dlp told about each item it read, so that a download soon after need not read it again. Losing it only costs time. */
class Readings(private val dir: File, private val now: () -> Long = System::currentTimeMillis) {
    /** The video numbered [index] behind [url]; null when it was read more than an hour ago, because its addresses expire. */
    fun get(url: String, index: Int): ObjectNode? = file(url, index).takeIf { it.isFresh() }?.let { runCatching { JSON.readTree(it) as ObjectNode }.getOrNull() }

    /** [out] is what yt-dlp printed. */
    fun put(url: String, out: String) {
        runCatching {
            dir.mkdirs()
            for (line in out.lineSequence()) {
                if (!line.startsWith("{")) continue
                val json = JSON.readTree(line)
                if (json["_type"]?.asText().orEmpty().startsWith("url")) continue // only listed, without formats
                file(url, json["playlist_index"]?.asInt(1) ?: 1).apply { writeText(line); setLastModified(now()) }
            }
        }
    }

    fun deleteOld() = dir.listFiles().orEmpty().filterNot { it.isFresh() }.forEach { it.delete() }

    private fun File.isFresh() = lastModified() > now() - HOUR

    private fun file(url: String, index: Int) =
        File(dir, MessageDigest.getInstance("SHA-256").digest("$index $url".toByteArray()).joinToString("") { "%02x".format(it) })

    companion object {
        private const val HOUR = 3_600_000L
        private val JSON = ObjectMapper()

        fun of(context: Context) = Readings(File(context.cacheDir, "readings"))
    }
}
