# Proposal

## Why

Scrolling by date at the medium and the large scale stutters. On a fast phone with 120 pictures a second, 57 to 85 ms went into each of 389 of 14,262 frames, where 8 ms are there. On slower phones it must be worse.

## What Changes

- Rows become cheaper to build, so that the list keeps up with the finger at every scale.
- Pictures that only fly past are no longer loaded.
- Android compiles Ferry's code for the list ahead of time also on phones that do not compile whole apps.

Nothing looks or works differently.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: how smooth scrolling has to be, and which pictures are loaded.

## Impact

- `recent/RecentScreen.kt`, `ui/DateHandle.kt`, `share/ShareSheet.kt` (loading of pictures), a file with rules for the compiler. Nothing stored, no new library.
- No existing test should change.
