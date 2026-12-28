# Proposal

## Why

Scrolling by date at the medium and the large scale stutters. On a fast phone with 120 pictures a second, 57 to 85 ms went into each of 389 of 14,262 frames, where 8 ms are there. On slower phones it must be worse.

## What Changes

- When the handle moves faster than the phone can build rows, a strip of real rows runs past instead: in order, without a break, and with rows left out between groups. When the finger slows down, no more are left out, and the strip brakes into the right place.
- Pictures that only fly past are no longer loaded.
- Android compiles Ferry's code for the list ahead of time also on phones that do not compile whole apps.

Up to that speed, and when a finger scrolls the list itself, nothing looks or works differently.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: how smooth scrolling has to be, the strip, and which pictures are loaded.

## Impact

- A new file for the strip in `ui`, `recent/RecentScreen.kt`, `ui/DateHandle.kt`, `share/ShareSheet.kt` (loading of pictures), a file with rules for the compiler. Nothing stored, no new library.
- Two existing tests had to change in how they look or move, not in what they expect: `pictures that are in memory show while the list flies past` now looks for the row in the strip, and in `pictures load as soon as the finger on the handle slows down` the finger becomes slower than the strip.
