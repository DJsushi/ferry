# Spec Delta

## ADDED Requirements

### Requirement: Several files handed on together
When several items were picked for a send, Ferry SHALL open the Android share menu once, with all
fetched files and a media type that covers them, after the last one is ready.

#### Scenario: Two videos and a photo
- **WHEN** two videos and a photo sent through "Ferry Send" are ready
- **THEN** the share menu opens once with all three files, for apps that accept photos and videos together

### Requirement: Saved photos in shared media
Saved photos SHALL appear in the device's photo library, in a "Ferry" folder, visible to other apps.

#### Scenario: Photo saved
- **WHEN** a photo from a post is saved
- **THEN** the file is in `Pictures/Ferry` and shows up in the gallery

## MODIFIED Requirements

### Requirement: Sent files cleaned up
Ferry SHALL NOT keep sent files indefinitely. Sent files not sent for longer than the chosen period
SHALL be deleted the next time Ferry runs. When sent files take more than the chosen space, the ones
unused for longest SHALL be deleted first, but never those sent last together.

#### Scenario: Next day
- **WHEN** Ferry runs a day after a file was sent and the chosen period is one week
- **THEN** that file is still in Ferry's storage

#### Scenario: Period over
- **WHEN** Ferry runs after a file was not sent for longer than the chosen period
- **THEN** that file is no longer in Ferry's storage

#### Scenario: Sent again
- **WHEN** a file downloaded eight days ago was sent again yesterday and the chosen period is one week
- **THEN** that file is still in Ferry's storage

#### Scenario: Space used up
- **WHEN** a new sent file brings the total over the chosen space
- **THEN** the sent files unused for longest are deleted until the total fits

#### Scenario: One file larger than the space
- **WHEN** a single new sent file is larger than the chosen space
- **THEN** that file is kept and can be sent, and all older sent files are deleted

#### Scenario: Large send of several items
- **WHEN** three files sent together take more than the chosen space
- **THEN** all three stay until something else is sent

### Requirement: Leaving during a send
When the user closes the sheet or switches away from Ferry while a send is downloading, Ferry SHALL
finish it in the background, show its progress in a notification, and then show a pop-up notification that opens the Android share menu with the file when
tapped. When the send fails, the notification SHALL give the reason. While the sheet is on screen,
no such notification is shown.

#### Scenario: User opens another app
- **WHEN** the user opens another app during a send and the file becomes ready
- **THEN** a "Ready to send" notification pops up, and tapping it opens the Android share menu with the file

#### Scenario: User leaves while a send with a site default still reads the link
- **WHEN** a site default skips the choices and the user opens another app before the link has been read
- **THEN** the send goes on and ends in the same notification

#### Scenario: User closes the sheet
- **WHEN** the user swipes the sheet away, taps beside it or presses back during a send
- **THEN** a notification shows the progress, and one that opens the share menu follows when the files are ready

#### Scenario: User cancels
- **WHEN** the user presses "Cancel" in the sheet or in the progress notification
- **THEN** the send stops and no notification follows
