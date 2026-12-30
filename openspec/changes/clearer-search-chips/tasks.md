# Tasks

## 1. Before anything is built

- [x] 1.1 The user looks at `mockup.html` and says yes to building, also to changing the list of tests below

These existing tests tap or look at a chip for a single choice. Only the way to it changes: they open the menu first, or look at the chip of its kind. What is found stays as they expect it.

- `RecentSearchScreenTest`: "chips of one kind widen…", "deleted ones without text, and what was done", "text and chip", "a screen reader tells which chips are chosen", "only what can tell the entries apart is offered", "a chip in the way can be cleared", "a turned screen keeps the chips", "all deleted ones are removed by dragging over them…", "while selecting neither the text nor the chips can change…", "a page offers only chips that tell its files apart" and "a turned screen and the settings keep the search on a page…".
- `FailedScreenTest`: "the chip leaves the failed ones, and is there only with some".
- `RecentSearchTest` keeps what it expects.

## 2. The numbers

- [x] 2.1 Count the files for each choice from one look at the text; verify unit tests written first: each scenario, a choice in the same menu, a chosen one that is no longer in the list, on the page of a share
- [x] 2.2 Measure it with 5,000 made-up entries on the emulator in the minified release, and note it in `design.md` beside what `search-recent` measured; verify that no letter takes noticeably longer

## 3. Chips and menus

- [x] 3.1 Tell what a chip says; verify unit tests written first: none, one, two, three, the order of the menu, an address without an app
- [x] 3.2 Show the chips with their menus; verify UI tests written first: each scenario, the keyboard, going back, a turned screen, while selecting, on the page of a share, logos and icons, an address without a logo
- [x] 3.3 "Clear" and "Clear all"; verify UI tests written first: each scenario, and that both are gone without a choice
- [x] 3.4 Tell screen readers; verify UI tests written first: each scenario

## 4. Integration

- [x] 4.1 Run the full test suite and look at it in the minified release on the emulator: light and dark, 360 dp with the largest text, right to left, a menu with all apps, Android 9 and the newest
- [ ] 4.2 The user tries it on a phone

## Follow-ups

- "Clear" stands in every menu, pale without a choice, while `design.md` says it is there only while there is something to clear. Otherwise a menu that fills the screen grew with the first tick and all choices jumped. The user has not decided on it yet, see "Open Questions" in `design.md`.
- On Android 9 the keyboard was still there when the menu was placed, so it covered its chip. The menu now waits for the keyboard, and `MainActivity` has `adjustResize`, without which old versions do not tell how high the keyboard is. Checked on Android 9 and 17, not on the versions between.
