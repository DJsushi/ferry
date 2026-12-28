# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building

## 2. Back to the top

- [x] 2.1 The tab; verify UI tests written first: each scenario, list, page and search
- [x] 2.2 The button, and "Paste link" as an icon; verify UI tests written first: each scenario, what a screen reader reads, both lists
- [x] 2.3 The spring at the top; verify UI tests written first: each scenario, list, page and search

## 3. Integration

- [x] 3.1 Run the full test suite and look at it in the minified release on the emulator: 360 dp with the largest text, light and dark, right to left, with the handle for scrolling by date
- [x] 3.2 The user tries it on a phone: whether arrow and "Paste link" are mixed up
- [x] 3.3 Run the full test suite with the spring and look at it in the minified release on the emulator
- [x] 3.4 The user tries the spring on a phone: how far and how fast, and whether it looks like pulling down to refresh

## Follow-ups

- On a page only slightly longer than four screens the arrow may come just as the end is reached. It then covers the last row's button until the page is scrolled a little further, as the buttons of a selection already do. Known limit, seen in the code and not looked at on a phone.
- The spring after a quick scroll was seen on the emulator only for a slow arrival, as it drops many frames. How it feels when fast is for 3.4.
- With "Animations" off a tap on "Files" left both lists at one place in a Robolectric test, also before the spring. On the emulator only the right one was there for a screen reader and on the screen. Not looked into further.
