# Spec Delta

## MODIFIED Requirements

### Requirement: Save finished notice
When a saved download finishes, Ferry SHALL say so in a notification that opens the file in Ferry when
tapped, with the type, quality, format and size of the file and the folder it is in. When it fails, the
notification SHALL give the reason.

#### Scenario: Tap on finished notice
- **WHEN** the user taps the "Saved" notification of a video
- **THEN** the video opens full screen in Ferry, and going back leads to the list

#### Scenario: Tap on the notice of a song
- **WHEN** the user taps the "Saved" notification of a song
- **THEN** Ferry opens with the list, and the song plays in the panel

#### Scenario: Details of a saved video
- **WHEN** a video was saved in 720p MP4
- **THEN** the notification shows its picture and title, "720p", "MP4", its size and "Movies/Ferry"
