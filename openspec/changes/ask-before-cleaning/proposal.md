# Proposal

## Why

A tap on a shorter period or on less space deletes sent files at once, without a word and for good. And later their rows say "Deleted", as if the user had done it.

## What Changes

- Ferry asks before a lower period or less space deletes files, with their number and size. Without anything to delete it does not ask.
- Files that Ferry deleted by itself, because of the period or the space, say "Cleaned up" with a brush. "Deleted" with the bin is left for saved files that the user deleted in the gallery.
- The search gets a chip "Cleaned up" beside "Deleted".
- "Download again" stays on all of these rows, as Ferry keeps their links.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: the question, and what a row without its file says.
- `recent-search`: the new chip.

## Impact

- `recent/RecentDownloads.kt`, `recent/Details.kt`, `recent/RecentSearch.kt`, `recent/RecentScreen.kt`, `settings/SettingsScreen.kt`, `MainActivity.kt`, one new icon.
- Existing tests expect "Deleted" for sent files; `tasks.md` names them.
- Nothing stored changes, no new library. To be archived after `calm-dates`, whose text it changes.
