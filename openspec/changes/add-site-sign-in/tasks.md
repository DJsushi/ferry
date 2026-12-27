# Tasks

Nothing in group 2 or later starts before group 1 is done. Checks with a login use a second account, if the user has one, and
open as few posts as possible.

## 1. Find out whether it works

- [x] 1.1 Ask the user about "Proposed, not yet confirmed" in `design.md`; verify that the heading is changed to confirmed decisions, or that the design and the specs follow the answer
- [x] 1.2 Build a throwaway page into a test copy of Ferry (`dev.gaens.ferry.dragtest`), not into the repository. The user signs in there and opens one private post their account can see and one it cannot; verify that the sign-in ends with `sessionid`, that the first page holds the photos and videos, and that a photo and a video of it download without cookies. Note what the second page shows. If any of it fails, stop and tell the user
- [x] 1.3 Compare the qualities and the sound of `video_versions` with yt-dlp's for two public videos, without a login; verify that the result is in `research.md`, and ask the user if something is missing
- [x] 1.4 Save fixtures in `app/src/test/resources/instagram/`: public posts as they are, and from 1.2 only the structure of the pages; verify that no name, caption, id, address, token or cookie of a private post or of the account is in them

## 2. Login

- [x] 2.1 Tell whether a site is signed in, and delete its cookies; verify unit tests written first: signing out leaves other sites alone and turns the warning back on
- [x] 2.2 Add the backup rules; verify with `bmgr` on the API 37 and API 28 emulators that a restored Ferry has its site defaults and is not signed in
- [x] 2.3 Build the sign-in page; verify on the emulator that it shows the host, opens no address other than `https`, closes after a sign-in or on back, and stays open for a paused account
- [x] 2.4 Add the accounts section to the settings with sign-in, sign-out, the pause and the switch for the warning; verify UI tests for signed in, signed out and paused, and change the texts in the help screen and `README.md`

## 3. Read with the account

- [x] 3.1 Turn the page's data into yt-dlp's lines; verify unit tests written first from the fixtures of 1.4: one photo, one video, several of both, the qualities of the manifest, and the same ids as yt-dlp gives
- [x] 3.2 Tell apart the post, signed out, the owner's profile, a changed page and "paused" from the page's last address and data; verify unit tests written first, with an unknown address and a one-word address that is no profile as "paused"
- [x] 3.3 Load the page in a hidden WebView, one at a time and with a time limit; verify on the emulator with a local page that each load asks for it once, that the page sees a normal window size, and that `instagram://` is refused; and with a public post, without a login, that its items are found
- [x] 3.4 Give `Resolver` a way to read posts and reels with the account, and mark the items it returns; verify tests: no page for other sites, for stories, without a yes, or while paused
- [x] 3.5 Teach `ShareViewModel` the offer, the question, the yes for one share, the tick box and the pause; verify a test written first for each scenario of "First without the account", "Offer to sign in", "Warning before the account is used", "Turn the warning off" and "Stop at the first sign of trouble", and for "Read with the account before"
- [x] 3.6 Show the offer, the question and the pause in the sheet; verify UI tests and a look at 360 dp width with large text and a screen reader's labels

## 4. Jobs

- [x] 4.1 Carry the one page in `FetchRequest`, download from the kept reading with the WebView's user agent, and never let yt-dlp read such a post again; verify `FetchWorkerTest` cases first: page used by the sheet, page left and addresses expired (one page for all items), a job that runs again, and the warning off
- [x] 4.2 End a job that may not ask with the notification, and open the question from it; verify tests for save and send, and that an intent from outside can only cause the question

## 5. Integration

- [x] 5.1 With a signed-in account, save a private post with several items; verify the files, that one yes was enough and one page was opened, and that no cookie shows up in `adb logcat` or in the cache folder afterwards
- [ ] 5.2 Send the same post again with a site default: notification, tap, question, sent file; verify that no page was opened for files Ferry still has
- [x] 5.3 Share a public post while signed in; verify that no page was opened with the account
- [x] 5.4 Repeat 5.1 in the minified release build; verify the same result and an APK under 100 MB

## 6. Follow-ups

- [ ] 6.1 Sign in from a share with a code from another app: the sign-in page can be found again among the recent apps (checked on the emulator), but coming back that way leaves the launcher in front once it closes, not the sheet. Verify on the phone whether the share is still there
- [ ] 6.2 Download a private post with a video through the finished Ferry. On the user's phone (2026-12-27, minified build) two private photos came through with one page; a private video was only downloaded with the test app of task 1.2; no such post was at hand
- [ ] 6.3 (rest of 5.2) Share the same private post twice, with "Try" each time; verify that the second share opens no page. On the phone it did open one, because Instagram's links differ at every share; fixed in `SharedLink.withoutTracking` and tested, but not repeated with an account. The notification, its tap and the reuse of saved files were seen to work
