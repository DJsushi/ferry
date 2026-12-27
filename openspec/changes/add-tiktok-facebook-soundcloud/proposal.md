# Proposal

## Why

Links from TikTok, Facebook and SoundCloud reach Ferry through yt-dlp, but nobody tested them and the README does not
name them. A check on 2026-12-27 on the API 37 emulator saved one video or track from each. It also found rough edges
that keep them from being called supported.

## What Changes

- **SoundCloud sets** show each track's name, cover and length. Today they show blank tiles without names.
- **SoundCloud previews** are marked: for some tracks SoundCloud only gives strangers 30 seconds.
- **Facebook titles** lose the numbers in front. Today a file is called "9.9K views · 339 reactions _ When your trying...".
- **TikTok profile links** open the picker even when the site has a save default. Today the save fails, because Ferry
  takes every TikTok link for a single video.
- The README names the three sites and what works on each.

### Not in this change

- **TikTok photo posts.** yt-dlp does not read them ("Unsupported URL"), and the page that TikTok serves to a stranger
  has no photo data in it. They need code of their own and an investigation first. Ferry keeps saying that the link
  isn't supported.
- **Facebook photos and private videos.** yt-dlp does not read the first; the second need a login.
- **Faster answers for unsupported links.** A separate change if the user wants it.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `media-fetch`: new requirements for TikTok videos, Facebook videos and SoundCloud tracks and sets.
- `site-defaults`: "Default skips the sheet" gets a scenario for a profile link.

## Impact

- `resolve/Resolver` and `resolve/Listing`: how SoundCloud sets are read, and Facebook's titles.
- `share/SharedLink`: which TikTok links hold one item.
- `media/MediaInfo` and `share/ShareSheet`: the preview notice.
- `README.md`. No new library, and no change to stored settings or the recent list.
