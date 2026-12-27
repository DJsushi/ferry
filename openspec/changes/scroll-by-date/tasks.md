# Tasks

## 1. The movement first

- [ ] 1.1 Archive `show-dates`, which this change builds on; verify that `openspec validate scroll-by-date --strict` passes afterwards
- [ ] 1.2 Write the pure parts: place for a row and back, speed by the finger's way inwards, factor of each speed; verify unit tests written first: ends of the list, exact when slow, no jump when moving sideways, no switching back and forth between speeds
- [ ] 1.3 Build handle and blob with these and the shape and springs of `mockup.html`, and give the user a test build with a long made-up list; verify that they are content with speeds, springs and size on a phone, and note the final numbers in `design.md`. Nothing below starts before

## 2. Handle

- [ ] 2.1 Show the handle from three screens on and hide it after two seconds; verify UI tests written first: long, short, a share's page, above "Paste link", right-to-left languages
- [ ] 2.2 Scroll by jumping to rows; verify a UI test written first for the scenarios about scrolling, and measure on the emulator with 5,000 rows that fast scrolling does not stutter
- [ ] 2.3 Reserve the handle's area and ignore back while it is held; verify UI tests written first, and by hand with gestures and with buttons, from both edges, also right as the handle appears and vanishes

## 3. Blob

- [ ] 3.1 Draw the blob in the theme's colours, from handle to blob and back, with month, arrows and vibration; verify by looking at screenshots of each stage, in light and dark and with the largest text, and with a UI test written first that the handle is back before it disappears
- [ ] 3.2 Show only month and arrows with animations off; verify a UI test written first
- [ ] 3.3 Hide both from screen readers and leave a selection alone; verify UI tests written first

## 4. Integration

- [ ] 4.1 On a phone, try it with the left and the right hand, while a download adds a row, and while the screen turns
- [ ] 4.2 Run the full test suite and try the handle in the minified release build

## Follow-ups
