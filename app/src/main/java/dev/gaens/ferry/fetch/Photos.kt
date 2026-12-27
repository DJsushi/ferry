package dev.gaens.ferry.fetch

import android.webkit.MimeTypeMap
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Fetches a photo as it is; yt-dlp only takes video and audio. */
object Photos {
    /** The server does not give out the photo at this address, or no longer. */
    class Refused(code: Int) : IOException("photo answered $code")

    /** Blocking. The file is named "media" with the extension for what the server sends. */
    fun fetch(url: String, dir: File, agent: String? = null): File {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 10_000; readTimeout = 10_000 }
        if (agent != null) conn.setRequestProperty("User-Agent", agent)
        try {
            if (conn.responseCode in 400..499) throw Refused(conn.responseCode)
            if (conn.responseCode != 200) throw IOException("photo answered ${conn.responseCode}")
            val type = conn.contentType.orEmpty().substringBefore(';').trim()
            if (!type.startsWith("image/")) throw IOException("photo is $type")
            val file = File(dir, "media." + (MimeTypeMap.getSingleton().getExtensionFromMimeType(type) ?: type.substringAfter('/')))
            conn.inputStream.use { from -> file.outputStream().use { from.copyTo(it) } }
            val length = conn.contentLengthLong
            if (length >= 0 && file.length() != length) throw IOException("photo ended after ${file.length()} of $length bytes")
            return file
        } finally {
            conn.disconnect()
        }
    }
}
