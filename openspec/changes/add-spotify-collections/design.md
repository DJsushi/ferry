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
This goes for the thumbnails in the sheet and for the list. The embed page has no cover for each song. The songs of an album share the album's, which is known. For playlists and artists the cover's address is asked for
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
Items without names of their own, such as the photos of a post, keep pictures of 56 dp and get no search field, as the picture is all that tells them apart.

The sheet stays where it is and the list moves over it, with `backSwipe` from `RecentScreen` for the back gesture. In the mock-up the sheet closed first, and
the app behind showed for a moment. `ShareActivity` has to call `enableEdgeToEdge` like the other activities, or the status bar's icons may be white on white.

"Show all" is offered from two items on when all are audio. The thumbnails of an album all show the same cover, so without the list its songs could only be told
apart by their length.
*Alternative:* search inside the sheet. The quality choices would have to vanish with the keyboard, and with large text no list is left.

### Search that forgives typos, word by word
Text is compared without case, accents and punctuation, as `Match.normalize` does. Each typed word has to be found in the title or the artist: inside a word, or
at the start of one with one typo from four letters on, two from eight on. A typo is a wrong, missing, extra or swapped letter. Songs with typos are only
shown when no song matches exactly: "love" is one letter away from "live", "move" and "over", and "Pick these 8" would pick those too, mostly unseen.
The order of the list stays. The found part is shown bold and in the primary colour; with a typo that is the part of the word which was compared.
*Alternative:* letters in the right order with any gaps, as in code editors. In titles it finds far too much: "mira" would match "Midnight Parade".
The number of finds is announced to screen readers once typing pauses. Back and the arrow first clear the search, then leave the list.
*Alternative:* a library. Not for one small function.

### "Pick all"
A text button. On the list's screen it stands beside "Done", as in the mock-up; with large text the two stand below each other. In the sheet it stands beside
"Show all", on a line of its own right above the covers, with the title and the notes above it. Below the notes, where
the two buttons stood first, they looked lost on a phone. Their words line up with the title and the edge of the sheet. Beside "Download 150 - about 505 MB" there is too little room at 360 dp: a tap on "Pick all" would break
the line and could move "Download" under the finger. It turns into "Pick none" when all are picked, and during a search into "Pick these 8" or "Unpick these 8". It is offered from two items on, on every site.
Each use offers "Undo" in a snackbar, as removing files does, because it can wipe out many picks made by hand.

### Dragging as in the list of downloads
A long press and a drag pick rows by the rules of that list, with the same code: `DragSelect` moved from `recent` to `ui`, together with what a list and
its rows need for it. There is no "Undo" for a drag, as there: moving back takes rows out again. The thumbnails in the sheet keep to taps, as a drag
scrolls them.

### The bar never goes back
Each item is an equal share of the bar. While an item is looked up, converted or tagged there is no percentage, and that counted as 0 % of the item: the bar fell
back at the end of each song and then leapt ahead. Now it keeps the highest value it has shown, so it stands still in the meantime.
*Alternative:* shares by size. Unknown for songs until it is their turn.

### Nothing picked where there is a list
Today the first item is picked when the sheet opens. With a search this pick is out of sight: whoever looks for an artist and presses "Pick these 30" would get
31 songs. So where "Show all" is offered, nothing is picked at first, also for playlists of other sites. Short posts keep the first pick.
*Alternative:* drop the first pick only when "Pick all" is used. Harder to foresee for the user.

### Checked by an independent review
On 2026-12-27 a reviewer checked this plan and the mock-up against Material 3, Android's guidance and WCAG 2.2. Its findings are part of the decisions above. Left
out: a filter that shows only the picks, and a largest width of the list on tablets.

### One more try when no answer comes
Of 50 songs on a phone one was lost because Spotify's page did not answer within 15 seconds. For each song Ferry itself asks two addresses, the song's page
and the search of YouTube Music. Each gets a second try when it ran into the time limit or the connection broke, and none when an answer came that Ferry cannot use:
asking again would not change that. After the second try the message is "No answer in time. The connection may be slow.", as "Couldn't read the Spotify
track" sounds as if it could never work. Without any network it is "No internet connection", as elsewhere. This applies to single songs too. The engine
tries its own requests again by itself.
*Alternative:* more tries with growing pauses. A song could then block the others for minutes; trying again later is planned as a change of its own,
`retry-failed-downloads`.

### Podcasts get their own message
Shows and episodes are told apart from the address, before anything is asked from the network: "Podcasts aren't supported".

## Risks / Trade-offs

- [Spotify changes the embed page] → a test with saved pages covers the reading; users see that Ferry could not read the link. Single songs do not use this page.
- [The two `spclient` addresses are undocumented and may close] → only songs past the 100th are lost, and the sheet says so.
- [Spotify or YouTube Music slow Ferry down after many songs] → songs are fetched one after another, so requests are spread out. Checked on a phone on 2026-12-27 with
  50 songs of a playlist of 500, 20 of them from past the 100th: 49 arrived in 20 minutes, 215 MB as MP3. Each song that was read had a match; the missing one
  had no answer in time. A song took 18 seconds as a rule, two minutes at worst. YouTube refused 12 downloads at first (403), and each worked at the second try.
- [The search finds songs that the user did not mean] → typos only count when nothing matches exactly; the limits are covered by tests.
- ["Download" is disabled at first and seems broken] → "Pick all" and "Show all" stand between the count of picks and the covers; looked at in the tasks.
- [Spotify slows down requests for covers] → rows keep their plain box; nothing else depends on it.
- [A wrong match goes unnoticed in a long list] → the same strict rules as today: rather no song than a doubtful one.
- [Each song's page is about 320 KB before compression] → small against the song itself.
- [Links read by an older version are stored in another form] → `ReadLinks` already treats those as not read.
