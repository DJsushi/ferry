# Proposal

## Why

The day of an entry changes its place in the list: for the last seven days it is a header on the left, before that it stands in each row on the right. Where someone downloads about once a day, nearly every recent
row also has a header of its own. And "December 2026" comes after "Tuesday, 22 December", as if that were another month.

## What Changes

- Three kinds of headers are left: "Today", "Last 7 days" and one for each month before that. "Yesterday" and the headers of single days go.
- Each row shows one short text at the end of its title line: the time below "Today", the date below all other headers. The second line of a row has its whole width for the details.
- The time of day of older entries is no longer in the list. The page of a share still shows it. A single file has no page, so its time cannot be looked up any more.
- The date stands at the same place in rows without a button, as those of deleted files that Ferry has no link for.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: which headers there are, and what a row shows of its time.

## Impact

- `recent/Dates.kt`, `recent/RecentScreen.kt`, `strings.xml`. Results of a search look the same way, as they use the same rows.
- Existing tests expect the old headers and times; `tasks.md` lists them. The user is asked before they change.
- `scroll-by-date` says that headers lead a screen reader to every date; from now on they lead to every month, and the rows say the date.
- Nothing stored changes, no new library.
