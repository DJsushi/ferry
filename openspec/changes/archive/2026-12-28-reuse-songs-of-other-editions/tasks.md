# Tasks

## 1. Build

- [x] 1.1 Let `FetchTarget` tell which song it is; verify unit tests written first: equal for two Spotify ids with the same five values, different when one of the five differs, none for a link that is not from Spotify
- [x] 1.2 Keep it in the record and let `reuse` look for it after the id; verify unit tests written first: found under another id, not with another choice, not when the file is gone, the id goes first, a record without the fields is still read and never matches, still one record afterwards, found by both ids from then on, also after a reload
- [x] 1.3 Use it in the job, and leave out a second one in the same share; verify tests of `FetchWorker` written first: the other edition of a saved song is not downloaded, a song on another album is, both editions in one save and in one send give one file and no failure

## 2. Check

- [x] 2.1 Run the full test suite without changing an existing expectation, and measure the APKs
- [x] 2.2 With the released version's data: install over it on the emulator and verify that the recent list and the settings are still there
- [ ] 2.3 On a phone: save a song from an artist's page, then its album from the other edition's link; verify in the log and the music library that the song is there once

## Follow-ups

- 2.3 is open: YouTube refuses the emulator ("Sign in to confirm you're not a bot"), so no Spotify song could be downloaded there. The check of the update (2.2) therefore
  had a saved video and a sent track from other sites in the list, no song from Spotify. That songs saved by an older version stay readable is covered by a unit test.
