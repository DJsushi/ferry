# Tasks

## 1. Before anything is built

- [x] 1.1 Archive `keep-links`, which this change builds on; verify that `openspec validate show-dates --strict` passes afterwards
- [x] 1.2 Tell the user which existing tests have to change, and wait for a yes. Known so far: the two checks in `RecentScreenTest` for "3 items · instagram.com · Sent"

## 2. Dates

- [x] 2.1 Tell the header and the texts of a row from its time; verify unit tests written first: each kind of header, midnight, the turn of the year, another time zone, 12 and 24 hours, a second language, a time in the future

## 3. The list

- [x] 3.1 Divide both lists by headers that stay at the top, with their changes animated like those of rows; verify UI tests written first: each scenario about headers, and that going back from a share's page leads to the same place
- [x] 3.2 Show the time on each row; verify UI tests written first, also that rows stay equally high and that nine rows and three headers fit
- [ ] 3.3 Take the number out of the second line and let screen readers read it from the picture; verify UI tests written first, also for a group without a title
- [x] 3.4 Pass over headers when dragging, also while the list scrolls by itself; verify UI tests written first
- [x] 3.5 Show the date on a share's page; verify UI tests written first: sent once, sent again on another day, an entry of an older version without the first time

## 4. Integration

- [x] 4.1 Look at a full and a nearly empty list on the emulator at 360 x 640 dp, with the largest text, in light and dark; show the user the screenshots
- [x] 4.2 Run the full test suite and look at the list in the minified release build

## Follow-ups

- [ ] 3.3 needs a yes. Two more checks in `RecentScreenTest`, from `keep-links`, expect the number in the second line: "3 items · 1 deleted · instagram.com · Sent" and "3 items · Files deleted · instagram.com · Sent".
  By the spec they would become "1 deleted · instagram.com · Sent" and "Files deleted · instagram.com · Sent". Until then groups with a deleted file keep their number there, and a screen reader hears it from there only. All
  other groups follow the spec. After the yes: drop `|| gone == 0` in `groupDetails` and `&& files.none { it.gone }` where the row gets its `count`, both in `RecentScreen.kt`.
- [ ] The user looks at the screenshots of 4.1. Seen on the emulator only, with made-up titles and without pictures: a full list, a page of a share and a nearly empty list at 360 x 640 dp, light and dark, normal and largest
  text. With the largest text about ten letters of a title are left beside the time.
- [ ] On a phone with TalkBack: a group's row is read with its number once. On the emulator the number was found on the picture as "9 items", but not listened to.
- When the first rows of the list are removed and brought back with "Undo", the list stays where it was and they are above it, out of sight until the user scrolls up. A list that is longer than the screen did this before
  this change too.
- Checked with 5,000 entries in the minified build: scrolling is as smooth as before.
