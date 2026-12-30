# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building, also to changing the list of tests below (yes on 2026-12-30)

These existing tests expect "Deleted". Only that word, or the chip for it, changes: to "Cleaned up" for files that were sent, to "File missing" or "2 missing" for saved ones:

- `DetailsTest`: "deleted stands in place of saved and sent", for the sent file.
- `RecentScreenTest`: "a file that is gone is a grey row in its place…", "a group with some files left sends those…" and "a group without any file is one grey row…".
- `RecentSearchTest`: "deleted ones without text", "failed ones have a chip…", "the chips stand by kind…" and "a kind that cannot tell the entries apart has no chips".
- `RecentSearchScreenTest`: "deleted ones without text, and what was done" and "all deleted ones are removed by dragging over them…"; for saved files "a grey entry is found too…", "a turned screen and the settings keep the search on a page…" and "only what can tell the entries apart is offered".
- `RowLooksTest`: "some of nine files were deleted" and "with large text the line is cut off at its end", both saved.
- `FailedScreenTest`: "failed and deleted" and "the chip leaves the failed ones…", both saved.

## 2. The question

- [x] 2.1 Tell which files new limits would delete, with the function that the clean-up uses; verify unit tests written first: period, space, both, no limit, saved files, the share that was sent last, nothing to delete
- [x] 2.2 Ask in the settings; verify UI tests written first: each scenario, both settings, one file and several

## 3. Cleaned up

- [ ] 3.1 Tell cleaned up from missing; verify unit tests written first: sent, saved, some and all of a share, both in one share, with failed ones
- [ ] 3.2 Show it with the brush, and add the choice in the menu; verify UI tests written first: each scenario, what a screen reader reads, "Download again" on a cleaned-up file and on a group

## 4. Download all again

- [ ] 4.1 Fetch the missing files of a share the way a retry does; verify tests written first: each scenario, sent and saved, one that fails, one without a link, a link that needs an account
- [ ] 4.2 Show the button on the page; verify UI tests written first: one missing, several, all, together with failed ones, while selecting

## 5. Integration

- [ ] 5.1 Run the full test suite and try it in the minified release on the emulator: a shorter period with files that are too old, also after an update from the last release, light and dark

## Follow-ups

- Ferry asks only when a limit gets lower. A file that got too old while Ferry was open goes without a question when the other limit is raised, as in the usual clean-up.
- After a turned screen the files are counted again, so the question may be away for a moment. "Delete" deletes what is over the limits at that moment.
- Still to look at on the emulator: the question while the sheet with the choices slides away, and a really turned screen.
