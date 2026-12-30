# Proposal

## Why

For Reddit, Ferry only reads videos. A post with a picture, a GIF or a gallery ends with "This link isn't supported", which sounds as if the link were wrong. Most of what is shared from Reddit is a picture.

## What Changes

- Ferry reads everything a public Reddit post shows, without an account:

| Post | Today | With this change |
|---|---|---|
| Video | works | as before |
| Picture | not supported | the original picture |
| GIF | not supported, unless Reddit made a video of it | the GIF, still moving |
| Gallery of pictures and GIFs | not supported | the picker with all of them, in the post's order |
| Text or poll with pictures and videos in it | one video at most | the picker with all of them, mixed |
| Crosspost | works for a video | whatever the first post holds |
| Link to a picture elsewhere, as on Imgur | not supported | the picture, or Reddit's smaller copy if it is gone there |
| Link to a site that Ferry reads, as YouTube | not supported | the same as sharing that link itself |
| Only text, or a link to any other page | not supported | not supported, but said sooner |

- More kinds of Reddit links work: `redd.it/…`, `reddit.com/gallery/…`, `reddit.com/comments/…`, and the address of a single picture (`i.redd.it/…`, `preview.redd.it/…`).
- With a default for saving from Reddit, Ferry now looks at the post first, as it does for X. One item is still saved without questions; several open the picker.

### Not in this change

- Pictures and videos in comments. A link to a comment leads to its post, as today.
- Links inside a text, as to an Imgur album or a YouTube video in the middle of a post.
- Private and quarantined communities. They need the sign-in for Reddit, which is planned as a change of its own.
- Whole communities and profiles.
- RedGifs and other video sites that Ferry does not read.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `media-fetch`: what Ferry reads from a Reddit post, and from which links.
- `site-defaults`: a Reddit post with several items opens the picker in spite of a default.

## Impact

- `resolve/reddit/Reddit.kt`, `resolve/reddit/RedditWebView.kt`, `resolve/Resolver.kt`, `share/SharedLink.kt`, the row for Reddit on the help screen, `README.md`.
- The sheet, the picker, the download of photos and the recent list stay as they are; they know mixed posts from Instagram and X.
- Two existing tests change, as they say that a Reddit link holds one item; `tasks.md` names them.
- Videos that were downloaded before still count as downloaded. Nothing stored changes, no new library.
- For a picture that lies elsewhere, Ferry asks that server for it, which it does for no other site today.
