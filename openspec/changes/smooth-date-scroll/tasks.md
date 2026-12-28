# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building
- [x] 1.2 The user reads what changed with the strip on 2026-12-28 and says yes to building it

## 2. Measuring

- [x] 2.1 A script that moves the handle at each scale in a test app with 5,000 made-up files, and reads the frame times; note the numbers from before here, from a phone, also with a slowed-down processor
- [x] 2.2 Record what the slow frames do, and note the parts that cost most

Before, 2026-12-28, on a fast phone with 120 Hz, compiled as a whole, charging and warm; from the top to the end and back in four seconds, where 480 frames are possible:

| Scale | Frames | Whole frame, median | UI thread, median / 95th |
|---|---|---|---|
| small | 472 | 10 ms | 3 / 8 ms |
| medium | 242 | 28 ms | 12 / 17 ms |
| large | 88 to 104 | 75 to 90 ms | 34 to 40 / 47 to 60 ms |
| large, only the four small cores | 24 | 329 ms | 146 / 157 ms |

- The whole frame also counts the time it waits. Next to no frame was done within 8 ms, not even at the small scale.
- The numbers vary: a first run right after installing had about half as many frames (222, 52, 43). So compare only runs made in turns, and more than one.
- At the large scale the UI thread spends 27 % on composing rows anew, 18 % on laying out text, 11 % on drawing icons, 8 % on applying these changes and 8 % on telling an accessibility service about them, which was on. The shares overlap. `AnimatedVisibility` takes 4 %, the pictures 3 %, formatting dates 2 %.

The strip of the test app, 2026-12-28, on the same phone, two runs each in turns with the state before; the UI thread in the last 120 frames:

| Scale | Frames before | Frames with the strip | UI thread before, median / 95th | UI thread with the strip, median / 95th |
|---|---|---|---|---|
| small, no strip | 476, 476 | 477, 478 | 3 / 7 to 8 ms | 3 / 6 ms |
| medium | 357, 353 | 437, 429 | 7 / 14 to 16 ms | 6 / 8 ms |
| large | 115, 114 | 454, 465 | 31 / 42 to 44 ms | 6 / 7 to 8 ms |

- The strip ran at 21 screens a second, and the list stood 40 to 120 ms after the last gap.
- Over a whole flight 95 of 100 frames took the UI thread 8 to 10 ms at most, single ones up to 25 ms. The whole frame is still hardly ever done within 8 ms, as at the small scale.

## 3. Faster

- [x] 3.1 Do not load pictures that fly past; verify a test written first: each scenario
- [x] 3.2 Try to make rows cheaper; no step helped, so none stayed
- [x] 3.3 Measure the strip of the test app on a phone, in turns with the state before; note the numbers here and settle the open question
- [x] 3.4 Choosing rows and speed as plain Kotlin: groups, order, both ends, turning, braking, pace from measured times; verify unit tests written first
- [x] 3.5 The strip in the list, from taking over to landing; verify UI tests written first: each scenario
- [ ] 3.6 Add the rules for the compiler; verify that they are in the release APK, and compare a phone or emulator that compiles only by such rules
- [x] 3.7 Compare with the goal. If it is missed, tell the user the numbers and ask before anything else

The strip in Ferry itself, 2026-12-28, on the same phone, one run each; the UI thread in the last 120 frames:

| Scale | Frames before | Frames with the strip | UI thread before, median / 95th | UI thread with the strip, median / 95th |
|---|---|---|---|---|
| Small | 474 | 474 | 3 / 8 ms | 3 / 7 ms |
| Medium | 356 | 432 | 7 / 17 ms | 6 / 12 ms |
| Large | 114 | 408 | 30 / 43 ms | 7 / 11 ms |

The goal of 10 ms is missed at the medium and the large scale, and at the large one there are fewer frames than in the test app. Why is not known. The user was told and finds it good enough (2026-12-28), so it is not looked into further.

## 4. Integration

- [ ] 4.1 Run the full test suite and look at it in the minified release: the strip in both lists and in a search, running downloads at the top, both ends, light and dark, right to left, large text
- [ ] 4.2 The user tries it on a phone

## Follow-ups

- The test app with the strip is kept outside the repository, in `../ferry-strip-test`. Its code is a model, not to be copied as it is.
- In the test app the pace can change in small steps, as some speeds are avoided. If that shows on a phone, let it change gently.
- `BackToTopTest`, `with animations off nothing springs in groups, on a page and in a search`, failed once on a busy computer and then passed four times: its `search()` waits for a row that is there before the search already. Not part of this change.
- On an emulator that managed only about 10 frames a second, the strip still ran in order. How fast it lands there since frames that take long count in full is checked by unit tests only.
- Of 3.6, the rules are in the release APK (`assets/dexopt/baseline.prof`) and Android accepts them (`speed-profile`). How smoothly it runs compiled only that way was not compared.
- Of 4.1, all was looked at in the minified release on an emulator except running downloads at the top during a flight: the download ended too soon. Both ends were seen on a phone while measuring.
- After turning round in full flight, rows of both places stand on the screen for about one screen, so for that long they are not in order. That is how `design.md` has it; the requirement "Its rows SHALL stay in the order of the list" does not name this exception.
