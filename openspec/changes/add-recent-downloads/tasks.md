# Tasks

## 1. Settle the proposal

- [x] 1.1 Go through "Proposed, not yet confirmed" in `design.md` with the user; verify each point is moved to "Decisions" or changed, and the specs still match

## 2. Remembering downloads

- [ ] 2.1 Store one record per finished send and save, keyed by item and choice; verify unit tests for matching, different link forms, and a store reload
- [ ] 2.2 Keep sent files in `noBackupFilesDir` and serve them from there; verify on the emulator that a send still reaches the share menu
- [ ] 2.3 Clean up by age, then by space, never the newest, together with the file's notification; verify unit tests for each scenario in `media-delivery`

## 3. Reuse

- [ ] 3.1 Reuse a matching file in the fetch job for all four combinations of Save and Send; verify unit tests for the match rules, and on the emulator that a second share downloads nothing
- [ ] 3.2 Show "Already downloaded" in the sheet for a matching choice; verify a Compose UI test that it follows the choice

## 4. Screen and settings

- [ ] 4.1 Build the list with send again, open and remove, and its empty state; verify Compose UI tests per scenario and an `@Preview` per state
- [ ] 4.2 Put the list and the settings side by side when Ferry opens; verify a Compose UI test that both can be reached
- [ ] 4.3 Add period and space to the settings, applied at once; verify unit tests that lowering either one deletes the right files

## 5. Integration

- [ ] 5.1 On the emulator, send, save, send again, remove, and delete a saved file in the gallery; verify the list and the storage used after each step
