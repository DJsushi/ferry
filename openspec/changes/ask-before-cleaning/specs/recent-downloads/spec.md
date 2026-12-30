# Spec Delta

## MODIFIED Requirements

### Requirement: Adjustable period and space
The user SHALL be able to set how long Ferry keeps its private copies after their last use (1 day, 3 days, 1 week, 2 weeks,
1 month or no limit), one week by default, and how much space
they may take (500 MB, 1, 2, 5 or 10 GB, or no limit), 2 GB by default. A lower setting SHALL take effect at once, after a question where it deletes files.

#### Scenario: Space lowered
- **WHEN** private copies take 1.5 GB and the user sets the space to 1 GB
- **THEN** the copies unused for longest are deleted until the rest fit in 1 GB

#### Scenario: Neither limit
- **WHEN** both are set to "No limit" and a video was sent a year ago
- **THEN** it can still be sent again without a download

#### Scenario: One limit
- **WHEN** the period has no limit and the space is 2 GB
- **THEN** copies are deleted only when the space is used up

### Requirement: Entries outlive their files
When the file of an entry is gone, its row SHALL stay in the list, in its place, whether the user deleted the file elsewhere or Ferry deleted its copy because of the period or the
space. The row SHALL be greyed, SHALL say "Cleaned up" if Ferry deleted its copy and else "File missing", and SHALL offer no sending.

#### Scenario: Saved file deleted in the gallery
- **WHEN** the user deleted a saved video in the gallery and opens Ferry
- **THEN** its row is grey, says "File missing" and has a button "Download again" in place of the send button

#### Scenario: Period over
- **WHEN** the period is one week and a sent video was last used eight days ago
- **THEN** Ferry's copy is deleted, and the row is grey, says "Cleaned up" and has the button "Download again"

#### Scenario: Space used up
- **WHEN** a new send goes over the chosen space and Ferry deletes the copies unused for longest
- **THEN** their rows turn grey and say "Cleaned up"

#### Scenario: Grey entry is no file
- **WHEN** the user shares the link of a grey entry again with the same type and quality
- **THEN** the sheet does not call it already downloaded, and Ferry downloads it

### Requirement: Download again
Outside the page of a group, "Download again" and a tap on the grey row of a single file SHALL share the entry's link with Ferry once more, with the same action. For an item of a playlist this SHALL be the item's own link, for an item of a
post the post's link. Once the item is downloaded with that action, its grey row SHALL be gone.

#### Scenario: Single video
- **WHEN** the user presses "Download again" on a video that was sent
- **THEN** the sheet of "Ferry Send" opens for its link

#### Scenario: Other quality
- **WHEN** a video was saved in 720p, its file is gone, and the user downloads it again in 1080p
- **THEN** the list has one row for it, with the new file

#### Scenario: Song of a playlist
- **WHEN** the user presses "Download again" on one song of a Spotify playlist in the list "Files"
- **THEN** the sheet opens for this song and not for the playlist

#### Scenario: Private post
- **WHEN** the link needs the user's account
- **THEN** the warning comes first, as for any share

#### Scenario: No longer available
- **WHEN** the post was removed meanwhile
- **THEN** Ferry says so, and the row stays grey

#### Scenario: Entry from an older version
- **WHEN** the file of an entry without a stored link is gone
- **THEN** its row is grey without a button, and a tap says that Ferry did not store the link yet

#### Scenario: Group from an older version
- **WHEN** the files of a group without stored links are gone
- **THEN** its row is grey without a button, a tap opens its page, and a tap on a file there says that Ferry did not store the link yet

### Requirement: Groups with deleted files
A group with some files left SHALL look and send like others, with the files it still has, and SHALL say how many were cleaned up. Where files were deleted elsewhere, it SHALL say "missing" with the number of all that are gone. Its page SHALL show the deleted ones in grey in their old
places. A group with no file left SHALL be grey. A tap on it SHALL open its page like that of any group, and "Download again" SHALL open the sheet for the link of the whole share.

#### Scenario: Two of nine deleted
- **WHEN** two of nine photos of a post were deleted in the gallery
- **THEN** the row says "2 missing", and its send button sends the other seven

#### Scenario: All deleted
- **WHEN** all songs of a playlist that were sent together are gone
- **THEN** the group is one grey row, and "Download again" opens the sheet with the playlist

#### Scenario: Tap on a group without files
- **WHEN** the user taps this row beside its button
- **THEN** the page of the group opens, with all songs in grey and the button to download them all again

#### Scenario: Some cleaned up
- **WHEN** Ferry deleted its copies of three of nine sent photos to save space
- **THEN** the row says "3 cleaned up", and each of the three has "Download again" on the page

