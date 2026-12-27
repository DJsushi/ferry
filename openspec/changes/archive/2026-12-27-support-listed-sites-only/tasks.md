# Tasks

## 1. Turn other sites away

- [x] 1.1 Let `SharedLink` tell supported sites by host, with any subdomain: `youtube.com`, `youtu.be`, `instagram.com`, `instagr.am`, `x.com`, `twitter.com`, `reddit.com`, `redd.it`, `spotify.com`, `tiktok.com`, `facebook.com`, `fb.watch`, `soundcloud.com`; verify unit tests written first for each host, short links, upper case, and addresses that only look similar
- [x] 1.2 Close with "This link isn't supported" in `ShareActivity` before anything is read, for shared and for pasted links; verify a test that the resolver is never asked, also with a stored default for that site
- [x] 1.3 Take "Other sites that yt-dlp reads may work too" out of the README; verify that the README names exactly the sites from 1.1

## 2. Integration

- [x] 2.1 On the emulator, share and paste a link to `https://example.com` in flight mode and one to a Vimeo video; verify that the message comes at once
- [x] 2.2 On the emulator, save from each supported site once; verify that all still work
- [x] 2.3 Install the released version, store a default for another site, then update to this build; verify that the settings and the recent list are unchanged

## Follow-ups

- 2.3 was checked with version 0.0.2 built from its tag and signed with the debug key, not with the published APK.
