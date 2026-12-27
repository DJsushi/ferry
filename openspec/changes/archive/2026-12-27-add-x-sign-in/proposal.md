# Proposal

## Why

Ferry reads X as a stranger. Posts of protected accounts and posts that X marks as sensitive end with "This content is private or
needs a login", even when the user's own account can see them. X is the next site after Instagram, as agreed on 2026-12-26.

## What Changes

- The user can sign in to X on X's own page inside Ferry, and sign out again, next to Instagram in the settings.
- The rules are those of Instagram: first without the account, a question before it is used, one page per yes, no second try
  by itself, and a pause at the first sign of trouble. Each site has its own login, question and pause.
- With the account, Ferry opens the post's normal page once and reads the post from what that page has loaded. It sends no request of
  its own through the account, and the login never goes to yt-dlp or to the file servers.
- The question for X is blunter than the one for Instagram: X has suspended accounts that were only used for reading in other apps.
- The same X post counts as the same link at every share. Today X's `?s=..&t=..` makes it a new one each time.

### Not in this change

- X profiles, lists, Spaces and broadcasts with an account.
- Reddit and Instagram stories, each a change of its own.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `site-sign-in`: X becomes the second site, with its own signs for "can't see this post" and "trouble", and its own question.
- `help`: "Help screen" names X next to Instagram for private posts.
- `recent-downloads`: "Known links open at once" also holds for X links that differ only in what X's app adds.

## Impact

- `account`: X's login page, cookie and hosts; `SignInActivity` opens the login page of the given site.
- `resolve/x`: reading a post from its page. The hidden page and its possible answers move out of `resolve/instagram`, as both sites use them.
- `resolve/Resolver`, `share`, `settings`, `fetch`, `strings.xml`: places that name Instagram take the site of the link.
- `share/SharedLink`, `README.md`, help screen. No new library.
- **Order:** this builds on `add-site-sign-in`, which has to be archived first, because it creates the `site-sign-in` spec.
- **Risk for the user:** X may suspend the account. The reports in `research.md` are more recent and more numerous than for Instagram, and
  appeals mostly failed. This plan avoids what those reports have in common; nobody has measured by how much that helps.
- **Upkeep:** Ferry reads the memory of X's page, which X can change at any time. Posts that need the account then fail until Ferry is updated.
