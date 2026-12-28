# Spec Delta

## MODIFIED Requirements

### Requirement: Select several files
In both lists and on a group's page, a long press SHALL select a row and start selecting. Taps and long presses
SHALL then add or remove rows. A selected group SHALL stand for all of its files. While files are selected,
Ferry SHALL show how many, a send button with that count at the bottom right, and a remove button to its left. Between them SHALL
stand a save button while files are among them that were only sent.

#### Scenario: Two files from different sites
- **WHEN** the user long presses a Reddit video, taps an Instagram photo and presses "Send 2"
- **THEN** the share menu opens once with both files

#### Scenario: Nothing left selected
- **WHEN** the user takes the last file out of the selection, or goes back
- **THEN** selecting ends and a tap opens a file again

#### Scenario: One file is gone
- **WHEN** one of three selected files was deleted elsewhere and the user presses send
- **THEN** the share menu opens with the other two, and Ferry says that one no longer exists

#### Scenario: Group removed
- **WHEN** the user long presses a group of nine files, presses remove and then "Undo"
- **THEN** the group leaves the list as a whole and comes back with all nine files

#### Scenario: Group and single file sent
- **WHEN** the user selects a group of nine files and a single file in the grouped list and presses "Send 10"
- **THEN** the share menu opens once with all ten files

#### Scenario: Tap on a group while selecting
- **WHEN** a row is selected and the user taps a group
- **THEN** the group is selected and its page does not open

#### Scenario: Long press on a selected row
- **WHEN** the user long presses a row that is already selected
- **THEN** it is taken out of the selection

#### Scenario: Save button
- **WHEN** the user selects a sent video, and then takes it out and selects a saved one
- **THEN** the save button is there for the first and gone for the second

## ADDED Requirements

### Requirement: Save what was sent
The save button SHALL turn the selected sent files into saved ones, without a download: each SHALL go to the gallery or the music like any save, and its row SHALL stay in its place and say "Saved". Ferry's own copy SHALL then go, so that the file takes no space twice. Selected files
that were saved already, and rows without a file, SHALL stay as they are. Ferry SHALL say how many were saved.

#### Scenario: One video
- **WHEN** the user long presses a video that was sent yesterday and presses "Save"
- **THEN** the video is in the gallery, the list has one row for it that says "Saved" in the same place, and nothing was downloaded

#### Scenario: Group
- **WHEN** the user selects a group of nine sent photos of which Ferry has cleaned up two, and presses "Save"
- **THEN** seven photos are in the gallery, and the group stays one row

#### Scenario: Kept for good
- **WHEN** a sent song was saved this way and the chosen period is over
- **THEN** the song is still in the music, and its row looks as before

#### Scenario: Saved before
- **WHEN** the list has the same video in the same quality both as sent and as saved, and the user saves the sent one
- **THEN** the gallery still has it once, and so has the list

### Requirement: Saving that does not work out
A sent file that cannot be saved SHALL stay a sent one with its file, and Ferry SHALL say so. Leaving Ferry SHALL NOT stop the saving. Where Android asks for a permission to save, Ferry SHALL ask for it first.

#### Scenario: Phone is full
- **WHEN** the user saves five sent videos and the space on the phone ends after two
- **THEN** two say "Saved", three can still be sent, and Ferry says that three could not be saved

#### Scenario: Android 9
- **WHEN** Ferry may not write to the storage yet and the user presses "Save"
- **THEN** Android asks, and after a no everything stays as it was
