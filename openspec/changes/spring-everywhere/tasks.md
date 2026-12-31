# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building (2026-12-31)

## 2. The spring

- [x] 2.1 At the end of the recent downloads, in the list, a page and a search; verify UI tests written first, and change the test that says the opposite
- [x] 2.2 In the list of all items of a link and in the settings, at both ends; verify UI tests written first: each scenario

## 3. Integration

- [x] 3.1 Run the full test suite and look at it in the minified release on the emulator
- [ ] 3.2 The user tries it on a phone: the ends of all lists, and the last row beside "Paste link"

## Follow-ups

- Checked on 2026-12-31 with the minified release on the newest emulator only, the settings with the largest text at 360 dp. With the animations slowed down ten times, the recent downloads, a playlist with 182 videos and the settings went 23 to 24 dp too far at their end and swung back once. Its real speed can only be judged on a phone, as the emulator draws too few frames.
- The settings are short: with normal text a finger often leads them to their end by itself, and then Android's stretch shows, as the spec says.
