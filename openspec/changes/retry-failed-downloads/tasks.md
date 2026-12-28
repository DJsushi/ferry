# Tasks

## 1. Before anything is built

- [ ] 1.1 Archive all other changes that this one builds on, see `proposal.md`; verify that `openspec validate retry-failed-downloads --strict` passes afterwards
- [x] 1.2 Check which existing tests would have to change, tell the user, and wait for a yes if there are any

## 2. Reasons and refusals

- [x] 2.1 Give each reason a fixed name and its offer in one table; verify unit tests written first: every message a failure can carry is in the table, an unknown name reads as "The download failed" with "Retry"
- [x] 2.2 Recognize YouTube's refusals, with a message of their own; verify unit tests written first on the engine's real output, and that a private video still counts as private
- [x] 2.3 Stop after five refusals in a row; verify tests of `FetchWorker` written first: blocked in the middle, now and then, items already downloaded still handed over

## 3. Keeping failures

- [x] 3.1 Store failures beside the downloads, with removal and undo; verify unit tests written first: older records still read, never in "already downloaded", reuse or a send, still there after the period, replaced by a second failure, gone with the download, in place of a grey entry of the same item
- [x] 3.2 Record failures from the job, for single items, items of a post and links that could not be read; verify tests of `FetchWorker` written first, also that a cancel and a login needed on screen record nothing, and that nothing is recorded before the job ends
- [x] 3.3 Number the files of a send by their pick; verify a test written first: the second of three fails, the third keeps its place

## 4. Waiting for the connection

- [x] 4.1 Wait up to ten minutes and go on with the same item, with the text in the notification and the sheet; verify tests of `FetchWorker` with a fake network written first: back in time, not back, cancelled while waiting, a failure with a network
- [x] 4.2 On the emulator, turn on airplane mode during a save of several items and during a send with the sheet open, and turn it off again; verify that both go on

## 5. Retry

- [x] 5.1 Retry items of a share into their old group and place; verify tests of `FetchWorker` written first: one of fifty, all but those without a match, fails again with another reason, cancelled, a send that opens nothing
- [x] 5.2 Show a running retry in its rows and not at the top, cancel single items of it, and show its end, also after Ferry was closed, with the notification only when the list is not on screen; verify unit tests written first, and on the emulator with Ferry closed meanwhile
- [x] 5.3 Ask before a retry uses the account, with one page for all items; verify tests of `ShareViewModel` and `FetchWorker` written first: yes, no, warning off, account paused

## 6. The list

- [x] 6.1 Show failed rows, single and in groups, on the page of a share and as one row in "Files"; verify UI tests written first, one for each scenario about the list, also a group with files, deleted and failed items, the time on failed rows, and that rows stay equally high
- [x] 6.2 Let failed rows be selected, dragged over, removed and brought back, with only files counted for sending; verify UI tests written first
- [x] 6.3 Open the list or the share's page from the notification of a failure; verify unit tests written first, and that the offer to sign in and "Ready to send" still lead where they did
- [x] 6.4 Leave out songs without a match in "Pick next 100"; verify a unit test written first
- [x] 6.5 Find failed items in the search, with the chip "Failed"; verify unit and UI tests written first, one for each scenario
- [x] 6.6 Look at the list on the emulator at 360 x 640 dp, with the largest text, in light and dark, and at what a screen reader reads

## 7. Integration

- [x] 7.1 Install over the released version with files in its list; verify that all are still listed
- [ ] 7.2 On a device that YouTube accepts, save ten songs, one of them without a match, with the connection cut for more than ten minutes; retry the failed ones and check order and tags
- [ ] 7.3 Run the full test suite, repeat 7.2 with three songs in the minified release build, and check the size of the APKs

## Follow-ups

- [ ] 1.1 waits for `show-dates`, which is built but not archived. Its specs only fit together with this change once it is, so archive it first, then this one. Both change "Grouped by share"; the text here already contains
  that of `show-dates`.
- 1.2: no existing test needed another expectation. One got a line more, and a name that says so: no second run after a refusal.
- [ ] 7.2 needs a device that YouTube accepts: ten songs from Spotify, one of them without a match. On the emulator it was done with three SoundCloud tracks, see below.
- [ ] Retry a post that was read with an account, with a real one. The questions, the single page for all items and a paused account were checked by tests only.
- [ ] YouTube's "too many requests" was not seen for real, its text comes from the engine's source. "Sign in to confirm you're not a bot" is the engine's real output. The stop after five in a row was checked by tests only.
- [ ] On a phone with TalkBack: failed rows are read with "Not downloaded", their title and the reason. On the emulator these texts were found, but not listened to.
- After a refusal Ferry does not ask YouTube a second time with other clients any more, as that would be one more refused request.
- A link that cannot be read while its sheet is open is told there and not listed.

Checked on 2026-12-28 on the emulator:

- 7.1 over a debug build of 0.1.2: all three entries were still listed, two of them as one group, and a file could be sent again.
- 7.3 in the minified release build, with three SoundCloud tracks: after ten minutes without a connection all three were listed with "No internet connection", and "Retry all" brought them back in their order and with their
  titles and artists. With a connection after five minutes the download went on by itself. The full test suite passed, and the APKs have 49 to 59 MB (debug: 64 to 73 MB). 7.3 stays open only for songs from YouTube.
- 5.2 with Ferry killed during a retry: the job went on and brought both files; its notification opened the page of the share. With the list on screen no notification came.
