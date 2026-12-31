package dev.gaens.ferry.view

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Enough to zoom in, and small enough for the memory of any phone. */
private const val LONGEST = 4096

/** The photo at [uri], made smaller if it is larger than [LONGEST]. Null if this phone cannot read it. */
suspend fun readPhoto(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.setTargetSampleSize(sample(info.size.width, info.size.height))
        } else {
            // shortcut: ignores a rotation noted in the file, which sites take out; read it with ExifInterface if a photo ever lies on its side.
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            fun read() = context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, options) }
            read()
            options.inJustDecodeBounds = false
            options.inSampleSize = sample(options.outWidth, options.outHeight)
            read()
        }
    }.onFailure { Log.w("FerryPlayer", "cannot show the photo", it) }.getOrNull()
}

/** By which power of two to divide both sides. */
internal fun sample(width: Int, height: Int): Int {
    var sample = 1
    while (maxOf(width, height) / sample > LONGEST) sample *= 2
    return sample
}
