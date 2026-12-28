# Proposal

## Why

The rows of older entries carry two short texts at their end, the date beside the title and the time below it, while recent rows have the time in the date's place. In rows without a button both stand further out. So the right side of
the list looks restless.

The details themselves are one long text, "open.spotify.com · Sent · Audio · 320k · MP3", which has to be read word by word.

## What Changes

- Each row shows one short text beside its two lines, level with the button: the time below the header of a day, the date below that of a month.
- The time of day of entries older than a week is no longer in the list. The page of a share still shows it. A single file has no page, so its time cannot be looked up any more.
- The text stands at the same place in rows without a button, as those of deleted files that Ferry has no link for.
- The site's logo stands in a corner of the picture, in its own colour, in place of the address in the second line.
- The second line shows type, quality and format with an icon, and then "Saved" with an icon, if so. What was only sent has no mark any more.
- "File deleted" becomes "Deleted" and stands in place of "Saved". A deleted row no longer says whether it was sent or saved.
- The row of a group shows type, quality and format too, where its files have them in common.
- The headers stay as they are.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: what a row shows of its time, site and details.

## Impact

- `recent/Dates.kt`, `recent/RecentScreen.kt`, `share/SupportedApp.kt` (the logos' colours), new icons for video, music, photo and saved. Results of a search look the same way, as they use the same rows.
- Existing tests expect the second text and the old second line; `tasks.md` lists them. The user is asked before they change.
- Nothing stored changes, no new library.
