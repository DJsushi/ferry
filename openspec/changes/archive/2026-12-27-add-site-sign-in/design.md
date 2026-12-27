# Design

## Context

See proposal.md for the motivation. What the code does today:
- `Resolver.list` reads a link with yt-dlp. An answer that needs a login becomes `EngineError.LoginRequired`, and the
  user sees `R.string.login_required`.
- `FetchWorker.fetch` hands yt-dlp only the post's address and the item's place in it (`FetchTarget.infoJson`), so
  yt-dlp **reads the post again for every video**. Photos come from their own address with plain HTTP.
- A save with a site default has no sheet: the job reads the link.
- The manifest has no backup rules, so Android may back up all of Ferry's files.

What `research.md` found on 2026-12-27:
- The ban reports are about tools that send bare requests with a login, some after only a few posts. With a login, yt-dlp
  works that way too: one bare request to read a post and one more for every video.
- The page of a public post holds the data of all its photos and videos. This was tried in a WebView **without** a login.
- WebView tells every site the app's name (`X-Requested-With: dev.gaens.ferry`). No clean way to change that was found.

## Goals / Non-Goals

**Goals:** the account does nothing but open a page that its user asked for; as few such pages as possible, none that the
user did not agree to; and code that takes X and Reddit later without a second sign-in page or a second store.

**Non-Goals:** a promise that no account gets banned; posing as Instagram's app or as another browser; several accounts
per site; showing which account is signed in; other sites and stories (see proposal.md).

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

## Agreed with the user on 2026-12-27

- Ferry reads the post from Instagram's own page, not through yt-dlp.
- One page per share, only after the user's tap, and never a second try by itself.
- At the first warning from Instagram, Ferry stops using the account and shows Instagram's page.
- Ferry's warning says that the app's name is visible, and recommends a second account.
- A test with a real login comes before everything else. If it fails, the work stops there.

The same day, after the tests of tasks 1.2 and 1.3:
- The owner's profile means "your account can't see this post" and does not pause the account.
- Ferry reads the manifest too, so that private videos come in the best quality that the page has.

## Decisions

### The post's own page is the only thing the account opens
A hidden WebView with the login opens the shared post's address, as `RedditWebView` does for Reddit, and Ferry reads the
data from the page's `application/json` script elements. Ferry sends no request of its own through the account, calls no
interface of Instagram's and changes nothing on the page. The WebView keeps its own user agent and gets the size of the
screen, because without one the page would see a window of 0 by 0. It refuses every address that is not `https`, since
the page tries to open Instagram's app. It ends as soon as the data is there and the page has loaded, or after 25 seconds.
*Alternative:* yt-dlp with the login's cookies, the plan until 2026-12-27. Less code, and an engine update can repair it,
but it is the pattern of the ban reports.
*Alternative:* asking Instagram's interface from inside the page. It saves the parsing, but no visitor's page does that.
*Alternative:* posing as Instagram's app or as plain Chrome. Neither would fit the rest of what the site sees.

### The page's data takes yt-dlp's form
The reader turns each photo and video into the line of JSON that yt-dlp prints for it, with the same ids. `Listing`,
`Readings` and the download code then work as they do today, and files from earlier downloads are found again.
Qualities come from `video_versions` and from `video_dash_manifest`, as in yt-dlp: the best ones are only in the manifest
(measured, see `research.md`). The manifest is part of the page, so this needs no further request.
The page for phones may stop at 720p where yt-dlp finds 1080p for the same post. Asking for the page for computers would
mean another user agent than the WebView's own, which this design rules out.

### Files are downloaded without the login
Their addresses are on Instagram's file servers and carry their own signature. yt-dlp gets the kept reading
(`--load-info-json`) and photos use plain HTTP, both without cookies. They send the user agent of the WebView that got the
addresses, so that these do not seem to move to another browser.

### One page per yes
A yes, or the warning turned off, allows **one** page for the share. The sheet uses it to show the post. If the post was
known already, the job may use it when the addresses it needs have expired. A job that Android runs again after stopping it
opens no page. Without a page left, the job ends and says that the link has to be shared again. Pages are
opened one at a time, also when several jobs wait.
*Alternative:* as many as needed. It would hide some failures, but these are the repeated visits this plan avoids.

