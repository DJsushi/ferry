package dev.gaens.ferry.recent

import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.SupportedApp

private val ORDER = listOf(MediaType.VIDEO, MediaType.AUDIO, MediaType.PHOTO)

enum class Fate { SENT, SAVED, DELETED }

/** What the second line of a row says: the [choice] only if all files have the same, and the [count] only if the [fate] is that of some of them. The [site] is null if its logo is on the picture. */
data class Details(val types: List<MediaType>, val choice: Choice?, val fate: Fate?, val count: Int? = null, val site: String? = null)

/** Of these files of one row. Those that failed count only where there are no others. */
fun List<Download>.details(): Details {
    val there = filter { it.failed == null }
    val choices = there.ifEmpty { this }.map { it.choice }.distinct()
    val gone = there.count { it.gone }
    val saved = there.count { it.action == ShareAction.SAVE }
    return Details(
        choices.map { it.type }.distinct().sortedBy(ORDER::indexOf), choices.singleOrNull(),
        if (there.isEmpty()) null else if (gone > 0) Fate.DELETED else if (saved > 0) Fate.SAVED else Fate.SENT,
        (if (gone > 0) gone else saved).takeIf { it in 1 until there.size }, this[0].site.takeIf { SupportedApp.of(it) == null },
    )
}
