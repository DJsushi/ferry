# Design

## Context

See proposal.md for the motivation. The resolver already returns a list, but it always holds one
item: yt-dlp runs with `--no-playlist`, the first JSON line is read, and the fetch adds
`--playlist-items 1`. Until this change ships, taking the first item is the agreed behaviour.

Checked 2026-12-25 with yt-dlp 2026.12.12:
- A flat playlist listing (`-J --flat-playlist`) took 1.2 s for a two-video playlist and gives
  title, duration, URL and thumbnails per entry, but no formats.
- Its Instagram extractor walks every carousel item, but reports "There is no video in this post"
  where there is none. Whether photo items keep a usable image URL is unknown.
- Its X extractor drops photos and returns a playlist for several videos.

No real carousel or multi-video X post has been tried yet.

Agreed with the user on 2026-12-25: the picker is part of the sheet, not a screen of its own;
several items, photos included if possible, can be picked at once.

## Goals / Non-Goals

**Goals:** one sheet for every link; several items per share end to end; photos where feasible.

**Non-Goals:** Spotify albums and playlists; picking across several links; per-item quality.

## Decisions

### Items first, formats later
List the items with one quick call. Formats are read only for picked items, because reading 80
playlist videos would take minutes. Until then the sheet offers 1080p, 720p and 480p, and
`Options.fit` lowers the choice per item, as site defaults do. Instagram and X give formats with
the listing, so nothing extra is read there.

### One job per share, items inside it
One `FetchWorker` run fetches the picks one after another in its own folder and delivers at the
end, so cancel, progress, the notification and the share menu stay one each.
*Alternative:* one job per item; parallel, but needs a second mechanism to wait for all of them.

### Several files to the share menu
`ACTION_SEND_MULTIPLE` with all file URIs. The type is the common one: `video/*`, `image/*`, or
`*/*` when mixed. Which apps appear is up to them.

### Links to one item stay one item
`watch?v=...&list=...` remains the single video (`--no-playlist`); only a pure playlist link opens
the picker.

### Strip, first item picked, "Show all" from seven
Confirmed by the user on 2026-12-25. Thumbnails to swipe through sit where the single preview is.
From seven items on, "Show all" turns the same sheet into a list with titles and lengths. Only the
first item is picked at the start, so a quick send works as it does today and a long playlist never
starts by accident.
*Alternatives:* a grid, which has no room for the titles of playlist videos; always a list, where
Instagram items, which have no titles of their own, would look alike.

## Risks / Trade-offs

- [Instagram photos turn out to need a login or our own reader] -> task 1.2 finds out first; without
  them the picker ships for videos, and the user decides about photos separately.
- [Receiving apps limit the number or mix of files] -> theirs to decide; Ferry offers what was picked.
- [Many large picks fill the storage] -> `add-size-estimate` shows the total where it is in place.
- [Android gives a job of this kind limited time per day] -> long playlists are checked in task 5.1.