#### Scenario: Cleaned up and deleted
- **WHEN** a share has two files that Ferry cleaned up and one that the user deleted in the gallery
- **THEN** its row says "3 missing", and on its page each file says what happened to it

### Requirement: Details at a glance
The second line of a row SHALL show type, quality and format, and then "Saved" if it was saved, both with an icon and with the same dot between all parts. What was only sent SHALL have no mark. Where files are gone, "Cleaned up" or "File missing" SHALL stand there instead. A photo SHALL have "Photo" in place of quality and format. What does not fit SHALL be cut off at the end with "…".
A screen reader SHALL read the type, and "Sent" too.

#### Scenario: Video
- **WHEN** a video was saved in 1080p as MP4
- **THEN** its second line shows the icon for videos with "1080p · MP4", and the one for saving with "Saved"

#### Scenario: Song
- **WHEN** a song was sent with 320k as MP3
- **THEN** its second line shows the icon for music with "320k · MP3" and nothing else, and a screen reader also says "Audio" and "Sent"

#### Scenario: Deleted
- **WHEN** a saved video was deleted in the gallery
- **THEN** its second line shows "1080p · MP4" and then the icon of a bin with "File missing"

#### Scenario: Cleaned up
- **WHEN** Ferry deleted its copy of a sent video
- **THEN** its second line shows "1080p · MP4" and then the icon of a brush with "Cleaned up"

#### Scenario: Some files deleted
- **WHEN** two of nine saved videos are gone
- **THEN** their row ends with the icon of a bin and "2 missing", but not "Saved"

#### Scenario: Different files in one share
- **WHEN** a share has a video and two photos, all sent
- **THEN** its row shows the icons for videos and for photos without quality or format

#### Scenario: Sent and saved
- **WHEN** two of five files of a share were saved and the others sent
- **THEN** its row ends with the icon for saving and "2 saved"

#### Scenario: Failed items
- **WHEN** one of 49 songs failed
- **THEN** the second line starts with "1 failed", and the details follow

## ADDED Requirements

### Requirement: Download all missing files again
From two files on that are gone and have a link, the page of a group SHALL offer to download them all again. Like a retry, this SHALL use the type, quality and format each had, without opening the sheet, and SHALL touch no other file. Each file SHALL
return to its old place in the group. The share menu SHALL NOT open by itself.

#### Scenario: Three of nine
- **WHEN** Ferry cleaned up three of nine sent photos, and the user presses the button on the group's page
- **THEN** only these three are downloaded, and the group has all nine again in their old order

#### Scenario: One is offline
- **WHEN** one of the three was removed from the site
- **THEN** two are back, and the third is a failed row with its reason

#### Scenario: One missing
- **WHEN** only one file of a group is gone
- **THEN** its own row has "Download again", and there is no button for all

### Requirement: Download one missing file on the page of a group
On the page of a group, also in its search, "Download again" and a tap on a grey row SHALL download exactly this file again, by the rules of "Download all missing files again" and without the sheet.

#### Scenario: One file on the page of a group
- **WHEN** one of nine photos of a post is gone, and the user presses "Download again" on it on the group's page
- **THEN** no sheet opens, only this photo is downloaded, and it is back in its old place

#### Scenario: Private post
- **WHEN** the post of this file needs the user's account
- **THEN** only the usual warning comes first, and after "Try" this file is downloaded

### Requirement: Question before a lower limit deletes files
When a new period or space would delete sent files at once, Ferry SHALL ask first, with the number of files and their size, and say that they can be downloaded again only as long as their posts are online. Only after a yes SHALL the setting change and the files go. Else
both SHALL stay as they were. When nothing would be deleted, Ferry SHALL NOT ask.

#### Scenario: Shorter period
- **WHEN** 12 sent files with 340 MB were not used for two days and the user changes the period from one week to one day
- **THEN** Ferry asks "Delete 12 sent files?" and names the 340 MB, and "Delete" deletes them

#### Scenario: Cancelled
- **WHEN** the user presses "Cancel", goes back or taps beside the question
- **THEN** the period is still one week, and all files are there

#### Scenario: Less space
- **WHEN** the copies take 1.5 GB and the user sets the space to 1 GB
- **THEN** Ferry asks with the number and the size of those that would go, which are the ones unused for longest

#### Scenario: Nothing to delete
- **WHEN** the user picks a lower limit that all sent files keep to, or a higher one
- **THEN** the setting changes at once without a question

#### Scenario: Turned screen
- **WHEN** the screen is turned while the question shows
- **THEN** the question is still there, and nothing was changed yet
