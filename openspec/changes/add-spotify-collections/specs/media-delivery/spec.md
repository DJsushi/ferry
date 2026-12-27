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
