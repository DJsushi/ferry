# Spec Delta

## ADDED Requirements

### Requirement: Several items saved one by one
When several items were picked for a save, Ferry SHALL put each into the device's shared media and into its own
list as soon as that item is fetched, without waiting for the others. The list SHALL show them in the order of
the post, as one share.

#### Scenario: Third of ten
- **WHEN** ten videos of a playlist are being saved and the third is being fetched
- **THEN** the first two are in the gallery and in Ferry's list

#### Scenario: Order in the list
- **WHEN** three items of a post were saved
- **THEN** Ferry's list shows them as one group, and as single files with the first item on top

#### Scenario: Send of several items
- **WHEN** several items were picked for a send and the first is fetched
- **THEN** nothing is handed on before the last one is ready

### Requirement: Interrupted save goes on
When Android stops a save of several items and runs it again, Ferry SHALL fetch only the items that are not saved
yet, and SHALL NOT save any item twice.

#### Scenario: Ferry killed halfway
- **WHEN** Android kills Ferry after four of ten videos were saved and later runs the save again
- **THEN** the other six are fetched, and the gallery has each of the ten once

#### Scenario: Shared again after a cancel
- **WHEN** the user cancels a save after four of ten videos and shares the link again with the same picks and settings
- **THEN** only the other six are fetched

### Requirement: Notice after a cancelled save
When a save of several items is cancelled after some were saved, Ferry SHALL say in a notification how many of the
picked items were saved, with what they are and their total size. Tapping it SHALL open Ferry's list. When none was
saved, no notification SHALL follow.

#### Scenario: Cancelled after four of ten
- **WHEN** the user presses "Cancel" while the fifth of ten videos is being fetched
- **THEN** the progress notification goes, and another says that 4 of 10 were saved, "4 videos" and their size

#### Scenario: Cancelled during the first
- **WHEN** the user presses "Cancel" while the first of ten videos is being fetched
- **THEN** the progress notification goes and no other follows
