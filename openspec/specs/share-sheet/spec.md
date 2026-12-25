# share-sheet Specification

## Purpose

The bottom sheet that opens over the sharing app, where the user chooses what to fetch from a
shared link before Ferry saves or sends it.

## Requirements

### Requirement: Sheet over the sharing app
When no site default applies, Ferry SHALL open a bottom sheet over the app the user shared
from, without a full-screen window. Dismissing the sheet before
pressing its button SHALL cancel the share. Dismissing it always returns to that app.

#### Scenario: Sheet opens
- **WHEN** the user shares a link to a Ferry entry and the site has no default for that action
- **THEN** a bottom sheet opens over the sharing app

#### Scenario: Sheet dismissed
- **WHEN** the user swipes the sheet away or presses back before pressing "Send" or "Download", without having changed anything
- **THEN** nothing is downloaded and the sharing app is shown again

### Requirement: Preview
The sheet SHALL show the item's title, thumbnail and site once Ferry has read the link, and a
loading state until then. For a Spotify track it SHALL show the matched YouTube Music track, so
the user can see what will be fetched.

#### Scenario: Metadata loading
- **WHEN** the sheet opens and the link is still being read
- **THEN** the sheet shows a loading state and its button is disabled

#### Scenario: Metadata loaded
- **WHEN** Ferry has read the link
- **THEN** the sheet shows the title, thumbnail and site, and enables its button

### Requirement: Audio or video choice
The sheet SHALL let the user choose audio or video. It SHALL preselect audio for music links
(Spotify, YouTube Music) and video for everything else. Video SHALL NOT be offered when the
item has no video.

#### Scenario: Instagram post
- **WHEN** an Instagram video post is shared
- **THEN** video is preselected and audio can be chosen

#### Scenario: Spotify track
- **WHEN** a Spotify track is shared
- **THEN** audio is selected and video is not offered

### Requirement: Quality choice
The sheet SHALL offer a short list of qualities limited to what the item provides: "Best" and
the available heights among 1080p, 720p and 480p for video; "Best" and 320, 192 and 128 kbit/s
for audio. "Best" SHALL be preselected.

#### Scenario: Low-resolution source
- **WHEN** a video is only available up to 720p
- **THEN** the sheet offers "Best", 720p and 480p, and not 1080p

### Requirement: Format choice
The sheet SHALL offer formats for the chosen type: MP3 and "Original" for audio, MP4 and
"Original" for video. MP3 SHALL be preselected for audio and MP4 for video. "Original" keeps
the source's own container and codec without converting.

#### Scenario: Audio defaults
- **WHEN** the user chooses audio
- **THEN** MP3 is preselected and "Original" can be chosen

### Requirement: Quality-loss notice
When the chosen format or quality needs a lossy source to be converted again, the sheet SHALL
show a short notice that some quality is lost and which choice avoids it. The notice SHALL NOT
block the action.

#### Scenario: MP3 from an Opus source
- **WHEN** the source audio is Opus and the user keeps MP3
- **THEN** the sheet notes that converting to MP3 loses some quality and that "Original" keeps it

#### Scenario: No conversion needed
- **WHEN** the user chooses "Original"
- **THEN** no quality-loss notice is shown

### Requirement: One action button
The sheet SHALL have a single button whose label matches the share entry: "Download" for
Ferry Save, "Send" for Ferry Send. A size estimate MAY follow the label.

#### Scenario: Opened from Ferry Send
- **WHEN** the sheet was opened from "Ferry Send"
- **THEN** its only action button's label is "Send", followed by the size estimate when one is known

### Requirement: Remember for this site
The sheet SHALL have a "Remember for this site" checkbox, off by default. When it is on and
the user presses the action button, Ferry SHALL store the chosen type, quality and format as
the default for this site and this action only.

#### Scenario: Remember on Save
- **WHEN** the user ticks "Remember for this site" on a reddit.com link opened from Ferry Save and presses "Download"
- **THEN** a default is stored for (reddit.com, save), and none for (reddit.com, send)

### Requirement: Size estimate
The sheet SHALL show an estimated file size for the current choice on its action button, and SHALL
update it when the type, quality or format changes. The estimate SHALL be marked as approximate.
Finding it SHALL NOT delay the button or any other part of the sheet.

#### Scenario: Quality changed
- **WHEN** the button shows "Send - about 60 MB" for 1080p and the user picks 480p
- **THEN** the button shows the smaller estimate for 480p

#### Scenario: Estimate arrives late
- **WHEN** the link has been read but the size is still being asked for
- **THEN** the button is enabled and shows its label alone until the estimate is known

#### Scenario: No estimate possible
- **WHEN** neither a size nor a bitrate with a duration can be found
- **THEN** the button shows its label alone and still works

### Requirement: Already downloaded notice
When the current choice matches a file Ferry can reuse, the sheet SHALL say that it is already
downloaded.

#### Scenario: Choice matches, then not
- **WHEN** the sheet shows "Already downloaded" for 720p and the user picks 1080p
- **THEN** the notice disappears

### Requirement: Ask before choices are lost
When the user has picked items or changed a choice in the sheet and then dismisses it before pressing its
button, Ferry SHALL ask whether to leave. Staying SHALL keep everything as it was.

#### Scenario: Stay
- **WHEN** the user picks a second photo, swipes the sheet down and answers "Stay"
- **THEN** the sheet is still open with both photos picked

#### Scenario: Leave
- **WHEN** the user changes the quality, presses back and answers "Leave"
- **THEN** nothing is downloaded and the sharing app is shown again

#### Scenario: After the button
- **WHEN** the user changes the quality, presses "Send" and then closes the sheet
- **THEN** Ferry does not ask, and the send goes on
