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

- [x] 3.1 Tell which parts the second line has; verify unit tests written first: video, song, photo, deleted, failed, a share with the same and with different choices, all and some saved, only sent, a site without a logo
- [ ] 3.2 Show the logo on the picture and the parts with their icons; verify UI tests written first: each scenario, what a screen reader reads, both corners with a number, a language written from right to left, rows as high as before

## 4. Integration

- [ ] 4.1 Run the full test suite and look at the list in the minified release on the emulator, in light and dark and with the largest text
- [ ] 4.2 Give the user a build to look at on a phone, and wait for their yes before the release

## Follow-ups

- 3.2 and 4.1 wait for one word: rows still end with "File deleted" where the plan says "Deleted". Two checks that are not in the list above expect the old word: `text("Two").assertTextContains("File deleted", …)` in `RecentScreenTest`, "a group with some files left sends those and shows the others in their places",
  and `text("File deleted").assertExists()` in `RecentSearchScreenTest`, "a grey entry is found too, and can be downloaded again". They need the user's yes. Everything else of both tasks is done; with "Deleted" and these two checks changed all 954 tests passed, and the minified release was looked at like that.
- The logos of Facebook and YouTube Music are drawn as discs themselves, like those of Spotify and Reddit; `design.md` names only these two.
- With the largest text a number of two digits covers a part of the logo, and "Saved" or "Deleted" is often cut off.
- Not looked at on Android 9 and with TalkBack itself; what a screen reader gets was read from the accessibility tree.
- The pictures in `docs/` for the README show the old rows.
