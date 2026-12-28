# Proposal

## Why

From far down in a long list the way back to the newest downloads is long. The handle for scrolling by date gets there too, but only with a hold and a drag.

## What Changes

- Far down in a list a button with an arrow leads back to the top. "Paste link" shrinks to its icon meanwhile, so that both stand at the bottom right.
- A tap on "Recent" while it is open leads to the top as well, as in other Android apps.
- A list that arrives at the top by itself goes a little too far and swings back.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: two ways back to the top.
- `link-paste`: the button is only an icon far down in the list.

## Impact

- `recent/RecentScreen.kt`, `MainActivity.kt`, one new icon. Nothing stored, no new library.
