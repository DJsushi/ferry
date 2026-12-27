# Spec Delta

## MODIFIED Requirements

### Requirement: Notification leads to its share
A tap on the notification of a running download or of several saved files SHALL open the page of that share in Ferry, also when Ferry is already open somewhere else. When the share has only
one file or is no longer in the list, the list SHALL open. Going back from the page SHALL lead to the list.

#### Scenario: Nine photos saved
- **WHEN** nine photos of a post were saved and the user taps the notification
- **THEN** Ferry shows the page of this post with its nine photos

#### Scenario: Still running
- **WHEN** four of ten videos are saved and the user taps the notification with the progress
- **THEN** Ferry shows the page of this share with the four files, the one being fetched and the five that are waiting

#### Scenario: Running send
- **WHEN** a send of three items goes on in the background and the user taps its notification
- **THEN** Ferry shows the page of this send with its three items

#### Scenario: Single video
- **WHEN** a single video is being fetched and the user taps its notification
- **THEN** the list opens, with the running video at the top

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
