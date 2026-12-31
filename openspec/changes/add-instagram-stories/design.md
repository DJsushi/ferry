# Design

## Context

- Ferry reads private posts and reels from Instagram's own page, in the browser view that the user signed in with, and downloads the files without the login. See the archived change `2026-12-27-add-site-sign-in`.
- `InstagramPage.covers` accepts only posts and reels, so a story goes to yt-dlp without an account and fails there.
- yt-dlp drops stories that are photos, and gets no login from Ferry.
- Looked at on 2026-12-31 on a phone with an account, two stories, each opened once and nothing pressed: a story of another person with two parts, a video and a photo, and the account's own story with one photo.
  - The page's source holds the story under `xdt_api__v1__feed__reels_media.reels_media[0].items`, with all parts in their order. The parts have the same fields as a post: `pk` (the number in the link), `media_type`, `image_versions2`, `video_versions`, `video_dash_manifest`. `caption` was empty in all of them.
  - At the other person's story the page waits: "… will be able to see that you viewed their story", with a button "View story". Without a press it stayed there, and in six seconds the page did not report the story as seen.
  - The account's own story plays at once, is reported as seen, and after its end the page goes to Instagram's start page. The data was still there.
  - No warning from Instagram.
- **Not looked at:** a story that is over, one that the account cannot see, and one with parts that the user had not opened. That the page waits before any part speaks against those counting as seen.

## Goals / Non-Goals

**Goals:** a shared story gives its photo or video, with no more risk for the account than a private post.

**Non-Goals:** see "Not in this change" in the proposal.

## Decisions

The user decided on the order, on all parts and on the viewers on 2026-12-31. The rest are proposals until the user says yes to building.

### The story's own page, once
Ferry opens `https://www.instagram.com/stories/<name>/<number>/` in the signed-in view and reads what the page brings along, as for posts. The story is in the page's source, so Ferry can close the page as soon as it is there, before anything plays.
*Alternative:* ask Instagram's interface for the story, as yt-dlp does. That is the pattern of the reports about bans.

### Ferry does not press anything
The page holds the story before "View story" is pressed, so Ferry leaves the button alone. A press would be an action in the user's name and tell the owner.

### All parts, with the shared one picked
As for a post with several photos, so nobody has to share five links (the user's choice). The page of one part holds the others too.
*Alternative:* only the shared part.

### Nothing said about the viewers
The owner of a story sees who looked at it. Ferry's visit should not count, as it does not press "View story". The user wants no line about it: whoever shares a story has looked at it already. The usual question about the risk for the account stays.

### No try without the account
Posts are read without it first, as most of them are public. Instagram shows stories only to people who are signed in, also those of public accounts, so the try would only cost time.

Checked on 2026-12-31 with a story of a public account that was online:
- In a fresh browser without a login the story's page only offers to sign up or log in, and neither its source nor what it loads holds the story. A public reel opened the same way played.
- The interface that yt-dlp and gallery-dl ask for stories answers a stranger with an empty list.
- instaloader's code refuses to fetch stories without a login; yt-dlp and gallery-dl take the empty answer as a missing login.

*Alternative:* services that show public stories without a login of the user. Where they say how, they use a paid interface of someone else. Ferry would have to hand them the link and trust their answer.

### Expired
A story's number stays the same, so a story that Ferry has already downloaded is recognised also after its 24 hours. "Download again" then says that it is no longer available.

## Risks / Trade-offs

- [The owner may see the account in the list of viewers] → accepted by the user for the shared part. Nothing was reported as seen at another person's story, but nobody has looked at the owner's list of viewers yet.
- [What a story that is over looks like is not known] → until a real one was seen, a page without the story is handled as for posts, which may pause the account; a follow-up in `tasks.md`.
- [Instagram may watch stories more closely than posts] → nothing measured; the pause at the first sign of trouble stays.
- [Instagram changes its page] → "An update of Ferry may fix it", as for posts.

## Open Questions

None.
