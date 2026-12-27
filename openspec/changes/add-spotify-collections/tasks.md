# Tasks

## 1. Reading Spotify's lists

- [ ] 1.1 Tell albums, playlists and artists apart from podcasts in `SharedLink`; verify unit tests written first for each address, with `intl-` and `?si=`, and that shows and episodes give the podcast message without network
- [ ] 1.2 Read the embed page into a name, a cover and songs; verify unit tests written first on saved pages of an album, a playlist, an artist, a personal mix (no songs), and an artist name with a comma
- [ ] 1.3 Read the songs past the 100th, and keep the first 100 when that fails; verify unit tests written first on saved answers, with the limit of 300 and with a failing address

## 2. From the list to the file

- [ ] 2.1 Turn the songs into listed items and match each at its download; verify tests of `FetchWorker` written first: nine of ten saved when one has no match with the reason told, and a song fetched before is not fetched again
- [ ] 2.2 Read the track number from the song's page and write it as a tag; verify unit tests written first for the page and the engine's input, and read the tags of a downloaded MP3 and an original file

## 3. The sheet and the list

- [ ] 3.1 Move the list from the sheet to a screen of its own, with the artist where it is known; verify UI tests: opens with the keyboard closed, picks kept by back, "Done" and a rotation. Tell the user first which existing tests of the list change
- [ ] 3.2 Write the search as plain Kotlin that returns the found items and the matched parts; verify unit tests written first: accents, artist, two words, typos within and beyond the limits, exact finds first, matched parts with accents, no find
- [ ] 3.3 Add the search field and the highlighting; verify UI tests written first: filtering, clearing, hidden picks still counted, "nothing found", rows read out as normal text
- [ ] 3.4 Add "Pick all", "Pick none" and "Pick these 8"; verify UI tests written first: all, none, during a search, the button's number, not for a single item
- [ ] 3.5 Load a song's cover when it comes on screen; verify unit tests written first with a saved answer and a failing one, and on the emulator that neither opening a list of 150 nor flinging through it asks for all covers
- [ ] 3.6 Say "The first 100 of 150" when songs are missing; verify a UI test written first
- [ ] 3.7 Look at the sheet and the list on the emulator at 360 x 640 dp, with the keyboard, with normal and the largest text, in light and dark; also with a YouTube playlist

## 4. Texts

- [ ] 4.1 Change Spotify's row on the help screen and in the README, and the messages; verify the existing tests of both, with the changed expectation about albums and playlists told to the user first

## 5. Integration

- [ ] 5.1 On the emulator, save a whole album; verify that a music app lists it in the right order with covers
- [ ] 5.2 On the emulator, save 50 songs of a playlist with more than 100, some from past the 100th; note in `design.md` how many matched, how long it took, and whether Spotify or YouTube Music refused requests
- [ ] 5.3 Send three songs of an artist, and cancel a save halfway; verify one share menu with three files, and that finished songs stay
- [ ] 5.4 Repeat 5.1 in the minified release build, run the full test suite, and check the size of the APKs
