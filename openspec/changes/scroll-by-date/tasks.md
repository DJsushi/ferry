# Tasks

## 1. The movement first

- [x] 1.1 Archive `show-dates`, which this change builds on; verify that `openspec validate scroll-by-date --strict` passes afterwards
- [x] 1.2 The user tries `mockup.html` on a phone and says whether plate, labels, distances and hint are right; note what changes in `design.md`. Done on 2026-12-28, with snapping, arrows and the small scale at 3. The user said yes to
  building
- [x] 1.3 Write the pure parts: place for a row and back, taken from the prototype; one scale through a height and a place, and back; the change between scales; which labels are shown; where the plate stands and how far it gives way. Verify unit tests written
  first: ends of the list, exact at the small scale, there and back, no jump when moving sideways or changing the scale, no switching back and forth, rows added while held, a part without a date, days, months, years, one year only, the plate never further in than 14 dp past its last place
- [x] 1.4 Build handle, plate, labels and hint with these, and give the user a test build with a long made-up list; verify that they are content with it on a phone, and note the final numbers in `design.md`. Nothing below starts before

## 2. Handle

- [x] 2.1 Show the handle from three screens on and hide it after two seconds; verify UI tests written first: long, short, a share's page, results of a search, above "Paste link", right-to-left languages
- [x] 2.2 Scroll by jumping to rows; verify UI tests written first for the scenarios about scrolling, also that running rows are as high as others with normal and largest text, and measure on the emulator with 5,000 rows that fast scrolling does not stutter
- [x] 2.3 Reserve the handle's area and ignore back while it is held; verify UI tests written first, and by hand with gestures and with buttons, from both edges, also right as the handle appears and vanishes

## 3. Plate, labels and hint

- [x] 3.1 Show plate and labels in the theme's colours, with the arrows, the snapping, the zoom and the vibration; verify UI tests written first for the scenarios about both, and by looking at screenshots in light and dark and with the largest text
- [x] 3.2 Change plate and labels at once with animations off; verify a UI test written first
- [x] 3.3 Show the hint until it was understood, three times at most; verify unit tests of the rule and UI tests written first, also after a restart
- [x] 3.4 Hide all of it from screen readers and leave a selection alone; verify UI tests written first

## 4. Integration

- [ ] 4.1 On a phone, try it with the left and the right hand, while a download adds a row, and while the screen turns
- [x] 4.2 Run the full test suite and try the handle in the minified release build
- [ ] 4.3 Ask the user whether the branch `scroll-by-date` with the first prototype can go

## Follow-ups

- The first prototype, with the blob, is on the local branch `scroll-by-date`; its last commit ("DO NOT MERGE") holds the test build that installs beside Ferry, which 1.4 can use again. Nothing of it is on `master`.
- 1.4: the user tried it on a phone on 2026-12-28 and is content, after a repair of the snapping and with the scales further apart. The test app, with a made-up list and sliders for the numbers, stays on the local branch `scroll-by-date-2`
  for later fine-tuning (`./gradlew :app:assembleScrollDebug`, with `-Pfast` without minifying); the user wants it kept.
- Parts 2 and 3: the handle came over from the test build, so most of its UI tests (`ScrollByDateTest`) were written after it, not first. That they can fail was checked by breaking the handle on purpose. The tests of the hint's rule were written first.
- 2.2: running rows are not as high as others with the largest text, so their height counts on its own. While running downloads filled the first screen no handle showed; repaired. Smoothness: over 9,001 frames of real scrolling through some
  2,500 shares on a phone, 90 % were done within 15 ms and 3.3 % came late. On the emulator, which draws in software, 12,000 shares scroll through, with slower frames than an ordinary fling.
- 4.1: turning the screen, also while the handle is held, and rows that arrive meanwhile were checked on the emulator in the minified release.
- 4.2: 934 tests, none failed; the handle works in the minified release on Android 17 and Android 9.
- [ ] On a phone the handle sometimes let go although the finger was still down, at the small scale, close to the edge. Cause unknown and nothing was changed for it; on 2026-12-28 it did not come back, also not in a hold of 85 seconds, and drags along
  the edge on the emulator are fine. Suspected: the phone's own filter for the hand that holds it. If it comes back: the test app logs whether the finger was lifted or the system took the touch (`adb logcat -s FerryTouch`).
