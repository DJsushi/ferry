# Design

## Context

See proposal.md. Material's sheet hides itself on a swipe, a tap beside it and the back button, and only then
tells the app. It asks `confirmValueChange` before the first two, but not before the back button.

## Goals / Non-Goals

**Goals:** no lost choices, and no question when there is nothing to lose.

**Non-Goals:** asking in the settings' sheets; breaking through Do Not Disturb, which only the user can
allow for an app in Android's settings.

## Decisions

### Asked for by the user on 2026-12-25
The question, the message and the fix for the list.

### Any change counts
The question comes once the user picked an item, changed the type, quality or format, or ticked "Remember",
also when they changed it back. *Alternative:* compare with the start; the start itself changes when sizes
and qualities arrive late. "Show all" loses nothing and does not count.

### The sheet springs back while it asks
The sheet refuses to close and a dialog asks, so "Stay" leads back to the choices as they were. The back button
is caught inside the sheet's own window.

### In "Show all" only what is outside the scrolling part closes the sheet
What is left of a scroll at the top never reaches the sheet: neither the drag nor the fling. The handle, a tap
beside the sheet and back still close it. *Alternative:* only for the list itself; a swipe that starts
just above it would still close the sheet.

### The message is a toast
The sheet is gone by then. Without the permission for notifications it points to Ferry's list instead.

## Risks / Trade-offs

- [Do Not Disturb hides the pop-up] -> the notification is still in the shade and the file in the list.
