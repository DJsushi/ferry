# Proposal

## Why

A link to any website goes to yt-dlp, which searches the page for about 17 seconds before Ferry can say that it isn't
supported. The user wants Ferry to support the sites it names and no others, so it can say so at once.

## What Changes

- **BREAKING:** Ferry only reads links to YouTube, YouTube Music, Instagram, X, Reddit, Spotify, TikTok, Facebook and
  SoundCloud. Any other link gets "This link isn't supported" right away, without a request.
- Sites that worked by chance through yt-dlp stop working, such as Twitch clips and Bluesky videos. Each can come
  back later with support of its own.
- The README no longer says that other sites may work.

### Not in this change

- **Unsupported pages on supported sites**, such as a TikTok photo post. Ferry cannot tell from a short link what is
  behind it, so it has to look. The change `speed-up-engine-start` makes that faster.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `share-intake`: "Unsupported link" turns away every site that is not named.

## Impact

- `share/SharedLink` (the list of sites), `share/ShareActivity` (the message) and `README.md`.
- Comes after `add-tiktok-facebook-soundcloud`, or people would lose those three sites for a while.
- Stored site defaults for other sites stay in the settings, without effect, until the user removes them. The recent list
  and its files stay as they are.
- No design document: the list of hosts is the only thing to decide, and it is in `tasks.md`.
