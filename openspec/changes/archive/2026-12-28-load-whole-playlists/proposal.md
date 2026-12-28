# Proposal

## Why

Ferry reads only the first 300 items of a playlist, so the songs after that cannot be picked at all. On the other hand it lets the user start a download of
300 items at once, which takes about two hours and has never been tried.

## What Changes

- Playlists from Spotify, YouTube, YouTube Music and SoundCloud are read whole, up to 10,000 items, the most that a Spotify playlist can hold.
- The sheet opens with the first items at once. The others come in while the user already picks and searches, with a line such as "500 of 2,000 loaded".
- **BREAKING**: at most 100 items can be downloaded or sent at a time. Until now it was 300.
- For links with more than 100 items "Pick all" becomes "Pick next 100". It picks the first 100 that are not downloaded yet, so that a long playlist can be
  fetched part by part by sharing it again, also when the files were moved away or deleted meanwhile.
- Sharing a long Spotify playlist again asks only for the details of the songs that are new in it.

Links with up to 100 items work as before.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `item-picker`: items that come in while the sheet is open, the limit of 100 picks, and "Pick next 100".
- `music-link-resolution`: the songs of a Spotify playlist are no longer limited to 300.

## Impact

- `resolve/Listing.kt`, `resolve/Resolver.kt`, `resolve/ReadLinks.kt`, `resolve/spotify/SpotifyList.kt`, `resolve/soundcloud/SoundCloudSet.kt`, `share/ShareViewModel.kt`,
  `share/ShareSheet.kt`, `share/Picker.kt`, `share/ItemList.kt`, `search/Search.kt`, `ui/DragSelect.kt`, `recent/RecentDownloads.kt`, `fetch/FetchWorker.kt`, `strings.xml`.
- Builds on `keep-links`: with it Ferry still knows what was downloaded when the files are gone.
- The next release takes something away and is 0.2.0 by the versioning rules.
- No new library, permission or address.
