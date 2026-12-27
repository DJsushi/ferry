# Tasks

## 1. Settle the open decisions

- [x] 1.1 Ask the user about "Proposed, not yet confirmed" in `design.md`; verify that the heading says confirmed, and that specs and tasks match the answer

## 2. Compile

- [x] 2.1 Write the script that builds and tries the new zip; verify on the emulator that the result gives the same version as the original, and that a damaged original leads to an error and no file
- [x] 2.2 Tell from the file whether it is prepared; verify unit tests written first with small zips: sources only, compiled for this Python, compiled for another one, and no zip at all

## 3. Run it

- [x] 3.1 Prepare after an update and in a background job when Ferry starts with an unprepared engine, with the swap while all slots are held; verify unit tests written first for the order (compile, take the slots, rename), for a failure that leaves the old file, and for no work when the file is prepared
- [x] 3.2 On the emulator, start Ferry after a fresh installation; verify in the log that it prepares once, that the settings show the same version, and that a second start does nothing
- [x] 3.3 Add a line to `AGENTS.md` that a bump of the engine library needs a check that preparing still works; verify that it names the log line to look for

## 4. Less work per link

- [x] 4.1 Pass `--ies` with the readers of the supported sites in every run; verify a unit test for the arguments, and on the emulator that one link per site and each kind of short link is still read
- [x] 4.2 Keep each item's JSON with the reading and download from it, with title and tags as today; verify unit tests written first for a fresh reading, one older than an hour, a listed playlist item, Spotify's tags, and an item from a post with several videos
- [x] 4.3 Read the link again when a download from the kept JSON fails; verify a `FetchWorkerTest` case written first, and that a cancel does not cause a second try

## 5. Integration

- [x] 5.1 On the emulator, share links while the engine is being prepared and during the swap; verify that all of them download
- [x] 5.2 On the emulator, kill Ferry during the compiling; verify that the next link works and that Ferry finishes the work after its next start
- [x] 5.3 Compare a TikTok photo post, a TikTok video and a YouTube link before and after, three times each; verify that the numbers are in `design.md` and that the photo post takes less than half of today's time
- [x] 5.4 Repeat 3.2 in the minified release build; verify the same result
- [ ] 5.5 Repeat 5.3 on the user's Pixel 8 Pro, which they agreed to on 2026-12-27; ask before installing if the build would replace the released Ferry and its data, and verify that the numbers are in `design.md`

## Follow-ups

- 5.5 lacks the YouTube link. On 2026-12-27 YouTube answered "Sign in to confirm you're not a bot" on the emulator, to the
  code from before this change as well, probably after too many test requests from one connection. TikTok is measured.
- Not checked: Android 9 (`Ferry_API_28`), and preparing after an update started by hand in the settings. That one starts the
  same background job as Ferry's start does.
- YouTube answered 403 twice in 15 downloads from a kept reading, both times for the same track, whose address worked again
  20 seconds later. Ferry read the link again each time and the file arrived. Worth a look if it shows up more often.
