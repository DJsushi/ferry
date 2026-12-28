# Tasks

## 1. Before anything is built

- [x] 1.1 Archive `keep-links`, which this change builds on; verify that `openspec validate load-whole-playlists --strict` passes afterwards
- [x] 1.2 Read the details of a Spotify playlist with 10,000 songs once from a computer, stopping at the first refusal; note in `design.md` how long it took and whether Spotify refused
- [x] 1.3 Tell the user which existing tests have to change, and wait for a yes. Known so far: in `SpotifyListTest` "no more than 300 songs, and the total is told" and the `length=200` in "songs past the 100th are read too"; in `FetchRequestTest` "a job's input holds a whole playlist", which takes its number from the limit

## 2. Loading

- [x] 2.1 Let a reading report parts, and read YouTube's and SoundCloud's playlists part by part with `--lazy-playlist`; verify unit tests written first on saved output: parts in order, the total, an item listed twice, a failure after the first part; and on the emulator that the first items show before the last are read
- [x] 2.2 Read Spotify playlists of up to 10,000 songs in parts; verify unit tests written first: 500 songs, more than 10,000, a failure at song 700
- [x] 2.3 Ask only for the details of songs not known from the last time; verify a unit test written first: two of 502 songs are new, two requests
- [x] 2.4 Keep a known playlist whole while it is read again, and what is loaded when "Download" stops the loading; verify tests of `ShareViewModel` written first: no shrinking, a reading that breaks off, a download of picks from a part
- [x] 2.5 Keep TikTok profiles at 300; verify a unit test of the engine's options written first

## 3. The sheet and the list

- [x] 3.1 Add items at the end while the sheet is open, with "500 of 2,000 loaded" and the note in the search; verify UI tests written first: picks, choices, typed search and place kept, finds added, the note gone at the end
- [x] 3.2 Read the downloads for all items at once, and prepare titles and search only for new items; verify by measuring on the emulator with 1,000, 5,000 and 10,000 items how long opening, typing a letter and scrolling take, noted in `design.md`

## 4. The limit

- [x] 4.1 Keep picks to 100, with "37 of 100 picked" and the message; verify UI tests written first: tap, drag down and up, unpick at the limit, message once per drag, a post with five photos unchanged. Commit as `feat!:` with a `BREAKING CHANGE:` line
- [x] 4.2 Keep the choice a download was asked with in its record; verify unit tests written first: a video in 720p asked for in 1080p, a record of an older version
- [x] 4.3 Turn "Pick all" into "Pick next 100" where not all fit; verify unit tests of the rule written first, one for each scenario of the requirement, also with entries whose file is gone and with entries that were removed, and UI tests for the label and "Undo"

## 5. Integration

- [x] 5.1 On the emulator, open a Spotify playlist with 500 songs, a YouTube playlist with more than 1,000 videos, a channel, a mix and a SoundCloud set with more than 100 tracks; look at the sheet and the list at 360 x 640 dp, with the largest text and in dark mode
- [ ] 5.2 On a device that YouTube accepts, save 100 songs with "Pick next 100", share the playlist again and check that the next 100 follow; note the time
- [x] 5.3 Run the full test suite, repeat 5.1 with one playlist in the minified release build, and check the size of the APKs

## Follow-ups

- [ ] 5.2 needs a device that YouTube accepts. On the emulator the way through was checked with SoundCloud: of a set with 140 tracks one was saved, the set was shared again, and "Pick next 100" left that one out.
- [ ] Look at how fast lists load on a phone. On the emulator a YouTube channel brings about 30 videos a second, so 10,000 take five to six minutes, and the sheet has to stay open for it.
- [ ] Share a playlist of which thousands of items are saved: Android is asked about each file, which was not measured. The sheet and "Pick next 100" do not wait for it, only the note "Already downloaded" does.

Checked on 2026-12-28 on the emulator, in the minified release build at 360 x 640 dp: a Spotify playlist with 594 songs, a YouTube playlist with 6,225 videos (also with the largest text and in dark mode), a
channel, a SoundCloud set with 140 tracks, a tap and a drag upwards over the limit, a download while the list was loading, and a connection lost while loading. Two things to know:

- YouTube tells no total for a channel. A channel with more than 10,000 videos therefore says "The first 10,000", without "of 12,000". For a playlist the total is there.
- A video link that belongs to a mix (`watch?v=...&list=RD...`) offers only its video, as before this change. A mix has no page of its own that could be read.
