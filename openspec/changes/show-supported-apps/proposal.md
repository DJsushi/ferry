# Proposal

## Why

Ferry works only with links from certain apps, but the app never lists them. Users find out when a link is refused, or by reading the
README, whose list has no icons and is easy to overlook.

## What Changes

- The help screen gets a section "Supported apps" after the three steps: one row for each app, with its icon, its name and what works.
- The row about Spotify under "Good to know" goes away, because Spotify's row in the new section says the same.
- The section ends with a sentence that Ferry is not connected with these apps.
- The README shows the same icons in its table of sites, readable in GitHub's light and dark theme, and the same sentence.
- The apps: YouTube, YouTube Music, Instagram, X, Reddit, TikTok, Facebook, SoundCloud and Spotify.

Nothing breaks: no site is added or removed.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `help`: the help screen lists the supported apps with their icons and what works for each.

## Impact

- `help/HelpScreen.kt`, `strings.xml`, nine small vector icons, `README.md` and nine SVG files in `docs/`.
- `share/SharedLink.kt` keeps deciding which links Ferry reads; a test keeps the list on the help screen equal to it.
- No new library. The icons add a few KB to the APK.
