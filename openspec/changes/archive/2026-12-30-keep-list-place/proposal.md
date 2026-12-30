# Proposal

## Why

Who goes from the list to the settings and back starts at the top again, and an open page of a share or a search is gone. And "Groups" and "Files" each have a place of their own, so whoever switches has to look for the same spot once
more. In a list that goes back years both cost a lot of scrolling.

## What Changes

- The list looks the same after a visit to the settings: same place, and the same page, search and selection.
- Switching between "Groups" and "Files" leads to the same spot: from a share to its first file, and from a file to its share.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: the place in the list is kept.

## Impact

- `Tabs` in `MainActivity.kt`, `recent/RecentScreen.kt`.
- Built after `scroll-by-date`, or beside it: both work on the same list, but neither needs the other.
- Nothing new is stored, no new library.
