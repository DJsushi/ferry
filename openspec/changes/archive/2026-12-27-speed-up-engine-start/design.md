# Design

## Context

See proposal.md for the motivation. Found on 2026-12-27 with yt-dlp 2026.12.12 and the engine library 0.18.1:
- yt-dlp is one zip file with about 1,000 Python sources. Python keeps compiled code next to sources in a folder, but
  not for a zip. For an unsupported link yt-dlp loads nearly all of them, for a TikTok link about 75.
- The library always runs `no_backup/youtubedl-android/yt-dlp/yt-dlp`. It copies the bundled file there only if nothing
  is there. Its updater deletes that folder and puts the new download in.
- Python opens the zip again for each module it loads, so the file must not change during a run. `Engine.update`
  already takes all slots for that reason.
- For a page that no site reader knows, yt-dlp still looks for the players of about 1,000 sites, which takes 2.0 s even when compiled.
- The download hands yt-dlp only the item's address, title and tags (`FetchTarget.infoJson`), so yt-dlp reads the link
  again. That is also where the title and Spotify's tags get into the file.
- The times in proposal.md are from the x86_64 emulator on a quiet PC: three runs for TikTok, one for the page without
  media. On a busy PC the same runs took about three times as long. No phone was measured.

## Goals / Non-Goals

**Goals:** less time for every link, with the library and its updater left alone, and no state in which the engine
does not work.

**Non-Goals:** a Python process that stays alive between links; own code for updating yt-dlp.

## Agreed with the user on 2026-12-27

### One zip with sources and compiled code
A Python script writes a copy of yt-dlp's zip in which each source has its compiled form beside it. Python prefers the
compiled form. The engine then takes 8.4 MB instead of 3.0 MB.
*Alternatives:*
- *Unpacked folder:* about as fast, but 32 MB and thousands of files to swap.
- *Compiled code only:* 5.4 MB. When Ferry brings another Python version, the engine no longer starts. Tested: with the
  sources in the zip it does start, at today's speed.

### Compiled when the engine is new, not on a schedule
When Ferry starts, it looks whether the engine is prepared, which takes one look into the file. If not, it starts one
background job that compiles. That covers a new installation and a Ferry update. After an engine update, the job that
installed it compiles right away. Links wait for neither and take as long as today until it is done.
*Alternative:* compile before the first link. That link would wait about 8 seconds longer.

### Only the readers of Ferry's sites
yt-dlp gets `--ies` with the readers of the supported sites. `generic` stays in the list, because it follows the short
links of Facebook and SoundCloud and reads Reddit's videos. YouTube showed no clear gain; its time goes into requests.
*Alternative:* the one reader for the link's site. It saves little more and breaks when a short link leads elsewhere.

### The download gets the whole reading
Ferry keeps the JSON of each item beside the link's kept reading in the cache and puts title and tags into it before the
download. It takes the page's address out, because with it yt-dlp would answer a failure by reading that page itself,
without the title and tags. It is used for up to one hour after reading. After that, or when a download with it fails, Ferry reads the link
again as today. Tracks of a YouTube playlist have no such JSON, because the sheet only lists them.
*Alternative:* always try the kept JSON, however old. Addresses expire after hours, so old ones would mostly cost a
failed try first.

## Decisions

### Compile beside the running engine, swap when it is idle
The script writes to a second file in the same folder and holds no slot, so links go on meanwhile. Then Ferry takes all
slots, as an update does, and renames the file over the old one. A rename is all or nothing, so a killed process leaves the
old file or the new one. A leftover second file is overwritten by the next try. `Engine.update`'s lock keeps an update from
running at the same time.

### The new file is tried before the swap
The script imports yt-dlp from the new zip and compares its version with the old one. If that fails, the second file is
deleted and the old one stays.

### Prepared is read from the file itself
The zip counts as prepared when it holds compiled code that starts with the mark of the installed Python version. No
stored flag can then disagree with the file after the library replaced it. Ferry takes that mark from the code Python
compiled for itself beside its own library when it first ran.

### Compiled code is not checked against its source
It is written as "unchecked", because source and compiled code only ever change together.

### Ferry starts Python by itself for the script
The library can only run yt-dlp. Ferry needs the same program and four environment values that the library sets
(`LD_LIBRARY_PATH`, `PYTHONHOME`, `HOME`, `TMPDIR`).

### Measured on the emulator on 2026-12-27
Medians, debug builds, Ferry closed before each try. Reading is from sharing the link to the finished sheet, or to the
message for the photo post, which Ferry cannot save. Downloading is from the tap to the file.

| | before | after |
|---|---|---|
| Read a TikTok photo post (3 tries) | 12.4 s | 1.9 s |
| Read a TikTok video (3 tries) | 5.5 s | 2.9 s |
| Read a YouTube video (3 tries) | 6.9 s | 4.8 s |
| Download that TikTok video (2 tries) | 3.9 s | 1.7 s |
| Download that YouTube video (2 tries) | 5.1 s | 2.0 s |

Compiling took about 4 seconds after a fresh installation, and longer while links were running.

### Measured on a Pixel 8 Pro on 2026-12-27
Medians of three tries, debug builds, Ferry closed before each try, over Wi-Fi. Reading starts when Ferry gets the link, so
Android's time to start the app is not in it.

| | before | after |
|---|---|---|
| Read a TikTok photo post | 15.0 s | 2.7 s |
| Read a TikTok video | 9.7 s | 3.5 s |
| Read a YouTube video | 11.2 s | 6.6 s |
| Download that TikTok video | 9.4 s | 3.3 s |
| Download that YouTube video | 11.1 s | 4.6 s |

Compiling took 11.7 and 11.9 seconds.

## Risks / Trade-offs

- [yt-dlp renames a reader] → links of that site fail after an engine update. A unit test holds the
  readers' names of today, but does not notice new ones; patterns such as `facebook.*` cover new readers of the same site.
- [A download fails for another reason, such as a full storage] → it is tried once more in vain, which costs time only.
- [The library changes its folders or Python's place] → preparing fails, links go on at today's speed. Task 3.3 checks this
  after each library bump by a line in `AGENTS.md`.
- [Compiling takes much longer on an old phone] → it runs in the background, and Android may stop it after 10 minutes. Ferry
  then tries again later.
- [An update waits until the running links are done before the swap] → the same as for updates today.
