# Proposal

## Why

Ferry turns away Spotify albums, playlists and artists, so a user has to share each song by itself. Ferry already handles links with
many items from other sites, and finds single Spotify songs on YouTube Music. What is missing is reading the list of songs.

## What Changes

- Links to Spotify albums and playlists open the sheet with their songs to pick from, like a YouTube playlist. Up to 300 songs, as for other sites.
- Links to Spotify artists offer the artist's ten most played songs, the only ones Spotify lists on that page.
- Each picked song is looked up on YouTube Music right before its download, by the same rules as a single song today.
- A song without a good match is left out. The sheet says so beforehand, and the notification says how many are missing and why, and names the first three.
  It does so for items of other sites too.
- "Show all" opens a screen of its own instead of a small list inside the sheet, on every site. Twice as many items fit, and "Done" leads back.
  Links with nothing but audio offer it from two items on, as their covers alone do not tell songs apart.
- That screen has a search for title and artist. It highlights what matched, and forgives typos when nothing matches exactly.
- Where there is "Show all", nothing is picked when the sheet opens, on every site. Today the first item is, and a search would hide that.
- Each song there shows its artist and its own cover.
- "Pick all" for links with several items, on every site. During a search it picks what was found, and "Undo" brings back the earlier picks. Today a whole album would need a tap for each song.
- The title and the notes of a link with several items stand above the covers, with "Pick all" and "Show all" between them, on every site.
- The progress bar of several items no longer jumps back and forth: it stands still while an item is looked up or converted.
- Songs from Spotify get their track number as a tag, so that music apps play an album in order. This applies to single songs too.
- When Spotify or YouTube Music does not answer in time, Ferry asks once more. If that fails too, it says that no answer came, instead of "Couldn't read the Spotify track".
- Podcasts stay unsupported. Shows and episodes get a message of their own instead of "Albums and playlists aren't supported yet".

Nothing is taken away: every link that works today still works. Long playlists need one more tap to pick the first video.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `share-intake`: Spotify albums, playlists and artists are accepted; only podcasts are turned away.
- `music-link-resolution`: how the songs of an album, playlist or artist are read and matched, and a second try when no answer comes.
- `item-picker`: the list on a screen of its own, search, picking all items at once, and what is picked at first.
- `media-delivery`: the notification names missing items, and its bar never goes back.
- `media-fetch`: the track number among the tags of a Spotify song.

## Impact

- `share/SharedLink.kt`, `share/ShareActivity.kt`, `share/Picker.kt`, `share/ShareSheet.kt`, `share/ShareViewModel.kt`, a new file for the search,
  `media/MediaInfo.kt`, `resolve/Resolver.kt`, `resolve/spotify/`, `fetch/FetchRequest.kt`, `fetch/FetchWorker.kt`,
  `fetch/Notifications.kt`, `strings.xml` and `README.md`.
- More addresses that Ferry asks: `open.spotify.com/oembed` for the covers of the songs on screen, and `spclient.wg.spotify.com`, only for playlists
  with more than 100 songs.
- No new library or permission. What older versions stored stays readable.
