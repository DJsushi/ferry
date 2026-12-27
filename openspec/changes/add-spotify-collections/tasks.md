# Tasks

## 1. Reading Spotify's lists

- [x] 1.1 Tell albums, playlists and artists apart from podcasts in `SharedLink`; verify unit tests written first for each address, with `intl-` and `?si=`, and that shows and episodes give the podcast message without network
- [x] 1.2 Read the embed page into a name, a cover and songs; verify unit tests written first on saved pages of an album, a playlist, an artist, a personal mix (no songs), and an artist name with a comma
- [x] 1.3 Read the songs past the 100th, and keep the first 100 when that fails; verify unit tests written first on saved answers, with the limit of 300 and with a failing address

## 2. From the list to the file

- [x] 2.1 Turn the songs into listed items and match each at its download; verify tests of `FetchWorker` written first: nine of ten saved when one has no match with the reason told, and a song fetched before is not fetched again
- [x] 2.2 Read the track number from the song's page and write it as a tag; verify unit tests written first for the page and the engine's input, and read the tags of a downloaded MP3 and an original file
- [x] 2.3 Name the first three missing items in the notification; verify unit tests written first: one, three and five missing, items without a name, and very long titles
- [x] 2.4 Ask Spotify's page and YouTube Music's search once more when no answer comes, with a message of its own; verify unit tests written first: the second try works, both fail, no network at all, and no second try for an answer that cannot be used

## 3. The sheet and the list

- [x] 3.1 Tell the user which existing tests of the picker have to change, and wait for a yes
- [x] 3.2 Move the list from the sheet to a screen of its own, over the sheet, with the artist where it is known and "Show all" from two songs on; verify UI tests written first: which links offer it, picks kept by back, "Done" and a rotation, mixed posts name the kind
- [x] 3.3 Move the list in and out with the back gesture, and draw behind the system bars; verify on the emulators with API 28 and 37, in light and dark, that the sheet stays beneath and the status bar can be read
- [x] 3.4 Open with nothing picked where there is a list; verify UI tests written first for a playlist, an album with four songs and a post with five photos
- [x] 3.5 Write the search as plain Kotlin that returns the found items and the matched parts; verify unit tests written first: accents, artist, two words, typos within and beyond the limits, no typos beside exact finds ("love" and "Live"), matched parts with accents, no find
- [x] 3.6 Add the search field and the highlighting; verify UI tests written first: filtering, clearing, back clears first, hidden picks still counted, a label that says "Search", finds and "nothing found" announced, no field for items without names
- [x] 3.7 Add "Pick all", "Pick none", "Pick these 8" and "Undo"; verify UI tests written first: all, none, during a search, nothing found, undo after picking by hand, the button's number, not for a single item
- [x] 3.8 Load a song's cover when it comes on screen; verify unit tests written first with a saved answer and a failing one, and on the emulator that neither opening a list of 150 nor flinging through it asks for all covers
- [x] 3.9 Say "The first 100 of 150" in the sheet and the list, that an artist's songs are the most played, and that songs come from YouTube Music; verify UI tests written first
- [x] 3.10 Look at the sheet and the list on the emulator at 360 x 640 dp, with the keyboard, with normal and the largest text, in light and dark, and in landscape; also with a YouTube playlist, a post with ten photos, and TalkBack or, if it is not there, the tree it reads

- [x] 3.11 Move the title and notes above the covers, with "Pick all" and "Show all" between them; verify a UI test of the order written first, and look at it on the emulator with normal and the largest text
- [x] 3.12 Keep the bar of several items from going back; verify a unit test written first: converting, looking up the next song, a second try
- [x] 3.13 Let a long press and a drag pick rows of the list, with the code that the list of downloads uses, moved to `ui`; verify UI tests written first: a range, back again, from a picked row, during a search, a plain tap; and on the emulator the scrolling at the edges, and that search, scrolling and the back gesture still work

## 4. Texts

- [x] 4.1 Change Spotify's row on the help screen and in the README, and the messages; verify the existing tests of both, with the changed expectation about albums and playlists told to the user first

## 5. Integration

- [x] 5.1 On the emulator, save a whole album; verify that a music app lists it in the right order with covers
- [x] 5.2 On the emulator, save 50 songs of a playlist with more than 100, some from past the 100th; note in `design.md` how many matched, how long it took, and whether Spotify or YouTube Music refused requests
- [x] 5.3 Send three songs of an artist, and cancel a save halfway; verify one share menu with three files, and that finished songs stay
- [x] 5.4 Repeat 5.1 in the minified release build, run the full test suite, and check the size of the APKs

## Follow-ups

- On 2026-12-27 YouTube answered the app on the emulator with "Sign in to confirm
  you're not a bot" for every music track after the first two downloads, also for plain YouTube Music links; other videos and the same tracks on a computer worked.
  Try again later. Ferry then says "This content is private or needs a login", which is the wrong reason.
- Albums with several discs: Spotify's page counts the track number within the disc and does not tell the disc, so a music app mixes the discs.
- With the largest text the length on a small picture in the sheet breaks into two lines ("03:4" and "0"). It did so before this change.
- 3.10: seen on 2026-12-27 on the emulators with Android 17 (360 x 640 dp) and Android 9, with a mixed post of nine instead of ten photos. TalkBack is not on the
  emulators: the tree has the rows as checkboxes, and tests cover the announcements. Not heard with a real screen reader.
- In landscape on a small phone the open keyboard leaves about one row of the list. Closing it shows three.
- 5.1 to 5.4 wait for downloads from YouTube Music to work again: still refused on the emulator half an hour later, in the debug and the minified release build.
  Everything before the download works in both. APKs: 55.7, 49.1 and 58.7 MB.
- On 2026-12-27 three songs of a playlist arrived on a phone, so YouTube's check does not hit every device. 5.1 to 5.4 followed on the same phone.
- 5.2 ran on a phone instead of the emulator. One song of 50 was lost to a single timeout, and Ferry does not try such a song again. The notification says
  "Couldn't read the Spotify track", which sounds as if it could never work.
- 2.2: a song saved as "Original" on a phone on 2026-12-27 became an Opus file with the track number that Spotify shows, the title, artist, album, year and cover.
- 5.3: on a phone on 2026-12-27 a save of ten songs of an artist was stopped at the seventh. The six before it stayed, and sharing the link again fetched only
  the other four. A send of seven songs was cancelled at the fifth and ended at once.
  A send of three songs of a playlist, downloaded before, handed over all three at once.
- 5.1: on the same phone Android's media library lists nine songs of one album, saved from the artist's page, as one album in the order of their track numbers,
  each file with its cover. The album's own link then gave all eleven songs in the right order: seven were used again, four downloaded. No music app was
  looked at; they read the same library.
- Spotify can hold an album twice, with other ids for the same songs, and an artist's page may name songs of the other edition. Ferry goes by the id, so two songs of
  that album were saved a second time.
- 5.4: the phone had the minified release build. All 518 tests pass. APKs: 55.7 and 49.1 MB.
