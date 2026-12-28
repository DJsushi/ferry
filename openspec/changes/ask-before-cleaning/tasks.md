# Tasks

## 1. Before anything is built

- [ ] 1.1 The user reads the proposal and says yes to building, also to changing the list of tests below

These existing tests expect "Deleted" for files that were sent. Only that word, or the chip for it, changes:

- `DetailsTest`: "deleted stands in place of saved and sent", for the sent file.
- `RecentScreenTest`: "a file that is gone is a grey row in its place…", "a group with some files left sends those…" and "a group without any file is one grey row…".
- `RecentSearchTest`: "deleted ones without text", "failed ones have a chip…", "the chips stand by kind…" and "a kind that cannot tell the entries apart has no chips".
- `RecentSearchScreenTest`: "deleted ones without text, and what was done" and "all deleted ones are removed by dragging over them…".

## 2. The question

- [ ] 2.1 Tell which files new limits would delete, with the function that the clean-up uses; verify unit tests written first: period, space, both, no limit, saved files, the share that was sent last, nothing to delete
- [ ] 2.2 Ask in the settings; verify UI tests written first: each scenario, both settings, one file and several

## 3. Cleaned up

- [ ] 3.1 Tell cleaned up from deleted; verify unit tests written first: sent, saved, some and all of a share, both in one share, with failed ones
- [ ] 3.2 Show it with the brush, and add the chip; verify UI tests written first: each scenario, what a screen reader reads, "Download again" on a cleaned-up file and on a group

## 4. Integration

- [ ] 4.1 Run the full test suite and try it in the minified release on the emulator: a shorter period with files that are too old, also after an update from the last release, light and dark

## Follow-ups
