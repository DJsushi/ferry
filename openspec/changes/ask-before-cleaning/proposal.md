# Proposal

## Why

A tap on a shorter period or on less space deletes sent files at once, without a word and for good. And later their rows say "Deleted", as if the user had done it.

## What Changes

- Ferry asks before a lower period or less space deletes files, with their number and size. Without anything to delete it does not ask.
- Files that Ferry deleted by itself, because of the period or the space, say "Cleaned up" with a brush. Saved files that were deleted elsewhere, as in the gallery, say "File missing" in place of "Deleted", with the bin as before.
- The menu of the chip "State" gets a choice "Cleaned up" beside the one for deleted files, which becomes "File missing".
- "Download again" stays on all of these rows, as Ferry keeps their links. On the page of a group one button does it for all files that are gone.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: the question, what a row without its file says, and downloading all of them again.
- `recent-search`: the new choice.
- `site-sign-in`: the warning before missing files are downloaded again.

## Impact

- `recent/RecentDownloads.kt`, `recent/Details.kt`, `recent/RecentSearch.kt`, `recent/Chips.kt`, `recent/RecentScreen.kt`, `settings/SettingsScreen.kt`, `MainActivity.kt`, `fetch/Fetches.kt`, one new icon.
- Existing tests expect "Deleted"; `tasks.md` names them.
- While a missing file is downloaded again, its entry notes the job, which older versions ignore. Nothing else stored changes, no new library. To be archived after `calm-dates`, whose text it changes.
