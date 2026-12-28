package dev.gaens.ferry.share

import dev.gaens.ferry.fetch.MAX_PICKS

/** The button above the items: it picks or unpicks [ids]. With [next] these are not all, but the ones that come next and still fit. */
data class PickButton(val ids: List<String>, val on: Boolean, val next: Boolean)

/**
 * The button for [items], which are all of a link or what a search found, while [picks] are picked, in this list or elsewhere. There may be
 * [more] items to come. [done] tells which ones are downloaded. Null when there is nothing to pick or unpick.
 */
fun pickButton(items: List<String>, picks: Collection<String>, more: Boolean, done: (String) -> Boolean): PickButton? {
    val picked = picks.toSet()
    val others = items.filter { it !in picked }
    if (!more && picked.size + others.size <= MAX_PICKS || others.isEmpty()) return PickButton(items, on = others.isNotEmpty(), next = false).takeIf { items.isNotEmpty() }
    val next = others.asSequence().filterNot(done).take(MAX_PICKS - picked.size).toList()
    if (next.isNotEmpty()) return PickButton(next, on = true, next = true)
    return PickButton(items.filter { it in picked }, on = false, next = false).takeIf { it.ids.isNotEmpty() }
}
