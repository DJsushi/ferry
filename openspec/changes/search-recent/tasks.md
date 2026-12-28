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

- [x] 3.1 Measure on the emulator with 5,000 entries how long opening the search and typing a letter take; verify that no frame waits for it, and note the numbers in `design.md`
- [x] 3.2 Look at it on the emulator at 360 x 640 dp with the keyboard open, with the largest text, in light and dark
- [x] 3.3 Run the full test suite, search in the minified release build, and check that the list of a playlist's songs still finds as before

## Follow-ups

- [ ] 1.1 is half done: `keep-links` is archived, `show-dates` is built but waits for the user's yes to two checks (see its Follow-ups). Its changes are to other requirements than this one's, and
  `openspec validate search-recent --strict` passes without it.
- [ ] The user looks at the screenshots of 3.2. Seen on the emulator only, with made-up titles and without pictures: the search just opened, with results, with nothing found, while selecting and after leaving it, at 360 x 640 dp,
  light and dark, normal and largest text. With the largest text the field's label is cut off ("Search title, artist …") and one or two rows fit above the keyboard.
- [ ] On a phone with TalkBack: the number of finds is said once typing pauses, also after choosing a chip, and chosen chips are read as chosen. The tests found both, but nobody listened to them.
- [ ] On a slow phone with a long list: how long typing takes. On the emulator the results of a letter come within a tenth of a second with 5,000 entries.
- While the keyboard is open, Android's back closes that first and only the next one ends the search. The arrow ends it at once.
- A tap on a notification ends the search, as it ends a selection: going back from the page has to lead to the list, and a share without a page has to be at the top of it.
- With no text and no chip, the open search can be scrolled on its own; leaving it leads back to where the list was before.
- A result does not show why it was found when that was by its artist, its site or, for a single file, the title of its post. The rows do not show the artist.
