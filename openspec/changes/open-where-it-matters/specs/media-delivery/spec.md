# Spec Delta

## ADDED Requirements

### Requirement: Notification leads to its share
A tap on the notification of a running download or of several saved files SHALL open the page of that share in Ferry, also when Ferry is already open somewhere else. When the share has only
one file or is no longer in the list, the list SHALL open. Going back from the page SHALL lead to the list.

#### Scenario: Nine photos saved
- **WHEN** nine photos of a post were saved and the user taps the notification
- **THEN** Ferry shows the page of this post with its nine photos

#### Scenario: Still running
- **WHEN** four of ten videos are saved and the user taps the notification with the progress
- **THEN** Ferry shows the page of this share with what is there so far

#### Scenario: Ferry open on the settings
- **WHEN** Ferry shows its settings and the user taps such a notification
- **THEN** Ferry shows the page of the share, and one step back leads to the list

#### Scenario: Files were selected
- **WHEN** files are selected in the list and the user taps such a notification
- **THEN** the selection ends and the page of the share opens

#### Scenario: Share removed meanwhile
- **WHEN** the user removed the files of the share and then taps its notification
- **THEN** the list opens

#### Scenario: Screen turned
- **WHEN** the page was opened by a notification, the user went back to the list and turns the screen
- **THEN** the list stays

## MODIFIED Requirements

### Requirement: Notice after a cancelled save
When a save of several items is cancelled after some were saved, Ferry SHALL say in a notification how many of the
picked items were saved, with what they are and their total size. Tapping it SHALL open the page of that share. When none was
saved, no notification SHALL follow.

#### Scenario: Cancelled after four of ten
- **WHEN** the user presses "Cancel" while the fifth of ten videos is being fetched
- **THEN** the progress notification goes, and another says that 4 of 10 were saved, "4 videos" and their size

#### Scenario: Cancelled during the first
- **WHEN** the user presses "Cancel" while the first of ten videos is being fetched
- **THEN** the progress notification goes and no other follows
