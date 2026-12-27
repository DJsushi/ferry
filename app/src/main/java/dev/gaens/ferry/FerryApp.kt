package dev.gaens.ferry

import android.app.Application
import dev.gaens.ferry.engine.PrepareWorker
import dev.gaens.ferry.engine.UpdateWorker
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.resolve.Readings
import java.io.File
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class FerryApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UpdateWorker.schedule(this)
        thread {
            File(cacheDir, "sent").deleteRecursively() // where version 0.0.1 kept sent files
            runBlocking {
                val recent = RecentDownloads.of(this@FerryApp)
                recent.clean()
                Readings.of(this@FerryApp).deleteOld()
                ReadLinks.of(this@FerryApp).deleteOlderThan(System.currentTimeMillis() - recent.limits.first().days * 24 * 3_600_000L)
                PrepareWorker.startIfNeeded(this@FerryApp)
            }
        }
    }
}
