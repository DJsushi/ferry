# Tasks

## 1. Settle the unknowns

- [x] 1.1 Go through "Proposed, not yet confirmed" in `design.md` with the user; verify each point is moved to "Decisions" or changed, and the specs still match
- [x] 1.2 Read a real Instagram carousel (videos and photos), an X post with several videos and a YouTube playlist with yt-dlp, and save the responses as fixtures; verify `design.md` states what each gives, and whether photos can be fetched without a login

## 2. Several items per link

- [x] 2.1 Parse a listing into items with title, length, thumbnail and kind (video or photo); verify unit tests on the fixtures from 1.2, and that `watch?v=...&list=...` stays one item
- [x] 2.2 Fit one choice to each picked item; verify unit tests for mixed qualities and photos

## 3. Picker in the sheet

- [x] 3.1 Show the strip with picks and the count on the button; verify Compose UI tests per scenario, an `@Preview` per state, a screen reader label per item, and the layout on a 360 dp wide screen
- [x] 3.2 Add "Show all" as a list in the same sheet; verify a Compose UI test that picks survive switching
- [x] 3.3 Open the sheet with the stored choice when a site default meets several items; verify tests for one item and for several

## 4. Fetch and deliver

- [x] 4.1 Fetch all picks in one job with overall progress and cancel; verify on the emulator that cancel leaves no file
- [x] 4.2 Hand several files to the share menu, or save each, photos into `Pictures/Ferry`; verify on the emulator on API 37 and API 28
- [x] 4.3 Deliver what worked and say how many failed; verify unit tests for some and for all failing

- [x] 4.4 Let a send go on when the sheet is closed; verify on the emulator with back, swipe and "Cancel"

## 5. Integration

- [x] 5.1 On a real phone, send a mixed carousel and an X post to a Telegram chat, and save three videos of a playlist; verify every file arrives and note any app that refuses them as a new task

## Follow-ups

Not verified yet:

- An X post that mixes photos and videos; the order is only tested on a made-up response.
- Which apps besides Telegram take several files at once, and photos and videos together.
- Fetching a photo again when its address has expired after some days.
- Fetching many items, such as 50 or more playlist videos, in one job.

Ideas for later, each a change of its own:

- Posts of private accounts the user follows: an optional sign-in per site, Instagram first, on the
  site's own page inside Ferry. Ferry keeps only the cookies, out of backups, and uses them only
  when a post cannot be read without a login. First find out whether yt-dlp reads private posts that
  way. Risk: the site may lock an account that is used by an automated tool.
