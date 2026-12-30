# Proposal

## Why

A share can have 100 files, but on its page nobody can search. In the list, the search icon stands on the left, where apps have their menu or the way back; most have it on the right. That place is taken by the help, which is needed far less often.

## What Changes

- The search icon moves to the right corner of the top bar, where the question mark is now.
- The question mark moves to the same corner of the settings.
- The page of a share has the search icon as well. It finds only files of this share.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-search`: where the icon is, and searching on the page of a share.
- `help`: the question mark is in the settings.

## Impact

- `recent/RecentScreen.kt`, `recent/RecentSearch.kt`, `settings/SettingsScreen.kt`, `MainActivity.kt`, `README.md`, which names the question mark.
- Two existing tests expect what changes; `tasks.md` names them.
- Nothing stored changes, no new library.
