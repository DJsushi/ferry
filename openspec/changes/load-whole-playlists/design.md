# Design

## Context

See proposal.md for the motivation. This change builds on `keep-links`, after which an entry stays in the list until the user removes it.

Today `Resolver.resolve` answers once, with all items. The engine prints one line per item, but Ferry reads them only when it has ended. `ReadLinks` keeps the items
of a link; the sheet shows them at once on the next share and replaces them when the second reading is done. The job gets the hashes of the picked ids,
as its input is limited to 10 KB, and finds the items in `ReadLinks`.

Measured on 2026-12-27 on a computer, not on a phone:

| What | Result |
|---|---|
| YouTube playlist, 1,000 of 5,954 videos, with `--lazy-playlist` | First 100 after 1.5 s, 500 after 3.2 s, 1,000 after 5.4 s. Each line has the total, `playlist_count` |
| YouTube playlist, 3,000 videos | 14 s |
| Spotify, the ids of four playlists with 10,000 songs | All 9,900 past the first 100 in one request, 0.4 s, 1.5 MB. With a smaller `length` in parts |
| Spotify, details of 400 songs, eight at a time | 7.5 s, none refused. For 9,900 songs that would be about three minutes; not tried |

Measured on 2026-12-28 on a computer, once, before anything was built: a public Spotify playlist with 10,000 entries. All ids past the first 100 came in 0.4 s (1.5 MB); 20 of them were
files from someone's computer. The details of the other 9,859 songs took 46 s, eight at a time over connections that stay open, about 210 a second and 23 MB. Spotify refused none.

Measured on 2026-12-28 on the emulator (x86_64, Android 17, API 37) in the minified release build. Loading, over the computer's connection:

| What | Result |
|---|---|
| Spotify playlist with 10,000 entries | First songs after about 3 s, all 9,958 after about 60 s. Shared again: whole after 0.5 s |
| YouTube playlist with 6,225 videos (debug build) | First 100 after 5 s, about 110 a second |
| YouTube channel, 10,000 videos | First 300 after 15 s, about 30 a second: 5 to 6 minutes for all. YouTube tells no total for a channel |
| Memory for these 10,000 | 72 MB for the app, its heap at most 20 MB after a clean-up |

The sheet with a made-up playlist that is known from before, and 5,000 made-up downloads in the list:

| | 1,000 items | 5,000 items | 10,000 items |
|---|---|---|---|
| Reading the stored list | 219 ms | 209 ms | 92 ms |
| Until the sheet has it, from the share | 0.8 s | 0.6 s | 0.6 s |
| Longest frame while the sheet opens, on the main thread | 91 ms | 95 ms | 117 ms |
| Longest frame while "Show all" opens | 172 ms | 176 ms | 102 ms |
| Four flings through the list: mean and longest frame | 7 and 30 ms | 7 and 34 ms | 7 and 28 ms |
| First letter of a search, beside the drawing | 58 ms | 103 ms | 125 ms |
| Further letters | 3 to 5 ms | 8 to 13 ms | 11 to 30 ms |
| Letters with a typo | up to 10 ms | up to 55 ms | up to 70 ms |
| Longest frame after a letter | 56 ms | 21 ms | 28 ms |

So the times that a user notices hardly depend on the number of items. The smallest list was measured first after the installation, which may be why it is the slowest. How long it takes to look
for the files of thousands of saved items was not measured: the made-up downloads had none. The sheet does not wait for it.

A download of 50 songs on a phone took 20 minutes and 215 MB as MP3, so 100 songs take about 40 minutes and 440 MB. Android lets a background download
run for six hours a day.

## Goals / Non-Goals

**Goals:** every song of a playlist can be picked; a single download stays short enough for Android, YouTube and the phone's storage.

**Non-Goals:** downloads of more than 100 items that go on by themselves; picking a range by numbers; loading whole TikTok profiles (see below); a check for free
storage before a download.

## Decisions

### All items to pick from, 100 to download
The user chose this over a higher limit for both. Loading a list is cheap, downloading is not: 500 songs would take about three and a half hours and 1,000 more than Android
allows. With 100, no download has to go on in parts, and at most 100 can fail at once.
*Alternative:* 500 for both. More than most playlists hold, but longer ones stay out of reach, and one download runs for hours.

### 10,000 as the end of a list
A Spotify playlist holds at most 10,000 songs. YouTube channels and mixes can be longer or endless, so there has to be an end. It is one constant.

