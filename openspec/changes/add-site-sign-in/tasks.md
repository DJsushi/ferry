# Tasks

Nothing in group 2 or later starts before group 1 is done.

## 1. Find out whether it works

- [x] 1.1 Ask the user about "Proposed, not yet confirmed" in `design.md`; verify that the heading is changed to confirmed decisions, or that the design and the specs follow the answer
- [ ] 1.2 The user runs the test under "The test with yt-dlp" below, for a private post their account can see and for one it cannot; verify that the first lists its photos and videos, and that the error of the second is saved as a fixture in `app/src/test/resources/errors/`. If the first fails, stop and ask about the alternative in `design.md`
- [ ] 1.3 Try the sign-in in a WebView with a throwaway page of the debug build; the user signs in on the phone or the emulator; verify that `sessionid` is there afterwards and that Ferry's own yt-dlp reads the private post with it. Remove the throwaway page

## 2. Login

- [ ] 2.1 Read, write as a cookie file and delete the cookies of one site; verify unit tests written first: only that site's cookies are in the file, the file is gone after a run that fails, and signing out leaves other sites alone
- [ ] 2.2 Add the backup rules; verify with `bmgr` on the API 37 and API 28 emulators that a restored Ferry has its site defaults and is not signed in
- [ ] 2.3 Build the sign-in page; verify on the emulator that it shows the host, opens no address other than `https`, and closes after a sign-in or on back
- [ ] 2.4 Add the accounts section to the settings with sign-in, sign-out and the switch for the warning; verify UI tests for signed in and signed out, and change the texts in the help screen and `README.md`

## 3. Read with the account

- [ ] 3.1 Tell "signed out" and "the account can't see this post" apart; verify unit tests written first from the fixture of 1.2 and from yt-dlp's warning about invalid cookies
- [ ] 3.2 Give `Resolver` a way to read posts and reels with the login, and mark the items it returns; verify tests: no cookies for other sites, for stories, or without a yes
- [ ] 3.3 Teach `ShareViewModel` the offer, the question, the yes for one share and the tick box; verify a test written first for each scenario of "First without the account", "Offer to sign in", "Warning before the account is used" and "Turn the warning off", and for "Read with the account before"
- [ ] 3.4 Show the offer and the question in the sheet; verify UI tests and a look at 360 dp width with large text and a screen reader's labels

## 4. Jobs

- [ ] 4.1 Carry the yes in `FetchRequest` and use the login for videos and for expired photo addresses; verify `FetchWorkerTest` cases with and without a yes, and with the warning off
- [ ] 4.2 End a job that may not ask with the notification, and open the question from it; verify tests for save and send, and that an intent from outside can only cause the question

## 5. Integration

- [ ] 5.1 With a signed-in account, save and send a private post with several items; verify the files, that one yes was enough, and that no cookie shows up in `adb logcat` or in the cache folder afterwards
- [ ] 5.2 Go through a save with a site default: notification, tap, question, saved file; verify the same with the warning turned off
- [ ] 5.3 Share a public post while signed in; verify that no request carried the login
- [ ] 5.4 Repeat 5.1 in the minified release build; verify the same result and an APK under 100 MB

## 6. Follow-ups

## The test with yt-dlp

It runs yt-dlp on the computer without browser imitation, like on the phone, with the login of a browser there. It
makes real requests through that account; a throwaway account is safest. In fish:

```fish
mkdir -p /tmp/like-phone
echo 'raise ImportError("off, as on the phone")' > /tmp/like-phone/curl_cffi.py
env PYTHONPATH=/tmp/like-phone nix shell nixpkgs#yt-dlp -c yt-dlp --cookies-from-browser firefox --ignore-no-formats-error --flat-playlist --print '%(id)s %(ext)s %(height)s' 'POST_URL'
```

Replace `POST_URL`, and `firefox` with `brave`, `chrome`, `chromium` or `vivaldi` if needed. Each photo or video gives
one line; photos show `NA`. Never save or paste the cookies themselves. Tried without a login on a public post on
2026-12-26: it works.
