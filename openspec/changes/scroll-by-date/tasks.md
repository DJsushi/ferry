# Tasks

## 1. The movement first

- [ ] 1.1 Archive `show-dates`, which this change builds on; verify that `openspec validate scroll-by-date --strict` passes afterwards
- [ ] 1.2 Write the pure parts: place for a row and back, speed by the finger's way inwards, factor of each speed; verify unit tests written first: ends of the list, exact when slow, no jump when moving sideways, no switching back and forth between speeds
- [ ] 1.3 Build handle and blob with these and the shape and springs of `mockup.html`, and give the user a test build with a long made-up list; verify that they are content with speeds, springs and size on a phone, and note the final numbers in `design.md`. Nothing below starts before

## 2. Handle

- [ ] 2.1 Show the handle from three screens on and hide it after two seconds; verify UI tests written first: long, short, a share's page, above "Paste link", right-to-left languages
- [ ] 2.2 Scroll by jumping to rows; verify a UI test written first for the scenarios about scrolling, and measure on the emulator with 5,000 rows that fast scrolling does not stutter
- [ ] 2.3 Reserve the handle's area and ignore back while it is held; verify UI tests written first, and by hand with gestures and with buttons, from both edges, also right as the handle appears and vanishes

## 3. Blob

- [ ] 3.1 Draw the blob in the theme's colours, from handle to blob and back, with month, arrows and vibration; verify by looking at screenshots of each stage, in light and dark and with the largest text, and with a UI test written first that the handle is back before it disappears
- [ ] 3.2 Show only month and arrows with animations off; verify a UI test written first
- [ ] 3.3 Hide both from screen readers and leave a selection alone; verify UI tests written first

## 4. Integration

- [ ] 4.1 On a phone, try it with the left and the right hand, while a download adds a row, and while the screen turns
- [ ] 4.2 Run the full test suite and try the handle in the minified release build

## Follow-ups

- [ ] 1.1 `show-dates` is built but not archived, as two test expectations wait for a yes. Its requirements do not overlap with this change, and `openspec validate scroll-by-date --strict` passes. Archive it before this one.
- [ ] 1.3 The user tries the prototype on a phone and says whether speeds, springs and size are right. It is on the local branch `scroll-by-date`, where 1.2 is done and ticked; nothing of it is on `master`.
  Test build: `git switch scroll-by-date`, then `./gradlew :app:assembleScrollDebug`, gives `app/build/outputs/apk/scrollDebug/app-arm64-v8a-scrollDebug.apk`. It installs beside Ferry as "Ferry scroll test", with some
  4,000 made-up files and no network. Its Settings tab changes the numbers until the app is closed. The numbers are in `ui/DateScroll.kt` (speeds) and `ui/DateHandle.kt` (springs and size). To judge:
  - Is the slow speed exact enough, and do the medium and the fast one start at the right distance inwards?
  - Do the springs feel right: growing, following the finger, the foot that lags behind, shrinking back?
  - Is the blob large enough to be read beside the thumb, and not too large? Does it feel right with the left hand too?
  - At the very bottom the blob goes behind "Paste link", which covers its lower arrows at the fast speed.
- [ ] Take the last commit of the branch ("DO NOT MERGE") out before anything goes to `master`: it is the test build and makes the numbers changeable.
- The prototype shows the handle, reserves its area and ignores back, as it could not be tried otherwise, but without the tests of sections 2 and 3. Open there: languages from right to left, the largest text, animations turned
  off (3.2), and a back gesture from the opposite edge while the handle is held, of which only the back button was tried on the emulator.
