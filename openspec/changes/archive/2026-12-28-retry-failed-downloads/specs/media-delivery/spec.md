# Spec Delta

## ADDED Requirements

### Requirement: Failure notice leads to what failed
A tap on the notification of a failed download, or of one with failed items, SHALL open the page of that share. When the share had only one item, the list SHALL open. Where the notification offers to sign
in or to send the files that are ready, the tap SHALL do that as before.

#### Scenario: Single video failed
- **WHEN** the user taps the notification of a video that could not be saved
- **THEN** Ferry opens with the list of downloads, where the video has a "Retry" button

#### Scenario: Some of fifty failed
- **WHEN** 48 of 50 songs were saved and the user taps the notification
- **THEN** the page of this playlist opens, with the two failed songs at the top

#### Scenario: One of two saved
- **WHEN** one of two videos was saved and the user taps the notification
- **THEN** the page of this share opens, with the failed video and the saved one

#### Scenario: Send with a missing item
- **WHEN** two of three items are ready to send and the user taps the notification
- **THEN** the share menu opens with the two, as before

### Requirement: End of a retry
A retry SHALL show its progress in a notification like any download. While Ferry's list is on screen, its end SHALL show in the list only. Otherwise a notification that does not pop
up SHALL tell it, for a send too, and a tap SHALL lead where the notice of a failure does. The notification of the first try SHALL go when the retry starts.

#### Scenario: List open
- **WHEN** a retry ends while the user looks at the list
- **THEN** the row changes and no notification follows

#### Scenario: Failed send retried in the background
- **WHEN** the user starts the retry of a send and opens another app
- **THEN** a notification says that the file is there, without popping up, and the share menu does not open when it is tapped
