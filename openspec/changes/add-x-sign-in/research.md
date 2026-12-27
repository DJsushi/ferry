# Research: signing in to X without putting the account at risk

Done on 2026-12-27. It builds on the research of `add-site-sign-in`, which holds what applies to every site (the app's name in
`X-Requested-With`, other apps, why Ferry does not pose as a native app).

## Answer in short

- X suspends accounts that are used with other programs, also accounts that only read. The reports are more and more recent
  than those about Instagram. No method is known to be safe.
- What the reports have in common is requests that X's own page would not make.
- X's own page works in Ferry's WebView, and once it has loaded, its memory holds the whole post. So Ferry can read a post
  without sending any request of its own through the account, as it does for Instagram.
- With a login it works as well (one account, three pages, no warning). Protected posts are not tried yet.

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
- **The page's memory holds the post.** X's page keeps all it has loaded in one store (Relay). It is reached from the page's React
  data: a `memoizedProps` with an `environment` that has `getStore()`, found after 8 steps from the root. The record with the shared
  `rest_id` is a `Tweet`; its `media_entities2` leads to every photo and video in the post's order, with `id_str`, `type`, `media_url_https`,
  `original_info` (size), and for videos `video_info.variants`. Read with `evaluateJavascript` after loading, which sends nothing and
  changes nothing on the page.
- Tried with one video and two photos, and with four videos: all found with the same sizes as yt-dlp, also those off the screen, 2 to 4 seconds
  after the start with one page load.
- The data attached to a single part of the page is not enough: each part holds only what it shows, some without the videos.
- **A sensitive post is a `TweetTombstone` with a `BlurredMediaTombstone`**, so it can be told apart for certain. A post that does not exist has
  no `Tweet` at all, and the page says "deleted". The address stays that of the post in both cases.
- **A post of a protected account is a `TweetUnavailable` with `unavailable_reason` `Protected`** when opened without a login; the page says that the
  "account owner limits who can view their posts". Tried with a public test post, whose account has since become
  protected.
- After a series of requests, X's `syndication.twitter.com` answered with 429, so the limit on this connection is not only for yt-dlp.
- The page also requested the `m3u8` lists itself, because the video starts to play. A WebView can see those addresses in
  `shouldInterceptRequest`. This would be a second way to the videos, but only of those on the screen.
- The plain MP4 files have the same sizes as the best streams of the `m3u8` list (compared with yt-dlp for four public videos), so
  the list is not needed. They are larger: 31 MB instead of 7 MB for 25 seconds in 1080x1440.
- A photo (1.9 MB, `name=orig`) and the first part of a 1080x1440 video could be loaded without cookies.
- X's login page opens and shows its fields. Nothing was typed in.

## Tried with a login (task 1.1)

On 2026-12-27 on a phone, with a throwaway page in a test copy of Ferry:
- X accepted the sign-in in the WebView; `auth_token` was there afterwards.
- **Signed in, X serves another page.** It is the older web client, which keeps its data in a Redux store. The Relay store that holds the post without a
  login is there too, but nearly empty. A test that only knew the Relay store found nothing.
- The store is a `memoizedProps` with a `store` that has `getState()`, 8 steps from the root of the React data. The post is
  `entities.tweets.entities[<id>]`, with `extended_entities.media` in the form that yt-dlp knows: `id_str`, `type`, `media_url_https`, `original_info`,
  `video_info.variants`.
- A public post with one video and two photos, signed in: found after 2.6 seconds with one page load, with all sizes up to 1080x1440. A photo (1.9 MB) and
  the video (6.9 MB) downloaded completely without cookies.
- **A sensitive post is there at once**, after 2.2 seconds and without a tap on the page. It was a GIF (`animated_gif`): one MP4 with
  bitrate 0 and no size in its address, so the size has to come from `original_info`. An account without a
  stated age was not tried.
- Next to `entities`, `entities.tweets` has `fetchStatus` (`loaded` for the post that was found) and `errors` (empty then), by the post's number. A post
  that X refuses is noted there.
- **A protected post that the account cannot see** (the same one, not followed): no entity, `fetchStatus` `failed`, and in `errors` an
  `ApiError` with status 401 and `errors[0].code` 179. The page says that the "account owner limits who can view their posts"; the address stays the post's.
- No warning after four pages.
- **Not tried: a protected post that the account can see.** It is assumed that it works.

So Ferry should look in both stores: nobody knows how long X keeps the older page for signed-in people.

## Without a login: X sometimes refuses

Twice, after a series of tests, X answered yt-dlp on the computer with 403 for every public post. The first time it worked again after
about two minutes without a change. Probably X limits a connection that asks for many guest passes; this was not tested. So
"cannot be read without a login" and "refused for a moment" must stay two things: a 403 must not lead to the account.

## Shared links

X's app adds `?s=..&t=..` to every link it shares, and `t` differs. Ferry does not remove them today, so the same post counts as new at
every share. With an account that would cost another page each time, the mistake found with Instagram on 2026-12-27.

## Still unknown

- Whether every phone may sign in. X's Android app refuses some with "attestation denied"; the page did not on the one phone tried. Google does not
  allow "Continue with Google" in WebViews, so that button will probably fail.
- What a sensitive post shows to an account without a stated age.
- What a warning, a locked and a suspended account look like.
- Whether files of protected posts load without the login.
- A post that quotes another one with media.
