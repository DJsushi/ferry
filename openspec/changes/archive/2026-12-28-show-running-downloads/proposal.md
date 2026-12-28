# Proposal

## Why

While Ferry downloads, only a notification shows it. In the app there is no trace of a send until it is done, nothing tells which of 50 songs are still to come, and cancelling is all or nothing.

## What Changes

- Running downloads stand at the top of Recent, one row for each share, with progress and a button to cancel.
- The page of a running share lists all of its items: done, being fetched, and waiting.
- Each item that is not done can be cancelled by itself, and the others go on. A send then hands over the rest.
- A tap on the notification with the progress leads to this page.

## Capabilities

### New Capabilities

- `running-downloads`: what Ferry shows in the app while it downloads, and cancelling single items.

### Modified Capabilities

- `media-delivery`: the notification of a running download leads to the page with all items.

## Impact

- `fetch/FetchWorker.kt`, `fetch/Fetches.kt`, `recent/RecentScreen.kt`, `MainActivity.kt`, `strings.xml`, and a new package `running`.
- Builds on `open-where-it-matters` and `show-dates`.
- `retry-failed-downloads` shows the progress of a retry in the failed row and should use the same row.
- No new library or permission.
