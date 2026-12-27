# Design

## Context

See proposal.md for the motivation. What is there already:
- `MediaItem.listed` marks an item known only from a list. `FetchWorker` reads it by itself right before its download, saves items one by one,
  goes on after a failed one, and finds songs fetched before by their id. YouTube playlists and SoundCloud sets work this way.
- `Resolver.spotify` reads a song's public page and picks its match on YouTube Music.
- Spotify's Web API is no option (see the design of `add-share-download-v1`).

Checked on 2026-12-27, without an account:

| Source | What it gives |
|---|---|
| `open.spotify.com/embed/<type>/<id>` | Name, cover, and per song: id, title, artists, length. An album of 10: all. Playlists of 50 and 150: 50 and 100. An artist: 10. 0.5 s |
| The same page for a missing playlist or a personal mix | Answer 200, but with "status 404" inside and no songs |
| `spclient.wg.spotify.com/playlist/v2/playlist/<id>`, with the anonymous token in the embed page | The ids of all 150 songs |
| `spclient.wg.spotify.com/metadata/4/track/<id>`, same token | Title, artists, length of one song. 50 songs in 1.2 s, eight at a time |
| `api.spotify.com`, same token | Refused, "too many requests" |
| `open.spotify.com/track/<id>` | Also `music:album:track`, the track number |

## Goals / Non-Goals

**Goals:** an album or playlist works like a playlist from YouTube, with the tags of a single Spotify song.

**Non-Goals:** podcasts, as their episodes are not among YouTube Music's songs; liked songs, private playlists and personal mixes, which need an account;
all albums of an artist; `spotify.link` addresses; keeping a playlist's order as a playlist file.

## Decisions

### The embed page, and Spotify's own player address past 100 songs
The embed page is made for other websites to show, needs one request, and separates artists in a way that keeps "Tyler, The Creator" whole. For a playlist with
100 songs in it, Ferry asks for the full list of ids with the page's anonymous token, and for the details of the songs that are missing, eight at a time.
If that fails, the first 100 are offered.
*Alternative:* stop at 100. Less code and no undocumented address, but the rest of a long playlist would be out of reach.
*Alternative:* the normal playlist page. It lists only 30 songs.

### Say when songs are missing
If the sheet shows fewer songs than the playlist has, because of the limit of 300 or because the rest could not be read, it says "The first 100 of 150".
Otherwise "Pick all" would seem to be the whole playlist.

### Match each song only when it is fetched
Searching for 150 songs before the sheet opens would take minutes. So the sheet shows Spotify's titles, and the match is looked up at the download.
The song keeps the id `spotify <id>`, so that one fetched before, also by itself, is not downloaded again.
*Alternative:* search for the picked songs before the download starts and show the matches. The user could check them, but has to wait.

### One cover for all in the sheet
The list has no cover for each song, so all show that of the album or playlist. The downloaded file gets the cover of its own album from the song's page.
*Alternative:* ask for each song's cover. Up to 300 more requests for small pictures.

### "Pick all" next to the count
A text button in the row under the thumbnails, which turns into "Pick none" when all are picked. It is offered from two items on, on every site.
The first item alone stays picked when the sheet opens, so that nobody downloads 300 songs by accident.

### Podcasts get their own message
Shows and episodes are told apart from the address, before anything is asked from the network: "Podcasts aren't supported".

## Risks / Trade-offs

- [Spotify changes the embed page] → a test with saved pages covers the reading; users see that Ferry could not read the link. Single songs do not use this page.
- [The two `spclient` addresses are undocumented and may close] → only songs past the 100th are lost, and the sheet says so.
- [Spotify or YouTube Music slow Ferry down after many songs] → songs are fetched one after another, so requests are spread out. Checked with 50 songs in the tasks.
- [A wrong match goes unnoticed in a long list] → the same strict rules as today: rather no song than a doubtful one.
- [Each song's page is about 320 KB before compression] → small against the song itself.
- [Links read by an older version are stored in another form] → `ReadLinks` already treats those as not read.
