# Proposal

## Why

Whoever wants to see what Ferry downloaded is sent to another app, which may first ask which one to use, and has to find the way back for the next file. For a quick look or listen that is too much.

## What Changes

- A tap on a photo or a video opens it in Ferry, full screen. Photos can be zoomed, videos have a bar to jump to any point. Swiping sideways leads to the next photo or video of the same share.
- A tap on a song plays it in a small panel at the bottom, with a bar to jump to any point. The list stays visible, so the next song is one tap away.
- "Open in another app" is a button in both places.
- The notification of a single saved file opens it in Ferry too.

## Capabilities

### New Capabilities

- `file-viewer`: looking at photos and videos and listening to songs within Ferry.

### Modified Capabilities

- `media-delivery`: the "Saved" notification of a single file opens it in Ferry instead of another app.

## Impact

- New package `view` with the full screen, the panel and the player. `MainActivity.kt`, `recent/RecentScreen.kt` (mark on the row that plays) and `fetch/Notifications.kt` change.
- No new library: Android's own player is enough, see design.md. Nothing new is stored.
- Existing tests that expect another app to open on a tap or from the "Saved" notification have to change, as this is what changes for the user.
