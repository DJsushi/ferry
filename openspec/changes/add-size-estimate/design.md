# Design

## Context

See proposal.md for the motivation. `MediaInfo` keeps only heights and codecs today. The saved
yt-dlp responses in `app/src/test/resources/metadata/` (checked 2026-12-25) contain:

| Site | Size per format | Bitrate per format | Duration |
|---|---|---|---|
| YouTube | none | 43 of 49 | yes |
| Instagram | none | only the DASH formats, 3 of 6 | none |
| Reddit | none | all 7 | none |

These fixtures may have been trimmed when saved, so live responses must be checked first (task 1.1).

## Goals / Non-Goals

**Goals:** an estimate good enough to tell 5 MB from 50 MB; pure-Kotlin arithmetic with unit tests.

**Non-Goals:** an exact size; a warning or a limit for large files.

## Decisions

### Sources, best first
1. The size yt-dlp reports for the formats the choice would pick (`filesize`, `filesize_approx`).
2. MP3 at a set bitrate: bitrate x duration. "Best" is variable; one real file came out at 273 kbit/s.
3. Otherwise the picked formats' bitrate x duration, video and audio added up.
4. When the duration or bitrate is missing: a HEAD request for the format's URL (`Content-Length`).
   This does not work for MP3, whose size differs from its source. For Reddit, the DASH manifest
   itself states the duration, which may be simpler than HEAD.

*Alternative:* always HEAD; slower, and streams split into fragments have no single URL.

### Which format counts
Ferry has to predict yt-dlp's pick from `EngineArgs`: for video, the best stream at or below the
chosen height, H.264 first for MP4, plus the best audio. It need not match exactly; the nearest
height's stream is close enough for "about".

### Shown rounded
Android's short file size formatter, with "about" in front. Nothing is shown when unknown.

## Risks / Trade-offs

- [Peak or average bitrates differ from the real size] -> "about", and task 2.2 compares with real files.
- [A server ignores HEAD or answers slowly] -> short timeout, then no estimate.
- [The button text gets too long on a 360 dp screen] -> checked there in task 3.1.
