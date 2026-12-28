# Spec Delta

## MODIFIED Requirements

### Requirement: Chips
The search SHALL offer chips for the type (Video, Audio, Photo), for what was done (Sent, Saved), for entries whose file is gone or whose download failed (File missing, Cleaned up, Failed), and for each site in the list. Several chips of one kind SHALL show entries that
fit any of them; chips of different kinds and the text SHALL all have to fit. A kind of chip that cannot tell the entries apart SHALL NOT be offered.

#### Scenario: Two types and a site
- **WHEN** the user chooses "Audio", "Photo" and "Reddit"
- **THEN** the audio files and photos from Reddit show, and no videos

#### Scenario: Chips without text
- **WHEN** the user chooses "File missing" and "Cleaned up"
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

#### Scenario: Only what Ferry cleaned up
- **WHEN** the user chooses only "Cleaned up"
- **THEN** the sent files show whose copies Ferry deleted, and none that was deleted in the gallery

### Requirement: Selecting in the results
A selection SHALL work in the results as in the list. While rows are selected, the text and the chips SHALL NOT be changeable, so that no selected row can be out of the results. Ending the selection
SHALL lead back to the results.

#### Scenario: Remove all deleted ones
- **WHEN** the user chooses "File missing" and "Cleaned up", drags over all rows and presses remove
- **THEN** these are removed, no others are, and "Undo" brings them back

#### Scenario: Back while selecting
- **WHEN** rows are selected in the results and the user goes back
- **THEN** the selection ends and the search stays
