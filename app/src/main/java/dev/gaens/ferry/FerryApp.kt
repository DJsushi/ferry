package dev.gaens.ferry

import android.app.Application
import dev.gaens.ferry.engine.UpdateWorker
import dev.gaens.ferry.recent.RecentDownloads
import java.io.File
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking

class FerryApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UpdateWorker.schedule(this)
        thread {
            File(cacheDir, "sent").deleteRecursively() // where version 0.0.1 kept sent files
            runBlocking { RecentDownloads.of(this@FerryApp).clean() }
        }
    }
}
