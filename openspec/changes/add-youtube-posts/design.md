# Design

## Context

Looked at on 2026-12-30, without an account: the post that failed (10 photos) and about 80 posts of eight large channels.

- The page `https://www.youtube.com/post/<id>` is about 1 MB and holds the post as JSON (`ytInitialData`, in it one `backstagePostRenderer`). `backstageAttachment` is a `backstageImageRenderer` (32 posts), a `postMultiImageRenderer` (15), a `videoRenderer` (16), a `pollRenderer` (3), or missing for text only (13).
- The photos in it are cropped to a square and at most 1080 wide. The same address with `=s0` in place of what follows the first `=` gives the original: 1080 × 1350 as PNG where the page had 1080 × 1080.
- A deleted post answers 404.
- With the user agent of a phone YouTube asks for consent to cookies first; with that of a computer it does not, and the cookie `SOCS=CAI`, which refuses them, spares the question in both cases.

## Goals / Non-Goals

**Goals:** a shared post gives what it shows, in the best quality, without an account.

**Non-Goals:** see "Not in this change" in the proposal.

## Decisions

### Ferry reads the page itself
As it does for Reddit. The download goes through `Photos`, which takes any address of a picture.
*Alternative:* wait for yt-dlp. It only takes video and audio, so photos are not to be expected.

### A video in a post is read like its own link
Ferry goes on with `https://www.youtube.com/watch?v=<id>`, so a video that was downloaded before is recognised.

### Ids and names
A photo's id is its address without the size, so that sharing the post again finds it as downloaded. The title is the first line of the post's text, cut to 200 letters, or the channel's name without a text.

### One address for each post
Links from the app carry parameters that change with each share. Ferry keeps only `https://www.youtube.com/post/<id>`.

## Risks / Trade-offs

- [YouTube changes its page] → a missing post in a page that answers is reported as "Ferry couldn't read YouTube's page. An update of Ferry may fix it."
- [YouTube may turn away some networks] → the same messages as for its videos.
- [Whether a moving GIF stays one with `=s0` is not known, as none was found] → a follow-up in `tasks.md`.
