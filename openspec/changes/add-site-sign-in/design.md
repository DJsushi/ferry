# Design

## Context

See proposal.md for the motivation. What the code does today:
- `Resolver.list` reads a link with yt-dlp. An answer that needs a login becomes `EngineError.LoginRequired`, and the
  user sees `R.string.login_required`.
- `FetchWorker.fetch` hands yt-dlp only the post's address and the item's place in it (`FetchTarget.infoJson`), so
  yt-dlp **reads the post again for every video**. Photos come from their own address with plain HTTP.
- A save with a site default has no sheet: the job reads the link.
- The manifest has no backup rules, so Android may back up all of Ferry's files.

What yt-dlp 2026.12.12 does with a login (read in its code, **not tested**):
- With the cookie `sessionid` it asks `www.instagram.com/api/v1/media/<id>/info/`, otherwise a different address.
- When Instagram turns the login down, it warns "The provided Instagram account cookies are no longer valid" and goes
  on without it.
- It imitates a browser's connection where `curl_cffi` is installed. The yt-dlp inside Ferry has no `curl_cffi`.
  Public posts load without it.

## Goals / Non-Goals

**Goals:** as few requests through the account as possible, none that the user did not agree to, and code that takes X
and Reddit later without a second sign-in page or a second store.

**Non-Goals:** several accounts per site; showing which account is signed in; other sites and stories (see proposal.md).

## Agreed with the user on 2026-12-26

- The account is used only after reading without it failed.
- A warning comes before any request through the account, and offers a try instead of promising success.
- The warning has a tick box per site, which the settings can undo.
- Each site has its own login and its own "Sign out". Instagram comes first.

Three details, confirmed the same day:
- **After signing in from a share, the warning still comes.** This costs one more tap the first time, and it is where the tick box is.
- **Signing out turns the warning back on**, because the next sign-in may be with another account.
- **A post that was read with the account goes straight to the warning when it is shared again**, without trying without
  the account first. Ferry already knows that this failed.

## Decisions

### yt-dlp reads the post with the site's cookies
It already has the code, and an engine update can repair it without an app update. This holds only if task 1.2 passes.
*Alternative, if it fails:* load Instagram's page in a hidden WebView that is signed in, ask the same address from
there and read the answer in Ferry, as `RedditWebView` does for Reddit. That needs a parser of its own and breaks with
each change on Instagram's side. Choosing it changes this design, so ask the user first.

### The WebView's cookie store is the only store
The sign-in page puts the cookies there anyway, in Ferry's private storage. A second copy would have to be kept equal
and deleted too. "Signed in" means that `sessionid` is there. Signing out expires the cookies of that site only.
*Alternative:* an own file encrypted with the Android Keystore. It protects against someone who can already read
Ferry's private storage, and that person could read the WebView's store anyway.

### Cookies reach yt-dlp in a short-lived file
`--cookies <file>`, one file per run in the cache folder, which Android does not back up. It holds only the cookies of
the link's site and is deleted right after the run. Files left by a killed process go with the next start.
*Alternative:* a `Cookie` header as an argument. yt-dlp advises against it, and arguments are easier to leak into a log.

### Sign-in page
An activity with a WebView, not exported. It opens only `https` addresses, shows the host in its top bar, and has no
JavaScript interface, so Ferry has no way to the password. It closes once `sessionid` is there. yt-dlp then sends the
same user agent as that WebView, so that the session does not seem to jump to another browser.
*Alternative:* the user's browser. Ferry cannot read a login from there.

### Backup rules leave out the WebView's folder only
`dataExtractionRules` (Android 12 and newer, for cloud and for transfers) and `fullBackupContent` (older) exclude
`app_webview`. Everything else stays in the backup as today, so nobody loses settings.
*Alternative:* `allowBackup="false"`, which would also drop the site defaults on a new phone.

### The yes travels with the job, never with the intent
`FetchRequest` gets a flag for "the user agreed", which only the sheet sets. A job uses the account if the flag is set
or the warning is off; otherwise it ends with its own error, and the notification opens the share again with a mark
"ask first". Without that mark, a site default would start the same job again. The share entries are open to every
app, so an intent may only cause a question, never answer it.
*Alternative:* let the job wait for the answer. A waiting job keeps a notification up and may be killed.

When a send's job needs the account while its sheet is on the screen, the sheet shows the question and starts a new
job; the old one is finished and its id cannot be used again.

### Links read with the account are marked in `ReadLinks`
`MediaItem` gets a flag. A marked link skips the try without the account and the second reading in the background. An
older kept reading no longer fits the class and counts as unknown, which `ReadLinks.get` already allows for.
*Alternative:* not keeping them. The job finds the picked items of a post there, so it would read the post once more.

### Question and offer are states of the sheet
Both are shown in the open bottom sheet instead of its choices, so a share has one surface and survives a rotation as
today. Texts of the question: "Try with your Instagram account?", "Ferry can't read this post without signing in. It
may work with your account, if that can see the post.", "Instagram may restrict accounts that are used by apps like
this one.", "Don't ask again for Instagram", "Cancel", "Try".

### Telling the failures apart
yt-dlp's warning about invalid cookies means signed out; Ferry then deletes the login. Any other "needs a login" answer
of a try **with** the account means that the account cannot see the post. What yt-dlp says when the user does not follow
the owner is unknown until task 1.2 gives a real example, and that example becomes the test's fixture.

## Risks / Trade-offs

- [Instagram restricts or bans the account] → the account is only used when needed, after a warning that says so.
- [A post with several videos needs one request through the account per video, plus one to read it] → accepted for now;
  see Open Questions.
- [Instagram refuses the sign-in in a WebView, or asks for a confirmation there] → task 1.3 tries it before the rest is built.
- [Instagram treats the phone's yt-dlp worse with a login than without] → task 1.2, then the alternative above.
- [Signing out deletes the login on the phone, but Instagram may still list the session] → the sign-out text says so.
- [A public post may count as "needs a login" while Instagram limits strangers] → the question does not call it private.

## Migration Plan

Nothing to migrate: the login and the tick box are new, and stored settings keep their form. Going back to an older
version leaves unused cookies behind.

## Open Questions

- Whether a post's videos can be downloaded without reading the post again for each one. That would save requests
  through the account, and is an improvement for later.
