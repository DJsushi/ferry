# Proposal

## Why

An entry disappears from Recent when its file is deleted, when the period is over, or when space runs out. The link goes with it, so whoever wants the video again has to
find the post again. Ferry does not even store the link. And the period and the space always have an upper limit.

## What Changes

- Every download keeps its link. When its file is gone, for whatever reason, the row stays, turns grey, says "File deleted" and offers "Download again".
- Only "Remove" makes Ferry forget an entry and its link.
- The period now only decides how long Ferry keeps its own copies of sent files. Saved files that are still on the phone stay in the list as normal rows.
- "No limit" for the period and for the space.
- The settings show how much space the sent files take and how much is free on the phone.
- Ferry also stores the artist and the time of the first download. Both cannot be found out later, and the planned search and dates need them.

Entries from before the update have no link. They turn grey too, but cannot offer "Download again".

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-downloads`: entries outlive their files, "Download again", "No limit", and the space shown in the settings.
- `media-delivery`: sent files are only deleted where there is a limit.

## Impact

- `recent/RecentDownloads.kt`, `recent/RecentScreen.kt`, `fetch/FetchWorker.kt`, `settings/SettingsScreen.kt`, `MainActivity.kt`, `FerryApp.kt`, `strings.xml`.
- The list only ever grows. Whether today's storage can take that is measured first.
- `load-whole-playlists` and `retry-failed-downloads` come later and are adapted to this already: failed rows stay until removed as well.
- What older versions stored stays as it is. No new library or permission.
