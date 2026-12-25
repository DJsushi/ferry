# Design

## Context

See proposal.md for the motivation. Before this change `MediaInfo` kept only heights and codecs.
Live yt-dlp responses, read on 2026-12-25 with the options Ferry uses, contain:

| Site | Size per format | Bitrate per format | Duration | HEAD on the format's URL |
|---|---|---|---|---|
| YouTube | exact for 27 of 48, all that Ferry picks | 42 of 48 | yes | not needed |
| Instagram | none | the DASH formats, 3 of 6 | none | exact size, all 6 |
| Reddit | none | all 7 | none | exact size, all 7 |

## Goals / Non-Goals

**Goals:** an estimate good enough to tell 5 MB from 50 MB; pure-Kotlin arithmetic with unit tests.

**Non-Goals:** an exact size; a warning or a limit for large files.

## Decisions

### Sources, best first
1. The size yt-dlp reports for the formats the choice would pick (`filesize`, `filesize_approx`).
2. MP3 at a set bitrate: bitrate x duration. "Best" is variable and depends on the sound: four real
   files came out at 139 (an old mono clip), 173, 225 and 285 kbit/s, so Ferry counts with 220.
3. Otherwise the picked formats' bitrate x duration, video and audio added up.
4. When the duration or bitrate is missing: a HEAD request for the format's URL (`Content-Length`).
   It is sent only for the streams an offered choice needs, up to four per share, at the same time.
   A stream's size and bitrate also give the missing duration, which is what MP3 needs, so the DASH
   manifest is not read. An answer that is a playlist or manifest does not count as a size.

*Alternative:* always HEAD; slower, and streams split into fragments have no single URL.

### Which format counts
Ferry has to predict yt-dlp's pick from `EngineArgs`: for video, the best stream at or below the
chosen height, H.264 first for MP4, plus the best audio. It need not match exactly; the nearest
height's stream is close enough for "about".

### Shown rounded
Android's short file size formatter, with "about" in front. Nothing is shown when unknown.

### Measured
Saved on the emulator on 2026-12-25, button text against the real file:

| Item and choice | Button | File |
|---|---|---|
| YouTube song, 480p MP4 | 18 MB | 17.6 MB |
| Reddit clip, 480p MP4 | 7.4 MB | 7.4 MB |
| Instagram reel, best MP4 | 2.4 MB | 2.4 MB |
| Instagram reel, 192k MP3 | 461 kB | 485 kB |
| Reddit clip, original audio | 884 kB | 882 kB (944 kB with its cover) |
| Spotify track, best MP3 | 5.9 MB | 7.3 MB |
| Reddit clip, best MP3 | 1.5 MB | 1.2 MB |
| Instagram reel, best MP3 | 529 kB | 562 kB |

## Risks / Trade-offs

- [Best MP3 of a very quiet or mono recording is overestimated, by up to about 60 %] -> accepted; the
  files are small.
- [Peak or average bitrates differ from the real size] -> "about", and task 2.2 compares with real files.
- [A server ignores HEAD or answers slowly] -> short timeout, then no estimate.
- [The button text gets too long on a 360 dp screen] -> checked there in task 3.1.
