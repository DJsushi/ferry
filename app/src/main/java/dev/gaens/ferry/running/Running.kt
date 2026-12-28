package dev.gaens.ferry.running

import android.content.Context
import dev.gaens.ferry.R
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.share.ShareAction
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ItemState { WAITING, FETCHING, DONE, FAILED, CANCELLED }

/** One item of a running share. [id] is `MediaItem.id`. While it is fetched, a null [percent] means there is nothing to count. */
data class RunningItem(
    val id: String, val title: String, val thumbnail: String? = null, val size: Long? = null, val state: ItemState = ItemState.WAITING, val percent: Int? = null,
) {
    /** Can still be cancelled. */
    val open get() = state == ItemState.WAITING || state == ItemState.FETCHING
}

/** A share while its job runs. */
data class RunningShare(
    val id: UUID,
    val action: ShareAction,
    val site: String,
    /** The site as long as nothing else is known. Null where several items have no title in common. */
    val title: String?,
    val thumbnail: String? = null,
    /** What was picked, in its order. Empty while the link is read. */
    val items: List<RunningItem> = emptyList(),
    /** Over all items. */
    val percent: Int? = null,
    /** The user cancelled the last item that was not done, which ends the share. */
    val over: Boolean = false,
    /** The connection is gone, and the job waits for it. */
    val waiting: Boolean = false,
    /** Another try of failed downloads, which shows in their rows. */
    val retry: Boolean = false,
) {
    /** `Download.job` */
    val job get() = id.hashCode()

    /** What the user did not cancel. */
    val left get() = items.filter { it.state != ItemState.CANCELLED }

    /** Which of the items [left] is being fetched, from 1. */
    val number get() = (left.count { !it.open } + 1).coerceAtMost(left.size)

    /** Only when all are known: the total of some would mislead. */
    val size get() = left.map { it.size }.takeIf { it.isNotEmpty() && null !in it }?.sumOf { it!! }

    /** What its page shows: a save's [files] where there are any, and else the items. One the user removed is gone, and two that are the same song are one. */
    fun rows(files: List<Download>): List<Pair<RunningItem, Download?>> = left.map { item -> item to files.find { action == ShareAction.SAVE && item.id in it.ids } }
        .filter { (item, file) -> file != null || action == ShareAction.SEND || item.state != ItemState.DONE }
        .distinctBy { (item, file) -> file?.key ?: item.id }

    /** Another try of these failed [downloads], before its job knows more. */
    fun retrying(downloads: List<Download>) = copy(
        title = if (downloads.size == 1) downloads[0].title else downloads[0].post, thumbnail = downloads[0].thumbnail,
        items = downloads.map { RunningItem(it.item, it.title, it.thumbnail) }, retry = true,
    )

    /** What a retry fetches for this failed [download]. */
    fun item(download: Download): RunningItem? = items.find { it.id in download.ids } ?: items.singleOrNull().takeIf { download.item == download.shared }

    fun name(context: Context) = title ?: left.singleOrNull()?.title ?: context.getString(R.string.items, left.size)
}

/** What Ferry downloads right now. Jobs and app run in one process, so this is gone together with the jobs. */
object Running {
    private val all = MutableStateFlow(emptyList<RunningShare>())
    /** The one started last goes first. */
    val shares: StateFlow<List<RunningShare>> = all.asStateFlow()

    fun find(id: UUID) = all.value.find { it.id == id }

    /** Does nothing when the [share] is there already. */
    fun start(share: RunningShare) = all.update { shares -> if (shares.any { it.id == share.id }) shares else listOf(share) + shares }

    /** Does nothing after the [end]. */
    fun update(id: UUID, change: (RunningShare) -> RunningShare) = all.update { shares -> shares.map { if (it.id == id) change(it) else it } }

    fun update(id: UUID, item: Int, change: (RunningItem) -> RunningItem) =
        update(id) { share -> share.copy(items = share.items.mapIndexed { i, it -> if (i == item) change(it) else it }) }

    /** The job goes on without the [item], or ends if nothing else is left to do. Does nothing to an item that is done. */
    fun cancel(id: UUID, item: String) = update(id) { share ->
        if (share.items.none { it.id == item && it.open }) return@update share
        val items = share.items.map { if (it.id == item) it.copy(state = ItemState.CANCELLED) else it }
        share.copy(items = items, over = items.none { it.open })
    }

    fun end(id: UUID) = all.update { shares -> shares.filter { it.id != id } }
}
