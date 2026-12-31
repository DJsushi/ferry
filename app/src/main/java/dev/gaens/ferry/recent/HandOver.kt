package dev.gaens.ferry.recent

import android.app.Activity
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import dev.gaens.ferry.R
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.delivery.commonMimeType
import dev.gaens.ferry.delivery.viewFile
import kotlinx.coroutines.launch

/** Opens the share menu with those of the [downloads] that are still there. */
fun ComponentActivity.send(downloads: List<Download>) {
    val recent = RecentDownloads.of(this)
    lifecycleScope.launch {
        val now = System.currentTimeMillis()
        // The first counts as used last, so that the list keeps their order.
        val files = downloads.mapIndexedNotNull { i, it -> recent.reuse(it.item, it.choice, it.action, null, now - i) }.distinct()
        val gone = downloads.size - files.size
        if (gone > 0) { // since the list was read
            recent.clean()
            tellGone(gone)
        }
        if (files.isNotEmpty()) {
            startActivity(SentFiles.shareMenu(this@send, files.map { it.uri(this@send) }, commonMimeType(files.map { it.mimeType })))
        }
    }
}

/** Opens the file in the app that the user has for it. */
fun Activity.openElsewhere(download: Download) = try {
    startActivity(viewFile(download.uri(this), download.mimeType))
} catch (e: ActivityNotFoundException) {
    Toast.makeText(this, R.string.no_app_opens, Toast.LENGTH_SHORT).show()
}

fun Activity.tellGone(files: Int) = Toast.makeText(this, resources.getQuantityString(R.plurals.files_gone, files, files), Toast.LENGTH_LONG).show()
