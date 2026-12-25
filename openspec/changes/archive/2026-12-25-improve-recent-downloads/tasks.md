# Tasks

## 1. Stored record

- [x] 1.1 Store the post's title, the place in the post and the list's mode, and group records by job; verify unit tests for groups, order, old records and a store reload
- [x] 1.2 Remove records at once and files later, with undo; verify unit tests for undo, for the file after the time is over, and for a file shared again meanwhile

## 2. List

- [x] 2.1 Compact rows, the grouped mode and the button that switches; verify Compose UI tests per scenario, an `@Preview` per state, and the number of rows on the emulator
- [x] 2.2 A page per group; verify Compose UI tests for opening, going back and removing the last file
- [x] 2.3 Select, send and remove several with undo; verify Compose UI tests per scenario, and on the emulator that the share menu gets all files
- [x] 2.4 "Groups | Files" at the top, stacked pictures with a count, and the file's own title on the page of an untitled group with one file left; verify Compose UI tests per scenario, and screenshots in light and dark
- [x] 2.5 Name Instagram posts by account and caption; verify unit tests on a real post, and the list on the emulator

## 3. Notifications

- [x] 3.1 Progress with picture, title, item and estimated size, where only the bar moves; verify unit tests of the text, and on the emulator that it stays the same during an item
- [x] 3.2 Finished and failed notifications with picture, contents, size, folder and reason; verify unit tests per scenario, and on the emulator for a send left behind and for a save

## 4. Integration

- [x] 4.1 Run the minified release on API 37 and the debug build on API 28: send a post, send it again as a group, send two files of different posts, remove and undo; verify the APK size stays under 100 MB

## 5. Follow-ups

- [ ] 5.1 The bar falls back to the item's start while its picture and sound are joined, because that step reports no progress; keep it where it was if that bothers
- [x] 5.2 Check on the phone that several files sent from the list arrive in a chat (confirmed by the user on 2026-12-25)
- [ ] 5.3 Check the look of the notifications on the phone
