# Design

## Context

See proposal.md for the motivation. What is there already:
- Compose has no scroll bar for lists on Android.
- All animations in Ferry go through `Motion`, which turns them off with Ferry's setting or Android's.
- The "Paste link" button stands at the bottom right, and each row has its button at the right edge.
- Swiping inwards from either edge is Android's back gesture. Since Android 10 an app can reserve up to 200 dp of each edge for itself.

A mock-up in a web page was made on 2026-12-27 to try the movement, and the numbers below come from it. It is kept as
`mockup.html` beside this file and holds the exact shape, springs and speeds. The user tried two earlier versions:

| Tried | What was wrong |
|---|---|
| A long blob that follows the finger wherever it is | stretched far too much, and vanished instead of becoming the handle again |
| A flat blob above the finger, its speed growing steadily, its label changing between day, month and year | not centred, still too long and too narrow; the label changed all the time, and nobody could tell the speed |

The third version, described below, is the one the user approved.

## Goals / Non-Goals

**Goals:** any date within one movement of the thumb, and exact to a row without letting go.

**Non-Goals:** the handle on a share's page, in the settings or in the sheet's list; a tap on the edge that jumps; choosing a date from a calendar.

## Decisions

### Three speeds, chosen by pulling inwards
The list moves with the finger's way up or down, multiplied by a factor that depends on how far in the finger is from where it came down:

| Speed | From | Back below | Factor |
|---|---|---|---|
| slow | 0 dp | | 1.5 |
| medium | 34 dp | 24 dp | the middle of the other two, as a ratio |
| fast | 68 dp | 58 dp | what is left of the list divided by what is left of the finger's way, so the end can always be reached |

*Alternative:* a speed that grows steadily with the distance. Tried: without steps there is nothing to learn or to show.
*Alternative:* the usual scroll bar, where the finger's height is the place in the list. In a list of 2,000 rows each dp would skip several rows, and no row could be hit.
*Alternative:* a joystick, where holding still scrolls on. The list would run while the thumb rests, and stopping at a date would be a matter of luck.

The blob's height therefore no longer tells the place in the list. The month does, and the handle goes to its true place when let go.

### The blob
A round bulge of the edge, centred on the finger's height, 86 dp wide and 86, 104 or 122 dp high depending on the speed. In it stand the short month, the year below, and one to three arrows above
and below. The arrows also say that the finger moves up and down. The month keeps one form at every speed; days are in the rows.

It moves in by 30 dp at most, just enough that the finger does not cover the month. At rest its shape is exactly the handle, so the handle grows into the blob and the blob shrinks back into it. Springs
move its size, its height and its place; the foot at the edge lags behind by up to 12 dp, which makes it flop, and stands level with the body when the finger rests.

When let go, the blob glides to the handle's true place while it shrinks. Only when it has become the handle, after about half a second, do the handle's two seconds start.
With animations off, month and arrows stand on a plain plate beside the finger; the speeds work the same.

### Back while holding
The handle's own area, 48 x 64 dp, is reserved from the moment it is visible. It stays for two seconds after the list has stopped or the blob has become the handle again, so that nobody grabs it as it vanishes and swipes back instead. While it
is held, Ferry also takes and ignores every back, from the other edge or a button. Going home cannot be blocked, and should not be.
Without the handle on the screen, back works from both edges as ever.

### Jump by row, not by distance
Scrolling a lazy list by a long distance builds every row on the way. All rows are equally high, and so are all headers, so the place is computed and the list jumps to the row and its offset.

### When it appears
From three screens of content on. It ends above "Paste link". It does not take part in selecting: a selection stays while scrolling with it. Screen readers do not see it, as they move by headings.

## Risks / Trade-offs

- [Movement and springs feel wrong in the hand] → the mock-up was tried with a mouse or on a web page only, so the user tries a test build on a phone before the numbers are fixed, and only then is the rest built.
- [The handle covers a row's button while scrolling] → it leaves after two seconds; checked in the test build.
- [A phone maker ignores the reserved area] → Ferry still ignores back once the handle is held.
- [Fast scrolling stutters while pictures load] → pictures load only for rows that stay; measured with 5,000 rows.
