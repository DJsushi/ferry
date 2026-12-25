package dev.gaens.ferry.delivery

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

/** Ferry's own copies of files handed to another app. `RecentDownloads` decides how long they stay. */
object SentFiles {
    fun uri(context: Context, file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.sent", file)

    /** Opens the Android share menu with the file at [uri], one of Ferry's own or a saved one. */
    fun shareMenu(context: Context, uri: Uri, mimeType: String): Intent {
        val send = Intent(Intent.ACTION_SEND).setType(mimeType).putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, null)
    }

    /** Not the cache, which Android may clear, and not a folder that goes into backups. */
    fun dir(context: Context) = File(context.noBackupFilesDir, "sent")

    /** Moves [file] into [dir] under the name [name] picks, given which names are taken. */
    @Synchronized // two jobs with one title must not pick the same name
    fun add(dir: File, file: File, now: Long = System.currentTimeMillis(), name: (taken: (String) -> Boolean) -> String): File {
        dir.mkdirs()
        val target = File(dir, name { File(dir, it).exists() })
        if (!file.renameTo(target)) throw IOException("cannot move to $target")
        target.setLastModified(now) // yt-dlp may leave the source's own date
        return target
    }
}
