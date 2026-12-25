# Proposal

## Why

Ferry's screens jump from one state to the next: starting to select shifts every row at once, and
pages, sheets and buttons appear and vanish without showing where they come from or go.

## What Changes

- Selecting, removing and undoing in the recent downloads are animated, and so are the ways between
  the grouped list, single files, a group's page and the settings.
- The share sheet and the sheets in the settings slide away when a button closes them, and what
  changes inside them fades.
- The settings get an "Animations" switch, on by default, that turns all of this off.

## Capabilities

### New Capabilities
- `motion`: what is animated, and how to turn it off.

### Modified Capabilities

None.

## Impact

- `recent`, `share`, `settings`, `MainActivity`, and a new file for shared motion in `ui`.
- No new dependency.
