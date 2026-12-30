# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building

## 2. Reading a post

- [x] 2.1 Save the posts of real pages as fixtures, cut down to the post: one photo, several, video, poll, text only; verify that no names of private people are left in them
- [x] 2.2 Tell links to posts apart, give them one address and read a post; verify unit tests written first: each fixture, number and order of photos, original addresses, ids, titles, a deleted post, a page without a post
- [x] 2.3 Make items of it in `Resolver`; verify tests written first: each scenario

## 3. Texts for users

- [x] 3.1 Name photos of posts in the row for YouTube on the help screen and in `README.md`; verify the existing tests of the help screen

## 4. Integration

- [x] 4.1 Run the full test suite, and in the minified release on the emulator save the post that failed and one with one photo, and share a deleted one; verify size and number of the files, and that sharing again finds them as downloaded
- [ ] 4.2 Save the video of a post on a phone or another network; on 2026-12-30 YouTube refused this computer ("Sign in to confirm you're not a bot"), for the post as for the video's own link, so only the way to the right video was checked
- [ ] 4.3 The user tries it on a phone

## Follow-ups

- Whether a moving GIF in a post stays one is not known, as none was found.
