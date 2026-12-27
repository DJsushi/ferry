# Proposal

## Why

Ferry turns away Spotify albums, playlists and artists, so a user has to share each song by itself. Ferry already handles links with
many items from other sites, and finds single Spotify songs on YouTube Music. What is missing is reading the list of songs.

## What Changes

- Links to Spotify albums and playlists open the sheet with their songs to pick from, like a YouTube playlist. Up to 300 songs, as for other sites.
- Links to Spotify artists offer the artist's ten most played songs, the only ones Spotify lists on that page.
- Each picked song is looked up on YouTube Music right before its download, by the same rules as a single song today.
- A song without a good match is left out, and the notification says how many are missing and why.
- "Show all" opens a screen of its own instead of a small list inside the sheet, on every site. Twice as many items fit, and "Done" leads back.
- That screen has a search for title and artist. It forgives typos and highlights what matched.
- Each song there shows its artist and its own cover.
- "Pick all" for links with several items, on every site. During a search it picks what was found. Today a whole album would need a tap for each song.
- Songs from Spotify get their track number as a tag, so that music apps play an album in order. This applies to single songs too.
- Podcasts stay unsupported. Shows and episodes get a message of their own instead of "Albums and playlists aren't supported yet".

Nothing breaks: every link that works today works as before.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `share-intake`: Spotify albums, playlists and artists are accepted; only podcasts are turned away.
- `music-link-resolution`: how the songs of an album, playlist or artist are read and matched.
- `item-picker`: the list on a screen of its own, search, and picking all items at once.
- `media-fetch`: the track number among the tags of a Spotify song.

## Impact

- `share/SharedLink.kt`, `share/ShareActivity.kt`, `share/Picker.kt`, `share/ShareSheet.kt`, `share/ShareViewModel.kt`, a new file for the search,
  `media/MediaInfo.kt`, `resolve/Resolver.kt`, `resolve/spotify/`, `fetch/FetchRequest.kt`, `fetch/FetchWorker.kt`, `strings.xml` and `README.md`.
- More addresses that Ferry asks: `open.spotify.com/oembed` for the covers of the songs on screen, and `spclient.wg.spotify.com`, only for playlists
  with more than 100 songs.
- No new library or permission. What older versions stored stays readable.
