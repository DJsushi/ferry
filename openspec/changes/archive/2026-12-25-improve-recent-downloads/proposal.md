# Proposal

## Why

Since several items can be sent at once, the list of recent downloads fills up quickly: every photo
of a post takes a tall row, and only one file at a time can be sent again. The notifications say
little more than a title.

## What Changes

- The list can be shown grouped, one row per share, or as single files. A button at the top switches.
- Rows are compact, so that about ten fit on a screen instead of six.
- A group opens on its own page, and can be sent again as a whole.
- In the list of single files and on a group's page several files can be selected, then sent
  together or removed. Removing can be undone for a few seconds.
- Notifications show a picture, what was fetched, its size, and where it is or why it failed. While
  a download runs, only the bar moves.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `recent-downloads`: grouping, compact rows, selecting several files, undo after removing.
- `media-delivery`: what the progress, finished and failed notifications show.

## Impact

- `recent` (stored record, screen), `fetch` (job, notifications), `share` (what a send left behind
  hands to its notification), `MainActivity`.
- Records written before this change have no post title; they stay readable.
