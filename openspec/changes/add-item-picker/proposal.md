# Proposal

## Why

An Instagram carousel, an X post with several videos or a YouTube playlist holds more than one item,
and Ferry silently takes the first. The user should pick which ones to send or save, several at once
if they like.

## What Changes

- When a link holds several items, the sheet shows them as a strip of thumbnails in place of the
  single preview. The user ticks one or more. A link with one item looks as it does today.
- "Show all" grows the same sheet into a list with titles and lengths, for long playlists.
- One choice of type, quality and format applies to all picked videos.
- All picked files go to the Android share menu together, or are all saved.
- Photos in a post can be picked too, where Ferry can get them.
- A site default no longer skips the sheet when the link holds several items.

Follows `add-share-download-v1`, which must be archived first. Independent of `add-size-estimate`
and `add-recent-downloads`; where those are in place, the button shows the total size and each
picked item becomes its own recent download.

## Capabilities

### New Capabilities
- `item-picker`: finding the items behind a link and choosing which of them to fetch.

### Modified Capabilities
- `media-delivery`: a send can hand over several files at once.
- `site-defaults`: a default fills in the sheet instead of skipping it when there are several items.

## Impact

- `resolve` (several items per link, photos), `share` (strip, list, selection), `fetch` and
  `delivery` (several files per share).
- Photos may need code of our own, because yt-dlp is made for video and audio.
- Spotify albums and playlists stay unsupported.
