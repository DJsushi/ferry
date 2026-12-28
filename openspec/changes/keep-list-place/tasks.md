# Tasks

## 1. Settings and back

- [x] 1.1 Keep the list's screen while the settings show; verify UI tests written first: each scenario, also a search and a selection, and that a turned screen still keeps them

## 2. Groups and files

- [x] 2.1 Tell the row of the other list that belongs to a row; verify unit tests written first: group, file, failures of a share, header, running share
- [x] 2.2 Go there when the switch is used; verify UI tests written first: each scenario, also at the end of the list, and that existing tests about places still pass

## 3. Integration

- [x] 3.1 Run the full test suite and try both on the emulator with the long made-up list and with animations on and off

## Follow-ups

- Tried on a phone by the user on 2026-12-28 in the minified release, both the way back from the settings and the switch between groups and files: works as expected.
- [ ] While the settings show, the list's place is kept as a row's number, not as the row itself. When rows come in above it meanwhile, as a download starts or ends, the list comes back that many rows further up. The same after a turned screen, as before. Decide whether that is worth more code.
- [ ] `design.md` says that both lists have the same headers. That is not so when a single file of an older share is sent again: the share moves to that day with all its files, while in the list of files the others stay below the old header, which the groups may not have. The code then goes by the row below that header. Say so in `design.md`.
- [ ] A share of which some files failed: from its group the switch leads to its first row in the list of files, which may be the one for its failures. The table in `design.md` says "its first file".
- [ ] The topmost row also decides when only a strip of it shows below the header. If that is a share with many files, the row that stands out as the first one is further down in the list of files. Try on a phone whether it feels right, or whether the first row that shows for the most part should decide.
- [x] A tap on a real notification while the settings are open opens the page of its share. Checked on the emulator in the minified release, with a save that was still running.
- [ ] `FailedScreenTest`, "one failed song is found alone…", failed once in four full runs with "performMeasureAndLayout called during measure layout": Compose drew on the thread of the search while the test drew too. Only in tests: their clock goes on with the search on its background thread, the app goes back to the main thread. See whether it comes back.
