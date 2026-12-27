# Proposal

## Why

Spotify can hold the same album twice, with other ids for the same songs, and an artist's page may name songs of one edition while the album's link leads to the other.
Ferry tells songs apart by Spotify's id only, so it downloads such a song a second time and saves it as "Song (2)". Seen on a phone with two songs of an album of eleven;
both copies came from the same YouTube video.

## What Changes

- Before Ferry downloads a song from a Spotify link, it also looks for a file that it made from the same YouTube Music song with the same title, artists, album and track
  number. If there is one with the same type, quality and format, Ferry uses it instead of downloading.
- Ferry then remembers the other id too. From the next time on the song counts as downloaded under both.
- When one share holds such a song twice, it is saved or sent once.

What stays as it is:

- A song on another album, for example a "best of" or a "Deluxe" edition with a name of its own, is still downloaded, so that every album is complete in a music app.
- Songs downloaded before the update are only recognized by their id, as today. Copies that are already there stay.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: a new requirement next to "Reuse when the settings match".

## Impact

- `recent/RecentDownloads.kt`: two more fields in a record, and the second way to find one. `fetch/FetchWorker.kt`: asks for it. `fetch/FetchTarget`: tells which song it is.
- What older versions stored stays readable. No new library, permission, text or request to a site.
- Independent of the other open changes. `keep-links` adds to the same record, in the same lines of code, so the two are not built at the same time. Suggested: this one first.
- A fix: the next version would be 0.1.3.
