# Tasks

## 1. The job

- [x] 1.1 Archive `open-where-it-matters`, whose requirement this change alters; verify that `openspec validate show-running-downloads --strict` passes afterwards
- [x] 1.2 Let a job tell its items and their state, from the start to the end; verify tests of `FetchWorker` written first: a save, a send, a link that is still read, a failed item, a job that runs again, nothing left behind after the end, a cancel or a crash
- [x] 1.3 Cancel single items; verify tests of `FetchWorker` written first, one for each scenario of the requirement, also that nothing half done is left and that the bar never goes back
- [x] 1.4 On the emulator, cancel the item that is being fetched, for a video and for a song that is being converted; verify that the engine's process ends and the next item starts

## 2. The app

- [x] 2.1 Show running shares at the top of both lists, and hide their finished files there; verify UI tests written first, one for each scenario, also with an otherwise empty list, during a search and while selecting
- [x] 2.2 Show the page of a running share with its buttons; verify UI tests written first: each state of an item, the end while the page is open, and what a screen reader reads
- [x] 2.3 Lead the notification to this page; verify unit tests written first, and on the emulator with a save, a send and a single video

## 3. Integration

- [x] 3.1 On the emulator, save ten items, cancel two, kill Ferry halfway and let Android start the job again; verify that eight are there once
- [x] 3.2 Look at list and page at 360 x 640 dp, with the largest text, in light and dark, and with animations off
- [x] 3.3 Run the full test suite, repeat 3.1 in the minified release build, and check the size of the APKs
- [x] 3.4 Check that `retry-failed-downloads` still fits what was built. It repeats and changes "Running shares in the list" and "Cancel single items" from here and "Chips" from `recent-search`: copy over whatever changed in these three while building, or it is lost when that plan is archived; verify that `openspec validate retry-failed-downloads --strict` passes

## Follow-ups

- [ ] With TalkBack on a phone: a running row is read with its title and how far it is, the progress does not interrupt the reading, and the X says "Cancel" and the title
- [ ] On a device that YouTube accepts: cancel the item that is being fetched, and one that is being converted, for a YouTube playlist and a Spotify playlist. Checked on the emulator with X, Reddit and SoundCloud
- [ ] The user looks at the list, at the page and at the texts "Downloading", "Waiting", "Cancel …"
- [ ] The user confirms how the last open item of a send behaves: when it is cancelled and others are ready, these are handed over (scenario "Send without one item"). `design.md` says for every share that
  the job is then cancelled as a whole, which is what happens for a save and for a send with nothing ready
- [ ] The user confirms that a search with a text or a chip shows no running rows, only results; the finished files of a running save are found there
- A single photo that is on its way is not cut off in the middle, as with "Cancel" before: it is dropped when its request ends
