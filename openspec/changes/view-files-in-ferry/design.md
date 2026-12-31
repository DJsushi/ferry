# Design

## Context

See proposal.md for the motivation. Today files leave Ferry in two places: a tap in the list (`MainActivity.open`) and the "Saved" notification of a single file. Ferry has no player and shows pictures only as small thumbnails.

Ferry saves videos as MP4 (H.264 and AAC where the site has them) and songs as MP3, or both in the original format, which can be nearly anything a site offers: WebM or MKV with VP9 or AV1, Opus, M4A, Ogg.

The user decided on 2026-12-31: a quick listen, no real music player; songs in a small panel instead of full screen; jumping to any point in songs and videos. The rest are proposals until the user says yes to building.

## Goals / Non-Goals

**Goals:** see or hear any file with one tap, and jump to any point in it.

**Non-Goals:** playing on after leaving Ferry, controls on the lock screen or in a notification, playing the next song by itself, repeat, speed, subtitles, editing, moving GIFs, swiping from one share into the next, showing something before it is downloaded.

## Decisions

### Android's own player
`MediaPlayer` is part of Android and adds nothing to the APK. Checked on 2026-12-31 with a throwaway app on the emulator, Android 9 and 17, with made files of 30 s whose brightness tells the second:

| | Android 17 | Android 9 |
|---|---|---|
| MP4 with H.264 or H.265, MKV with H.264 and Opus, WebM with VP9 | plays, jumps exactly | plays, jumps exactly |
| AV1 in WebM or MP4 | plays, jumps exactly | no picture |
| MP3 (variable bitrate, with cover), M4A, Opus, Ogg Vorbis, FLAC | plays, jumps exactly | plays, jumps exactly |

An exact jump in a video took 0.1 to 0.5 s, once 1 s; one to the nearest full picture before it under 0.1 s, but up to 10 s away from the place asked for.
*Alternative:* Media3, Google's player library. It uses the same decoders, so it shows no AV1 on Android 9 either, and it makes the APK larger. In the same check it could not play H.264 on the Android 17 emulator, for a reason that was not looked into. It would be the choice if Ferry ever were to play on in the background.

### Rough while dragging, exact on letting go
While the finger is on the bar the video jumps to the nearest full picture, which is quick enough to follow, and to the exact place when it lets go. Before Android 8 there is no exact jump, so there it stays at the nearest full picture.

### Full screen for photos and videos, a panel for songs
A cover does not need a screen, and with the list in view the next song is one tap away. In a share with both, swiping goes through photos and videos only.
*Alternative:* one full screen for everything. Less to build, but slower for going through several songs.

### The full screen is a page of its own
An activity, opened with the share's job and the file. Black with its own system bars whatever the theme, it turns with the phone, and the notification can lead there directly. Which files it swipes through is read from the list by the job.

### The panel is part of the bottom bar
It stands directly on "Recent" and "Settings". So "Paste link", the arrow, the buttons of a selection and messages move up by themselves, and it stays while the user moves around in Ferry.

### Songs end with Ferry
When Ferry leaves the screen, the song and the video pause, and are still there at the same place on coming back. Playing on would need a service, a notification with controls and a queue.

### What cannot be shown
The player reports an error, or plays the sound and never reports a first picture; both were seen in the check. Then Ferry says that this phone cannot show the video and offers "Open in another app".

### Large photos
Read no larger than 4096 pixels on the longer side, which is enough to zoom in and keeps memory in bounds.

## Risks / Trade-offs

- [Real phones have decoders of their own, and the check used made files on an emulator] → try real downloads on a phone before the release, among them an original format.
- [Zooming, swiping, the bar and the back gesture share one screen] → swiping only when not zoomed; the bar keeps clear of the edges.
- [The panel takes room on small screens with large text] → two lines at most, checked at 360 dp with the largest text.
- [Someone wants their own app at once, as before] → one more tap. A setting would come only if somebody asks.

## Open Questions

None.
