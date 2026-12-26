# Tasks

## 1. Selecting by dragging

- [x] 1.1 Try whether the list can follow the finger after a row's long press, as design.md describes; verify with a Compose UI test that long presses a row, moves over two more and finds three selected. If it cannot, stop and revise the design with the user
- [x] 1.2 Select the range from the first row to the finger, with a long press that always selects; verify unit tests written first for the range (down, back, past the start, selected before, a new row on top, first row gone), and Compose UI tests per scenario
- [x] 1.3 Scroll near the edges, the bottom one above the buttons; verify unit tests written first for the speed at the edge, and on the emulator that a held finger selects to the end of a long list in both directions

## 2. Selecting groups

- [x] 2.1 Select rows instead of files, in the grouped list too, by long press, tap and drag; tell the user why `groups cannot be selected, but files on a group's page can` changes before changing it; verify Compose UI tests for removing and undoing a group, sending a group with a single file, and a tap on a group while selecting
- [x] 2.2 Show rows and files in the top bar while a group is selected; verify Compose UI tests for both count scenarios, and a screenshot at 360 dp with "12 selected · 108 files"

## 3. Integration

- [x] 3.1 On the API 37 and API 28 emulators, drag in the grouped list, the list of files and a group's page, then send, remove and undo; verify that scrolling, taps, opening a group and the back gesture still work, also with animations off

## 4. Follow-ups

- [x] 4.1 Check on the phone how dragging and the scrolling speed feel (confirmed by the user on 2026-12-26 with a minified test build)

## 5. Deselecting by dragging

- [x] 5.1 Deselect the range when the row first pressed is selected; verify unit and Compose UI tests written first, for a long press alone, a drag and a drag back
- [x] 5.2 Check on the phone how deselecting by dragging feels (confirmed by the user on 2026-12-26 with a minified test build)
