# Design

## Context

See proposal.md for the motivation. The resolver already returns a list, but it always holds one
item: yt-dlp runs with `--no-playlist`, the first JSON line is read, and the fetch adds
`--playlist-items 1`. Until this change ships, taking the first item is the agreed behaviour.

Checked 2026-12-25 with yt-dlp 2026.12.12, without a login, on real public posts (responses saved
in `app/src/test/resources/items`, signatures removed from the addresses):
- **YouTube playlist:** `-J --flat-playlist` gives title, length, address and thumbnails per entry,
  but no formats.
- **Instagram, videos:** every item comes with formats and pictures, but no length, and all have the
  same title ("Video by ..."). This also works without yt-dlp's browser imitation, as on the phone.
- **Instagram, photos:** items come without formats, and only with `--ignore-no-formats-error`. The
  last picture in the list is the full-size photo (1080 to 2047 px wide in the post tried).
- **X, videos:** every item comes with formats, length and picture; titles are numbered.
- **X, photos:** yt-dlp drops them, and where the post contains a link it reads the linked page
  instead. The response it fetches does list every photo, and `--write-pages` saves that response.
  X's public embed address answered "Forbidden".

Not tried: a post that mixes photos and videos, on either site.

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

- [Instagram limits how many posts can be read without a login] -> the existing "login needed" message.
- [Receiving apps limit the number or mix of files] -> theirs to decide; Ferry offers what was picked.
- [Many large picks fill the storage] -> `add-size-estimate` shows the total where it is in place.
- [Android gives a job of this kind limited time per day] -> long playlists are checked in task 5.1.

## Open Questions

- X photos: read them from the response that yt-dlp saves with `--write-pages`, or leave them out?
