# Spec Delta

## REMOVED Requirements

### Requirement: Spotify tracks only
**Reason**: Albums, playlists and artists are supported now.
**Migration**: Replaced by "Links with one or several items".

## ADDED Requirements

### Requirement: Links with one or several items
Ferry SHALL accept links to single posts, videos and tracks, and to posts, playlists, albums and sets that hold several items. On Spotify it SHALL accept
links to tracks, albums, playlists and artists. Links to Spotify shows and episodes SHALL be turned away at once, without using the network, with a
message that podcasts are not supported.

#### Scenario: Spotify playlist shared
- **WHEN** a `https://open.spotify.com/playlist/...` link is shared
- **THEN** the sheet opens with the songs of the playlist

#### Scenario: Spotify link with a language
- **WHEN** a `https://open.spotify.com/intl-de/album/...?si=x` link is shared
- **THEN** the sheet opens with the songs of the album

#### Scenario: Podcast shared
- **WHEN** a `https://open.spotify.com/show/...` or `https://open.spotify.com/episode/...` link is shared
- **THEN** Ferry shows "Podcasts aren't supported" and closes
