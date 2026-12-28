# Proposal

## Why

Sent files go by themselves after a period or when the space is used up. Whoever chose long limits, or none, can only free space by lowering them or by removing entries one by one.

## What Changes

- The settings get "Clean up now": it deletes Ferry's copies of sent files that were not used for a week, a month, 3 months, a year, or since a date the user picks.
- Each choice tells how many files and how much space that is, and Ferry asks before it deletes.
- The entries stay with their links and say "Cleaned up". Files in the gallery and the music are never touched.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: cleaning up by hand.

## Impact

- `recent/RecentDownloads.kt`, `settings/SettingsScreen.kt`, `MainActivity.kt`. Nothing new is stored, no new library.
- To be built after `ask-before-cleaning`, whose question and "Cleaned up" it uses.
