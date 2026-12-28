package dev.gaens.ferry.recent

import android.app.Application
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB")
class DatesTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val zone = TimeZone.getDefault()

    @Before fun prague() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Prague"))
        hours("24")
    }

    @After fun back() = TimeZone.setDefault(zone)

    private fun hours(of: String) { Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, of) }
    /** In the time zone that is set. */
    private fun at(time: String) = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).parse(time)!!.time
    private val now get() = at("2026-12-27 12:00")
    private fun header(time: String, now: String = "2026-12-27 12:00") = context.header(at(time), at(now)).replace(",", "") // some versions of the language data have a comma there
    private fun below(time: String, now: String = "2026-12-27 12:00") = headerKey(at(time), at(now))
    private fun times(time: String) = context.times(at(time), now).map { it.replace('\u202f', ' ') }

    @Test fun `each of the last seven days has its header, then each month`() {
        assertEquals("Today", header("2026-12-27 00:00"))
        assertEquals("Yesterday", header("2026-12-26 23:59"))
        assertEquals("Friday 25 December", header("2026-12-25 08:00"))
        assertEquals("Monday 21 December", header("2026-12-21 00:00"))
        assertEquals("December 2026", header("2026-12-20 23:59"))
        assertEquals("November 2026", header("2026-11-28 08:00"))
        assertEquals("December 2025", header("2025-12-28 08:00"))
    }

    @Test fun `rows of one header have the same key`() {
        assertEquals(below("2026-12-25 00:00"), below("2026-12-25 23:59"))
        assertEquals(below("2026-11-01 00:00"), below("2026-11-30 23:59"))
        val others = listOf("2026-12-27 09:00", "2026-12-26 09:00", "2026-12-21 09:00", "2026-12-20 09:00", "2026-11-20 09:00", "2025-12-20 09:00").map { below(it) }
        assertEquals(others, others.distinct())
    }

    @Test fun `at midnight today becomes yesterday and keeps its key`() {
        assertEquals("Today", header("2026-12-27 23:00", now = "2026-12-27 23:59"))
        assertEquals("Yesterday", header("2026-12-27 23:00", now = "2026-12-28 00:00"))
        assertEquals(below("2026-12-27 23:00", now = "2026-12-27 23:59"), below("2026-12-27 23:00", now = "2026-12-28 00:00"))
    }

    @Test fun `the days go on over the turn of the year`() {
        assertEquals("Yesterday", header("2026-12-31 20:00", now = "2027-01-01 10:00"))
        assertEquals("Wednesday 30 December", header("2026-12-30 20:00", now = "2027-01-01 10:00"))
        assertEquals("December 2026", header("2026-12-25 20:00", now = "2027-01-01 10:00"))
    }

    @Test fun `days of 23 and 25 hours count as one`() {
        assertEquals("Yesterday", header("2026-03-28 23:30", now = "2026-03-29 23:30"))
        assertEquals("Today", header("2026-10-25 00:10", now = "2026-10-25 23:50"))
        assertEquals("Yesterday", header("2026-10-24 23:50", now = "2026-10-25 23:50"))
    }

    @Test fun `the day is that of the phone's time zone`() {
        val time = at("2026-12-26 23:30")
        assertEquals("Yesterday", context.header(time, now))
        val noon = now
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
        assertEquals("Today", context.header(time, noon))
        assertEquals(listOf("07:30"), context.times(time, noon))
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
        assertEquals("Yesterday", context.header(time, noon))
        assertEquals(listOf("14:30"), context.times(time, noon))
    }

    @Test fun `a time in the future stands under today`() {
        assertEquals("Today", header("2027-02-03 10:00"))
        assertEquals(below("2026-12-27 09:00"), below("2027-02-03 10:00"))
        assertEquals(listOf("10:00"), times("2027-02-03 10:00"))
    }

    @Test fun `a row has its time below a day, and its date too below a month`() {
        assertEquals(listOf("14:32"), times("2026-12-27 14:32"))
        assertEquals(listOf("08:05"), times("2026-12-21 08:05"))
        assertEquals(listOf("14 Nov", "18:05"), times("2026-11-14 18:05"))
        assertEquals(listOf("14 Nov", "18:05"), times("2025-11-14 18:05")) // the header says the year
    }

    @Config(qualifiers = "en-rUS")
    @Test fun `twelve hours in american english`() {
        hours("12")
        assertEquals(listOf("2:32 PM"), times("2026-12-27 14:32"))
        assertEquals(listOf("Nov 14", "6:05 PM"), times("2026-11-14 18:05"))
        assertEquals("Friday December 25", header("2026-12-25 08:00"))
    }

    @Config(qualifiers = "de-rDE")
    @Test fun `another language`() {
        assertEquals("Freitag 25. Dezember", header("2026-12-25 08:00"))
        assertEquals("November 2026", header("2026-11-14 08:00"))
        assertEquals(listOf("14. Nov.", "18:05"), times("2026-11-14 18:05"))
    }

    @Test fun `a share's page has all of the date, and the first day only if it was another`() {
        val last = at("2026-11-14 16:37")
        fun first(time: Long?) = context.firstDay(time, last)
        val full = context.fullDate(last)
        for (part in listOf("Saturday", "14 November 2026", "16:37")) assertEquals(full, true, part in full)
        assertEquals("3 November 2026", first(at("2026-11-03 10:00")))
        assertEquals(null, first(at("2026-11-14 00:10")))
        assertEquals(null, first(null))
        assertNotEquals(null, first(at("2026-11-13 23:59")))
    }
}
