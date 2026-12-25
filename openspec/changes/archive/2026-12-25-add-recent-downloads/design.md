# Design

## Context

See proposal.md for the motivation. Today a sent file goes to `cacheDir/sent/` and is deleted after
24 hours; a saved one goes to MediaStore and Ferry forgets it. Opening Ferry shows the settings.
Sizes seen while testing v1: a song 7 MB, a Reddit clip 12 MB, a 10-minute video in 480p 63 MB.

Agreed with the user on 2026-12-25: the list holds sent and saved items; one week and 2 GB, both
adjustable; reuse only when the settings match; saved files outlive their entry.

## Goals / Non-Goals

**Goals:** send again without waiting; bounded storage; no second copy of saved files.

**Non-Goals:** a download queue, search, folders, or syncing between devices.

## Decisions

### Private copies move to `noBackupFilesDir`
Android may clear `cacheDir` whenever storage runs low, which would break the promise of a week.
`noBackupFilesDir` is left alone and stays out of cloud backups. The `FileProvider` paths change
with it.
*Alternative:* stay in the cache; free space for Android, but entries vanish at random.

### One small record per download, in DataStore
Item key, title, site, thumbnail, choice, action, time of last use, and either the private
file's name or the MediaStore URI. A week holds tens of entries, so no database, as for site
defaults. An entry whose file is gone is dropped when the list is read.

### The key is the resolved item, not the shared link
Match on extractor and media ID as yt-dlp reports them, plus the encoded choice after
`Options.fit`. Two exceptions: where yt-dlp's generic extractor is used the ID means nothing (every
Reddit video is called "DASHPlaylist"), so the URL given to yt-dlp counts; and a Spotify track counts
by its own ID, because its file has other tags than the YouTube song it was matched to.

### A known link opens the sheet at once
Asked for by the user on 2026-12-25. What reading a link found is kept as a file in the cache for the
chosen period. The next share of that link shows it immediately, and Ferry reads the link again in the
background and updates the sheet, because a new upload may gain qualities later. A failed second read
is ignored. Where no sheet is shown (site defaults), the kept reading is used only if the file is
already there; otherwise the link is read first, so that a default never picks from old qualities.

Links are compared without tracking parameters (`si`, `igsh`, `utm_*`). Reddit makes a new `/s/` link
for every share, so Ferry first asks where it leads, one short request, and compares the post.
*Alternative:* read again only after a day; no background work, but old qualities until then.

### Reuse happens in the job
`FetchWorker` looks for a match before it starts yt-dlp, so the sheet, site defaults and background
sends all get it. Send to Save copies the private file into MediaStore. Save to Send shares the
MediaStore URI and makes no second entry. Save to Save points the "Saved" notice at the existing file.

### Cleaning up
On every start, after every send, and when a setting is lowered: first by age, then longest
unused first until the total fits, never the one used last. The "Ready to send" notification of a deleted file is
removed with it; its fixed 24-hour timeout goes.

### Settled with the user on 2026-12-25
- Opening Ferry shows recent downloads and settings as two tabs at the bottom, recent first.
- An item's age counts from its last use: sending it again restarts its period. A file that is sent
  often stays, and one that was just sent again is not deleted while the other app still reads it.
  *Alternative:* count from the download; stricter, but with that risk.
- Tapping an entry opens the file; "Send" and "Remove" are separate actions on it.
- Choices for the period: 1 day, 3 days, 1 week, 2 weeks, 1 month. For the space: 500 MB, 1, 2, 5 and 10 GB.

## Risks / Trade-offs

- [The site replaced the video since] -> remove the entry and share again.
- [The list shows private things to anyone holding the phone] -> entries can be removed; a "keep
  nothing" period can be added if wanted.
- [A receiving app still reads a file being deleted] -> an already opened file stays readable on Android.
- [A saved file from an earlier install is no longer Ferry's to read] -> treated as gone; it downloads again.
