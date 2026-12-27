# Proposal

## Why

When a download fails, only a notification says so. Once it is gone, the user has to remember which item is missing and find it again. In a playlist of 50 songs, one
was lost this way to a single slow answer.

## What Changes

- Failed downloads are listed in Recent with their reason: single ones as a row of their own, those of a post or playlist with the files of the same share.
  Cancelled ones are not, nor links that could not even be read in the sheet.
- The row offers what can help: "Retry", "Sign in", or only the reason when trying again would not change anything.
- "Retry all" for the failed items of a share. A retried item returns to its share, in its old place. A retried send becomes a normal row and does not open the share menu.
- When the connection drops, a download waits up to ten minutes for it instead of failing.
- YouTube's "confirm you're not a bot" is recognized. Ferry says that YouTube refuses for now, instead of "private or needs a login", and stops
  after five such refusals in a row.
- "Pick next 100" leaves out songs that have no match, as they would come up each time.
- A tap on the notification of a failed download opens Recent, or the page of the share where it has several items.
- The search in Recent gets a chip "Failed".
- Failed rows stay until the item is downloaded or the user removes them, like all other entries since `keep-links`.

## Capabilities

### New Capabilities

None. The list, its groups and its clean-up belong to `recent-downloads`.

### Modified Capabilities

- `recent-downloads`: failed downloads in the list, trying again, and how they mix with files in groups, selections and the clean-up.
- `media-fetch`: waiting for the connection, the site's refusal as a reason of its own, and stopping after several.
- `media-delivery`: where the notification of a failure leads, and how a retry ends.
- `running-downloads`: a retry runs in the failed row and not at the top of the list, and a cancel brings that row back.
- `recent-search`: finding failed downloads.
- `item-picker`: "Pick next 100" leaves out what cannot be had.
- `site-sign-in`: a retry that the user starts may open the post's page once more.

## Impact

- `recent/RecentDownloads.kt`, `recent/RecentScreen.kt`, `fetch/FetchWorker.kt`, `fetch/FetchRequest.kt`, `fetch/Fetches.kt`, `fetch/Notifications.kt`, `engine/EngineError.kt`,
  `resolve/Resolver.kt`, `share/ShareActivity.kt`, `share/ShareViewModel.kt`, `share/ShareSheet.kt`, `MainActivity.kt`, `strings.xml`.
- Builds on `keep-links`, `show-dates`, `open-where-it-matters`, `search-recent`, `show-running-downloads` and `load-whole-playlists`.
- What older versions stored stays as it is. No new library. The permission to see the state of the network is already there through WorkManager.
