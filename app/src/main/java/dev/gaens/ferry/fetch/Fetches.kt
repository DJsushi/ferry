package dev.gaens.ferry.fetch

import android.content.Context
import android.net.Uri
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Accounts
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.Reason
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.recent.action
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.resolve.Resolver
import dev.gaens.ferry.running.Running
import dev.gaens.ferry.running.RunningItem
import dev.gaens.ferry.running.RunningShare
import dev.gaens.ferry.share.SharedLink
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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
    return RunningShare(id, request.action, site, request.target?.title ?: site, request.target?.thumbnail, items, retry = request.retryOf != null)
}

/** Starts and follows fetch jobs, each known by its share's id. */
object Fetches {
    /** Sends whose sheet is on screen. Any other send tells its end in a notification. */
    val onScreen: MutableSet<UUID> = ConcurrentHashMap.newKeySet()
    /** Whether the list is on screen, where a retry shows its end. */
    @Volatile var listOnScreen = false
    /** So that [endLostRetries] sees no retry that is only half begun. */
    private val retrying = Mutex()

    fun start(context: Context, id: UUID, request: FetchRequest) = start(context, running(id, request), request)

    private fun start(context: Context, share: RunningShare, request: FetchRequest) {
        val id = share.id
        Running.start(share) // at once, the job may begin later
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

    /** Tries the failed or missing downloads with these [keys] again, all of one share and link. With [page] the user agreed to use the account. */
    suspend fun retry(context: Context, keys: List<String>, page: Boolean = false) = withContext(NonCancellable) {
        retrying.withLock {
            val id = UUID.randomUUID()
            val tried = RecentDownloads.of(context).retry(keys, id)
            val first = tried.firstOrNull() ?: return@withLock
            Notifications.cancelResult(context, first.job)
            val picks = tried.filter { it.item != it.shared }.map { it.item.hashCode() }
            val request = FetchRequest(tried.action(), first.asked ?: first.choice, first.shared!!, picks = picks, page = page, retryOf = first.job)
            start(context, running(id, request).retrying(tried), request)
        }
    }

    /** Leaves these [downloads] out of their retry, which goes on with the others. */
    suspend fun cancelRetry(context: Context, downloads: List<Download>) = withContext(NonCancellable) {
        val recent = RecentDownloads.of(context)
        val id = downloads[0].retry ?: return@withContext
        for (it in downloads) Running.find(id)?.item(it)?.let { Running.cancel(id, it.id) }
        recent.endRetry(setOf(id), downloads.map { it.item })
        // Without anything done or left the job has nothing to tell either.
        if (recent.retried(id).isEmpty() && Running.find(id)?.left.isNullOrEmpty()) cancel(context, id)
    }

    /** Whether trying these [downloads] of one link again takes the account, or may take it, which needs a yes. */
    suspend fun needsAccount(context: Context, downloads: List<Download>): Boolean {
        val link = downloads[0].shared!!
        val site = Site.of(link) ?: return false
        val shared = SharedLink.parse(link) ?: return false
        if (downloads.any { it.failed?.reason in Reason.WITH_ACCOUNT }) return true
        val address = Resolver.canonical(shared)
        return withContext(Dispatchers.IO) {
            val read = ReadLinks.of(context).get(address.url).orEmpty()
            // Ferry forgets what it read after as many days as it deletes the files, and with it whether that took the account.
            if (read.isEmpty()) downloads.any { it.gone } && Accounts.of(context).signedIn(site) else read.any { it.account }
        }
    }

    /** Offers another try again where the job is gone without a word, as after a crash or when Android restored the list on another phone. */
    suspend fun endLostRetries(context: Context) = retrying.withLock {
        val recent = RecentDownloads.of(context)
        recent.endRetry(recent.retries().filter { id ->
            Running.find(id) == null && WorkManager.getInstance(context).getWorkInfoByIdFlow(id).first()?.state?.isFinished != false
        }.toSet())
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
