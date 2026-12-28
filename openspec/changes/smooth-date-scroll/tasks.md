# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building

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

## 3. Faster

- [x] 3.1 Do not load pictures that fly past; verify a test written first: each scenario
- [ ] 3.2 Make rows cheaper, one part after the other; verify each with 2.1 and the existing tests
- [ ] 3.3 Add the rules for the compiler; verify that they are in the release APK, and compare a phone or emulator that compiles only by such rules
- [ ] 3.4 Compare with the goal. If it is missed, tell the user the numbers and ask before anything else

## 4. Integration

- [ ] 4.1 Run the full test suite and look at the rows in the minified release: selecting, retrying, a file that goes, light and dark
- [ ] 4.2 The user tries it on a phone

## Follow-ups
