# Proposal

## Why

Selecting many downloads takes one tap per file. In the grouped list nothing can be selected at all, so
removing a whole post means opening it and selecting each of its files.

## What Changes

- After the long press that selects a row, the finger can stay down and move over other rows to select
  them too. Moving back takes them out again, and the list scrolls when the finger nears its edges.
- Groups can be selected in the grouped list, alone or with others, then sent together or removed.
- While a group is selected, the top bar shows how many rows are selected and how many files they hold.
- A long press on a row that is already selected keeps it selected, so that a drag can start there.
  Until now it took the row out; a tap still does.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `recent-downloads`: selecting by dragging, selecting groups, and what the count shows.

## Impact

- `recent/RecentScreen.kt`, its tests and `strings.xml`. Sending, removing and undoing already take
  several files, and nothing stored changes.
- The test `groups cannot be selected, but files on a group's page can` checks a rule this change drops.
