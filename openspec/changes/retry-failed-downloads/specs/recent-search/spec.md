# Spec Delta

## ADDED Requirements

### Requirement: Failed items in the results
The text SHALL find failed items like files. In the results each failed item that fits SHALL be a row of its own with its reason and its button, unless its whole share fits and is one row.

#### Scenario: One failed song
- **WHEN** five songs of a playlist failed and the user types the title of one of them
- **THEN** one row shows this song, and "Retry" downloads only this one

## MODIFIED Requirements

### Requirement: Chips
The search SHALL offer chips for the type (Video, Audio, Photo), for what was done (Sent, Saved), for entries whose file was deleted or whose download failed (Deleted, Failed), and for each site in the list. Several chips of one kind SHALL show entries that
fit any of them; chips of different kinds and the text SHALL all have to fit. A kind of chip that cannot tell the entries apart SHALL NOT be offered.

#### Scenario: Two types and a site
- **WHEN** the user chooses "Audio", "Photo" and "Reddit"
- **THEN** the audio files and photos from Reddit show, and no videos

#### Scenario: Chips without text
- **WHEN** the user chooses only "Deleted"
- **THEN** all grey entries show

#### Scenario: Only videos
- **WHEN** the list holds nothing but videos
- **THEN** there are no chips for the type

#### Scenario: Text and chip
- **WHEN** the user types "harbour" and chooses "Spotify"
- **THEN** only songs from Spotify with that word show

#### Scenario: Only failed ones
- **WHEN** the user chooses "Failed"
- **THEN** all failed downloads show, and no files

#### Scenario: Nothing failed
- **WHEN** no failed download is in the list
- **THEN** there is no chip "Failed"
