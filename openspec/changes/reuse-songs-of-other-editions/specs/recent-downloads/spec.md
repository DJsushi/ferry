# Spec Delta

## ADDED Requirements

### Requirement: Same song under another Spotify link
When a song from a Spotify link leads to the same YouTube Music song as an earlier download, and title, artists, album and track number are the same too, Ferry SHALL treat
both as the same item, even if Spotify lists them as different songs. "Reuse when the settings match" then applies. A song that differs in one of these SHALL be downloaded.

#### Scenario: Album in two editions
- **WHEN** a song was saved from an artist's page, and then the album is saved with the same settings from a link to its other edition on Spotify
- **THEN** that song is not downloaded again, and the music library holds it once

#### Scenario: Shared once more
- **WHEN** that album is shared again from the same link after this
- **THEN** the song shows as already downloaded, like the others

#### Scenario: Song on another album
- **WHEN** a saved song is also on a "best of" album, and that album is saved with the same settings
- **THEN** Ferry downloads the song again, with the tags of the "best of" album

#### Scenario: Other format wanted
- **WHEN** a song was saved as MP3 and its other edition is saved as "Original"
- **THEN** Ferry downloads it

#### Scenario: File deleted
- **WHEN** the file of the earlier download no longer exists
- **THEN** Ferry downloads the song

#### Scenario: Both editions in one share
- **WHEN** a playlist holds both editions of a song and the user picks both
- **THEN** the song is saved or sent once, and Ferry does not report it as missing

#### Scenario: Downloaded before the update
- **WHEN** a song was saved by a version of Ferry that did not note this, and its other edition is saved
- **THEN** Ferry downloads it, and the list still shows the earlier download
