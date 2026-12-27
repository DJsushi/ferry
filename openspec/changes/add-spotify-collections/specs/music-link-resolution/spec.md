# Spec Delta

## MODIFIED Requirements

### Requirement: Track details without an account
Ferry SHALL read a Spotify track's title, artists, album, release date, duration and cover from
the public track page, without a Spotify account or API key.

#### Scenario: Public track
- **WHEN** a `https://open.spotify.com/track/<id>` link is shared
- **THEN** Ferry reads the track's title, artists, album, release date, duration and cover

#### Scenario: Track page unreadable
- **WHEN** Spotify answers, but the track page is refused or lacks the title or duration
- **THEN** Ferry reports that it could not read the Spotify track and fetches nothing

## ADDED Requirements

### Requirement: Songs of an album, playlist or artist
Ferry SHALL read the songs of a public Spotify album or playlist, and the most played songs of an artist, without a Spotify account or API key: each with
its title, artists and length, in Spotify's order, up to 300. Entries that are not songs SHALL be left out.

#### Scenario: Album
- **WHEN** a link to an album with ten songs is shared
- **THEN** the sheet offers these ten songs in the album's order, under the album's name

#### Scenario: Playlist with 150 songs
- **WHEN** a link to a playlist with 150 songs is shared
- **THEN** the sheet offers all 150

#### Scenario: Artist
- **WHEN** a link to an artist is shared
- **THEN** the sheet offers the artist's most played songs, under the artist's name, and says that these are the most played

#### Scenario: Private playlist or personal mix
- **WHEN** a link to a playlist is shared that Spotify does not show to everyone
- **THEN** Ferry says that it could not read it and that it may be private, and fetches nothing

### Requirement: Part of a playlist
When Ferry offers fewer songs than a Spotify playlist has, the sheet and the list SHALL say how many of how many they show.

#### Scenario: Longer than the limit
- **WHEN** a link to a playlist with 500 songs is shared
- **THEN** the sheet offers the first 300 and says "The first 300 of 500"

#### Scenario: Rest cannot be read
- **WHEN** only the first 100 songs of a playlist with 150 can be read
- **THEN** the sheet offers these and says "The first 100 of 150"

### Requirement: Match at the download
For a song picked from a Spotify album, playlist or artist, Ferry SHALL look for the matching YouTube Music song when it is that song's turn, by the same rules
as for a single track. The sheet SHALL say beforehand that the songs come from YouTube Music and that some may be missing. A song without a confident match SHALL be left out without stopping the others.

#### Scenario: One song without a match
- **WHEN** ten songs of an album are saved and YouTube Music has no good match for one
- **THEN** the other nine are saved, and Ferry says that one is missing because no matching song was found

#### Scenario: Song fetched before
- **WHEN** a song was saved by itself, and an album with it is saved with the same settings
- **THEN** that song is not downloaded again

### Requirement: One more try without an answer
When Spotify or YouTube Music does not answer in time, or the connection breaks, while Ferry reads or looks up a song, Ferry SHALL ask once more.
When that fails too, it SHALL say that no answer came in time, and SHALL NOT say that the song cannot be read. It SHALL NOT ask again after an answer
that it cannot use.

#### Scenario: Second try works
- **WHEN** Spotify does not answer in time for one of 50 songs, and answers when asked again
- **THEN** all 50 songs are saved

#### Scenario: No answer twice
- **WHEN** Spotify does not answer in time for a song, twice
- **THEN** the other songs are saved, and Ferry says that one is missing because no answer came in time

#### Scenario: No network
- **WHEN** a Spotify song is shared while the phone has no network
- **THEN** Ferry says that there is no internet connection
