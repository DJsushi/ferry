# Spec Delta

## MODIFIED Requirements

### Requirement: Save finished notice
When a saved download finishes, Ferry SHALL say so in a notification that opens the file when
tapped, with the type, quality, format and size of the file and the folder it is in. When it fails, the
notification SHALL give the reason.

#### Scenario: Tap on finished notice
- **WHEN** the user taps the "Saved" notification
- **THEN** the file opens in an app that can play it

#### Scenario: Details of a saved video
- **WHEN** a video was saved in 720p MP4
- **THEN** the notification shows its picture and title, "720p", "MP4", its size and "Movies/Ferry"

## ADDED Requirements

### Requirement: Readable progress notification
The progress notification SHALL show the picture and title of what is fetched and its estimated size
where that is known. For several items it SHALL show the post's title and which item is being fetched.
Between two items only the bar SHALL change.

#### Scenario: Second of three
- **WHEN** the second of three items of a post is being fetched, about 13 MB in all
- **THEN** the notification shows the post's title, "2 of 3" and "about 13 MB", and the text stays the same until the third starts

#### Scenario: Unknown size
- **WHEN** the size of an item is not known
- **THEN** the notification leaves the size out

### Requirement: Contents of finished shares
The notification of a finished send, and of a save of several items, SHALL show a picture, the title, how
many videos, photos and audio files there are, and their total size. When items failed, it SHALL say how
many and why.

#### Scenario: Mixed post ready
- **WHEN** two videos and a photo of a post are ready to send, 13 MB in all
- **THEN** the notification shows the post's title, "2 videos, 1 photo" and "13 MB"

#### Scenario: One item no longer available
- **WHEN** one of three items could not be fetched because it was removed
- **THEN** the notification says that 1 of 3 couldn't be downloaded and that it isn't available
