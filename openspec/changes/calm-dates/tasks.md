# Tasks

## 1. Before anything is built

- [ ] 1.1 The user looks at `mockup.html` and the list of tests below, and says yes to building
- [ ] 1.2 Say in `scroll-by-date` that headers lead a screen reader to every month; verify that `openspec validate --all --strict` passes

These existing tests expect what goes away. Only their expectations about headers and times change:

- `DatesTest`: the headers "Yesterday" and those of single days in six tests, and the date with a time below it in three.
- `RecentDatesTest`: headers of single days in three tests, "Yesterday" after midnight and after a night in the background, the date with the time below it in two, and the place of the time without a button in one.
- `FailedScreenTest`: one call of the function that changes.

## 2. The list

- [ ] 2.1 Tell the header and the one text of a row from its time; verify unit tests written first: today, yesterday, the seventh and the eighth day, midnight, the turn of the year, another time zone, 12 and 24 hours, a second language, a time in the future
- [ ] 2.2 Show both in the list and in the results of a search; verify UI tests written first: each scenario, also that the list does not move at midnight, that rows stay equally high and that nine rows and three headers fit
- [ ] 2.3 Keep the space of the button in rows without one; verify a UI test written first, also while selecting

## 3. Integration

- [ ] 3.1 Run the full test suite, and try the handle and the switch between "Groups" and "Files" on the emulator with the long made-up list, in light and dark and with the largest text
- [ ] 3.2 Give the user a build to look at on a phone, and wait for their yes before the release

## Follow-ups
