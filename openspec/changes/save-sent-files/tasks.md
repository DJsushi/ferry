# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building

## 2. Saving

- [x] 2.1 Convert an entry; verify unit tests written first: time, place, links and share stay, the copy goes, saved before, no file, a failure in the middle
- [x] 2.2 Save the files of a selection, also after leaving Ferry, with the permission on old versions of Android; verify tests written first: each scenario

## 3. The button

- [x] 3.1 Show it while something can be saved, and say how it went; verify UI tests written first: a sent file, a saved one, both, a group, a page, the results of a search, only grey rows

## 4. Integration

- [x] 4.1 Run the full test suite and try it in the minified release on the emulator: Android 9 and the newest, a video, a song and photos, the gallery afterwards, 360 dp with the largest text

- [ ] 4.2 On a phone, send a large video to a chat app and save it in Ferry at once; the message still arrives whole

## Follow-ups

- Checked on 2026-12-31 on the emulator in the minified release. Android 17: a gallery of four photos as a group, a song, the song also in dark mode at 360 dp with the largest text. Android 9: a photo, a video, a video whose saved copy Ferry could not find any more (one row stays), the question for the permission with "Deny" and "Allow". The files were in the gallery's and the music's folders each time.
- Only tested with a stand-in for Android's shared media: a phone that gets full, and a job that Android stops in between. Not tried: a phone, a screen reader.
- While a file is copied it takes its space twice. A single file larger than what is free cannot be saved, and stays a sent one.
- On an old Android that could not index the copy the row stays "Sent", although the file is saved, as Ferry would not find it again. Pressing "Save" once more would copy it again.
- After the "Deny" on Android 9 a message says that Ferry needs storage access, as for a save.
