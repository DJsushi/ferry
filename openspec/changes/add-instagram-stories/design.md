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

These are proposals until the user has agreed to them.

### The story's own page, once
Ferry opens `https://www.instagram.com/stories/<name>/<number>/` in the signed-in view and reads what the page brings along, as for posts. To check: whether the story is in the page's source, or is only loaded after a press on Instagram's button to view it.
*Alternative:* ask Instagram's interface for the story, as yt-dlp does. That is the pattern of the reports about bans.

### Ferry does not press anything
If the page holds the story before that button is pressed, Ferry leaves the button alone. If it does not, this plan has to change first, and the user decides anew: a press is an action in the user's name, and probably tells the owner.

### No try without the account
Posts are read without it first, as most of them are public. A story never is, so the try would only cost time.

### Expired
A story's number stays the same, so a story that Ferry has already downloaded is recognised also after its 24 hours. "Download again" then says that it is no longer available.

## Risks / Trade-offs

- [The owner may see the account in the list of viewers] → to check in task 1.2 with a second account; if so, the question says it.
- [Instagram may watch stories more closely than posts] → nothing measured; the pause at the first sign of trouble stays.
- [Instagram changes its page] → "An update of Ferry may fix it", as for posts.

## Open Questions

- **Order:** agreed was sign-in for Reddit first, then stories. Stories first now?
- **One or all:** a link points at one part of a story. Should Ferry offer only that part (suggested, it is what was shared), or all current parts with this one picked?
- **Viewers:** if the owner does see the account, is a line in the question enough, or should stories then stay out?
