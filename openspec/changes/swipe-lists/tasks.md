# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building

## 2. Swiping

- [x] 2.1 Put both lists beside each other and let the switch slide them; verify that the existing tests about places and the switch still pass unchanged
- [x] 2.2 Swipe between them, with the same spot from the start of the swipe; verify UI tests written first: each scenario of the first requirement, also there and back, and a swipe that was taken back and one after it
- [x] 2.3 Leave the other gestures alone; verify UI tests written first: each scenario of the second requirement, also in the search, on a page and while selecting

## 3. Integration

- [x] 3.1 Run the full test suite, and try it in the minified release on the emulator: with gestures and with buttons, with 5,000 rows without stuttering
- [ ] 3.2 The user tries it on a phone: whether it changes the list by accident while scrolling

## Follow-ups

- How slanted a movement may be, tried on the emulator with straight movements of 340 dp, four at each angle: up to 47 degrees from upright none changed the list; at 50 degrees one slow one did, at 60 three. Quick ones (150 ms) changed it only at 80 degrees and not at 70, so a very quick slanted swipe
  may do nothing. This is Compose's own rule, nothing was added; 3.2 tells whether it suits a hand.
- With 5,000 rows the longest frame of a swipe took 48 ms on the emulator, as with 160 rows, and 105 ms before both lists were prepared beside the drawing. A swipe in the first moment after opening Ferry may still be slower. Not measured on a phone.
- Not looked at on Android 9 and with TalkBack itself.
