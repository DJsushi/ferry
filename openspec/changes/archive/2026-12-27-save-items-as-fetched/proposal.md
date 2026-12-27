# Proposal

## Why

A save of several items puts nothing into the gallery until the last item is fetched. In a check with 52
short playlist videos that took 10 min 43 s, and a cancel or a killed job shortly before the end loses all of it.
With long videos that can be an hour of downloading.

## What Changes

- With "Ferry Save", each item goes into the shared media and into Ferry's list as soon as it is fetched.
- Cancelling a save of several items keeps the items that are finished. Today it leaves none behind.
- After such a cancel, a notification says how many items were saved.
- When Android stops the job and runs it again, it goes on with the items that are missing. Sharing the same link
  again after a cancel does the same for the same picks and settings, as Ferry already reuses files it knows.
- "Ferry Send" stays as it is: the share menu opens once with all files, and a cancel leaves nothing.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `media-delivery`: new requirements for saving item by item, for going on after an interruption and for the
  notification after a cancelled save.
- `media-fetch`: "Progress and cancel" says what a cancel keeps.

## Impact

- `fetch/FetchWorker.kt`, `fetch/Notifications.kt`, `recent/RecentDownloads.kt`, `delivery/MediaLibrary.kt` and
  `strings.xml`.
- A large save needs less free space: today all files lie in Ferry's cache until the end, later one at a time.
- No new dependency or permission. What older versions stored stays readable, because the records do not change.
