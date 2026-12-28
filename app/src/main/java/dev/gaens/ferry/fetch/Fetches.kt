package dev.gaens.ferry.fetch

import android.content.Context
import android.net.Uri
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dev.gaens.ferry.R
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.running.Running
import dev.gaens.ferry.running.RunningItem
import dev.gaens.ferry.running.RunningShare
import dev.gaens.ferry.share.SharedLink
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

sealed interface FetchState {
    /** A null [percent] means there is nothing to count: waiting, joining or converting. While [waiting] the connection is gone. */
    data class Running(val percent: Int?, val waiting: Boolean = false) : FetchState
    /** [failed] counts the picked items that are not among [uris], and [reasons] says why, as string resources. */
    data class Done(
        val title: String, val uris: List<Uri>, val mimeType: String, val failed: Int = 0, val reasons: List<Int> = emptyList(), val thumbnail: String? = null,
        val missing: List<String> = emptyList(),
    ) : FetchState
    /** With [loginNeeded] the link needs an account that the job could not use. */
    data class Failed(val messageRes: Int, val loginNeeded: Boolean = false) : FetchState
    data object Cancelled : FetchState
}

/** A share as it is known before its job reads anything. */
internal fun running(id: UUID, request: FetchRequest): RunningShare {
    val site = SharedLink.parse(request.link)?.site.orEmpty()
    val items = listOfNotNull(request.target).map { RunningItem(it.id, it.title, it.thumbnail, request.size) }
    return RunningShare(id, request.action, site, request.target?.title ?: site, request.target?.thumbnail, items)
}

/** Starts and follows fetch jobs, each known by its share's id. */
object Fetches {
    /** Sends whose sheet is on screen. Any other send tells its end in a notification. */
    val onScreen: MutableSet<UUID> = ConcurrentHashMap.newKeySet()

    fun start(context: Context, id: UUID, request: FetchRequest) {
        Running.start(running(id, request)) // at once, the job may begin later
        val work = OneTimeWorkRequestBuilder<FetchWorker>().setId(id).setInputData(request.toData()).build()
        WorkManager.getInstance(context).enqueue(work)
    }

    /** Starts a send and follows it. The job goes on when nobody follows any more; only [cancel] stops it. */
    fun send(context: Context, id: UUID, request: FetchRequest): Flow<FetchState> {
        start(context, id, request)
        return WorkManager.getInstance(context).getWorkInfoByIdFlow(id).filterNotNull().map { state(context, it) }
    }

    /** Does nothing to a finished job. */
    fun cancel(context: Context, id: UUID) {
        Running.end(id) // the job may never have begun
        WorkManager.getInstance(context).cancelWorkById(id)
    }

    private suspend fun state(context: Context, info: WorkInfo): FetchState = when (info.state) {
        WorkInfo.State.SUCCEEDED -> RecentDownloads.of(context).handedOver(info.id.hashCode()).let { files ->
            val out = info.outputData
            if (files.isEmpty()) FetchState.Failed(R.string.fetch_failed) // removed in the same moment
            else FetchState.Done(
                out.getString(FetchWorker.TITLE)!!, files.map { it.uri(context) }, out.getString(FetchWorker.MIME_TYPE)!!,
                out.getInt(FetchWorker.FAILED, 0), out.getIntArray(FetchWorker.REASONS)?.toList().orEmpty(), files[0].thumbnail,
                out.getNullableStringArray(FetchWorker.MISSING)?.filterNotNull().orEmpty(),
            )
        }
        WorkInfo.State.FAILED -> FetchState.Failed(
            info.outputData.getInt(FetchWorker.ERROR, R.string.fetch_failed), info.outputData.getBoolean(FetchWorker.LOGIN_NEEDED, false),
        )
        WorkInfo.State.CANCELLED -> FetchState.Cancelled
        else -> FetchState.Running(info.progress.getInt(FetchWorker.PERCENT, -1).takeIf { it >= 0 }, info.progress.getBoolean(FetchWorker.WAITING, false))
    }
}
