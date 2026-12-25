# Proposal

## Why

Most of Ferry happens in the share menus of other apps, and nothing in Ferry says so: a new user opens it, sees
an empty list and does not know what to do. And while Do Not Disturb is on, Ferry announces a
notification that then never pops up.

## What Changes

- A question mark at the top of the list opens a help screen: what Ferry does, the three steps, and what is good to know.
- An empty list shows the three steps.
- The message after closing the sheet during a send says when Do Not Disturb would hold the pop-up back.
- The help screen shows whether Ferry's notification gets through and leads to Android's setting for it.

## Capabilities

### New Capabilities
- `help`: the help screen and its way to Android's Do Not Disturb setting.

### Modified Capabilities
- `media-delivery`: the message when no pop-up will come.
- `recent-downloads`: the empty list.

## Impact

- New package `help` with its own activity; `fetch`, `share` and `recent` change a little. No new dependency, no new
  permission, nothing stored.
