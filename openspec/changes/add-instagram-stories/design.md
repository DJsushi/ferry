# Design

## Context

- Ferry reads private posts and reels from Instagram's own page, in the browser view that the user signed in with, and downloads the files without the login. See the archived change `2026-12-27-add-site-sign-in`.
- `InstagramPage.covers` accepts only posts and reels, so a story goes to yt-dlp without an account and fails there.
- yt-dlp drops stories that are photos, and gets no login from Ferry.
- **Not looked at yet:** what a story's page holds for someone who is signed in. All below that depends on it is marked "to check". That takes an account and a story that is online, so it is done together with the user, as for posts.

## Goals / Non-Goals

**Goals:** a shared story gives its photo or video, with no more risk for the account than a private post.

**Non-Goals:** see "Not in this change" in the proposal.

## Decisions

The user decided on the order, on all parts and on the viewers on 2026-12-31. The rest are proposals until the user says yes to building.

### The story's own page, once
Ferry opens `https://www.instagram.com/stories/<name>/<number>/` in the signed-in view and reads what the page brings along, as for posts. To check: whether the story is in the page's source, or is only loaded after a press on Instagram's button to view it.
*Alternative:* ask Instagram's interface for the story, as yt-dlp does. That is the pattern of the reports about bans.

### Ferry does not press anything
If the page holds the story before that button is pressed, Ferry leaves the button alone. If it does not, this plan has to change first, and the user decides anew: a press is an action in the user's name, and probably tells the owner.

### All parts, with the shared one picked
As for a post with several photos, so nobody has to share five links (the user's choice). To check: whether the page of one part holds the others too. If it does not, Ferry offers only the shared part, as more pages would mean more risk for the account.
*Alternative:* only the shared part.

### Nothing said about the viewers
The owner of a story sees who looked at it, and Ferry's visit may count. The user wants no line about it: whoever shares a story has looked at it already. The usual question about the risk for the account stays.

### No try without the account
Posts are read without it first, as most of them are public. A story never is, so the try would only cost time.

### Expired
A story's number stays the same, so a story that Ferry has already downloaded is recognised also after its 24 hours. "Download again" then says that it is no longer available.

## Risks / Trade-offs

- [The owner may see the account in the list of viewers] → accepted for the shared part. Task 1.2 also looks whether parts that the user has not opened count as seen; if so, the user hears of it before anything is built.
- [Instagram may watch stories more closely than posts] → nothing measured; the pause at the first sign of trouble stays.
- [Instagram changes its page] → "An update of Ferry may fix it", as for posts.

## Open Questions

None of the user's; what is marked "to check" is answered by task 1.2.
