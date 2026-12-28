# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building

## 2. Back to the top

- [x] 2.1 The tab; verify UI tests written first: each scenario, list, page and search
- [x] 2.2 The button, and "Paste link" as an icon; verify UI tests written first: each scenario, what a screen reader reads, both lists

## 3. Integration

- [x] 3.1 Run the full test suite and look at it in the minified release on the emulator: 360 dp with the largest text, light and dark, right to left, with the handle for scrolling by date
- [ ] 3.2 The user tries it on a phone: whether arrow and "Paste link" are mixed up

## Follow-ups

- On a page only slightly longer than four screens the arrow may come just as the end is reached. It then covers the last row's button until the page is scrolled a little further, as the buttons of a selection already do. Known limit, seen in the code and not looked at on a phone.
