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
| `open.spotify.com/oembed?url=<song>`, meant for link previews | The song's cover, 300 px, about 32 KB. 0.3 s for the address and 0.1 s for the picture |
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

### Covers when a song comes on screen
The embed page has no cover for each song. The songs of an album share the album's, which is known. For playlists and artists the cover's address is asked for
only when the song has stayed on screen for a moment, so that neither opening a list of 300 nor flinging through it causes 300 requests. Until then, and if it
fails, the row keeps its plain box. Ferry uses the address made for link previews, which needs no token.
*Alternative:* `spclient` answers faster, but is undocumented, and covers should not depend on it.
*Alternative:* the playlist's cover for all songs. No requests, but it helps nobody to find a song.

### The list gets a screen of its own
Tried on 2026-12-27 as a mock-up with 150 songs, on the emulator and by the user on a phone:

| Songs visible | Today's list | Search inside the sheet | Own screen |
|---|---|---|---|
| 360 x 640 dp, keyboard open | no search | 2 | 3 |
| The same with the largest text | no search | none or half of one | 1 |
| 360 x 640 dp, keyboard closed | 4 | not tried | 8 |

The user chose the own screen. It lies over the sheet in the same activity, so it opens at once and shares the picks. It replaces today's list for all sites.
It opens with the keyboard closed; a tap on the field opens it, and scrolling closes it. Back and "Done" both keep the picks. The mock-up
had no covers and rows of 56 dp. Covers of 40 dp instead of today's 56 dp fit into that height; only titles that need two lines make a row higher. Not tried yet.
*Alternative:* search inside the sheet. The quality choices would have to vanish with the keyboard, and with large text no list is left.

### Search that forgives typos, word by word
Text is compared without case, accents and punctuation, as `Match.normalize` does. Each typed word has to be found in the title or the artist: inside a word, or
at the start of one with one typo from four letters on, two from eight on. A typo is a wrong, missing, extra or swapped letter. Exact finds come first,
otherwise the order stays. The found part is shown bold and in the primary colour; with a typo that is the part of the word which was compared.
*Alternative:* letters in the right order with any gaps, as in code editors. In titles it finds far too much: "mira" would match "Midnight Parade".
*Alternative:* a library. Not for one small function.

### "Pick all" next to the main button
A text button beside "Download" in the sheet and beside "Done" on the list's screen, as in the mock-up. With large text the two stand below each other. It turns
into "Pick none" when all are picked, and during a search into "Pick these 8" or "Unpick these 8". It is offered from two items on, on every site.
The first item alone stays picked when the sheet opens, so that nobody downloads 300 songs by accident.

### Podcasts get their own message
Shows and episodes are told apart from the address, before anything is asked from the network: "Podcasts aren't supported".

## Risks / Trade-offs

- [Spotify changes the embed page] → a test with saved pages covers the reading; users see that Ferry could not read the link. Single songs do not use this page.
- [The two `spclient` addresses are undocumented and may close] → only songs past the 100th are lost, and the sheet says so.
- [Spotify or YouTube Music slow Ferry down after many songs] → songs are fetched one after another, so requests are spread out. Checked with 50 songs in the tasks.
- [The search finds songs that the user did not mean] → exact finds stand on top; the limits for typos are covered by tests.
- [Spotify slows down requests for covers] → rows keep their plain box; nothing else depends on it.
- [A wrong match goes unnoticed in a long list] → the same strict rules as today: rather no song than a doubtful one.
- [Each song's page is about 320 KB before compression] → small against the song itself.
- [Links read by an older version are stored in another form] → `ReadLinks` already treats those as not read.
