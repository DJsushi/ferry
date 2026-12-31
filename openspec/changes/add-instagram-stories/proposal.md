# Proposal

## Why

A shared Instagram story ends with "private or needs a login", also for users who are signed in: so far Ferry uses the account only for posts and reels. Instagram shows stories to nobody without an account.

## What Changes

- A link to a story works with the Instagram account that the user signed in with. Photos and videos both work.
- Ferry asks for the account at once, without trying in vain without it first.
- The question about the account says for a story that its owner may see who looked at it, if the check in task 1.2 shows that this happens.
- A story that is over (after 24 hours) is reported as no longer available.

### Not in this change

- Highlights, the stories that someone keeps on their profile. They have links of another kind.
- All current stories of a person at once, or stories without a link, by name.
- Sign-in for Reddit.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `site-sign-in`: stories join posts and reels as links that may be read with the account.
- `help`: the row for Instagram names stories.

## Impact

- `resolve/instagram/InstagramPage.kt`, `resolve/Resolver.kt`, `account/Accounts.kt`, `share/SharedLink.kt`, the question about the account, the row for Instagram on the help screen and in `README.md`.
- Nothing stored changes, no new library.
- **Risk for the user:** the same as for private posts, a restricted or banned account. One report that is known tells of a warning after two stories, read by another tool in another way (`research.md` of the archived change `2026-12-27-add-site-sign-in`). The rules stay: one page per share, only after a yes, stop at the first sign of trouble.
