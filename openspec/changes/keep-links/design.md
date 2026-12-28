# Design

## Context

See proposal.md for the motivation. What is there already:
- `RecentDownloads` keeps one JSON record per item, choice and action in a Preferences DataStore, which rewrites its whole file on each change. No record has a link.
- `clean()` runs on each start of Ferry, on each return to it and after a save. It looks for every listed file and drops the records whose file is gone, unused for too long or
  over the space.
- `groups()`, `reuse()`, `choices()`, `handedOver()` and sending all expect a file behind each record.
- `PasteActivity` already hands a link to "Ferry Save" or "Ferry Send" as if another app had shared it.
- The list is part of Android's backup.

## Goals / Non-Goals

**Goals:** no link is lost unless the user removes it, and no grey row is ever mistaken for a file.

**Non-Goals:** downloading several grey rows at once; downloading into the old group and place, which `retry-failed-downloads` could add; finding links for entries from before the
update; copying or opening the link from the list.

## Decisions

### Entries without a file are records of their own
They live in the same store under keys that start with `gone`. `clean()` turns the record of a missing file into such a record in one step. Code that looks for files never sees them, and
only the list reads both. They keep all other fields, also those that
`reuse-songs-of-other-editions` adds, but hold no location, and nothing is looked up for them any more, so that a long history does not slow down the clean-up.
`retry-failed-downloads` plans the same for failures, under keys that start with `failed`.
*Alternative:* a file record with an empty location. Every place that expects a file would need an exception, and a forgotten one would offer to send nothing.

### Gone is final
A file that the user brings back from the gallery's bin stays grey in Ferry.
*Alternative:* look for it again at each start. That costs a query for each grey row. After a restored backup, a new file could also get the number of an old one, and a grey row would then
open the wrong file.

### Two links
| Link | What it is | Used by |
|---|---|---|
| The item's own | Its page where a list gave one, such as a song of a playlist; else the shared link | a single row |
| The share's | The shared link without tracking parameters | the row of a group |

An item's address for the engine is not enough: for Reddit it is a file that only the engine reads, and for photos it expires.

### "Download again" shares the link once more
It opens the sheet through the same way as "Paste link", with the action of the entry. So defaults, the warning before the account is used and all messages work as for any share. The new
download replaces grey rows of the same item and action, whatever its quality.
*Alternative:* start the download at once with the old choice. One tap less, but the sheet has to be built around anyway for links that hold several items or need the account.

### Groups
A group with some files left looks normal, sends those, and says "2 deleted" in its second line. Its page shows the missing ones in grey in their old places. A group without any file is grey
as a whole and offers "Download again" for the share's link.

### "No limit" is the largest number
`Limits` keeps two numbers; "No limit" is `Int.MAX_VALUE`. The clean-up needs no special case, as it already counts in `Long`. `FerryApp` multiplies the days as `Int` when it deletes old
readings of links, which would overflow and delete all of them: this has to change to `Long`.

Two things keep an end of a month at most, whatever the period: readings of links, which only save time, and files in the folder of sent files that no record knows.

### DataStore stays if it is fast enough
Measured first, with 5,000 records on the emulator: reading the list at the start, and adding one record as each song of a playlist does. If the first takes longer than 300 ms or the second
longer than 50 ms, the records move into a database with Android's own SQLite, and the old store is read once. The user is asked before that, as it is a larger change.

Measured on 2026-12-28 on the emulator (x86_64) before anything was built, with 5,000 records of about 760 bytes, half sent and half saved, already with links, artist and first time; the file
has 3.8 MB. The minified release build counts, as that is what users have; Android does not compile a debuggable build ahead of time.

| Build | First read after the start | Adding one record |
|---|---|---|
| Release, as installed | 89 to 96 ms | 39 to 51 ms, about 42 ms in the middle; the first one in a new process 65 to 71 ms |
| Release, fully compiled by Android | 43 to 46 ms | 39 to 46 ms; the first one 45 to 50 ms |
| Debug | 416 to 477 ms | 120 to 230 ms; the first one about 325 ms |

So the DataStore stays, but adding is close to the limit, and most of its time is writing the whole file. A slow phone may be over it. It happens once per finished item, in the background.

Measured again with everything built, release as installed: with 5,000 files the first read takes 100 to 105 ms and adding 36 to 52 ms, about 40 ms in the middle; with half of the entries grey 97 to 104 ms
and 37 to 51 ms, about 42 ms in the middle. The first one added in a new process takes 101 to 109 ms, as it reads the file as well. The list of 5,020 entries is on screen 1.1 to 1.2 s after the start and scrolls
without visible stops (3 of 248 frames late). The clean-up that turns 2,500 entries grey at once takes 1.3 s, the next one 60 ms.

## Risks / Trade-offs

- [Entries no longer disappear by themselves, and someone may count on that] → the change is named first in the release notes, and "Remove" forgets everything about an entry.
- [The list is in Android's backup, now with links] → on a new phone all entries come back in grey. The titles are in the backup today already.
- [No limit fills the phone] → the settings show the space taken and what is left; the defaults stay at one week and 2 GB.
- [The post was removed meanwhile] → the sheet says so, and the row stays grey.

## Migration Plan

Records of older versions are read as before; link, artist and first time are missing. An older version installed over this one skips the grey records, and with "No limit" keeps everything.

## Open Questions

- Whether a button that removes all grey rows is needed. Selecting them by dragging works until then.
