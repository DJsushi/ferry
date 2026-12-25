# music-link-resolution Specification

## Purpose

Turns a Spotify track link into the matching YouTube Music track, because Spotify's audio is
DRM-protected and cannot be downloaded itself.

## Requirements

### Requirement: Track details without an account
Ferry SHALL read a Spotify track's title, artists, album, release date, duration and cover from
the public track page, without a Spotify account or API key.

#### Scenario: Public track
- **WHEN** a `https://open.spotify.com/track/<id>` link is shared
- **THEN** Ferry reads the track's title, artists, album, release date, duration and cover

#### Scenario: Track page unreadable
- **WHEN** the track page cannot be fetched or lacks the title or duration
- **THEN** Ferry reports that it could not read the Spotify track and fetches nothing

### Requirement: Search YouTube Music
Ferry SHALL search YouTube Music songs for the track's artists and title.

#### Scenario: Search issued
- **WHEN** Ferry has the details of "Never Gonna Give You Up" by Rick Astley
- **THEN** it searches YouTube Music songs for that artist and title

### Requirement: Best match by score
Ferry SHALL score each result by how closely its title, artists and duration match the Spotify
track, and pick the highest-scoring result. A result whose duration differs by more than a set
tolerance SHALL NOT be picked.

#### Scenario: Official song beats a live version
- **WHEN** the results include the studio song (214 s) and a live version (260 s) of a 214 s track
- **THEN** the studio song is picked

### Requirement: No confident match
When no result reaches the minimum score, Ferry SHALL report that it found no matching song and
fetch nothing, rather than fetch a doubtful match.

#### Scenario: Obscure track
- **WHEN** no YouTube Music result scores above the minimum
- **THEN** Ferry shows "No matching song found on YouTube Music" and nothing is saved or sent
