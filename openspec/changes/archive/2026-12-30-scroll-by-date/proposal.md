# Proposal

## Why

Entries stay in the list for good since `keep-links`, so it can hold thousands. Swiping back to last spring would take minutes.

A first version, a soft blob that follows the finger, was built as a prototype and tried on a phone. The thumb covered the month in it. This plan replaces it.

## What Changes

- While a long list scrolls, a handle appears at the edge with the month and year of the topmost row.
- Whoever holds the handle scrolls by date. A plate beside the finger tells the month and year.
- Small labels along the way show which day, month or year is reached where.
- Pulling inwards changes between three scales: small steps with days, larger ones with months, and the whole list with years. The plate snaps into a place of its own for each, with one, two or three arrows, and the labels
  change with it, with a light vibration.
- The first times, a hint shows that pulling inwards is possible.
- While the handle is held, Android's back does nothing, so that pulling inwards never leaves Ferry.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: scrolling by date with the handle.

## Impact

- New files in `ui`, `recent/RecentScreen.kt`, `strings.xml`.
- Builds on `show-dates`. Works in the results of `search-recent` too, which are the same list.
- One stored flag, for the hint.
- No new library or permission: a light vibration as an answer to a touch needs none.
