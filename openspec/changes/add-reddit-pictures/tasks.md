# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building, also to asking other servers for linked pictures and to changing the two tests below
- [x] 1.2 Look at what was not seen yet and add it to the table in `design.md`: a crosspost of a gallery and of a text, a gallery with 20 items, an adult gallery, a post marked as a spoiler, and what the hidden WebView sees of a gallery and of a text with media. If one of them needs another way than `design.md` says, tell the user before going on

These existing tests say that a Reddit link holds one item, which is no longer true:

- `SharedLinkTest`, "links known to hold one item": `https://www.reddit.com/r/x/s/a` moves to the links that may hold several.
- `ShareActivityTest`, the save with a default that closes at once: it takes a YouTube link in place of the Reddit post. What it checks stays.

## 2. Reading a post

- [x] 2.1 Save embed pages as fixtures: picture, GIF, gallery with captions, gallery with GIFs, gallery with a failed item, deleted gallery, text with a video, poll with a picture and two videos, crosspost, picture elsewhere, YouTube link, text only, adult post, wrong community; verify that no account names of private people are left in them
- [x] 2.2 Find all media of a page; verify unit tests written first from each fixture: number, order, originals, thumbnails, no preview picture of a video, and that the existing tests for videos pass
- [x] 2.3 Tell the links apart; verify unit tests written first: `redd.it`, `/gallery/`, `/comments/`, `i.redd.it`, `preview.redd.it` with both kinds of names, `/media?url=`, and links that are no post

## 3. From the post to the sheet

- [x] 3.1 Make items of them, several videos read at the same time; verify tests written first: mixed post, the same id for a video as before, one of two videos that cannot be read, a single one that cannot
- [x] 3.2 Follow crossposts and links to supported sites once, and pictures elsewhere with Reddit's copy as the second way; verify tests written first: each scenario, two posts that link to each other, an address that is no picture
- [x] 3.3 Open the WebView only without an answer from the embed page, and read it with the same parser; verify that a text post is turned away without it, and on the emulator that a gallery and a video are found with the embed page forced off
- [x] 3.4 Look at a Reddit post before a default is used; verify tests written first: each scenario of `site-defaults` for Reddit, and the two tests named above

## 4. Texts for users

- [x] 4.1 Change the row for Reddit on the help screen and in `README.md`; verify at 360 dp with the largest text

## 5. Integration

- [x] 5.1 Run the full test suite, and in the minified release on the emulator, on Android 9 and the newest: save and send a picture, a GIF, a gallery and a text with pictures and videos; verify the files in the gallery, that the GIF moves, that sharing again finds them as downloaded, and that a video saved with the last release is still known
- [x] 5.2 The user tries it on a phone with links from the Reddit app

## Follow-ups

- 1.2: no crosspost of a text and no post marked as a spoiler was found among public samples. An adult post has the same cover as a spoiler in the page and is read in full.
- 3.3: with the embed page forced off, two shares failed after 28 s while a build kept the computer busy. Seven later ones worked, one of them still during the build. Whether a slow phone or network can hit the WebView's limit of 25 s is not known.
- 5.1: a post that links to YouTube is followed, but its download is unchecked: YouTube refused this computer ("Sign in to confirm you're not a bot"), also for the plain link.
- 5.1: about one embed page in five names videos under `cf.v.redd.it`; Ferry then took their preview pictures for photos. Fixed, with a test.
- `redd.it` has its own site default, apart from that of `reddit.com`, as `youtu.be` has.
