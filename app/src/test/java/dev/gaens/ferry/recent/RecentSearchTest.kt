package dev.gaens.ferry.recent

import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RecentSearchTest {
    private val video = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
    private val audio = Choice(MediaType.AUDIO, Quality.Bitrate(320), Format.MP3)
    private var jobs = 0
    private var time = 10_000L
    /** Each older than the one before. */
    private fun file(title: String, site: String, choice: Choice = video, action: ShareAction = ShareAction.SEND, job: Int = ++jobs, post: String? = null, artist: String? = null, gone: Boolean = false) =
        Download(title, title, site, null, choice, action, time--, if (gone) null else title, "", job, post, artist = artist)

    private val halo = file("Halo", "open.spotify.com", audio, ShareAction.SAVE, artist = "Beyoncé")
    private val lights = file("Harbour Lights", "open.spotify.com", audio, ShareAction.SAVE)
    private val ferry = file("Harbour ferry", "youtube.com")
    private val photos = listOf("Boats", "Harbour at dawn", "Gulls").map { file(it, "instagram.com", Options.PHOTO, job = 90, post = "Photos by natgeo") }
    private val clip = file("Rain", "reddit.com", gone = true)
    private val sound = file("Thunder", "reddit.com", audio)
    private val picture = file("Lightning", "reddit.com", Options.PHOTO)
    private val all = listOf(halo, lights, ferry) + photos + listOf(clip, sound, picture)

    private fun chip(kind: Kind, value: String) = Chip(kind, value)
    private val videos = chip(Kind.TYPE, "VIDEO")
    private val audios = chip(Kind.TYPE, "AUDIO")
    private val pictures = chip(Kind.TYPE, "PHOTO")
    private val sent = chip(Kind.ACTION, "SEND")
    private val saved = chip(Kind.ACTION, "SAVE")
    private val reddit = chip(Kind.SITE, "Reddit")
    private val spotify = chip(Kind.SITE, "Spotify")

    private fun find(query: String, vararg chips: Chip, files: List<Download> = all) =
        RecentSearch(files).find(query, chips.toSet()).keys.map { key -> files.single { it.key == key }.title }

    @Test fun `artist and title`() = assertEquals(listOf("Halo"), find("beyonce halo"))

    @Test fun `post and site`() {
        assertEquals(photos.map { it.title }, find("natgeo instagram"))
        assertEquals(listOf("Halo", "Harbour Lights"), find("open.spotify.com"))
        assertEquals("a site without an app of its own", listOf("Old"), find("example", files = all + file("Old", "example.com")))
    }

    @Test fun `typos, but only when nothing matches exactly`() {
        assertEquals(listOf("Harbour Lights"), find("harbor", files = listOf(halo, lights, clip)))
        assertEquals(listOf("Harbor"), find("harbor", files = all + file("Harbor", "youtube.com")))
    }

    @Test fun `deleted files are found too`() = assertEquals(listOf("Rain"), find("rain"))

    @Test fun `chips of one kind widen, of two kinds narrow`() {
        assertEquals(listOf("Thunder", "Lightning"), find("", audios, pictures, reddit))
        assertEquals(listOf("Halo", "Harbour Lights", "Rain", "Thunder", "Lightning"), find("", spotify, reddit))
        assertEquals(emptyList<String>(), find("", saved, reddit))
    }

    @Test fun `deleted ones without text`() = assertEquals(listOf("Rain"), find("", DELETED))

    @Test fun `failed ones have a chip, count as neither sent nor saved, and are found by their title`() {
        val failed = ferry.copy(item = "f", title = "Storm", location = null, failed = Failed(Reason.NO_ANSWER))
        assertEquals(listOf("Storm"), find("", MISSING, files = all + failed))
        assertEquals("both show all without a file", listOf("Rain", "Storm"), find("", MISSING, DELETED, files = all + failed))
        assertEquals(listOf("Storm"), find("storm", files = all + failed))
        assertFalse("Storm" in find("", sent, files = all + failed) + find("", saved, files = all + failed))
        assertEquals(listOf(DELETED, MISSING), chips(all + failed).filter { it.kind == Kind.FILE })
        assertFalse(MISSING in chips(all))
    }

    @Test fun `text and chip`() = assertEquals(listOf("Harbour Lights"), find("harbour", spotify))

    @Test fun `neither text nor chip keeps everything`() = assertEquals(all.map { it.title }, find(""))

    @Test fun `the letters are marked in the title and in that of the post`() {
        val found = RecentSearch(all).find("natgeo boats harbour", emptySet())
        assertEquals(emptyMap<String, Marks>(), found)
        assertEquals(mapOf(photos[0].key to Marks(listOf(0..4), listOf(10..15))), RecentSearch(all).find("natgeo boats", emptySet()))
    }

    // On the page of a share

    private val walk = listOf("Old harbour" to Options.PHOTO, "Gulls" to Options.PHOTO, "Waves" to video).map { (title, choice) ->
        file(title, "instagram.com", choice, job = 95, post = "Harbour walk", artist = "Mira Holt")
    }
    private fun page(query: String, vararg chips: Chip, files: List<Download> = walk) = RecentSearch(files, page = true).results(query, chips.toSet(), grouped = true, now = 0)

    @Test fun `on its page a share is searched by title and artist only`() {
        assertEquals("not by the title of the post", listOf(walk[0].key), page("harbour").rows.keys.toList())
        assertEquals("a typo", listOf(walk[0].key), page("harbor").rows.keys.toList())
        assertEquals("nor by the site", emptySet<String>(), page("instagram").rows.keys)
        assertEquals(walk.map { it.key }, page("holt").rows.keys.toList())
        assertEquals(listOf(4..10), page("harbour").marks(listOf(walk[0])))
    }

    @Test fun `what is found on a page keeps its order and is a row for each file, without headers`() {
        val files = walk.reversed()
        val found = page("holt", files = files)
        assertEquals(files.map { it.key to listOf(it) }, found.rows.toList())
        assertEquals(mapOf(null to found.rows.toList()), found.parts)
    }

    @Test fun `only chips that tell the files of the share apart are offered`() {
        assertEquals(listOf(videos, pictures), RecentSearch(walk, page = true).chips(emptySet()))
        assertEquals(listOf(walk[2].key), page("", videos).rows.keys.toList())
    }

    private fun chips(files: List<Download>, vararg chosen: Chip) = RecentSearch(files).chips(chosen.toSet())

    @Test fun `the chips stand by kind, the most frequent site first`() = assertEquals(
        listOf(videos, audios, pictures, sent, saved, DELETED) + listOf("Instagram", "Reddit", "Spotify", "YouTube").map { chip(Kind.SITE, it) },
        chips(all),
    )

    @Test fun `a kind that cannot tell the entries apart has no chips`() {
        assertEquals(listOf(chip(Kind.SITE, "Reddit"), chip(Kind.SITE, "YouTube")), chips(listOf(ferry, file("Snow", "reddit.com"))))
        assertEquals(listOf(DELETED), chips(listOf(clip, file("Snow", "reddit.com"))))
        assertEquals("all of them deleted", emptyList<Chip>(), chips(listOf(clip)))
        assertEquals(emptyList<Chip>(), chips(emptyList()))
    }

    @Test fun `a chosen chip stays, or nobody could take it back`() {
        assertEquals(listOf(DELETED, reddit), chips(listOf(ferry), DELETED, reddit))
        assertEquals(listOf(videos), chips(listOf(ferry), videos))
    }

    @Test fun `an address without an app has a chip with the address`() =
        assertEquals(listOf("example.com", "YouTube"), chips(listOf(ferry, file("Old", "example.com"))).map { it.value })

    private fun rows(vararg found: Download) = all.groups().associateBy { "${it[0].job}" }.only(found.map { it.key }.toSet())

    @Test fun `a share whose files all match is one row`() {
        assertEquals(mapOf("90" to photos), rows(*photos.toTypedArray()))
        assertEquals(mapOf("${halo.job}" to listOf(halo)), rows(halo))
    }

    @Test fun `of another share only the matching files are rows`() =
        assertEquals(mapOf("${ferry.job}" to listOf(ferry), photos[1].key to listOf(photos[1])), rows(ferry, photos[1]))

    @Test fun `such files stand where they were last used`() {
        val late = file("Late", "youtube.com").copy(used = 20_000)
        val old = late.copy(item = "x", title = "Old", used = 1, place = 1)
        val rows = listOf(listOf(late, old), listOf(ferry)).associateBy { "${it[0].job}" }
        assertEquals(listOf(ferry, old), rows.only(setOf(ferry.key, old.key)).values.flatten())
        assertEquals(listOf(late, old, ferry), rows.only(setOf(ferry.key, late.key, old.key)).values.flatten())
    }
}
