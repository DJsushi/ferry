# Spec Delta

## Purpose

Fetching the audio or video behind a link with the chosen type, quality and format, producing
a tagged file, reporting progress and errors, and keeping the download engine current.

## ADDED Requirements

### Requirement: Fetch with chosen options
Ferry SHALL fetch the item behind the link as the chosen type, at the chosen quality, in the
chosen format, producing one file.

#### Scenario: Video 720p MP4
- **WHEN** the user chooses video, 720p, MP4
- **THEN** Ferry produces one MP4 file with video at 720p height and its audio track

#### Scenario: Audio MP3 192
- **WHEN** the user chooses audio, 192 kbit/s, MP3
- **THEN** Ferry produces one MP3 file at 192 kbit/s

### Requirement: Separate streams joined
When a site serves video and audio as separate streams, Ferry SHALL join them into one file so
the result has both picture and sound.

#### Scenario: Reddit video
- **WHEN** a Reddit video whose picture and sound are served separately is fetched as video
- **THEN** the resulting file plays with both picture and sound

### Requirement: Audio files tagged
Audio files SHALL carry title, artist and cover art when the source provides them. For music
resolved from a Spotify link, the tags SHALL come from the Spotify track (title, artists,
album, release year, cover).

#### Scenario: Spotify-resolved track
- **WHEN** a Spotify track is fetched as MP3
- **THEN** the file's title, artist, album, year and cover match the Spotify track

### Requirement: File name
The file name SHALL be built from the item's title (and artist, for audio), with characters
that are not allowed in file names replaced, and SHALL NOT overwrite an existing file.

#### Scenario: Title with a slash
- **WHEN** an item titled "AC/DC - Back In Black" is saved
- **THEN** the file name contains no slash and no existing file is replaced

### Requirement: Progress and cancel
Ferry SHALL show progress while it fetches and SHALL let the user cancel. A cancelled fetch
SHALL leave no partial file behind.

#### Scenario: User cancels
- **WHEN** the user cancels a fetch halfway
- **THEN** the fetch stops and no partial file remains in shared storage or the cache

### Requirement: Fetch errors reported
When a fetch fails, Ferry SHALL tell the user in plain words why, distinguishing at least: no
network, content private or needs a login, content removed or unavailable, and the site's
extractor being broken.

#### Scenario: Private post
- **WHEN** the shared link points to a private Instagram post
- **THEN** Ferry reports that the content is private or needs a login

### Requirement: Engine stays current
Ferry SHALL check for a newer stable version of its download engine at most once a day, install
it without an app update, and offer a manual "Update now" in settings. A failed update SHALL
leave the current engine working.

#### Scenario: Daily check finds an update
- **WHEN** a newer stable engine version exists and the last check was over a day ago
- **THEN** Ferry installs it and uses it for the next fetch

#### Scenario: Update fails
- **WHEN** the engine update download fails
- **THEN** Ferry keeps using the version it had
