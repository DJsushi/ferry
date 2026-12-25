package dev.gaens.ferry.delivery

import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import androidx.core.content.contentValuesOf
import dev.gaens.ferry.media.MediaType
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Copies finished files into the device's shared media: `Music/Ferry`, `Movies/Ferry` and `Pictures/Ferry`. */
object MediaLibrary {
    /** Within the shared storage, e.g. "Movies/Ferry". */
    fun folder(type: MediaType) = when (type) {
        MediaType.AUDIO -> Environment.DIRECTORY_MUSIC
        MediaType.VIDEO -> Environment.DIRECTORY_MOVIES
        MediaType.PHOTO -> Environment.DIRECTORY_PICTURES
    } + "/Ferry"

    /**
     * The saved file's content URI; null when an old Android could not index it, though it is saved.
     * [name] picks the file name, given which names are taken.
     */
    suspend fun save(context: Context, file: File, type: MediaType, name: (taken: (String) -> Boolean) -> String): Uri? =
        withContext(Dispatchers.IO) {
            @Suppress("DEPRECATION") // the replacement cannot reach shared folders
            val dir = Environment.getExternalStoragePublicDirectory(folder(type))
            // From Android 10 on this may miss other apps' files; MediaStore then adds its own number.
            val free = name { File(dir, it).exists() }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) insert(context, file, type, folder(type), free)
            else copy(context, file, File(dir, free))
        }

    /** False once the user deleted it, also while it is still in the gallery's bin. */
    fun exists(context: Context, uri: Uri): Boolean = runCatching {
        val column = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) MediaStore.MediaColumns.IS_TRASHED else null
        context.contentResolver.query(uri, arrayOf(column ?: MediaStore.MediaColumns._ID), null, null, null)
            ?.use { it.moveToFirst() && (column == null || it.getInt(0) == 0) } ?: false
    }.getOrDefault(false)

    /** Only for a file that Ferry has just saved. */
    fun delete(context: Context, uri: Uri) {
        runCatching { context.contentResolver.delete(uri, null, null) }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private suspend fun insert(context: Context, file: File, type: MediaType, folder: String, name: String): Uri {
        val volume = MediaStore.VOLUME_EXTERNAL_PRIMARY
        val collection = when (type) {
            MediaType.AUDIO -> MediaStore.Audio.Media.getContentUri(volume)
            MediaType.VIDEO -> MediaStore.Video.Media.getContentUri(volume)
            MediaType.PHOTO -> MediaStore.Images.Media.getContentUri(volume)
        }
        val resolver = context.contentResolver
        // No MIME type: MediaStore reads it from the name, and a differing one would add a second extension.
        val uri = resolver.insert(collection, contentValuesOf(
            MediaStore.MediaColumns.DISPLAY_NAME to name,
            MediaStore.MediaColumns.RELATIVE_PATH to folder,
            MediaStore.MediaColumns.IS_PENDING to 1,
        )) ?: throw IOException("MediaStore refused $name")
        try {
            (resolver.openOutputStream(uri) ?: throw IOException("cannot write $uri")).use { out -> file.inputStream().use { it.copyTo(out) } }
            currentCoroutineContext().ensureActive() // cancelled while copying: leave nothing behind
            resolver.update(uri, contentValuesOf(MediaStore.MediaColumns.IS_PENDING to 0), null, null)
        } catch (e: Throwable) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    private suspend fun copy(context: Context, file: File, target: File): Uri? {
        target.parentFile?.mkdirs()
        try {
            file.copyTo(target)
            currentCoroutineContext().ensureActive()
        } catch (e: Throwable) {
            if (e !is FileAlreadyExistsException) target.delete()
            throw e
        }
        return suspendCancellableCoroutine { cont ->
            MediaScannerConnection.scanFile(context, arrayOf(target.path), null) { _, uri -> cont.resume(uri) }
        }
    }
}

/** Opens a file in the app the user has for it. */
fun viewFile(uri: Uri, mimeType: String): Intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mimeType)
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

/** In bytes; null when the file is gone. */
fun fileSize(context: Context, uri: Uri): Long? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else null }
}.getOrNull()?.takeIf { it > 0 }

/** The MIME type for a file's extension; a general one for types this Android does not know. */
fun mimeType(file: File, type: MediaType): String =
    MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase())
        ?: when (type) { MediaType.AUDIO -> "audio/*"; MediaType.VIDEO -> "video/*"; MediaType.PHOTO -> "image/*" }

/** One type for files shared together, so that the share menu shows the apps that take all of them. */
fun commonMimeType(types: List<String>): String =
    types.distinct().singleOrNull() ?: types.map { it.substringBefore('/') }.distinct().singleOrNull()?.let { "$it/*" } ?: "*/*"
