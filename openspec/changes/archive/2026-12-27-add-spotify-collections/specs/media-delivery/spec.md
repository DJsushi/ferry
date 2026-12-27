# Spec Delta

## MODIFIED Requirements

### Requirement: Contents of finished shares
The notification of a finished send, and of a save of several items, SHALL show a picture, the title, how
many videos, photos and audio files there are, and their total size. When items failed, it SHALL say how
many and why, and name the first three of those that have a name.

#### Scenario: Mixed post ready
- **WHEN** two videos and a photo of a post are ready to send, 13 MB in all
- **THEN** the notification shows the post's title, "2 videos, 1 photo" and "13 MB"

#### Scenario: One item no longer available
- **WHEN** one of three items could not be fetched because it was removed
- **THEN** the notification says that 1 of 3 couldn't be downloaded and that it isn't available

#### Scenario: Five songs missing
- **WHEN** five of 150 songs of a playlist could not be fetched
- **THEN** the unfolded notification names three of them and says that there are two more

### Requirement: Readable progress notification
The progress notification SHALL show the picture and title of what is fetched and its estimated size
where that is known. For several items it SHALL show the post's title and which item is being fetched.
Between two items only the bar SHALL change. For several items each SHALL be an equal share of the bar, and the bar
SHALL NOT go back, neither in the notification nor in the sheet.

#### Scenario: Second of three
- **WHEN** the second of three items of a post is being fetched, about 13 MB in all
- **THEN** the notification shows the post's title, "2 of 3" and "about 13 MB", and the text stays the same until the third starts

#### Scenario: Converting the first of three
- **WHEN** the first of three songs is downloaded and being converted, and then the second is looked up
- **THEN** the bar stays at a third until the second song's download starts

#### Scenario: Unknown size
- **WHEN** the size of an item is not known
- **THEN** the notification leaves the size out
