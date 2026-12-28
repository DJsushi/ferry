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
tapped, with the type, quality, format and size of the file and the folder it is in. When it fails, the
notification SHALL give the reason.

#### Scenario: Tap on finished notice
- **WHEN** the user taps the "Saved" notification
- **THEN** the file opens in an app that can play it

#### Scenario: Details of a saved video
- **WHEN** a video was saved in 720p MP4
- **THEN** the notification shows its picture and title, "720p", "MP4", its size and "Movies/Ferry"

### Requirement: Send waits in the sheet
With the send action, Ferry SHALL keep a sheet open showing progress and a cancel option until
the file is ready, because the user is waiting to pick a recipient.

#### Scenario: Send with a site default
- **WHEN** the user shares to "Ferry Send" and the site has a send default
- **THEN** a progress-only sheet opens, with no choices, until the file is ready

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

### Requirement: Send hands the file on
When the file is ready, Ferry SHALL open the Android share menu with the file, with its real
media type, so the user can pick an app or chat. The file SHALL NOT be added to the device's
shared media.

#### Scenario: Instagram video to Telegram
- **WHEN** an Instagram video sent through "Ferry Send" is ready
- **THEN** the Android share menu opens with the video, the user picks a Telegram chat, and the video is not in the gallery

### Requirement: Sent files cleaned up
Sent files not sent for longer than the chosen period
SHALL be deleted the next time Ferry runs. When sent files take more than the chosen space, the ones
unused for longest SHALL be deleted first, but never those sent last together. A period or space without a limit SHALL delete nothing.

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

#### Scenario: No limit
- **WHEN** neither the period nor the space has a limit
- **THEN** Ferry keeps all sent files until the user removes them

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

### Requirement: No promise of a pop-up that will not come
When the user closes the sheet during a send while Do Not Disturb or another mode would hold Ferry's notification
back, the message SHALL say to look at the notifications instead of promising one.

#### Scenario: Do Not Disturb on
- **WHEN** the user closes the sheet during a send, Do Not Disturb is on and Ferry may not override it
- **THEN** the message says that Do Not Disturb is on and to check the notifications in a bit

#### Scenario: Ferry allowed
- **WHEN** Do Not Disturb is on and Ferry may override it
- **THEN** the usual message says that a notification will follow

### Requirement: Several items saved one by one
When several items were picked for a save, Ferry SHALL put each into the device's shared media and into its own
list as soon as that item is fetched, without waiting for the others. The list SHALL show them in the order of
the post, as one share.

#### Scenario: Third of ten
- **WHEN** ten videos of a playlist are being saved and the third is being fetched
- **THEN** the first two are in the gallery and in Ferry's list

#### Scenario: Order in the list
- **WHEN** three items of a post were saved
- **THEN** Ferry's list shows them as one group, and as single files with the first item on top

#### Scenario: Send of several items
- **WHEN** several items were picked for a send and the first is fetched
- **THEN** nothing is handed on before the last one is ready

### Requirement: Interrupted save goes on
When Android stops a save of several items and runs it again, Ferry SHALL fetch only the items that are not saved
yet, and SHALL NOT save any item twice.

#### Scenario: Ferry killed halfway
- **WHEN** Android kills Ferry after four of ten videos were saved and later runs the save again
- **THEN** the other six are fetched, and the gallery has each of the ten once

#### Scenario: Shared again after a cancel
- **WHEN** the user cancels a save after four of ten videos and shares the link again with the same picks and settings
- **THEN** only the other six are fetched

### Requirement: Notice after a cancelled save
When a save of several items is cancelled after some were saved, Ferry SHALL say in a notification how many of the
picked items were saved, with what they are and their total size. Tapping it SHALL open the page of that share. When none was
saved, no notification SHALL follow.

#### Scenario: Cancelled after four of ten
- **WHEN** the user presses "Cancel" while the fifth of ten videos is being fetched
- **THEN** the progress notification goes, and another says that 4 of 10 were saved, "4 videos" and their size

#### Scenario: Cancelled during the first
- **WHEN** the user presses "Cancel" while the first of ten videos is being fetched
- **THEN** the progress notification goes and no other follows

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

### Requirement: Failure notice leads to what failed
A tap on the notification of a failed download, or of one with failed items, SHALL open the page of that share. When the share had only one item, the list SHALL open. Where the notification offers to sign
in or to send the files that are ready, the tap SHALL do that as before.

#### Scenario: Single video failed
- **WHEN** the user taps the notification of a video that could not be saved
- **THEN** Ferry opens with the list of downloads, where the video has a "Retry" button

#### Scenario: Some of fifty failed
- **WHEN** 48 of 50 songs were saved and the user taps the notification
- **THEN** the page of this playlist opens, with the two failed songs at the top

#### Scenario: One of two saved
- **WHEN** one of two videos was saved and the user taps the notification
- **THEN** the page of this share opens, with the failed video and the saved one

#### Scenario: Send with a missing item
- **WHEN** two of three items are ready to send and the user taps the notification
- **THEN** the share menu opens with the two, as before

### Requirement: End of a retry
A retry SHALL show its progress in a notification like any download. While Ferry's list is on screen, its end SHALL show in the list only. Otherwise a notification that does not pop
up SHALL tell it, for a send too, and a tap SHALL lead where the notice of a failure does. The notification of the first try SHALL go when the retry starts.

#### Scenario: List open
- **WHEN** a retry ends while the user looks at the list
- **THEN** the row changes and no notification follows

#### Scenario: Failed send retried in the background
- **WHEN** the user starts the retry of a send and opens another app
- **THEN** a notification says that the file is there, without popping up, and the share menu does not open when it is tapped
