# Proposal

## Why

The list of recent downloads springs a little when it arrives at its top by itself (change `back-to-top`). The user likes how that feels and wishes for it at the end of the list too, and in the other long lists. Until then the lists of Ferry end in different ways.

## What Changes

- A list that runs into its end after a quick scroll goes a little too far and swings back, as it does at its top.
- The list of all items of a link ("Show all") and the settings spring in the same way at both ends.
- The help, the link sheet and what scrolls sideways stay as they are.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `motion`: which lists spring, and when.

## Impact

- `ui/TopSpring.kt` (now `ui/ListSpring.kt`), `recent/RecentScreen.kt`, `share/ItemList.kt`, `settings/SettingsScreen.kt`. Nothing stored, no new library.
- One test of `back-to-top` has to change, as it says the opposite: `the end of the list keeps Android's stretch`.
- To be archived after `back-to-top`.
