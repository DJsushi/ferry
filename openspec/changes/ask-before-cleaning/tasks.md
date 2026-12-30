# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building, also to changing the list of tests below (yes on 2026-12-30)

These existing tests expect "Deleted". Only that word, or the chip for it, changes: to "Cleaned up" for files that were sent, to "File missing" or "2 missing" for saved ones:

- `DetailsTest`: "deleted stands in place of saved and sent", for the sent file.
- `RecentScreenTest`: "a file that is gone is a grey row in its place…", "a group with some files left sends those…" and "a group without any file is one grey row…".
- `RecentSearchTest`: "deleted ones without text", "failed ones have a chip…", "the chips stand by kind…" "a kind that cannot tell the entries apart has no chips" and, agreed later on 2026-12-30, "without text and choices each number is that of the whole list".
- `RecentSearchScreenTest`: "deleted ones without text, and what was done" and "all deleted ones are removed by dragging over them…"; for saved files "a grey entry is found too…", "a turned screen and the settings keep the search on a page…" and "only what can tell the entries apart is offered".
- `RowLooksTest`: "some of nine files were deleted" and "with large text the line is cut off at its end", both saved.
- `FailedScreenTest`: "failed and deleted" and "the chip leaves the failed ones…", both saved.

## 2. The question

- [x] 2.1 Tell which files new limits would delete, with the function that the clean-up uses; verify unit tests written first: period, space, both, no limit, saved files, the share that was sent last, nothing to delete
- [x] 2.2 Ask in the settings; verify UI tests written first: each scenario, both settings, one file and several

## 3. Cleaned up

- [x] 3.1 Tell cleaned up from missing; verify unit tests written first: sent, saved, some and all of a share, both in one share, with failed ones
- [x] 3.2 Show it with the brush, and add the choice in the menu; verify UI tests written first: each scenario, what a screen reader reads, "Download again" on a cleaned-up file and on a group

## 4. Download all again

- [x] 4.1 Fetch the missing files of a share the way a retry does; verify tests written first: each scenario, sent and saved, one that fails, one without a link, a link that needs an account
- [x] 4.2 Show the button on the page; verify UI tests written first: one missing, several, all, together with failed ones, while selecting
- [x] 4.3 A tap on a group without any file opens its page; verify UI tests written first: the button for all, "Download again" on the row, a single file, a group without a link. In `RecentScreenTest`, "a group without any file is one grey row…" changes in what the tap does, and "without a link a grey row has no button, and a tap says why" taps only the single file (both agreed on 2026-12-30)

## 5. Integration

- [ ] 5.1 Run the full test suite and try it in the minified release on the emulator: a shorter period with files that are too old, also after an update from the last release, light and dark

## Follow-ups

- Ferry asks only when a limit gets lower. A file that got too old while Ferry was open goes without a question when the other limit is raised, as in the usual clean-up.
- After a turned screen the files are counted again, so the question may be away for a moment. "Delete" deletes what is over the limits at that moment.
- Checked on 2026-12-30 on the emulator with Android 17, in the minified release, before the last fixes: the update from 0.2.3, the question with a shorter period and a turned screen, rows, search, "Download all again" for sent and saved files, light and dark, 360 dp with the largest text. The full test suite is green with the fixes.
- Still to try for 5.1: the fixes made after that (sent and saved files in one share and their notification, a cancelled one beside one that is no longer online, a question left open while switching tabs), and the question about the account with taps on the real sheet, which needs an account.
- Not tried: the question for less space, which takes more than 500 MB of sent files, Android 9, a phone, a screen reader.
- While an account is paused, missing files of a forgotten public post of that site cannot be downloaded again until the user has looked at the site.
- On Android 7 to 9 without the storage permission, "Download all again" and "Retry" fail for saved files, as neither asks for the permission. The sheet does.
- A missing saved song is downloaded again even if its other edition is in the library, which then holds both. So no file is taken out of another share.
- "Retry" of a failed send can still take a file out of another share, as in 0.2.3: "Same song under another Spotify link" wants it used again, "Retry" says that no other item is touched.
- With the largest text at 360 dp "Cleaned up" is cut off. The brush is a little taller than the other icons.
