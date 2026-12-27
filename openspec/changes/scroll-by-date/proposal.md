# Proposal

## Why

Entries stay in the list for good since `keep-links`, so it can hold thousands. Swiping back to last spring would take minutes.

## What Changes

- While a long list scrolls, a handle appears at the edge with the month and year of the topmost row.
- Whoever holds the handle scrolls by date. It turns into a soft blob that follows the finger, moves in a little, and melts back into the handle when let go.
- Pulling inwards changes between three speeds. The blob shows the speed with one, two or three arrows and grows with it, with a light vibration at each change.
- The blob tells the month and year, always in the same form.
- While the handle is held, Android's back does nothing, so that pulling inwards never leaves Ferry.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: scrolling by date with the handle.

## Impact

- A new file in `ui`, `recent/RecentScreen.kt`, `strings.xml`.
- Builds on `show-dates`.
- No new library or permission: a light vibration as an answer to a touch needs none.
