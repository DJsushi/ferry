# Tasks

## 1. Finding

- [ ] 1.1 Archive `keep-links` and `show-dates`, which this change builds on; verify that `openspec validate search-recent --strict` passes afterwards
- [x] 1.2 Move `Search` to a package of its own and let it take any number of texts for each entry; verify that its tests pass with only their calls adapted, and new unit tests written first: words spread over title, artist, post and site
- [x] 1.3 Tell which entries fit text and chips, which chips are offered, and which shares stay one row; verify unit tests written first, one for each scenario about them

## 2. The search

- [x] 2.1 Add icon, field and going back; verify UI tests written first: the place in the list kept, also after a page, a file and a turned screen, and that "Paste link" is away
- [x] 2.2 Add the chips and "Clear filters"; verify UI tests written first, and that a screen reader tells which are chosen
- [x] 2.3 Show the results with marked letters and dates; verify UI tests written first: groups, single files, grey entries, a download that finishes meanwhile
- [x] 2.4 Keep text and chips still while selecting; verify UI tests written first: remove with "Undo", send, back

## 3. Integration

- [ ] 3.1 Measure on the emulator with 5,000 entries how long opening the search and typing a letter take; verify that no frame waits for it, and note the numbers in `design.md`
- [ ] 3.2 Look at it on the emulator at 360 x 640 dp with the keyboard open, with the largest text, in light and dark
- [ ] 3.3 Run the full test suite, search in the minified release build, and check that the list of a playlist's songs still finds as before

## Follow-ups
