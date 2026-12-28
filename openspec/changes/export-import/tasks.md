# Tasks

## 1. Before anything is built

- [ ] 1.1 The user reads the proposal and says yes to building
- [ ] 1.2 Try on the emulator, with Android 9 and the newest, what Ferry sees of its saved files after it was installed anew, with and without the permission, and with only some pictures allowed; note it here. If files cannot be found again, tell the user before going on

## 2. The file

- [ ] 2.1 Write and read the list, settings and defaults; verify unit tests written first: all kinds of entries, failed ones, entries of old versions, no logins, a newer format, a broken and a foreign file, names with paths
- [ ] 2.2 Add entries to the list; verify unit tests written first: new, there already, there without a file, twice the same file, numbers of shares, the period from the import, the space

## 3. Export

- [ ] 3.1 The job with progress and cancelling; verify tests written first: each choice, a file that is gone, cancelled, no space
- [ ] 3.2 The sheet in the settings; verify UI tests written first: sizes, types, the hint on who can read it

## 4. Import

- [ ] 4.1 Find saved files, else add them; verify tests written first: found, same name with another size, not there, no permission
- [ ] 4.2 The sheet with what is in the file, the permission and the question; verify UI tests written first: each scenario, a turned screen

## 5. Integration

- [ ] 5.1 Run the full test suite and go through export, new installation and import in the minified release on the emulator, on Android 9 and the newest, with several GB
- [ ] 5.2 Open an export on a computer and play its media
- [ ] 5.3 An export of this version stays as a test file, so that later versions keep reading it

## Follow-ups
