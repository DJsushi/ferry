# Tasks

## 1. Before anything is built

- [ ] 1.1 Tell the user which existing tests have to change, and wait for a yes. Known so far: in `NotificationsTest` "a stopped save says how much of it is there, and opens the list"

## 2. Notifications

- [ ] 2.1 Hand the share over with the intent, for a running download, several saved files and a cancelled save; verify unit tests written first, also that one saved file, "Ready to send" and the offer to sign in lead where they did, and that two notifications do not share one target
- [ ] 2.2 Open the page from it, in a Ferry that is closed, open on the list, on another page, on the settings or selecting; verify UI tests written first, one for each scenario, and on the emulator by tapping real notifications

## 3. First start

- [ ] 3.1 Decide whether the help comes first; verify unit tests written first: new installation, update, confirmed, left with back, started by a notification
- [ ] 3.2 Show the help with "Got it" and without the arrow; verify UI tests written first, also that the button is in sight at 360 x 640 dp with the largest text and covers nothing at the end of the page
- [ ] 3.3 On the emulator, install afresh and go through both ways out of the help, then install the released version and update it; verify that nothing flashes up before the help and that the update goes straight to the list

## 4. Integration

- [ ] 4.1 Run the full test suite and repeat 2.2 and 3.3 in the minified release build

## Follow-ups
