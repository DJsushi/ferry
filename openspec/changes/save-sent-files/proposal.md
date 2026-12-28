# Proposal

## Why

What was sent is only kept for a while. Whoever wants to keep it has to find the post again and share it to "Ferry Save", although the file is on the phone.

## What Changes

- While sent files are selected, there is a save button between "Remove" and "Send". It puts them into the gallery or the music.
- Their rows then say "Saved", and Ferry's own copies go.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: a third button while selecting, and saving what was sent.

## Impact

- `recent/RecentScreen.kt`, `recent/RecentDownloads.kt`, `MainActivity.kt`; the copying and the file names are those of a save.
- No existing test should change. Nothing new is stored, no new library.
