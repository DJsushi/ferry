# Proposal

## Why

Ferry reads every link as a stranger. A post of a private Instagram account that the user follows ends with "This
content is private or needs a login", and so may a public post when Instagram stops answering strangers for a while.

## What Changes

- The user can sign in to Instagram, on Instagram's own page inside Ferry, and sign out again. Ferry keeps the login on
  the phone, outside of backups.
- Ferry still reads each post without the login first. Only when that fails does it offer to try with the account.
- With the account, Ferry opens the post's normal page once in the browser view the user signed in with, and reads what the
  page holds. The login never leaves that view: yt-dlp does not get it, and the files are downloaded without it.
- Before that, Ferry warns that Instagram can see Ferry's name and may restrict or ban the account, and recommends a
  second account. One yes covers the whole share. A tick box turns the warning off for the site; the settings turn it back on.
- At the first page that is not the post, such as a warning from Instagram, Ferry pauses the account and shows
  Instagram's page to the user. It never tries again by itself.
- A save that runs without the sheet stops at this point and says so in a notification. Tapping it opens the warning.
- When the account cannot see the post either, or has been signed out, Ferry says which of the two it is.

### Not in this change

Agreed with the user on 2026-12-26: all of these are wanted, each as a change of its own, in this order. The findings
come from reading yt-dlp 2026.12.12; none of them is tested. Since 2026-12-27 a login no longer goes to yt-dlp (see
`design.md` and `research.md`), so each of these changes has to look at the ban risk and at the site's page again.

1. **X (protected posts), then Reddit (private subreddits).** On X, yt-dlp sends the same request with a login as
   without one, so Ferry's photo support should keep working. For Reddit, yt-dlp accepts a login, but Ferry reads
   Reddit posts by itself (`resolve/reddit`), so that code has to learn about the login.
2. **Instagram stories.** They always need a login, so the warning would come right away. yt-dlp drops stories that
   are photos, and reading stories with a login has an open bug (yt-dlp issue 17755). Ferry probably has to read them
   by itself, inside the signed-in page.

## Capabilities

### New Capabilities
- `site-sign-in`: signing in to a site and out again, where the login is kept, when the account may be used, and the
  warning before that.

### Modified Capabilities
- `media-fetch`: "Fetch errors reported" tells an Instagram post that needs a login apart from one the account cannot see.
- `recent-downloads`: "Known links open at once" gets an exception for links that were read with the account.
- `help`: "Help screen" no longer says that private posts do not work at all.

## Impact

- New package `dev.gaens.ferry.account`: the sign-in page (a WebView), the login of a site, the tick box, the pause.
- New package `dev.gaens.ferry.resolve.instagram`: loading a post's page and reading its data.
- `resolve/Resolver`, `fetch/FetchWorker`, `fetch/FetchRequest` and `share/ShareViewModel`: a second try with the account.
- `share/ShareSheet`, `settings/SettingsScreen`, `fetch/Notifications`: the offer, the warning, an accounts section, a notice.
- `AndroidManifest.xml`: the sign-in page and Ferry's first backup rules. Settings and the recent list stay in backups.
- The sentence "Ferry isn't signed in anywhere" in the help screen and in `README.md`.
- No new library.
- **Risk for the user:** Instagram may restrict or ban the account. `research.md` has the reports. This plan is meant to
  lower that risk; it cannot remove it, and nobody has measured by how much it does.
- **Upkeep:** when Instagram changes its page, posts that need the account stop working until Ferry itself is updated.
