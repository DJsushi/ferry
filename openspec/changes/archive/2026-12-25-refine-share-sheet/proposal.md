# Proposal

## Why

The share sheet is too easy to lose. Scrolling up in "Show all" drags it away, a stray swipe throws
away choices already made, and closing it during a send gives no hint that the send goes on.

## What Changes

- Closing the sheet before its button is pressed asks first, once the user has picked or changed something.
- Scrolling in "Show all" no longer closes the sheet.
- Closing the sheet during a send says that a notification will follow.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `share-sheet`: the question before choices are lost.
- `item-picker`: scrolling the list keeps the sheet open.
- `media-delivery`: the message after closing the sheet during a send.

## Impact

- `share` and the shared `Sheet` in `ui`. No new dependency, nothing new stored.
