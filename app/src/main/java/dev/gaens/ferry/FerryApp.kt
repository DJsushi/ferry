package dev.gaens.ferry

import android.app.Application
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.engine.UpdateWorker
import kotlin.concurrent.thread

class FerryApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UpdateWorker.schedule(this)
        thread { SentFiles.deleteOld(SentFiles.dir(this)) }
    }
}
