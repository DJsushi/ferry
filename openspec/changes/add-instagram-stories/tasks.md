# Tasks

## 1. Before anything is built

- [x] 1.1 The user reads the proposal and says yes to building (2026-12-31)
- [x] 1.2 With the user's yes and an account, open one photo story and one video story in the signed-in view with a throwaway page; note in `design.md` what the page holds. A story that is over was not at hand, see Follow-ups
- [x] 1.3 Save cut-down pages as fixtures; verify that no names or addresses of private people are left in them

## 2. Reading a story

- [x] 2.1 Tell links to stories apart and give each one address; verify unit tests written first: links from the app with changing parameters, highlights, a profile
- [x] 2.2 Read the story from the page; verify unit tests written first: photo, video with its qualities, all parts in their order, the shared one, over, not visible for this account, signed out, a warning
- [x] 2.3 Use the account for it, without a try before; verify tests written first: each scenario, a paused account, a job without a sheet, "Download again"
- [x] 2.4 Open the picker with the shared part picked; verify tests written first: the third of five, a single part, the shared part gone while others are there

## 3. Texts for users

- [x] 3.1 The help screen and `README.md`; verify UI tests written first

## 4. Integration

- [x] 4.1 Run the full test suite, and look at the offer to sign in and the question in the minified release on the emulator
- [x] 4.2 The user tries a photo story and a video story on a phone

## Follow-ups

- Look at the page of a story that is over, and of one that the account cannot see. Sharing the link of the first check again a day later is enough for the former.
- Ask the owner of a story whether the account is among the viewers after Ferry read it, also for parts that were not opened.
- A story that was read before is known for some days. Parts that were added since show up only when one of them is shared.
- A photo story with music is saved as the photo, without the music.
- Checked on 2026-12-31 with the minified release: the offer to sign in on the emulator, and on a phone a real story after "Try", with its files downloaded.
