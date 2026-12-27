# Tasks

## 1. Measure first

- [x] 1.1 Measure on the emulator how long a SoundCloud set of about 50 tracks takes when read in full, and whether SoundCloud refuses any; verify that both numbers are in `design.md`
- [x] 1.2 Tell the user the numbers from 1.1 if a set of 50 takes longer than 20 seconds or tracks are missing, and ask whether reading in full stays; verify that `design.md` has the answer

## 2. SoundCloud

- [x] 2.1 Save real answers for a set with full tracks and previews, for its details, and for a single preview as shortened fixtures; verify that failing tests cover titles, covers, lengths, own addresses, ids as for single tracks, and the preview flag
- [x] 2.2 Give each track of a set its own address and ask SoundCloud for the details; verify that the tests for sets from 2.1 pass, with more than 50 tracks, with an answer that lacks a track, and without an answer
- [x] 2.3 Set the preview flag; verify that its tests from 2.1 pass, with one that a full track of 30 seconds is no preview
- [x] 2.4 Show the preview notice in the sheet, and open the sheet for a preview in spite of a default; verify unit tests written first in the tests of `ShareViewModel`, and a screenshot of both notices at 360 dp width
- [x] 2.5 Name SoundCloud in the README; verify that the line mentions tracks, sets and previews

## 3. Facebook

- [x] 3.1 Cut the numbers from titles, with a real reel as fixture; verify tests written first for both numbers, one number, a title with its own "|", and "Best views | Alps"
- [x] 3.2 Add Facebook to the README; verify that the line says public videos and reels

## 4. TikTok

- [x] 4.1 Leave profile links out of `holdsOne`; verify tests written first in `SharedLinkTest` for profile, video and short links, with and without a query
- [x] 4.2 Add TikTok to the README; verify that the line says that photo posts do not work

## 5. Integration

- [x] 5.1 On the API 37 emulator, save a TikTok video, a Facebook reel and two tracks of a SoundCloud set, and send one of each; verify that the files play and have the right names
- [x] 5.2 Share short links as the three apps make them (real ones from public yt-dlp issues, as the user agreed), a TikTok photo post, a Facebook video that needs a login, and a TikTok profile with a save default; verify the messages and the picker from the specs
- [x] 5.3 Repeat the saves from 5.1 in the minified release build; verify the same result

## 6. Found while checking

- [x] 6.1 Offer a Facebook video without codecs and height as a video; verify a test written first with the real answer for a `fb.watch` link, and on the emulator that it is saved as a video
- [x] 6.2 Take the `client_id` from yt-dlp's cache instead of its printed pages; verify the tests of 2.2, and on the emulator that a set still has covers and that a single track is read faster

## Follow-ups

- A short link counts as a site of its own, as `youtu.be` always did: a choice remembered for `vm.tiktok.com` or
  `on.soundcloud.com` does not apply to `tiktok.com` or `soundcloud.com`, and the other way round. Seen on 2026-12-27.
- 5.1 to 5.3 were checked on the x86_64 emulator with API 37 only, not on a phone.
