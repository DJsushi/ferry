# Spec Delta

## MODIFIED Requirements

### Requirement: Audio files tagged
Audio files SHALL carry title, artist and cover art when the source provides them. For music
resolved from a Spotify link, the tags SHALL come from the Spotify track (title, artists,
album, track number, release year, cover).

#### Scenario: Spotify-resolved track
- **WHEN** a Spotify track is fetched as MP3
- **THEN** the file's title, artist, album, track number, year and cover match the Spotify track

#### Scenario: Album in a music app
- **WHEN** all songs of a Spotify album were saved
- **THEN** a music app that sorts by track number lists them in the album's order
