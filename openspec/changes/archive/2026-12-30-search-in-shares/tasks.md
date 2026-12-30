# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building, also to changing these two existing tests: in `RecentScreenTest`, "the question mark opens the help, but not over a group or a selection" (it moves to the settings), and in `RecentSearchScreenTest`, "an empty list has no search, nor has a share's page"
  (the page has one now)

## 2. Icons

- [x] 2.1 Put the search icon on the right and the question mark into the settings, and name the settings in `README.md`; verify UI tests written first: both places, also in a language written from right to left, help and back, no search with an empty list

## 3. Search on a page

- [x] 3.1 Find among the files of one share by title and artist only; verify unit tests written first: a word of the post's title, a typo, chips that can tell apart
- [x] 3.2 Search on the page; verify UI tests written first: each scenario, also a failed song with "Retry", a turned screen, a notification meanwhile, and no icon while it downloads

## 4. Integration

- [x] 4.1 Run the full test suite and try it in the minified release on the emulator with a share of 100 files, also at 360 dp and with the largest text

## Follow-ups

- The pictures in `docs/` for the README show the old icons.
- [ ] When some items of a share failed and all others were saved, its search offers "Saved" beside "Failed", as the list does, since nothing was sent or saved of a failed one. "Saved" hardly helps there. Decide whether to leave it out.
- [ ] Not looked at on Android 9, on a phone and with TalkBack itself.
- Before this change the page of a share came back at its top after a turned screen. Now it comes back where it was, as its place is kept beside its search.
