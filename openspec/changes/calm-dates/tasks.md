# Tasks

## 1. Before anything is built

- [ ] 1.1 The user looks at `mockup.html` and the list of tests below, and says yes to building

These existing tests expect what goes away. Only what they expect of a row's time and its place changes:

- `DatesTest`: the time below a date in three tests. All tests of a row's time get one text in place of a list.
- `RecentDatesTest`: the time below a date in "a row says its time below a day…" and "a long title leaves room for the time", and the place in "without the button the time keeps away from the edge".
- `FailedScreenTest`: one call of the function that changes.

## 2. The list

- [ ] 2.1 Tell the one text of a row from its time; verify unit tests written first: the seventh and the eighth day, 12 and 24 hours, a second language, a time in the future
- [ ] 2.2 Show it in the list and in the results of a search; verify UI tests written first: each scenario, also that rows stay equally high and that nine rows and three headers fit
- [ ] 2.3 Keep the space of the button in rows without one; verify a UI test written first, also while selecting

## 3. Integration

- [ ] 3.1 Run the full test suite and look at the list on the emulator, in light and dark and with the largest text
- [ ] 3.2 Give the user a build to look at on a phone, and wait for their yes before the release

## Follow-ups
