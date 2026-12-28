# Tasks

## 1. Before anything is built

- [x] 1.1 Measure the list with 5,000 records on the emulator: reading it at the start, and adding one record; note the numbers in `design.md`, and ask the user before moving to a database if they are over the limits there
- [x] 1.2 Tell the user which existing tests have to change, and wait for a yes. Known so far: in `RecentDownloadsTest` "a file that is gone is not reused and its entry goes" and "after the period a sent file goes with its notification, a saved one stays"
- [x] 1.3 Check that `load-whole-playlists` and `retry-failed-downloads` still fit what was built here, and verify that `openspec validate --changes --strict` passes.

## 2. Keeping what a download was

- [x] 2.1 Store both links, the artist and the time of the first download with each record; verify unit tests written first: a record of an older version is still read, and the first time survives sending again and downloading again
- [x] 2.2 Hand the links over from the job; verify tests of `FetchWorker` written first: a single video, a photo of a post, a song of a playlist, a Reddit share link, a file reused from an entry without a link

## 3. Entries without a file

- [x] 3.1 Turn entries whose file is gone into grey ones in the clean-up; verify unit tests written first: deleted in the gallery, period, space, never in "already downloaded", reuse or a send, kept after a reload, and no lookup for grey ones
- [x] 3.2 Drop grey entries once the item is there again with that action, and on "Remove", with undo; verify unit tests written first, also for another quality and for a download that finishes before "Undo"

## 4. The list

- [x] 4.1 Show grey rows, single and in groups, with their text and button; verify UI tests written first, one for each scenario about the list, that rows stay equally high, and that a screen reader hears "File deleted"
- [x] 4.2 Let "Download again" and a tap share the link again; verify unit tests of the link chosen written first, and on the emulator for a video, a song of a playlist, a post and a removed video
- [x] 4.3 Count and send only files in a selection; verify UI tests written first

## 5. Settings

- [x] 5.1 Offer "No limit" for both; verify unit tests written first: nothing is deleted, readings of links end after a month and are not all deleted at the start, files that no record knows go after a month
- [x] 5.2 Show the space taken and the space left, and name the period after what it does now; verify a UI test written first, and that no other text still promises that entries disappear

## 6. Integration

- [x] 6.1 Install over the released version with files in its list; verify that all are still listed and can be sent
- [x] 6.2 On the emulator, delete a saved file in the gallery and set the phone's date eight days ahead; verify that both rows are grey and can be downloaded again
- [x] 6.3 Look at the list and the settings on the emulator at 360 x 640 dp, with the largest text, in light and dark
- [x] 6.4 Run the full test suite, repeat 6.2 in the minified release build, and check the size of the APKs

## Follow-ups

- [ ] On a device that YouTube accepts: "Download again" for a song of a Spotify playlist opens the sheet for that song alone, with its artist, and for a deleted group the whole playlist. YouTube refuses the emulator, so only
  SoundCloud, Reddit and X were tried there.
- [ ] On a phone: does the grey look right, next to rows with a file and in the dark? Seen on the emulator only.
- [ ] On a slow phone with a long list: adding one of 5,000 entries takes about 40 ms on the emulator, close to the limit of 50 ms.
- The clean-up asks Android for each saved file by itself, about 0.4 ms each, and saved entries now stay for good. Asking for all at once would help if starting Ferry gets slow.
- If Android's media store fails to answer for a moment, the clean-up takes a saved file for deleted, and the entry stays grey although the file is there. Before this change such an entry disappeared.
- The empty list still says "Nothing downloaded lately", though entries no longer end by themselves. An existing test expects these words, so changing them needs a yes.
- A Reddit share link is stored as it was shared, not as the address of the post.
