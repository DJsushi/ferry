# Ferry

Share a link from any app to **Ferry Save** or **Ferry Send** to save or pass on its video or
audio. Spotify tracks are matched to YouTube Music.

Downloading from these services breaks their terms of service, so Ferry is not on Google Play.

## Size

Engine: youtubedl-android 0.18.1 (yt-dlp 2025.11.12 bundled) with ffmpeg. One APK per ABI.
Re-measure after every engine library bump; every APK must stay under 100 MB.

| ABI | Release APK | Installed, after first engine use |
|---|---|---|
| arm64-v8a | 55.2 MB | about 235 MB |
| armeabi-v7a | 48.5 MB | about 190 MB |

Installed size = APK + native libraries extracted at install (the engine needs them as files)
+ Python and ffmpeg unpacked on first use. Measured 2026-12-25: on the x86_64 emulator the
unpacked engine took 157 MB on disk for 140 MB of zip content; the arm64 and armeabi-v7a rows
apply the same overhead to their own zips (120 MB and 90 MB of content).
