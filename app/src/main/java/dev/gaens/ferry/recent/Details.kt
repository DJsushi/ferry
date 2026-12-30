package dev.gaens.ferry.recent

import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.SupportedApp

private val ORDER = listOf(MediaType.VIDEO, MediaType.AUDIO, MediaType.PHOTO)

/** What became of a file, or of several: a row says the last of these that one of its files has. */
enum class Fate { SENT, SAVED, CLEANED, MISSING }

/** Null if it failed. Only Ferry can delete its copy of a sent file, and it never deletes a saved one. */
internal val Download.fate: Fate? get() = when {
    failed != null -> null
    action == ShareAction.SAVE -> if (gone) Fate.MISSING else Fate.SAVED
    else -> if (gone) Fate.CLEANED else Fate.SENT
}

/** What the second line of a row says: the [choice] only if all files have the same, and the [count] only if they do not all have the same [fate]. The [site] is null if its logo is on the picture. */
data class Details(val types: List<MediaType>, val choice: Choice?, val fate: Fate?, val count: Int? = null, val site: String? = null)

/** Of these files of one row. Those that failed count only where there are no others. */
fun List<Download>.details(): Details {
    val there = filter { it.failed == null }
    val choices = there.ifEmpty { this }.map { it.choice }.distinct()
    val fates = there.mapNotNull { it.fate }
    val fate = fates.maxOrNull()
    val count = if (fate == Fate.SAVED) fates.count { it == fate } else there.count { it.gone }
    return Details(
        choices.map { it.type }.distinct().sortedBy(ORDER::indexOf), choices.singleOrNull(),
        fate, count.takeIf { fates.distinct().size > 1 }, this[0].site.takeIf { SupportedApp.of(it) == null },
    )
}
