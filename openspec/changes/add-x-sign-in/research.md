# Research: signing in to X without putting the account at risk

Done on 2026-12-27. It builds on the research of `add-site-sign-in`, which holds what applies to every site (the app's name in
`X-Requested-With`, other apps, why Ferry does not pose as a native app).

## Answer in short

- X suspends accounts that are used with other programs, also accounts that only read. The reports are more and more recent
  than those about Instagram. No method is known to be safe.
- What the reports have in common is requests that X's own page would not make.
- X's own page works in Ferry's WebView, and once it has loaded, its memory holds the whole post. So Ferry can read a post
  without sending any request of its own through the account, as it does for Instagram.
- Not tried yet: all of this with a login.

## What gets accounts suspended

Reports by users, so they show what happened, not why. The reason X gives is nearly always "inauthentic behavior".
- **Apps that read X with the user's login.** Squawker and QuaX sign in on X's page and then send requests of their own. Several
  accounts were suspended in November and December 2026, one of them six years old, never posting, following about ten accounts
  ([squawker 454](https://github.com/j-fbriere/squawker/issues/454), [QuaX 422](https://github.com/Teskann/QuaX/issues/422)).
  QuaX's developer corrected the user agent, was suspended again, and now suspects the many simultaneous requests for the feed.
- **An extension inside X's own page.** OldTwitter users were suspended in waves in November 2025 and March 2026
  ([1153](https://github.com/dimdenGD/OldTwitter/issues/1153), [1222](https://github.com/dimdenGD/OldTwitter/issues/1222)). Its developer
  suspects the first wave was about retweets, the only thing sent with the key of another X product. So a real browser alone
  does not protect; what is sent through the account matters.
- **Downloaders with the login's cookies.** gallery-dl: two accounts in one report of December 2026, others with pauses of 7 to 15
  seconds between posts ([9938](https://github.com/mikf/gallery-dl/issues/9938)). These read whole accounts, not single posts.
- Appeals mostly failed. A suspended account can still read for a while, but loses the accounts it follows.

No report was found about opening single posts in a WebView. That is missing evidence, not proof of safety.

## What yt-dlp would send with a login (read in the code of 2026.12.12)

One bare request to `x.com/i/api/graphql/.../TweetResultByRestId` with a fixed key and the login's `ct0`, from Python, without ever
opening a page, and again for every video. That is the pattern of the reports.

## Which posts need a login

yt-dlp reports three reasons as "login required": `Protected`, `NsfwLoggedOut` and `NsfwViewerHasNoStatedAge`. So besides posts of
protected accounts there are **public posts with sensitive content**, which X shows only to signed-in people who stated their age.

## Tried on the emulator (API 37, no account)

- A post's page answers with an empty shell of 17 KB. The post is not in the page's source, unlike Instagram.
- The page then fetches the post by itself (`TweetResultByRestId`, `TweetDetail`) and shows it, in a window of 411 by 914.
- **The page's memory holds the post.** The React data attached to the post's `article` has a `tweet` with `media_entities2`: every
  photo and video in the post's order, with `media_url_https`. A video has `video_info.variants`: plain MP4 files
  with bitrate, and the `m3u8` list. Read with `evaluateJavascript` after loading, which sends nothing and changes nothing on the page.
- Without that, photos could still be found as pictures on the page; a video there is only a `blob:` address.
- The page also requested the `m3u8` lists itself, because the video starts to play. A WebView can see those addresses in
  `shouldInterceptRequest`. This would be a second way to the videos, but only of those on the screen.
- The plain MP4 files have the same sizes as the best streams of the `m3u8` list (compared with yt-dlp for four public videos), so
  the list is not needed. They are larger: 31 MB instead of 7 MB for 25 seconds in 1080x1440.
- A photo (1.9 MB, `name=orig`) and the first part of a 1080x1440 video could be loaded without cookies.
- X's login page opens and shows its fields. Nothing was typed in.

## Without a login: X sometimes refuses

For about two minutes X answered yt-dlp on the computer with 403 for every public post, then it worked again without a change. So
"cannot be read without a login" and "refused for a moment" must stay two things: a 403 must not lead to the account.

## Shared links

X's app adds `?s=..&t=..` to every link it shares, and `t` differs. Ferry does not remove them today, so the same post counts as new at
every share. With an account that would cost another page each time, the mistake found with Instagram on 2026-12-27.

## Still unknown

- Whether X accepts the sign-in in a WebView. Its Android app refuses some phones with "attestation denied"; whether the page does so
  too was not found out. Google does not allow "Continue with Google" in WebViews, so that button will probably fail.
- Whether the page's memory looks the same with a login. For Instagram it had other names.
- What a protected post shows to an account that does not follow its owner, and a sensitive one to an account without a stated age.
- What a warning, a locked and a suspended account look like.
- Whether files of protected posts load without the login.
- Whether several videos in one post are all in the memory; tried was one video with two photos.
