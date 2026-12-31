# Spec Delta

## ADDED Requirements

### Requirement: Files open in Ferry
A tap on a file in the lists, on the page of a share or in the results of a search SHALL open it in Ferry: photos and videos full screen, songs in a panel at the bottom.

#### Scenario: Photo
- **WHEN** the user taps a downloaded photo
- **THEN** it fills the screen, and going back leads to the same place in the list

#### Scenario: Song
- **WHEN** the user taps a downloaded song
- **THEN** it plays, and the list stays where it is

#### Scenario: Deleted meanwhile
- **WHEN** the file was deleted in the gallery just before the tap
- **THEN** Ferry says that it no longer exists, and nothing opens

### Requirement: Zoom into photos
A photo SHALL be shown whole at first. The user SHALL be able to zoom with two fingers or a double tap and to move the enlarged photo.

#### Scenario: Double tap
- **WHEN** the user taps a photo twice quickly, and then twice again
- **THEN** it is enlarged at that spot, and then whole again

#### Scenario: Swiping while enlarged
- **WHEN** a photo is enlarged and the user drags it sideways
- **THEN** the photo moves, and the next file does not come

### Requirement: Watch videos
A video SHALL play with sound as soon as it opens, with a button to pause and a bar with the time played and the length. A tap on the picture SHALL hide or show the controls. The screen SHALL stay on while it plays.

#### Scenario: Controls out of the way
- **WHEN** a video plays and nobody touches the screen for three seconds
- **THEN** the controls are gone, and a tap brings them back

#### Scenario: Screen reader
- **WHEN** a screen reader is on
- **THEN** the controls stay

#### Scenario: Phone turned
- **WHEN** the user turns the phone while a video plays
- **THEN** it goes on at the same place in the new direction

### Requirement: Jump to any point
The bar of a video or a song SHALL lead to any point in it. While the finger drags, the time beside it SHALL follow, and for a video the picture too. A screen reader SHALL be able to move the bar and read the time.

#### Scenario: Middle of a song
- **WHEN** the user taps the middle of the bar of a song of four minutes
- **THEN** it plays on from 2:00

#### Scenario: Video
- **WHEN** the user drags the bar of a video to 0:17 and lets go
- **THEN** the picture of second 17 shows, also where the video has a full picture only every ten seconds

#### Scenario: Paused
- **WHEN** a paused video is moved to another place
- **THEN** its picture changes and it stays paused

#### Scenario: Android 7
- **WHEN** the user does the same on Android 7
- **THEN** the video goes to the nearest full picture before that place

### Requirement: Next file of the share
Swiping sideways in full screen SHALL lead to the next or previous photo or video of the same share, in the order of its page. Ferry SHALL show which one it is of how many. Songs and files that are gone SHALL be left out.

#### Scenario: Post with nine photos
- **WHEN** the user opens the third of nine photos and swipes to the left
- **THEN** the fourth shows, with "4 / 9"

#### Scenario: Away from a video
- **WHEN** a video plays and the user swipes to the next file
- **THEN** the video stops, and the next one plays if it is a video

#### Scenario: Single file
- **WHEN** the share has only one photo or video
- **THEN** there is no number, and swiping does nothing

#### Scenario: End of a video
- **WHEN** a video is over
- **THEN** its last picture stays with a button to play it again, and the next file does not come by itself

### Requirement: Panel for songs
A song SHALL play in a panel above the bottom bar with its picture, title, a button to pause, the bar with its times, "Open in another app" and a button to close it. The row that plays SHALL be marked. The panel SHALL stay while the user moves around in Ferry.

#### Scenario: Another song
- **WHEN** a song plays and the user taps another one
- **THEN** the panel shows the other song, which plays from its beginning

#### Scenario: Same song again
- **WHEN** the user taps the row of the song that plays
- **THEN** it pauses, and another tap lets it go on

#### Scenario: Settings
- **WHEN** a song plays and the user opens the settings
- **THEN** it goes on, and the panel is there too

#### Scenario: Selecting
- **WHEN** the panel is open and the user selects files
- **THEN** the buttons of the selection stand above the panel, and the song goes on

#### Scenario: End of a song
- **WHEN** a song is over
- **THEN** the panel stays, ready to play it again, and no other song starts

#### Scenario: Removed
- **WHEN** the user removes the song that plays from the list
- **THEN** it stops and the panel closes

#### Scenario: Small screen with large text
- **WHEN** the screen is 360 dp wide and the text is at its largest
- **THEN** every button of the panel can be reached and the title is cut off at its end

### Requirement: Playback ends with Ferry
Songs and videos SHALL pause when Ferry leaves the screen, when the phone is locked, when another app takes over the sound and when headphones are unplugged. They SHALL NOT go on by themselves. Opening a photo or video SHALL pause a song.

#### Scenario: Leaving and coming back
- **WHEN** the user goes to another app during a song and comes back
- **THEN** the panel shows the song paused at the same place

#### Scenario: Call
- **WHEN** a call comes in during a video
- **THEN** the video is paused, and stays so after the call

#### Scenario: Headphones unplugged
- **WHEN** the headphones are pulled out during a song
- **THEN** it does not go on over the speaker

### Requirement: Open in another app
Full screen and panel SHALL each have a button that opens the file in the app that the user has for it. Full screen SHALL also have a button that sends the file, as the list does.

#### Scenario: Gallery
- **WHEN** the user presses "Open in another app" on a photo
- **THEN** it opens in the gallery, as a tap in the list did before

#### Scenario: No app
- **WHEN** no app on the phone opens such files
- **THEN** Ferry says so

### Requirement: Files that this phone cannot show
When Ferry cannot show or play a file, it SHALL say so in its place and offer "Open in another app".

#### Scenario: No picture
- **WHEN** a video in its original format is AV1 and the phone runs Android 9
- **THEN** Ferry says that this phone cannot show the video, and does not play its sound over a black screen

#### Scenario: Swiping on
- **WHEN** one file of a share cannot be shown
- **THEN** swiping to the others still works
