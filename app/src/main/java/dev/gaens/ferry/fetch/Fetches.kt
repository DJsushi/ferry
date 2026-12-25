package dev.gaens.ferry.fetch

import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dev.gaens.ferry.R
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

sealed interface FetchState {
    /** A null [percent] means there is nothing to count: waiting, joining or converting. */
    data class Running(val percent: Int?) : FetchState
    data class Done(val file: File, val mimeType: String) : FetchState
    data class Failed(val messageRes: Int) : FetchState
    data object Cancelled : FetchState
}

/** Starts and follows fetch jobs. */
object Fetches {
    fun start(context: Context, request: FetchRequest): UUID {
        val work = OneTimeWorkRequestBuilder<FetchWorker>().setInputData(request.toData()).build()
        WorkManager.getInstance(context).enqueue(work)
        return work.id
    }

    /** Runs the job for as long as the flow is collected; nobody waits for a send any more once it isn't. */
    fun send(context: Context, request: FetchRequest): Flow<FetchState> = flow {
        val manager = WorkManager.getInstance(context)
        val id = start(context, request)
        try {
            emitAll(manager.getWorkInfoByIdFlow(id).filterNotNull().map(::state))
        } finally {
            manager.cancelWorkById(id) // does nothing to a finished job
        }
    }

    private fun state(info: WorkInfo): FetchState = when (info.state) {
        WorkInfo.State.SUCCEEDED -> FetchState.Done(
            File(info.outputData.getString(FetchWorker.FILE)!!), info.outputData.getString(FetchWorker.MIME_TYPE)!!,
        )
        WorkInfo.State.FAILED -> FetchState.Failed(info.outputData.getInt(FetchWorker.ERROR, R.string.fetch_failed))
        WorkInfo.State.CANCELLED -> FetchState.Cancelled
        else -> FetchState.Running(info.progress.getInt(FetchWorker.PERCENT, -1).takeIf { it >= 0 })
    }
}
