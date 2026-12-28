package dev.gaens.ferry.fetch

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressReaderTest {
    private fun read(vararg lines: String) = ProgressReader().let { r -> lines.map(r::percent) }

    @Test fun `one stream counts from 0 to 100`() = assertEquals(
        listOf(null, null, 0, 42, 100),
        read(
            "[info] lYBUbBu4W08: Downloading 1 format(s): 251",
            "[download] Destination: /x/media.webm",
            "[download]   0.0% of    3.42MiB at  500.00KiB/s ETA 00:07",
            "[download]  42.9% of    3.42MiB at    2.00MiB/s ETA 00:01",
            "[download] 100% of    3.42MiB in 00:00:01 at 2.50MiB/s",
        ),
    )

    @Test fun `separate streams share the bar, so it never jumps back`() = assertEquals(
        listOf(null, null, 25, 50, 50, 75),
        read(
            "[info] abc: Downloading 1 format(s): 137+140",
            "[download] Destination: /x/media.f137.mp4",
            "[download]  50.0% of ~  10.00MiB at    2.00MiB/s ETA 00:01 (frag 1/2)",
            "[download] 100% of   10.00MiB in 00:00:01 at 2.50MiB/s",
            "[download] Destination: /x/media.f140.m4a",
            "[download]  50.0% of    1.00MiB at    2.00MiB/s ETA 00:01",
        ),
    )

    @Test fun `converting has no known progress`() = assertEquals(
        listOf(100, null),
        read("[download] 100% of    3.42MiB in 00:00:01 at 2.50MiB/s", "[ExtractAudio] Destination: /x/media.mp3"),
    )

    @Test fun `several items share the bar`() {
        assertEquals(listOf(0, 16, 33, 50, 83), listOf(0 to null, 0 to 50, 1 to null, 1 to 50, 2 to 50).map { (item, percent) -> overallPercent(item, percent, 3) })
        assertEquals(listOf(null, 40), listOf(null, 40).map { overallPercent(0, it, 1) })
    }

    @Test fun `the bar stands still while a song is converted and the next one looked up`() {
        val overall = OverallProgress(3)
        val told = listOf(0 to null, 0 to 50, 0 to 100, 0 to null, 1 to null, 1 to 60, 1 to null, 1 to 30, 1 to 90, 2 to null, 2 to 100, 2 to null)
        assertEquals(listOf(0, 16, 33, 33, 33, 53, 53, 53, 63, 66, 100, 100), told.map { (item, percent) -> overall.percent(item, percent) })
    }

    @Test fun `a single item still has no percentage while it is converted`() {
        val overall = OverallProgress(1)
        assertEquals(listOf(null, 40, 100, null), listOf(null, 40, 100, null).map { overall.percent(0, it) })
    }

    @Test fun `with items cancelled the bar only goes forward`() {
        val overall = OverallProgress(5)
        // The second item is cancelled at 90 percent, then the last two, of which one is left to do.
        assertEquals(listOf(20, 38, 38, 40, 50, 75, 75), listOf(
            overall.percent(1, null), overall.percent(1, 90), overall.percent(1, null, 4), overall.percent(1, 60, 4),
            overall.percent(1, null, 2), overall.percent(1, 50, 2), overall.percent(0, null, 1),
        ))
    }
}
