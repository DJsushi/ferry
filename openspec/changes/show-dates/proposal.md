# Proposal

## Why

The list of recent downloads does not tell when something was sent or saved. Since `keep-links` entries stay for good, so the list gets long and needs dates to find one's way.

## What Changes

- Headers divide the list: "Today", "Yesterday", one for each other day of the last seven, and one for each month before that. The current one stays at the top while scrolling.
- Each row shows its time at the end of the title line; rows below a month's header show the date there and the time below it.
- The page of a share shows the full date and time once, and when it was first downloaded if that was on another day.
- The second line of a group no longer says "9 items", as the number is on its picture.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: headers, dates and times in the list and on a share's page, and what a group's row says.

## Impact

- `recent/RecentScreen.kt`, `ui/DragSelect.kt`, `strings.xml`.
- Builds on `keep-links`, which stores the time of the first download.
- `retry-failed-downloads` plans "49 items, 1 failed" for a group; that becomes "1 failed".
- No new library.
