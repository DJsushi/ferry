# Spec Delta

## ADDED Requirements

### Requirement: Swipe between groups and files
Where the switch between groups and single files shows, swiping sideways on the list SHALL change between them, with "Files" beyond the end edge and "Groups" beyond the start edge. The other list SHALL come in with the finger, already at the same spot. The switch at the top SHALL stay and move the lists the
same way.

#### Scenario: To the files
- **WHEN** the list is grouped and the user swipes to the left in the middle of it
- **THEN** the single files come in from the right, the top shows "Files" marked, and the next start shows files

#### Scenario: Same spot
- **WHEN** a share of March is the topmost row and the user swipes to the files
- **THEN** the first file of this share comes in at the height of that row

#### Scenario: Taken back
- **WHEN** the user drags the list a little to the side and back, or lets go early
- **THEN** the same list stays, at the same place, and nothing opens

#### Scenario: Nothing further
- **WHEN** the single files show and the user swipes to the left
- **THEN** nothing changes

#### Scenario: Right-to-left language
- **WHEN** the phone's language is written from right to left and the user swipes to the right on the groups
- **THEN** the single files come in from the left

### Requirement: Other gestures come first
A swipe SHALL NOT change the list when it starts as scrolling up or down, on the handle for scrolling by date, or at an edge where Android goes back. While selecting, in the search and on the page of a share, where the switch does not show, it SHALL do nothing.

#### Scenario: Slanted scrolling
- **WHEN** the user scrolls down and the finger drifts to the side
- **THEN** the list only scrolls

#### Scenario: Holding the handle
- **WHEN** the user holds the handle and pulls inwards for bigger steps
- **THEN** the steps change, and the list does not

#### Scenario: Dragging to select
- **WHEN** the user long-presses a row and moves the finger to the side
- **THEN** the row stays selected and the list does not change

#### Scenario: Animations off
- **WHEN** animations are off and the user swipes to the files
- **THEN** the list follows the finger, and on letting go the files are there at once
