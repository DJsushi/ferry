package dev.gaens.ferry.recent

import android.content.Context
import android.text.format.DateUtils
import dev.gaens.ferry.R
import java.util.Calendar
import java.util.TimeZone

/** How many days have a header each. Older ones share that of their month. */
private const val DAYS = 7

/** Counts the days of the phone's time zone. */
private fun day(time: Long) = Math.floorDiv(time + TimeZone.getDefault().getOffset(time), DateUtils.DAY_IN_MILLIS)

/** What lies in the future, as the phone's clock was wrong once, counts as today. */
private fun daysAgo(time: Long, now: Long) = (day(now) - day(time)).coerceAtLeast(0)

/** The same for all rows below one header, and also when "Today" becomes "Yesterday". */
fun headerKey(time: Long, now: Long): String =
    if (daysAgo(time, now) < DAYS) "day ${minOf(day(time), day(now))}"
    else Calendar.getInstance().run { timeInMillis = time; "month ${get(Calendar.YEAR)} ${get(Calendar.MONTH)}" }

/** "Today", "Friday, 25 December", "November 2026" */
fun Context.header(time: Long, now: Long): String = when (val days = daysAgo(time, now)) {
    0L -> getString(R.string.today)
    1L -> getString(R.string.yesterday)
    else -> format(time, if (days < DAYS) DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_NO_YEAR else DateUtils.FORMAT_NO_MONTH_DAY or DateUtils.FORMAT_SHOW_YEAR)
}

/** What a row shows of its time: the hour, after the date if its header has only the month. */
fun Context.times(time: Long, now: Long): List<String> = listOfNotNull(
    if (daysAgo(time, now) < DAYS) null else format(time, DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR),
    DateUtils.formatDateTime(this, time, DateUtils.FORMAT_SHOW_TIME),
)

fun Context.fullDate(time: Long) = format(time, DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_TIME)

/** The day of the [first] download, unless that is unknown or the day of the [last] use. */
fun Context.firstDay(first: Long?, last: Long) = first?.takeIf { day(it) != day(last) }?.let { format(it, DateUtils.FORMAT_SHOW_YEAR) }

private fun Context.format(time: Long, flags: Int) = DateUtils.formatDateTime(this, time, DateUtils.FORMAT_SHOW_DATE or flags)
