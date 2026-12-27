# Tasks

Nothing in group 2 or later starts before group 1 is done. Checks with a login use a second account, and open as few posts as possible.

## 1. Find out whether it works

- [x] 1.1 Build a throwaway page into a test copy of Ferry, not into the repository. The user signs in to X there and opens one public and one sensitive post; verify that `auth_token` is there after the sign-in, that the memory holds the post under a known id, that a photo and a video download without cookies, and that X shows no warning. Record in `research.md` what each page looked like. If X refuses or warns, stop. (Protected posts were part of this; on 2026-12-27 the user decided to assume that they work, see 5.1 and 5.2)
- [x] 1.2 Check that a post with several videos, one with a GIF, and an answer are found completely, and only the shared post; verify against yt-dlp's list. (A post that quotes another one is left, see 5.3)
- [x] 1.3 Save fixtures in `app/src/test/resources/x/`: public posts as they are, and from 1.1 only the structure; verify that no name, text, id, address, token or cookie of a protected post or of the account is in them
- [x] 1.4 Settle "Open Questions" in `design.md` with the user, and adjust the specs to the answers

## 2. Links and login

- [x] 2.1 Build X links from the name and number of the post; verify unit tests written first: `s` and `t`, `twitter.com`, `mobile.`, `/photo/1`, `/i/status/`, and links that are no post
- [x] 2.2 Add X to the sites with its login page, cookie and hosts; verify tests written first: signing out of one site leaves the other signed in, and a pause or tick box counts for one site only
- [x] 2.3 Show both sites in the settings and give every text the site's name; verify UI tests for both, and a look at 360 dp width with large text

## 3. Read with the account

- [x] 3.1 Move the hidden page and its answers out of `resolve/instagram` without changing behaviour; verify that all existing tests pass unchanged (only moved names were adjusted in them)
- [x] 3.2 Turn the page's data into yt-dlp's lines; verify unit tests written first from the fixtures: photos, video, GIF, mixed posts, qualities, and the same ids as yt-dlp gives
- [x] 3.3 Tell apart the post, signed out, "can't see it" and everything else; verify unit tests written first, with an unknown page and the post's address without the post as "paused"
- [x] 3.4 Offer the account where yt-dlp says that a login is needed, and only there; verify tests written first with yt-dlp's real messages for protected, sensitive, removed and refused (403)
- [x] 3.5 Use the site of the link in the sheet, the job and the notification, with the question for X; verify the scenarios of `site-sign-in` as tests for X, and that the tests for Instagram still pass

## 4. Integration

- [x] 4.1 Load a public post on the emulator through the whole way without a login; verify one page load, a normal window size, no sound, and no request that X's page does not make itself
- [x] 4.2 On the user's phone, save one post that needs a login with the minified release build and share it again; verify the file, that one page was opened in all, and that no session cookie is in the log. Done on 2026-12-27 with a sensitive public post: one page, found in about 3 seconds, one video saved, and the second share used that file. (Planned with a protected post, see 5.1; cookies outside the WebView's folder, see 5.5)
- [x] 4.3 Change the help screen and `README.md`; run the full test suite, update over the released version, and check the size of the APKs

## 5. Follow-ups

- [ ] 5.1 Not tested, only assumed: a protected post that the account can see is in the page's memory like any other, and its files load without the login. Check it when the user has a link to one
- [x] 5.2 What X shows for a protected post that the account cannot see: error code 179, seen on the user's phone on 2026-12-27
- [ ] 5.3 Not tested: a post that quotes another one with media. X limited this connection on 2026-12-27; try one without an account later
- [ ] 5.4 Not tested: a sensitive post with an account that has no stated age. Ferry pauses the account then
- [ ] 5.5 Not tested: that no cookie of X is stored outside the WebView's folder. The minified build on the phone does not let its files be read. No code of Ferry writes one
