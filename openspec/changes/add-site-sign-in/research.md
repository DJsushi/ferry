# Research: signing in without putting the account at risk

Done on 2026-12-27, because the user wants the risk of a ban as low as possible and asked how other apps do it.
The user agreed to "What follows for Ferry" on 2026-12-27; `design.md` and the specs have the details.

## Answer in short

- No app has a method that is known to be safe. None of the projects below promises one.
- The plan until then (yt-dlp with the login's cookies) is the pattern that the ban reports are about.
- The least conspicuous way open to Ferry: open the post in Ferry's own signed-in WebView, let Instagram's page load
  as it always does, and only read what the page already holds. No request of Ferry's own goes through the account.
- Copying the native Instagram app is not possible honestly and makes things worse, see below.

## What gets accounts flagged

Reports by users, so they show what happened, not why:
- Two stories were enough for Instagram's "Scraping Warning Challenge Page", with cookies from Firefox but another user
  agent: [instaloader 2555](https://github.com/instaloader/instaloader/issues/2555). So a low number of requests alone does not protect.
- About ten saved posts led to a suspension with a photo check: [instaloader 1895](https://github.com/instaloader/instaloader/issues/1895).
- Permanent bans after one use: [1937](https://github.com/instaloader/instaloader/issues/1937) and
  [2680](https://github.com/instaloader/instaloader/issues/2680) (about 150 own posts).
- Long pauses of 30 to 100 seconds did not stop the warnings: [gallery-dl 5598](https://github.com/mikf/gallery-dl/issues/5598),
  [4907](https://github.com/mikf/gallery-dl/issues/4907). A contributor there stresses that cookies and user agent must match, says a
  VPN makes it worse, and gets a warning about once a month with 10 to 15 profiles a day.
- yt-dlp's wiki warns of temporary and permanent bans: use an account only when necessary, or a throwaway one
  ([Extractors](https://github.com/yt-dlp/yt-dlp/wiki/Extractors)).
- Meta says that it looks for patterns of automated use and keeps its methods to itself
  ([How we combat scraping](https://about.fb.com/news/2021/04/how-we-combat-scraping/)).

No report was found of a ban from reading single posts in a WebView. That is missing evidence, not proof of safety.

## How other apps do it

| App | Signing in | Requests afterwards |
|---|---|---|
| Grayjay | The site's page in a WebView; closes when the wanted cookies are there; kept encrypted | Its own HTTP client with the cookies **and the user agent of that WebView** |
| YTDLnis | WebView, cookies written to a file | yt-dlp with that file; user agent only if the user set one |
| Seal | WebView, cookies written to a file | yt-dlp with that file and the WebView's user agent |
| Barinsta (Instagram, abandoned) | WebView with a fixed, made-up Chrome user agent | Instagram's app interface, posing as the app on a made-up Xiaomi or Samsung phone |
| instagrapi (library) | Password through the app's interface | Poses as the app, keeps one device identity and address |
| Instagram mods (Eclipse 2, FeurStagram, SCInsta) | Instagram's own login | **The real Instagram app** with changed screens |
| ReVanced, Morphe (YouTube) | Google account through a replacement for Play services | The real YouTube app, changed |

- The mods are not a method to copy: they *are* the official app, so all requests are genuine. FeurStagram's FAQ still says
  "Use it at your own risk" about bans.
- Grayjay learned that forcing a user agent on the login page makes sites' integrity checks fail on some phones, and now keeps
  the WebView's own where a plugin sets none ([3073](https://github.com/futo-org/grayjay-android/issues/3073)). Its YouTube plugin still sets one.
- Grayjay has no Instagram plugin on its plugin page.
- ReVanced's own repository could not be read (blocked). Third-party pages say no ban is known, without evidence.

## Why not act like the native app

The app proves itself with Play Integrity and headers signed with a key of the device. instagrapi, whose whole purpose is to
pose as the app, leaves these out on purpose, since they cannot be made honestly
([2518](https://github.com/subzeroid/instagrapi/issues/2518)). Its users report challenges and logouts right after signing in
(2890, 2979). Ferry would be an "Instagram app" that fails the app's own checks. It would also need the password.

## What yt-dlp would send with a login (read in the code of 2026.12.12)

One bare call to `/api/v1/media/<id>/info/`, for the post and again for every video, without ever opening a page. Differences to
a browser that Instagram can see:
- Python's TLS connection, because the phone's yt-dlp has no `curl_cffi`.
- A random desktop Chrome on Windows as user agent, unless told otherwise.
- Fixed values: `X-IG-WWW-Claim: 0` and `X-ASBD-ID: 359341`. The page gets its claim from Instagram and sends it back.

## Tried on the emulator (API 37, WebView 145, no account)

- WebView sends the app's name to every site: `X-Requested-With: dev.gaens.ferry`. The user agent has `wv` in it and
  `sec-ch-ua` says "Android WebView". `androidx.webkit` has a switch for that header
  (`REQUESTED_WITH_HEADER_ALLOW_LIST`), but this WebView does not support it. So **Instagram can see that the login happens in
  an app called Ferry**, as with Grayjay, Seal and YTDLnis. Another user agent would not hide that, only add a contradiction.
- Ways around the missing switch, tried against a local server, never against Instagram:
  - `loadUrl` with a header of its own replaces the name in the **first request only**. Pictures and scripts of the same page
    still said Ferry, so one page would give two names.
  - Letting the app claim another package name towards the WebView crashed the WebView at its start, with the name of an installed
    app and of a missing one. A narrower version may work, but hangs on WebView's insides, which change with its updates.
  - Fetching every request with Ferry's own code would change the header, but lose Chrome's real connection. Not tried.
  - GeckoView (Firefox's engine) instead of WebView should not send an app name at all. **Ruled out by its size** on 2026-12-27,
    so this was not checked: the minified arm64 APK grows from 55.6 MB to 149.7 MB with GeckoView 162, and the limit is 100 MB.
    Leaving parts out does not help, since its main library alone takes 65.9 MB. It also needs Android 8 (Ferry: Android 7) and a
    newer SDK to build with.
- Claiming to be `com.instagram.android` is advised against: Instagram knows how its own app's browser looks, and this one would lack
  the rest (user agent, the app's session). This is a judgement, not a measurement.
- `navigator.webdriver` is false. Everything else is that of a real Chrome: TLS, header order, client hints.
- Instagram's login page opens in the WebView, with the fields `username` and `password`, behind a cookie question.
- A post's page forwards to `instagram://media/...` to open the app. The WebView has to refuse addresses that are not `https`,
  or it ends on an error page.
- With those refused, the page of a public post **holds all its data in itself**, without any further request: a script element of
  type `application/json` with `xig_polaris_media`, the same data yt-dlp looks for in the page. Checked with a photo post and one
  that has videos (`video_versions`). So reading a post from the page works in principle, here without a login.
- The same worked in a hidden WebView with the size of the screen, as planned: the page saw a window of 411 by 914 and called itself
  visible. The data was there after 1.8 seconds with one page load, and the first photo and the first video of the two public
  posts downloaded completely without cookies.
- `video_versions` had three entries without width or height; `video_dash_manifest` was there as well. So the heights
  have to come from the manifest or the item (task 1.3).

## Tried with a login (task 1.2)

On 2026-12-27 on the user's phone (Pixel 8 Pro, WebView is Vanadium 159, not Google's), with a throwaway page:
- Instagram accepted the sign-in in the WebView; `sessionid` was there afterwards.
- One photo post of a private account, opened in a hidden WebView: one page load, no warning, data there after 1.2 seconds.
- **Signed in, the data has another name:** `xdt_api__v1__media__shortcode__web_info.items` instead of
  `xig_polaris_media.if_not_gated_logged_out`. The fields inside (`pk`, `code`, `image_versions2`, `video_versions`,
  `video_dash_manifest`, `carousel_media`, `user`) are the same ones, and pictures now come with width and height.
- The photo downloaded completely without cookies.
- A reel of a private account: the same place and the same speed, three `video_versions` of 720x1280 with width and height, sound, and a
  `video_dash_manifest`. Its video (8.6 MB) and its picture downloaded completely without cookies.
- **A post that the account cannot see leads to the owner's profile**, tried with the same reel after unfollowing its owner (`/<account>/`), which says that it is private. No warning.
  `design.md` would take that address for trouble and pause the account, so its rule has to change.
- Three pages were opened in all, each once. Instagram showed no warning.
- Not tried: a post with several items while signed in, a removed post, and a page with a real warning.

## Qualities: plain files or manifest (task 1.3)

On 2026-12-27, for 12 public videos in 5 posts, without a login: the addresses came from yt-dlp, which takes both kinds from
the page's data. Every file was downloaded and measured.

| Videos | Plain file (`video_versions`) | Best in `video_dash_manifest` |
|---|---|---|
| 6 of a new post | H.264, 720x960 (one 718x956), with sound | VP9, 1080x1440 (one 1036x1380), sound separate |
| 1 reel | H.264, 480x854 | H.264, 720x1280 |
| 5 old ones | H.264, 640x640 | H.264, 640x640 |

- The entries of `video_versions` were the same file each time.
- **The page that a phone's WebView gets offers less than yt-dlp gets**, seen the same day without a login: for the new post
  its manifest had only H.264 in 720x960 and 360x480, and the sound; no 1080x1440. The addresses in the table come from the
  page for computers. Whether a signed-in phone gets more is unknown; the test page did not note it.
- So with the plain files alone, posts read with the account would come in a lower quality than public posts do today. The
  manifest is in the page already and needs no further request.

## What follows for Ferry

1. **Read with the page, not with yt-dlp.** Open `https://www.instagram.com/p/<code>/` in the WebView that is signed in, as
   `RedditWebView` does for Reddit, and read the data the page brings along. This was the alternative in `design.md` until then.
2. **Download from the CDN without the login.** The addresses are signed, and Ferry loads public photos that way today. To be checked
   for private posts. This also settles the open question about one request per video.
3. **Leave the WebView as it is:** its own user agent, cookies only in its own store, nothing exported.
4. **One page per share, only after a tap.** No background reading, no second reading, no retry with the account, one at a time.
5. **Stop at the first sign of trouble.** On a challenge, a "suspected automated behavior" page or a logout: show Instagram's page
   to the user, use the account no more until they have dealt with it, and never retry by itself.
6. **Keep what is agreed:** first without the account, the warning, and advice in it to use a second account.

Costs: a parser of its own, which breaks when Instagram changes its page, and an app update to repair it.

## Shared links (found on the user's phone, 2026-12-27)

Instagram's app adds a parameter to every shared link whose name and value change each time (`hvrq`, `cnvx`, `dmpr`, …), where
it used to be `igsh`. A list of names cannot catch that, so the same post counted as a new link at every share, was tried
without the account again and cost another page. Ferry now takes only the kind and the code of a post from its address.

## Which sites

Planned and agreed on 2026-12-26: Instagram (posts and reels), then X, then Reddit, then Instagram stories; each its own change.
- **X:** suspensions rose in December 2026 ([gallery-dl 9938](https://github.com/mikf/gallery-dl/issues/9938),
  [9936](https://github.com/mikf/gallery-dl/issues/9936)). The plan to use yt-dlp there needs the same second look.
- **Reddit:** one report of a ban for "automation" ([gallery-dl 9733](https://github.com/mikf/gallery-dl/issues/9733)).
- **Facebook:** the same warning as Instagram exists ([gallery-dl 7745](https://github.com/mikf/gallery-dl/issues/7745)). Not planned.
- **YouTube:** Google blocks its OAuth sign-in in WebViews, and yt-dlp warns of bans. A ban could hit the whole Google account. Not planned.

## Still unknown

- Whether the page of a post holds the data when signed in as well, and under which name. Needs a login: task 1.2.
- What the WebView of the user's phone sends; only the emulator's was looked at.
- Whether Instagram accepts the sign-in itself in the WebView, or asks for a confirmation. Task 1.2 as well.
