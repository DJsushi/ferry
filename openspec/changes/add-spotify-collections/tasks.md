# Tasks

## 1. Reading Spotify's lists

- [ ] 1.1 Tell albums, playlists and artists apart from podcasts in `SharedLink`; verify unit tests written first for each address, with `intl-` and `?si=`, and that shows and episodes give the podcast message without network
- [ ] 1.2 Read the embed page into a name, a cover and songs; verify unit tests written first on saved pages of an album, a playlist, an artist, a personal mix (no songs), and an artist name with a comma
- [ ] 1.3 Read the songs past the 100th, and keep the first 100 when that fails; verify unit tests written first on saved answers, with the limit of 300 and with a failing address

## 2. From the list to the file

- [ ] 2.1 Turn the songs into listed items and match each at its download; verify tests of `FetchWorker` written first: nine of ten saved when one has no match with the reason told, and a song fetched before is not fetched again
- [ ] 2.2 Read the track number from the song's page and write it as a tag; verify unit tests written first for the page and the engine's input, and read the tags of a downloaded MP3 and an original file

## 3. The sheet

- [ ] 3.1 Add "Pick all" and "Pick none"; verify UI tests written first: all, none, the button's number, both views, not for a single item
- [ ] 3.2 Say "The first 100 of 150" when songs are missing; verify a UI test written first
- [ ] 3.3 Look at the sheet on the emulator at 360 dp with the largest text, in light and dark

## 4. Texts

- [ ] 4.1 Change Spotify's row on the help screen and in the README, and the messages; verify the existing tests of both, with the changed expectation about albums and playlists told to the user first

## 5. Integration

- [ ] 5.1 On the emulator, save a whole album; verify that a music app lists it in the right order with covers
- [ ] 5.2 On the emulator, save 50 songs of a playlist with more than 100, some from past the 100th; note in `design.md` how many matched, how long it took, and whether Spotify or YouTube Music refused requests
- [ ] 5.3 Send three songs of an artist, and cancel a save halfway; verify one share menu with three files, and that finished songs stay
- [ ] 5.4 Repeat 5.1 in the minified release build, run the full test suite, and check the size of the APKs
