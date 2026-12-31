# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building

## 2. Player

- [x] 2.1 One player for songs and videos: play, pause, rough and exact jumps, end, error, no picture, sound taken over, headphones unplugged, Ferry left; verify unit tests: each of these
- [x] 2.2 The bar with its times, shared by both places; verify UI tests: drag, tap, an hour or more, a screen reader's step

## 3. Photos and videos

- [x] 3.1 Which files of a share are swiped through, in which order; verify unit tests written first: songs between photos, files that are gone, a single file, a running share
- [x] 3.2 Full screen with zoom, swiping, controls and its buttons; verify UI tests: each scenario of "Zoom into photos", "Watch videos", "Next file of the share" and "Files that this phone cannot show"

## 4. Songs

- [x] 4.1 The panel and the mark on the row; verify UI tests: each scenario of "Panel for songs"

## 5. Ways in

- [x] 5.1 A tap in the lists, on a page and in a search, and the "Saved" notification; tell the user which existing tests change before changing them; verify tests: a photo, a video, a song, a file deleted meanwhile, Ferry closed and open

## 6. Integration

- [x] 6.1 Run the full test suite and try it in the minified release on the emulator, Android 9 and the newest: every format of the table in design.md, light and dark, 360 dp with the largest text, animations off, gestures and buttons for going back
- [ ] 6.2 On a phone: real downloads of a photo post, a long video, a song and an original format; a call during a video; headphones unplugged; TalkBack

## Follow-ups

- Android 7 has not been tried: there is no emulator for it here.
- That the controls show again after coming back to a video was only tested in a unit test, not on a device. Look at it on the phone, on Android 9 if there is one.
- Started from a notification, Ferry may show the list instead of the open video when it is opened again with its icon. Seen on Android 9 after a start by `adb`, not tried with a real notification.
