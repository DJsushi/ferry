# Proposal

## Why

Every link waits for yt-dlp to start, once for reading and once more for downloading. Most of that time goes into
compiling yt-dlp's source code, which is done again on every run because nothing keeps the result.

## What Changes

- Ferry compiles its download engine once per engine version and keeps the result.
- yt-dlp only loads its readers for the sites that Ferry supports, instead of those for about 1,800.
- A download uses what was read for the sheet instead of reading the link again. When that no longer works, Ferry reads
  the link again as today.

  | Run of yt-dlp on the emulator, without network time | Today | Compiled | Compiled, only Ferry's sites |
  |---|---|---|---|
  | TikTok link | 2.0 to 2.3 s | 1.1 to 1.3 s | 0.4 to 0.8 s |
  | Page without media, such as a TikTok photo post | 6.2 s | 2.0 s | 0.6 s |

  Not reading again saved 0.6 s of 1.8 s for one SoundCloud track on the PC.
- The compiling runs in the background, 7 to 8 seconds on the emulator. Links shared meanwhile work as today.
- The engine takes 8.4 MB of storage instead of 3.0 MB. The APK does not grow.

### Not in this change

- **Turning other websites away at once.** That is the change `support-listed-sites-only`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `media-fetch`: new requirements that the engine is prepared ahead of the links, and that a link is not read twice.

## Impact

- `engine/Engine`, `engine/UpdateWorker`, a new background job, `FerryApp`, and a small Python script that Ferry runs with the Python it already has.
- `resolve/Resolver`, `resolve/ReadLinks`, `fetch/FetchRequest` and `fetch/FetchWorker` for the second reading.
- Comes after `support-listed-sites-only`, whose list of sites it uses.
- Settings, the recent list and the APK size stay as they are. No new library.
