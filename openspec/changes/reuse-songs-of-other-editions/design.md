# Design

## Context

See proposal.md for the motivation. What is there already:

- `RecentDownloads` keeps one record per item, choice and action, as JSON in a DataStore. `reuse` finds one by `MediaItem.id`, which is `spotify <id>` for a Spotify song.
- `FetchWorker.fetch` calls `reuse` twice for a song of an album or playlist: first with the id alone, without asking any site, and again after the song was matched. A single
  track is matched in the sheet, before the job starts.
- After the match, `FetchTarget` holds all that is compared here: the address of the YouTube Music song, title, artists, album and track number.

## Goals / Non-Goals

**Goals:**
- No second download of a file that would come out the same.
- Songs found by their id stay as fast as today, without a request.

**Non-Goals:**
- Finding songs that merely sound the same: another recording, another video, another album name.
- Showing such a song as "already downloaded" the first time. Ferry learns of the match only when it is the song's turn.
- Cleaning up copies that are already there.
- Links from other sites. Their items already have one id for every form of a link.

## Decisions

### What makes two songs the same

The YouTube Music song, title, artists, album and track number, all equal. These decide the sound and what a music app sorts by.
- Only the YouTube Music song: rejected. A "best of" album would get the file tagged with the original album and have a gap in a music app.
- Spotify's own code for a recording (ISRC): rejected. The public page does not tell it.
- Release year and cover are not compared. The two editions seen came out a day apart, and each has a cover file of its own. The reused file keeps those of the first.

### Two more fields in the record

A record gets the field `song`: the five values in one text, `null` for everything that is not from Spotify. `FetchTarget` builds it from what it holds, so the job's input
stays the same.
- Reading the tags of the files on the phone instead: rejected. It would also find songs of older versions, but costs time for every file.
- Records of older versions lack the field and never match by it. An older version of Ferry ignores it.

The second field, `others`, holds further ids that led to the same file, see below.

### Found by id first, then by song

`reuse` looks for the id, and only if that gives nothing, for the song. The record found stays one record, under the first id: a second one for the same file would show it
twice in the list and lose the file for one when the other is removed. Instead the record notes the second id in `others`. Whatever asks for an
item by its id, now `reuse` and `choices`, then finds it under both, without a match and without a request.
- Without `others`: rejected. The song would be matched anew each time, never show as downloaded, and "Pick next 100" in `load-whole-playlists` would offer it again and again.
- `choices` parses only the records whose key ends with the id. It also has to take those whose text contains the id, which still saves parsing the rest.

### Twice in one share

The job remembers the songs it has handled. A second one with the same choice is left out: it is neither saved nor sent again, and it is no failure. Without this a send would
hand over the same file twice. The notice at the end counts files, so it says ten when eleven were picked.

## Risks / Trade-offs

- [YouTube Music gives another video for the same song on another day] → Ferry downloads it again, as today.
- [Two different songs with the same video, title, artists, album and track number] → not known to exist; on an album with several discs the number repeats, but not the title and video.
- [`keep-links` and `retry-failed-downloads` change the record as well] → each only adds fields. `keep-links` keeps both of these when a file is gone, and removes a grey entry also when the item comes back under another of its ids.
