# Design

## Context

See proposal.md for the motivation. `RecentScreen` keeps the keys of selected files; its rows select with
`combinedClickable`. The grouped list, the list of files and a group's page share one `LazyColumn`.
`onSend` and `onRemove` already take several files.

## Goals / Non-Goals

**Goals:** one way of selecting for all three lists.

**Non-Goals:** "select all"; selecting single files of a group without opening it; dragging without a long
press first; a vibration for each row passed.

## Decisions

### Settled with the user on 2026-12-26
- A drag selects the range from the row first pressed to the finger, and moving back shrinks it. *Alternative:*
  every row touched stays selected; simpler, but rows selected by overshooting must be taken out one by one.
- Rows selected before the drag stay selected.
- The list scrolls near its edges; the bottom edge starts above the buttons, which would hide the row at the finger.
- It scrolls only towards an edge that the finger has moved towards from where it came down. Else a drag up from one of
  the bottom rows would first run down and select the rows below. The price: from the very bottom row, scrolling down
  takes a drag onto the buttons or below them.
- Groups can be selected in the grouped list, and a tap on one while selecting does not open it. This replaces the
  decision of 2026-12-25 to select only where rows are single files.
- With a group selected the top bar shows two numbers, "2 selected · 10 files": what was ticked, and what is sent or
  removed. The button has little room and shows only the files.

### The first row decides the direction
Asked for by the user on 2026-12-26: a drag from a selected row deselects. What is selected during a drag is what was selected
before, plus the range, or minus it if the row first pressed was selected. A long press alone is a drag of one row, so
it takes a selected row out. *Alternative:* a long press always selects; that was built first, but then many rows can only be
taken out one by one.

### Rows are selected, not files
The selection holds the keys of rows: a file's key, or a group's job in the grouped list. The files follow from the rows.
*Alternative:* keep file keys and tick a group when all of its files are in; a group that gains a file while it still
downloads would then lose its tick although its other files stay selected.

### The list follows the finger, the row starts it
The row keeps `combinedClickable`, with its ripple, vibration and screen reader label, and its long press marks the
start of the drag. The list then watches the pointer in the `Initial` pass, before its rows, because a row
is expected to consume all movement after its long press. *Alternatives:* `detectDragGesturesAfterLongPress` on the list, which
gives up once a row consumes the movement; handling the drag in the row, which ends when the row scrolls out of the list.

### The start is a key, not a position
A download that finishes during the drag moves all rows down. The range is worked out from the keys each time.
If the first row itself leaves the list, the drag ends and the selection stays as it is.

## Risks / Trade-offs

- [The list may not get the movement after a row's long press] -> tried first (task 1.1), before anything builds on it.
- [Scrolling at the edge is hard to test on the JVM] -> the range and the speed at the edge are plain functions with unit
  tests; the rest is checked on the emulator.
- ["12 selected · 108 files" may not fit at 360 dp] -> checked on the emulator at that width.
- [A drag is no use with a screen reader] -> long press and taps select everything as well.
