# Design

## Context

`add-site-sign-in` built the login, the question, the pause and "one page per yes" for Instagram; its `design.md` has the reasons, and they
hold here too. What differs on X (see `research.md`):
- The page's source is empty. The page fetches the post by itself, and afterwards its memory holds it.
- X suspends accounts more readily, also ones that only read, when an app sends its own requests with their login.
- Places in the code that know only Instagram: `Resolver.withAccount`, `ShareFailure.at`, `ShareViewModel.site`, `ShareActivity`,
  `ShareSheet`, `SettingsViewModel`, `FetchWorker.agent`, the address in `SignInActivity`, and nine texts.

## Goals / Non-Goals

**Goals:** the X account does nothing but open a page its user asked for; the same rules and the same screens for both sites.

**Non-Goals:** a promise that no account gets suspended; posing as X's app or as another browser; two accounts per site.

## Decisions

### A test with a login comes first
Everything found so far is without a login. As for Instagram, a throwaway app tries it before anything is built: the sign-in, one post the
account can see, one it cannot, and one sensitive post. If X refuses the sign-in, or asks for a confirmation or warns after one of these
posts, the work stops there and the user decides.

### Read what the page has loaded
Ferry opens the post's address in the hidden signed-in WebView and lets the page do its work. Then a script reads the store in which X's page
keeps what it has loaded, takes the record with the shared post's number, and returns its photos and videos. It only reads and sends
nothing. X has two pages with different stores, one for signed-in people and one for others (see `research.md`); the script knows both, since X may
move signed-in people to the newer one. The post is found by its number, so quoted posts and answers on the page are left out. The WebView is closed as soon as the post is found.
*Alternative:* yt-dlp with the login's cookies. An engine update could repair it, but it is the pattern of the reports.
*Alternative:* wrapping the page's `fetch` to see the answers. More complete, but it changes the page before it runs, and X can notice that.
*Alternative:* reading the addresses of the pictures and noting the video lists that the page requests. It changes nothing either, but finds only what
is on the screen. It stays the way out if the memory cannot be read.

### The address is always built from the post's name and number
From the shared link Ferry takes only the name and the number of the post, and builds `https://x.com/<name>/status/<id>`. This drops `s` and
`t`, and makes `twitter.com` and `x.com` the same link. That address is also the one the account opens.

### The answer takes yt-dlp's form
As for Instagram: one line of JSON per item, with yt-dlp's ids (`twitter <media id>`), so earlier downloads are found again. Videos get the
plain MP4 files, which come in the same sizes as the streams. They are larger; the streams would need another request.

### Unknown means pause
On Instagram, the post's address without the post means "page changed" and does not pause. On X it does, because a locked or suspended
account may still see an ordinary address. The price: when X changes its page, Ferry pauses the account once without need.
Which messages mean "can't see this post" comes from the test with a login.

### Shared parts without a new layer
The hidden WebView, `Seen` and `Answer` move to `resolve/` and take the script of the site. Which site a link belongs to is decided in one place by a
`when`, not by an interface with two implementations. Texts take the site's name.

### The question for X says more
"X can see that the app Ferry opens it. X has suspended accounts that were only used for reading in other apps, and may suspend yours. Use a
second account." The rest is as for Instagram.

## Risks / Trade-offs

- [X suspends the account anyway] → used only when needed, one page per yes, a pause at everything unknown, and a question that says so.
- [X sees the name Ferry] → accepted, as for Instagram.
- [X changes its page] → Ferry fails and pauses; the repair needs an app update.
- [X refuses to sign in inside a WebView] → the test finds out first. "Continue with Google" will probably fail, since Google refuses WebViews;
  the user signs in with a name and password.
- [The page plays the video while Ferry reads it] → it is muted and closed as soon as the post is found.

## Migration Plan

Nothing to migrate for the login. X links that were kept with `s` and `t` count as unknown and are read once more, without the account.

## Open Questions

- How the page looks for a post the account cannot see, for a sensitive post without a stated age, and for a locked account. Settled by task 1.1,
  except for the locked account, which nobody should provoke; it counts as unknown.
- Whether a sensitive post needs a tap on the page before its data is there. If so: leave sensitive posts out, or let Ferry tap? A
  tap would be the first thing Ferry does on a page, so the user decides.
