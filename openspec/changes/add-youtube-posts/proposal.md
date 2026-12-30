# Proposal

## Why

Posts on YouTube (`youtube.com/post/…`), which now also show up between Shorts, fail in Ferry: yt-dlp, which reads YouTube for Ferry, only knows videos. Most of these posts are one photo or several.

## What Changes

| Post | Today | With this change |
|---|---|---|
| One photo | fails | the photo in its original size, uncropped |
| Several photos | fails | the picker with all of them, in the post's order |
| A video | fails | the same as sharing that video |
| Only text, or a poll | fails, after a wait | "This link isn't supported", at once |
| Deleted | fails | "This content was removed or isn't available", as for a video |

No account is needed. With a default for saving from YouTube, one photo is saved without questions and several open the picker, as on the other sites.

### Not in this change

- Pictures in the answers of a poll.
- Posts for members only.
- Posts that share another post; none was found to look at.
- The older links to posts (`…/community?lb=…`): YouTube did not show the post at the one that was tried.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `media-fetch`: what Ferry reads from a YouTube post.

## Impact

- New `resolve/youtube/YouTubePost.kt`; `resolve/Resolver.kt`, `share/SharedLink.kt`, the row for YouTube on the help screen and in `README.md`.
- The sheet, the picker, the download of photos and the recent list stay as they are.
- Nothing stored changes, no new library, no existing test changes.
