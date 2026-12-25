# media-delivery Specification

## Purpose

What Ferry does with a finished file: keep it in the device's shared media (Save), or hand it to
another app and clean up after itself (Send).

## Requirements

### Requirement: Save runs in the background
With the save action, once the user confirms (or a site default applies), Ferry SHALL close its
sheet and continue the download in the background, showing progress in a notification.

#### Scenario: Download confirmed
- **WHEN** the user presses "Download"
- **THEN** the sheet closes, the user is back in the sharing app, and a notification shows progress

### Requirement: Saved files in shared media
Saved audio SHALL appear in the device's music library and saved video in its video library,
each in a "Ferry" folder, visible to other apps such as music players and galleries.

#### Scenario: Audio saved
- **WHEN** an audio download finishes with the save action
- **THEN** the file is in `Music/Ferry` and shows up in music players

#### Scenario: Video saved
- **WHEN** a video download finishes with the save action
- **THEN** the file is in `Movies/Ferry` and shows up in the gallery

### Requirement: Save finished notice
When a saved download finishes, Ferry SHALL say so in a notification that opens the file when
tapped. When it fails, the notification SHALL give the reason.

#### Scenario: Tap on finished notice
- **WHEN** the user taps the "Saved" notification
- **THEN** the file opens in an app that can play it

### Requirement: Send waits in the sheet
With the send action, Ferry SHALL keep a sheet open showing progress and a cancel option until
the file is ready, because the user is waiting to pick a recipient.

#### Scenario: Send with a site default
- **WHEN** the user shares to "Ferry Send" and the site has a send default
- **THEN** a progress-only sheet opens, with no choices, until the file is ready

### Requirement: Leaving during a send
When the user switches away from Ferry while a send is downloading, Ferry SHALL finish it in the
background and then show a pop-up notification that opens the Android share menu with the file when
tapped. When the send fails, the notification SHALL give the reason. While the sheet is on screen,
no such notification is shown.

#### Scenario: User opens another app
- **WHEN** the user opens another app during a send and the file becomes ready
- **THEN** a "Ready to send" notification pops up, and tapping it opens the Android share menu with the file

#### Scenario: User leaves while a send with a site default still reads the link
- **WHEN** a site default skips the choices and the user opens another app before the link has been read
- **THEN** the send goes on and ends in the same notification

#### Scenario: User cancels
- **WHEN** the user presses "Cancel", swipes the sheet away or presses back
- **THEN** the send stops and no notification follows

### Requirement: Send hands the file on
When the file is ready, Ferry SHALL open the Android share menu with the file, with its real
media type, so the user can pick an app or chat. The file SHALL NOT be added to the device's
shared media.

#### Scenario: Instagram video to Telegram
- **WHEN** an Instagram video sent through "Ferry Send" is ready
- **THEN** the Android share menu opens with the video, the user picks a Telegram chat, and the video is not in the gallery

### Requirement: Sent files cleaned up
Ferry SHALL NOT keep sent files indefinitely. Sent files older than 24 hours SHALL be deleted
the next time Ferry runs.

#### Scenario: Next day
- **WHEN** Ferry runs more than 24 hours after a file was sent
- **THEN** that file is no longer in Ferry's storage
