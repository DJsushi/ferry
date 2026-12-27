# Spec Delta

## MODIFIED Requirements

### Requirement: Songs of an album, playlist or artist
Ferry SHALL read the songs of a public Spotify album or playlist, and the most played songs of an artist, without a Spotify account or API key: each with
its title, artists and length, in Spotify's order, up to 10,000. Entries that are not songs SHALL be left out. When a playlist is shared again, Ferry SHALL
ask only for the details of songs that it does not know from the last time.

#### Scenario: Album
- **WHEN** a link to an album with ten songs is shared
- **THEN** the sheet offers these ten songs in the album's order, under the album's name

#### Scenario: Playlist with 150 songs
- **WHEN** a link to a playlist with 150 songs is shared
- **THEN** the sheet offers all 150

#### Scenario: Playlist with 500 songs
- **WHEN** a link to a playlist with 500 songs is shared
- **THEN** the sheet opens with the first 100, and soon offers all 500

#### Scenario: Two songs added
- **WHEN** a playlist with 500 songs is shared again after two songs were added to it
- **THEN** Ferry asks for the details of these two only, and offers all 502

#### Scenario: Artist
- **WHEN** a link to an artist is shared
- **THEN** the sheet offers the artist's most played songs, under the artist's name, and says that these are the most played

#### Scenario: Private playlist or personal mix
- **WHEN** a link to a playlist is shared that Spotify does not show to everyone
- **THEN** Ferry says that it could not read it and that it may be private, and fetches nothing

### Requirement: Part of a playlist
When Ferry offers fewer songs than a Spotify playlist has and loads no more, the sheet and the list SHALL say how many of how many they show.

#### Scenario: Longer than the limit
- **WHEN** a link to a playlist with 11,000 songs is shared
- **THEN** the sheet offers the first 10,000 and says "The first 10,000 of 11,000"

#### Scenario: Rest cannot be read
- **WHEN** only the first 100 songs of a playlist with 150 can be read
- **THEN** the sheet offers these and says "The first 100 of 150"
