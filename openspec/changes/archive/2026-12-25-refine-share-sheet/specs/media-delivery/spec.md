# Spec Delta

## ADDED Requirements

### Requirement: Message after closing during a send
When the user closes the sheet during a send, Ferry SHALL say briefly that a notification will follow. Without
the permission for notifications it SHALL say that the file will be in Ferry's list.

#### Scenario: Closed during a send
- **WHEN** the user swipes the sheet away while a video is downloading
- **THEN** a short message says that the download goes on and that a notification will follow

#### Scenario: Notifications not allowed
- **WHEN** the user closes the sheet during a send and Ferry may not show notifications
- **THEN** the short message says that the file will be in Ferry's list

#### Scenario: Cancelled
- **WHEN** the user presses "Cancel" in the sheet
- **THEN** no such message is shown
