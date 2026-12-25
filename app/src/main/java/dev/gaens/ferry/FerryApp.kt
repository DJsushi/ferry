package dev.gaens.ferry

import android.app.Application
import dev.gaens.ferry.engine.UpdateWorker

class FerryApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UpdateWorker.schedule(this)
    }
}
