# Design

## Context

See proposal.md for the motivation. The resolver already returns a list, but it always holds one
item: yt-dlp runs with `--no-playlist`, the first JSON line is read, and the fetch adds
`--playlist-items 1`. Before this change, taking the first item was the agreed behaviour.

Checked 2026-12-25 with yt-dlp 2026.12.12, without a login, on real public posts (responses saved
in `app/src/test/resources/items`, signatures removed from the addresses):
- **YouTube playlist:** `--dump-json --flat-playlist` gives title, length, address and thumbnails per entry,
  but no formats.
- **Instagram, videos:** every item comes with formats and pictures, but no length, and all have the
  same title ("Video by ..."). This also works without yt-dlp's browser imitation, as on the phone.
- **Instagram, photos:** items come without formats, and only with `--ignore-no-formats-error`. The
  last picture in the list is the full-size photo (1080 to 2047 px wide in the post tried).
- **X, videos:** every item comes with formats, length and picture; titles are numbered.
- **X, photos:** yt-dlp drops them, and where the post contains a link it reads the linked page
  instead. The response it fetches does list every photo, and `--dump-pages` prints that response.
  X's public embed address answered "Forbidden".

- **Instagram, mixed:** photos and videos come in the post's order (`DhTIvitkavQ`, 9 items).

Not tried: an X post that mixes photos and videos.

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

### X photos from the page yt-dlp fetches
Confirmed by the user on 2026-12-25. For X, yt-dlp also prints the pages it reads (`--dump-pages`),
and Ferry takes the photos from the post's own data there. When X changes that format only the
photos are lost, not the videos.

### Items without names of their own are numbered
Confirmed by the user on 2026-12-25. Where all items of a link share one title, as on Instagram and
for X photos, "Show all" and the screen reader call them "1 of 9", "2 of 9" and so on.

### A save default looks first where a link may hold several
Confirmed by the user on 2026-12-25. A save with a site default used to go straight to the job. It
still does for links that hold one item (Reddit, reels, a YouTube video, a Spotify track, TikTok).
For any other link the sheet shows "Reading the link" until the number of items is known.

### The job gets the picks, not the items
Confirmed by the user on 2026-12-25. A job's input is limited to 10 KB, too little for the addresses
of a long playlist. It gets a hash of each picked item's ID and takes the items from the kept reading
of the link (`ReadLinks`), or reads the link again when that is gone. A photo whose address has
expired is found the same way.

### A playlist ends at 300 videos
Confirmed by the user on 2026-12-25. Later ones are not shown, and nothing says so.

### Links to one item stay one item
`watch?v=...&list=...` remains the single video (`--no-playlist`); only a pure playlist link opens
the picker.

### Closing the sheet lets a send go on
Asked for by the user on 2026-12-25. Swiping the sheet away, tapping beside it or pressing back used
to stop a running send; now it goes on like after switching apps, and only "Cancel" stops it.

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
