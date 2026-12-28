# Tasks

## 1. Before anything is built

- [x] 1.1 Tell the user which existing tests have to change, and wait for a yes. Known so far: in `NotificationsTest` "a stopped save says how much of it is there, and opens the list"

## 2. Notifications

- [x] 2.1 Hand the share over with the intent, for a running download, several saved files and a cancelled save; verify unit tests written first, also that one saved file, "Ready to send" and the offer to sign in lead where they did, and that two notifications do not share one target
- [x] 2.2 Open the page from it, in a Ferry that is closed, open on the list, on another page, on the settings or selecting; verify UI tests written first, one for each scenario, and on the emulator by tapping real notifications

## 3. First start

- [x] 3.1 Decide whether the help comes first; verify unit tests written first: new installation, update, confirmed, left with back, started by a notification
- [x] 3.2 Show the help with "Got it" and without the arrow; verify UI tests written first, also that the button is in sight at 360 x 640 dp with the largest text and covers nothing at the end of the page
- [x] 3.3 On the emulator, install afresh and go through both ways out of the help, then install the released version and update it; verify that nothing flashes up before the help and that the update goes straight to the list

## 4. Integration

- [x] 4.1 Run the full test suite and repeat 2.2 and 3.3 in the minified release build

## Follow-ups

- [ ] On a phone: look at the first start after a fresh installation, and tap the notification of a running and of a finished save. Seen on the emulator only (Android 17, the first start also on Android 9).
- In one of five recorded first starts, the one right after the emulator had booted, the screen was black for about 0.3 s between Android's start screen and the help. In the others the help faded in from the start screen, as
  the list does. The list was never seen before the help.
- On a new phone that Android filled from a backup, the help stays away if it was confirmed before. If the backup comes from a version without this help screen, it appears once. By the code, not tried.
- A send that is still running has nothing in the list, so its notification opens the list. So does a save that has fewer than two files so far.
- Android 17 removes Ferry's notifications when Ferry is updated, so none of an older version was left to tap.