### Items come in parts
A reading reports what it has so far, and the sheet adds it at the end, at most once a second. The engine runs once with `--lazy-playlist`, which prints each page of
a playlist as soon as it is there. One run is needed for that: asking for 101 to 200 in a second run would read the first 100 again. Spotify's embed page gives the first 100
songs, then all ids come in one request and the details in parts of 100. For SoundCloud each part gets its details before it is shown, as those rows have no titles otherwise.
A link with one item, a post and an album answer once, as today.

"Download" stops the loading, as it already stops the second reading of a link. What is loaded is stored before the job starts, because the job looks for the picks there.
Stored parts of a playlist do no harm: the next share reads the link again anyway.
*Alternative:* load more when the user scrolls to the end. The search and "Pick next 100" would then know only a part of the playlist.

### A known playlist stays whole while it is read again
The items of the last time stay until the new reading is complete, and are then replaced at once. Otherwise a list of 2,000 would shrink to 100 and grow again. If
the reading breaks off, the old list stays. For Spotify the ids come first, in one request, and the details of known songs are taken from the last time.

### TikTok profiles stay at 300
A profile is no playlist: the engine reads each video of it with all its formats, about 30 to a request, so a large profile would mean hundreds of requests in a row.
TikTok's limit stays as it is.

### One rule for "Pick all" and "Pick next 100"
If the items fit into the limit together with the picks, the button picks all of them, as today. If not, it picks as many of the not yet downloaded ones as still fit. A search
follows the same rule with what it found. The label always says the number that will be picked, so nobody has to know the rule.

For a save only saved files count as downloaded. Otherwise songs that were once sent to a chat would silently be missing in the music library. The note "Already
downloaded" stays as it is: there it is about not needing the network. For a send both count.

Entries whose file is gone count as well; the user decided this on 2026-12-27. Whoever moves the songs to a computer and deletes them on the phone would otherwise get the first 100 again. What the user removes from
the list counts no longer, which is also the way to get everything once more. The note "Already downloaded" and reusing a file still need the file.
So the button asks `RecentDownloads.entries`, which has the entries without a file too, and the note `choices`, which has not.
*Alternative:* count only files that are there. The button would then say what is on the phone, but a long playlist would start again from its beginning.

### Remember what was chosen, not only what came out
A YouTube playlist tells no qualities. If 1080p is chosen and a video has 720p at most, the record says 720p, and the sheet could not tell that this video is
done: it would be offered again each time. So a record also keeps the choice it was asked with, as an optional field. Records of older versions lack it and are compared
by what came out, as today. Older versions ignore the field.

### 100 is enforced where picks change
Taps, drags and the button go through one function in the sheet that keeps to the limit, so that no way around it is left. A drag fills up from the row where it began, also
upwards. The message is a snackbar, which screen readers announce; during a drag it comes once.

### Work that grows with the list
With 300 items nobody notices what is done for all items on each change. With 10,000 it counts: looking up each item's downloads one by one, telling titles
apart, and preparing the search. The downloads are read once for all items, the other two are done off the main thread or only for the new part. The tasks measure it.

## Risks / Trade-offs

- [The limit takes something away from people who download 300 items at once] → "Pick next 100" makes the parts easy; the release notes say it, and the version becomes 0.2.0.
- [Spotify refuses thousands of requests for details] → what came so far stays, with "The first 700 of 2,000". The first task measures a playlist of 10,000 before anything is built.
- [Loading is much slower on a phone] → the sheet can be used from the first items on. Measured in the tasks.
- [Scrolling or typing stutters with 10,000 rows] → measured on the emulator, at 1,000, 5,000 and 10,000.
- [The engine library might not hand over lines while it runs] → it does so for the progress of downloads; the second task checks it for lists.
- [Songs added at the top of a playlist shift the parts] → the button goes by what is downloaded, not by position.

## Migration Plan

`keep-links` is archived first. The commit that brings the limit is marked `feat!:` with a `BREAKING CHANGE:` line. Nothing stored has to be converted.

## Open Questions

- The scenario "More than 10,000" speaks of a YouTube channel and of "The first 10,000 of 12,000". YouTube tells the total only for playlists, so for a channel the sheet says "The first 10,000".
  Suggested: let the scenario speak of a playlist. The spec is left as it was approved until the user decides.
