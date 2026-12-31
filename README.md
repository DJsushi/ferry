# Ferry

Ferry is an Android app that gets the video, photo or song behind a link. Share the link to **Ferry
Save** to keep the file on your phone, or to **Ferry Send** to pass the file itself on to a chat.

<p>
  <img src="docs/share-menu.png" width="150" alt="Android's share menu with Ferry Save and Ferry Send">
  <img src="docs/sheet.png" width="150" alt="Ferry's sheet with the choice of video or audio, quality and format">
  <img src="docs/recent.png" width="150" alt="Ferry's list of recent downloads">
  <img src="docs/help.png" width="150" alt="Ferry's help screen with the three steps">
</p>

## Install

Ferry needs Android 7 or newer. It is not on Google Play, because downloading from these services breaks
their terms of service.

### With Obtainium

[Obtainium](https://github.com/ImranR98/Obtainium) installs apps straight from their GitHub releases and tells
you about updates.

1. Install Obtainium from [its releases](https://github.com/ImranR98/Obtainium/releases/latest).
2. Tap this button on your phone, then open the link in Obtainium:

   [<img src="docs/obtainium.png" height="60" alt="Get it on Obtainium">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/DJsushi/ferry)

   Or tap **Add** in Obtainium and enter `https://github.com/DJsushi/ferry`.
3. Tap the **+** next to the address, then **Install**. The options can stay as they are; Obtainium picks the APK for
   your phone.
4. The first time, Android asks whether Obtainium may install apps. Allow it.
5. Google Play Protect may not know Ferry yet and suggest a scan, which sends the app to Google. To skip that, tap
   **More details**, then **Install without scanning**.

If Obtainium says that GitHub's rate limit was reached, wait an hour or add a GitHub token in its settings.

### Without Obtainium

Download the APK from the [latest release](https://github.com/DJsushi/ferry/releases/latest) and open it. Almost
every phone needs `arm64-v8a`; `armeabi-v7a` is for old 32-bit ones. You have to look for updates yourself.

### Check the APK

Every release is signed with the same key. Its certificate has this SHA-256 fingerprint, which you can compare with
[AppVerifier](https://github.com/soupslurpr/AppVerifier) or `apksigner verify --print-certs`:

```
dev.gaens.ferry
9A:26:67:89:5F:87:F2:A9:9B:41:89:BA:4A:B6:79:55:9D:A8:0C:E4:A1:F1:4A:4B:DC:2B:5E:36:EE:85:3E:CA
```

## Use

1. In any app, tap **Share** on a post, video or song and pick **Ferry Save** or **Ferry Send**. Android may show
   only one of them at the top; tap **Ferry** further down in the share menu to get both.
2. Choose video or audio, the quality and the format. If a post holds several photos and videos, pick the ones you want.
3. **Ferry Save** puts the file in your gallery or music app. **Ferry Send** opens the share menu when the file is
   ready, or shows a notification if you left in the meantime.

If an app can only copy a link, open Ferry, tap **Paste link** and pick **Save** or **Send**. The quick settings tile
**Paste to Ferry** does the same without leaving the app you are in; add it from Ferry's help screen (the question mark in the
settings).

Tick "Remember for this site" to skip the choices next time. Ferry's own screen lists your downloads, so you can
send them again without another download. When a file is gone, its entry stays and gets it back with one tap.

## Sites

| &nbsp;&nbsp;&nbsp;&nbsp;&nbsp; | Site | What works |
|---|---|---|
| <img src="docs/sites/youtube.svg" width="16" alt=""> | YouTube | Videos and playlists, as video or audio, and photos of posts |
| <img src="docs/sites/youtubemusic.svg" width="16" alt=""> | YouTube&nbsp;Music | Songs and playlists |
| <img src="docs/sites/instagram.svg" width="16" alt=""> | Instagram | Photos, videos and posts with several of them. Private ones and stories after signing in, see below |
| <img src="docs/sites/x.svg" width="16" alt=""> | X | Photos, videos and posts with several of them. Private and sensitive ones after signing in, see below |
| <img src="docs/sites/reddit.svg" width="16" alt=""> | Reddit | Photos, GIFs, videos and posts with several of them. Private communities do not work |
| <img src="docs/sites/tiktok.svg" width="16" alt=""> | TikTok | Videos. Photo posts do not work |
| <img src="docs/sites/facebook.svg" width="16" alt=""> | Facebook | Public videos and reels |
| <img src="docs/sites/soundcloud.svg" width="16" alt=""> | SoundCloud | Tracks and sets. Where SoundCloud only offers a preview of a track, Ferry says so |
| <img src="docs/sites/spotify.svg" width="16" alt=""> | Spotify | Songs, albums, public playlists, and an artist's most played songs. Ferry finds the same song on YouTube Music and downloads it from there |

Ferry is not connected with these apps. Their names and icons belong to their owners.

Ferry gets what everyone can see. For X posts and Instagram posts and reels that need a login, and for Instagram stories, which always do, you can sign in on the
site's own page inside Ferry. The login stays in Ferry's private storage on your phone, and Ferry uses it only for
posts that it can't read without it, after asking you. The site can see that the app Ferry opens the post, and may
restrict or ban the account. X has suspended accounts that were only used for reading in other apps. Use a second account.

When a site changes, downloads from it may stop working for a while. Ferry updates yt-dlp by itself once a day, without an app update.

## Build

```sh
./gradlew :app:assembleDebug
```

The APKs are in `app/build/outputs/apk/debug`. Specs and design decisions are in [`openspec`](openspec).

## License

Ferry is free software under the [GNU General Public License v3.0](LICENSE). It is built on
[youtubedl-android](https://github.com/yausername/youtubedl-android) (GPL-3.0), which brings
[yt-dlp](https://github.com/yt-dlp/yt-dlp), [Python](https://www.python.org), [QuickJS](https://bellard.org/quickjs/)
and [FFmpeg](https://ffmpeg.org).

## Size

Engine: youtubedl-android 0.18.1 (yt-dlp 2025.11.12 bundled) with ffmpeg. One APK per ABI.
Re-measure after every engine library bump; every APK must stay under 100 MB.

| ABI | Release APK | Installed, after first engine use |
|---|---|---|
| arm64-v8a | 55.4 MB | about 235 MB |
| armeabi-v7a | 48.8 MB | about 190 MB |

Installed size = APK + native libraries extracted at install (the engine needs them as files)
+ Python and ffmpeg unpacked on first use. Measured 2026-12-25: on the x86_64 emulator the
unpacked engine took 157 MB on disk for 140 MB of zip content; the arm64 and armeabi-v7a rows
apply the same overhead to their own zips (120 MB and 90 MB of content).
