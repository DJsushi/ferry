# Proposal

## Why

The switch between "Groups" and "Files" stands at the top of the screen, out of reach of the thumb that holds a large phone.

## What Changes

- Swiping sideways anywhere on the list changes between "Groups" and "Files": to the left for files, to the right for groups. The list follows the finger.
- A tap on the switch moves the lists the same way, instead of fading.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: a second way to change between groups and files.

## Impact

- `recent/RecentScreen.kt`. Builds on `keep-list-place`, which finds the same spot in the other list.
- Nothing stored changes, no new library.
