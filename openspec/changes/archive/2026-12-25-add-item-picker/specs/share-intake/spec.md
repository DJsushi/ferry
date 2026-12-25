# Spec Delta

## RENAMED Requirements

- FROM: `### Requirement: Single items only in version 1`
- TO: `### Requirement: Spotify tracks only`

## MODIFIED Requirements

### Requirement: Spotify tracks only
Ferry SHALL accept links to single posts, videos and tracks, and to posts and playlists that hold
several items. Spotify album, playlist, artist and show links SHALL be turned away with a message
that they are not supported yet.

#### Scenario: Spotify playlist shared
- **WHEN** a `https://open.spotify.com/playlist/...` link is shared
- **THEN** Ferry shows "Albums and playlists aren't supported yet" and closes