### Anything but the post pauses the account
Only the post's own address with the post's data counts as success. Everything else is told apart by where the page ended:
- Instagram's login page: signed out. Ferry deletes the login and offers to sign in again.
- The owner's profile (`/<account>/`): the account cannot see the post. Instagram leads there, as task 1.2 showed. It counts only
  if the page's own data names that account; otherwise the address is one of the others below.
- The post's address without its data: Instagram changed its page, and Ferry says that it could not read it.
- Any other address, such as a challenge: **paused**. Ferry uses the account no more, turns the warning back on and offers to
  open Instagram's page in the sign-in page. Once the user has opened it, the account may be used again, after the warning.

This way a kind of warning that nobody has seen yet pauses the account too. A notice that Instagram lays over the post itself
could still be missed.

### The WebView's cookie store is the only store
The sign-in page puts the cookies there anyway, in Ferry's private storage. A second copy would have to be kept equal
and deleted too. "Signed in" means that `sessionid` is there. Signing out expires the cookies of that site only, which
for Instagram includes `facebook.com`, where its login page can lead. Nothing copies the cookies out of the store.
*Alternative:* an own file encrypted with the Android Keystore. It protects against someone who can already read Ferry's
private storage, and that person could read the WebView's store anyway.

### Sign-in page
An activity with a WebView, not exported. It opens only `https` addresses, shows the host in its top bar, and has no
JavaScript interface, so Ferry has no way to the password. It closes once `sessionid` is there. Opened for a paused
account, it shows Instagram and stays until the user closes it. Cookie questions and confirmations are the user's to answer.
*Alternative:* the user's browser. Ferry cannot read a login from there.

### Backup rules leave out the WebView's folder only
`dataExtractionRules` (Android 12 and newer, for cloud and for transfers) and `fullBackupContent` (older) exclude
`app_webview`. Everything else stays in the backup as today, so nobody loses settings.
*Alternative:* `allowBackup="false"`, which would also drop the site defaults on a new phone.

### The yes travels with the job, never with the intent
`FetchRequest` gets a flag for "may open one page with the account". Only the sheet sets it, after a yes and only if it
has not used the page itself. A job without a sheet may do so if the warning is off; otherwise it ends with its own
error, and the notification opens the share again with a mark "ask first". Without that mark, a site default would start
the same job again. The share entries are open to every app, so an intent may only cause a question, never answer it.
*Alternative:* let the job wait for the answer. A waiting job keeps a notification up and may be killed.

When a send's job needs the account while its sheet is on the screen, the sheet shows the question and starts a new
job; the old one is finished and its id cannot be used again.

### Links read with the account are marked in `ReadLinks`
`MediaItem` gets a flag. A marked link skips the try without the account and the second reading in the background. An
older kept reading no longer fits the class and counts as unknown, which `ReadLinks.get` already allows for.
*Alternative:* not keeping them. The job finds the picked items of a post there, so it would need a second page.

### Question and offer are states of the sheet
Both are shown in the open bottom sheet instead of its choices, so a share has one surface and survives a rotation as
today. Texts of the question: "Try with your Instagram account?", "Ferry can't read this post without signing in. It
may work with your account, if that can see the post.", "Instagram can see that the app Ferry opens it, and may restrict or
ban your account. A second account is safer.", "Don't ask again for Instagram", "Cancel", "Try".

## Risks / Trade-offs

- [Instagram restricts or bans the account anyway] → used only when needed, one page per yes, a pause at the first sign, and a
  warning that says so and recommends a second account.
- [Instagram sees the name Ferry] → accepted and said in the warning; hiding it was tried, see `research.md`.
- [Instagram changes its page] → Ferry says that it could not read the page; the repair needs an app update.
- [Instagram can tie the addresses of the files to the account's page] → accepted; it cannot be seen from outside.
- [Instagram refuses the sign-in in a WebView, or asks for a confirmation there] → task 1.2 tries it before the rest is built.
- [Signing out deletes the login on the phone, but Instagram may still list the session] → the sign-out text says so.
- [A public post may count as "needs a login" while Instagram limits strangers] → the question does not call it private.

## Migration Plan

Nothing to migrate: the login and the tick box are new, and stored settings keep their form. Going back to an older
version leaves unused cookies behind.

## Open Questions

- What Instagram shows a signed-in account for a post that was removed. Not tried. Until someone sees it, a page that fits
  none of the cases above pauses the account, which is the safe side.
