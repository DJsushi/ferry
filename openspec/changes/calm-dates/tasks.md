# Tasks

## 1. Before anything is built

- [x] 1.1 The user looks at `mockup.html` and the list of tests below, and says yes to building

These existing tests expect what goes away. Only what they expect of a row's time, its place and the second line changes:

- `DatesTest`: the time below a date in three tests. All tests of a row's time get one text in place of a list.
- `RecentDatesTest`: the time below a date in "a row says its time below a day…" and "a long title leaves room for the time", and the place in "without the button the time keeps away from the edge".
- `FailedScreenTest`: one call of the function that changes.
- The second line, as "reddit.com · Sent · Video · 720p · MP4": seven checks in `RecentScreenTest`, five in `FailedScreenTest`, five in `RecentDatesTest` and one in `RunningScreenTest`.

## 2. The list

- [x] 2.1 Tell the one text of a row from its time; verify unit tests written first: the seventh and the eighth day, 12 and 24 hours, a second language, a time in the future
- [x] 2.2 Show it in the list and in the results of a search, level with the button; verify UI tests written first: each scenario, the middle of both at the same height, also that rows stay equally high and that nine rows and three headers fit
- [x] 2.3 Keep the space of the button in rows without one; verify a UI test written first, also while selecting

## 3. The second line

- [ ] 3.1 Tell which parts the second line has; verify unit tests written first: video, song, photo, deleted, failed, a share with the same and with different choices, all and some saved, only sent, a site without a logo
- [ ] 3.2 Show the logo on the picture and the parts with their icons; verify UI tests written first: each scenario, what a screen reader reads, both corners with a number, a language written from right to left, rows as high as before

## 4. Integration

- [ ] 4.1 Run the full test suite and look at the list in the minified release on the emulator, in light and dark and with the largest text
- [ ] 4.2 Give the user a build to look at on a phone, and wait for their yes before the release

## Follow-ups
