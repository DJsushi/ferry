# Spec Delta

## MODIFIED Requirements

### Requirement: Select several files
In both lists and on a group's page, a long press SHALL select a row and start selecting. Taps and long presses
SHALL then add or remove rows. A selected group SHALL stand for all of its files. While files are selected,
Ferry SHALL show how many, a send button with that count at the bottom right, and a remove button to its left.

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

## ADDED Requirements

### Requirement: Select by dragging
When the finger stays down after the long press and moves, Ferry SHALL select every row from the one
first pressed to the one at the finger, or deselect them if the row first pressed was selected. Rows the
finger moves back from SHALL return to how they were before the drag. Lifting the finger SHALL keep the selection.

#### Scenario: Drag down
- **WHEN** the user long presses the third row, moves to the fifth and lifts the finger
- **THEN** rows three to five are selected, and a tap on another row adds it

#### Scenario: Drag back
- **WHEN** the user drags from the third row to the fifth and back to the fourth
- **THEN** only rows three and four are selected

#### Scenario: Past the start
- **WHEN** the user drags from the third row to the fifth and then up to the second
- **THEN** only rows two and three are selected

#### Scenario: Selected before
- **WHEN** row five is selected, and the user drags from the third row to the sixth and back to the third
- **THEN** rows three and five are selected

#### Scenario: Drag from a selected row
- **WHEN** rows one to five are selected, and the user drags from the second row to the fifth and back to the third
- **THEN** rows one, four and five are selected

#### Scenario: Download finishes during the drag
- **WHEN** a new row appears at the top of the list while the user drags
- **THEN** the drag still starts at the row first pressed

### Requirement: Scrolling while dragging
While the finger is near the top or bottom edge of the list during such a drag, the list SHALL scroll that
way, and the rows that come to the finger SHALL be selected. It SHALL scroll only towards an edge that the
finger has moved towards from where it came down. The bottom edge SHALL lie above the buttons for the selection.

#### Scenario: More rows than fit
- **WHEN** the user drags from a row to just above the buttons and holds the finger still there
- **THEN** the list scrolls on and selects the rows that come up, until its end

#### Scenario: Drag away from the edge
- **WHEN** the user long presses a row just above the buttons and moves up to the row before it
- **THEN** the list does not scroll, and only these two rows are selected

### Requirement: Count of a selection with groups
While a group is selected, the top bar SHALL show both the number of selected rows and the number of files
they hold. The send button SHALL show the number of files.

#### Scenario: Group and single file
- **WHEN** a group of nine files and a single file are selected
- **THEN** the top bar shows "2 selected · 10 files" and the button "Send 10"

#### Scenario: Single files only
- **WHEN** two single files are selected
- **THEN** the top bar shows "2 selected" and the button "Send 2"
