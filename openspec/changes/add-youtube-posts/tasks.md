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

- [ ] 4.1 Run the full test suite, and in the minified release on the emulator save the post that failed, one with one photo and one with a video; verify size and number of the files, and that sharing again finds them as downloaded
- [ ] 4.2 The user tries it on a phone

## Follow-ups

- Whether a moving GIF in a post stays one is not known, as none was found.
