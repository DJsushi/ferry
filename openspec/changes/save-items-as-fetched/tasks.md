# Tasks

## 1. Settle the open decision

- [x] 1.1 Ask the user about "Proposed, not yet confirmed" in `design.md`; verify the heading is changed to a confirmed decision, or that the notice is taken out of the design, the specs and task 3.1

## 2. Save item by item

- [x] 2.1 Let `RecentDownloads` record one item of a running job without cleaning up; verify unit tests written first: items recorded one at a time are one group in the post's order, and single files have the first item on top
- [x] 2.2 Try a test of `FetchWorker` with photos from a local web server, a kept reading of the link and a fake media store; verify that it passes for today's save of three photos, or note in "Follow-ups" why it cannot work
- [x] 2.3 Save and record each item right after its fetch, and delete its folder in the cache; keep sends as they are; verify tests from 2.2 per scenario of "Several items saved one by one", and that all existing tests still pass
- [x] 2.4 Keep finished items after a cancel and remove the code that took saved files back; verify tests for a cancel during the second of three photos for a save (one file stays, nothing in the cache) and for a send (no file stays)
- [x] 2.5 Run a stopped job again; verify a test that a second run with the same id fetches only the missing photos and saves none twice

## 3. Tell the user

- [x] 3.1 Show the notice after a stopped save and remove it when the job runs again; verify unit tests written first for its text, for a tap, and for no notice when nothing was saved

## 4. Integration

- [x] 4.1 On the API 37 emulator, save ten or more playlist videos in the debug build; verify that files show up in `Movies/Ferry` and in the list while the job runs, that a cancel keeps the finished ones with the right notice, and that sharing the link again fetches only the rest
- [x] 4.2 On the API 37 emulator, kill Ferry's process during such a save; verify that the job goes on by itself or with the next start of Ferry, and that each video is there once
- [x] 4.3 On the API 28 emulator, cancel a save of several items; verify that the finished files stay in the gallery and that no partial file remains
- [x] 4.4 On the API 37 emulator, cancel a send of several items halfway and let another one finish; verify that the first leaves nothing and the second opens the share menu once with all files
- [x] 4.5 Repeat the cancel from 4.1 in the minified release build; verify the same result

## 5. Follow-ups

- [ ] 5.1 On the phone, save several long videos, leave Ferry, and cancel halfway; the emulator checks used videos of 1 to 15 seconds
- [ ] 5.2 After sharing the link again, the older "Stopped · 2 of 5 saved" stays next to the new "Saved" notification, because each share has its own; remove it if that bothers
