# Proposal

## Why

The rows of older entries carry two short texts at their end, the date beside the title and the time below it, while recent rows have the time in the date's place. In rows without a button both stand further out. So the right side of
the list looks restless, and the second text takes width from the details.

## What Changes

- Each row shows one short text at the end of its title line: the time below the header of a day, the date below that of a month. The second line has its whole width for the details.
- The time of day of entries older than a week is no longer in the list. The page of a share still shows it. A single file has no page, so its time cannot be looked up any more.
- The text stands at the same place in rows without a button, as those of deleted files that Ferry has no link for.
- The headers stay as they are.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: what a row shows of its time.

## Impact

- `recent/Dates.kt`, `recent/RecentScreen.kt`. Results of a search look the same way, as they use the same rows.
- Existing tests expect the second text; `tasks.md` lists them. The user is asked before they change.
- Nothing stored changes, no new library.
