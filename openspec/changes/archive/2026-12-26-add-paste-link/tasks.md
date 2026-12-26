# Tasks

Start after `improve-selecting` is finished; both change `RecentScreen.kt`.

## 1. The paste dialog

- [x] 1.1 Add the dialog with its field and the buttons "Save" and "Send"; verify Compose UI tests written per scenario of "Save or send a pasted link" for the buttons (link, words, empty) and one for keeping changed text across a recreation
- [x] 1.2 Add `PasteActivity`, which reads the clipboard once it has the focus and hands over to the aliases of `ShareActivity`; verify Robolectric tests for a link within text, words, a picture and an empty clipboard, and for the component and text that "Save" and "Send" start
- [x] 1.3 Check on the API 28 and API 37 emulators, starting `PasteActivity` over another app, that the link is filled in, that Android's notice shows at most once, also after a rotation, and what turning the screen off does; note the last in design.md

## 2. The button in the list

- [x] 2.1 Show "Paste link" in both lists, trading places with the buttons for selected files, with free space below the last row; verify Compose UI tests for the empty list, selecting, a group's page and the last row, and that the existing tests for removing and undoing still pass
- [x] 2.2 Name the button in step 1 of the three steps; verify the help and empty list tests, and screenshots of both at 360 dp

## 3. The quick settings tile

- [x] 3.1 Add the tile's service, label and icon; verify on the API 28 and API 37 emulators (`cmd statusbar add-tile` and `click-tile`) that the dialog opens over another app, that dismissing it leads back there, and that a locked phone asks to unlock first
- [x] 3.2 Add the row about the tile to the help screen, with Android's question on Android 13 and newer; verify Compose UI tests for the row with and without the tap, and on the API 37 emulator adding the tile and the message when it is already there

## 4. Integration

- [x] 4.1 Describe pasting in the README's "Use" section; verify that its names match the app
- [x] 4.2 On the API 37 emulator, save and send a real link from the button and from the tile, with and without a site default, and paste while another send is running; verify the results match sharing the same link, also in the minified release build

## 5. Follow-ups

- [x] 5.1 Check on the phone: copy a link in an app that cannot share, then use the button and the tile (confirmed by the user on 2026-12-26)
- [x] 5.2 Agree with the user on correcting design.md: it says that on a locked phone the tile goes through `unlockAndRun`. On Android 17 nothing opened after that, so from Android 14 on the `PendingIntent` alone has the phone unlocked (checked on API 37); older versions still use `unlockAndRun` (checked on API 28)
