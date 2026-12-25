# Proposal

## Why

There is no single Android app that takes a link from any app's share menu (Instagram, Reddit,
YouTube, Spotify, ...) and either saves the video or audio, or passes it straight on to another
app such as a Telegram chat. Existing tools cover parts: yt-dlp front ends (Seal, YTDLnis) handle
video sites, separate apps (Geet) turn Spotify links into YouTube Music downloads. Ferry joins
both behind one share flow.

## What Changes

- New app Ferry (`dev.gaens.ferry`), starting from the blank Compose project.
- Two share-menu entries, **Ferry Save** and **Ferry Send**: the action is chosen in the
  Android share menu, before Ferry opens.
- A bottom sheet over the sharing app: preview, audio or video, quality, format (MP3 by
  default, with a warning when a choice loses quality), "remember for this site", one
  button matching the entry.
- Per-site defaults keyed by site and action; a stored default skips the sheet.
- Downloads through yt-dlp (youtubedl-android) with ffmpeg; yt-dlp updates itself in the app.
- Spotify track links resolved to the matching YouTube Music track by metadata scoring, the way
  spotDL does it, without a Spotify API key.
- Save writes to shared storage; Send downloads to a private cache and hands the file to the
  system share menu.
- Version 1 handles single tracks and posts only. Albums and playlists are out of scope, but
  the design must let them be added without reworking the flow.
- Distribution outside Google Play (GitHub releases, F-Droid later), one APK per ABI, each
  under 100 MB.

## Capabilities

### New Capabilities
- `share-intake`: the two share entries, accepting shared text, finding the link in it,
  recognising its site, and rejecting unsupported text.
- `share-sheet`: the bottom sheet, its choices, the quality-loss warning and the "remember"
  option.
- `site-defaults`: stored per-site, per-action defaults that skip the sheet, and the settings
  screen that lists, edits and removes them.
- `media-fetch`: downloading audio or video from a link with the chosen options, including
  Reddit posts without an account, converting and tagging it, progress and errors, and keeping
  the download engine up to date.
- `music-link-resolution`: turning a Spotify track link into the matching YouTube Music track.
- `media-delivery`: what happens to a finished file: saved to shared storage (Save) or handed
  to another app and cleaned up afterwards (Send).

### Modified Capabilities

None (new project).

## Impact

- New dependencies: `io.github.junkfood02.youtubedl-android` `library` and `ffmpeg`
  (0.18.1 at the time of writing), roughly 52 MB per ABI before the app's own code.
- ABI splits are required: a universal APK with all four ABIs would be about 194 MB.
- The installed size is larger than the APK, because the engine unpacks its zipped Python and
  ffmpeg on first run.
- Network access to the shared sites, YouTube Music, `open.spotify.com`, `embed.reddit.com` and
  `v.redd.it`.
- Downloading from these services breaks their terms of service; Google Play does not accept
  such apps, so Ferry ships outside it.
