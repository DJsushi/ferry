# Proposal

## Why

Since `keep-links` the list keeps everything, so it can hold thousands of entries. Dates help to find something whose time is known; for all else there is only scrolling.

## What Changes

- A search icon at the top of Recent opens a search with a text field and a row of chips below it.
- The text is looked for in titles, titles of posts and playlists, artists and sites, without minding case and accents. Typos are forgiven when nothing matches exactly, as in the
  list of a playlist's songs.
- Chips narrow the list: Video, Audio, Photo; Sent, Saved; Deleted; and one for each site in the list. Chips of one kind widen the result, chips of different kinds narrow it.
- The results are rows like in the list, with their dates. They can be opened, sent, selected, removed and downloaded again.

## Capabilities

### New Capabilities

- `recent-search`: finding downloads in Recent by text and by chips.

### Modified Capabilities

None.

## Impact

- A new package `search`, to which `share/Search.kt` moves, `recent/RecentScreen.kt`, `share/ItemList.kt`, `strings.xml`.
- Builds on `keep-links`, which stores the artist, and on `show-dates`.
- `retry-failed-downloads` adds a chip "Failed" later.
- No new library.
