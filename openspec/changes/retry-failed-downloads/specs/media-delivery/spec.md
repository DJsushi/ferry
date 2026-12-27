# Spec Delta

## ADDED Requirements

### Requirement: Failure notice leads to the list
A tap on the notification of a failed download, or of one with failed items, SHALL open Ferry's list, except where it offers to sign in or to send the files that are ready.

#### Scenario: Single video failed
- **WHEN** the user taps the notification of a video that could not be saved
- **THEN** Ferry opens with the list of downloads, where the video has a "Retry" button

#### Scenario: Send with a missing item
- **WHEN** two of three items are ready to send and the user taps the notification
- **THEN** the share menu opens with the two, as before

### Requirement: End of a retry
A retry SHALL show its progress in a notification like any download. While Ferry's list is on screen, its end SHALL show in the list only. Otherwise a notification that does not pop
up SHALL tell it and open the list when tapped, for a send too. The notification of the first try SHALL go when the retry starts.

#### Scenario: List open
- **WHEN** a retry ends while the user looks at the list
- **THEN** the row changes and no notification follows

#### Scenario: Failed send retried in the background
- **WHEN** the user starts the retry of a send and opens another app
- **THEN** a notification says that the file is there, without popping up, and a tap on it opens Ferry's list
