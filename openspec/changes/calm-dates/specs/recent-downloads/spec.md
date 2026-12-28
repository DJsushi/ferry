# Spec Delta

## MODIFIED Requirements

### Requirement: List of recent downloads
Ferry SHALL list every finished send and save until the user removes it, last used first, with title,
thumbnail, site, type, quality, format and whether it was saved. It SHALL show an empty
state when there are none.

#### Scenario: One send and one save
- **WHEN** the user sent a Reddit video and saved a song this week, and opens the list
- **THEN** both are listed, the later one first

#### Scenario: Long unused
- **WHEN** a song was saved a year ago and its file is still on the phone
- **THEN** it is still listed and a tap plays it

#### Scenario: Update from an older version
- **WHEN** the user installs this version over an older one
- **THEN** all files that were listed before are still listed

### Requirement: Time on each row
Each row SHALL show when it was last used, in the phone's language and its 12 or 24 hour clock: the time below the header of a day, the date without the year below that of a month. It SHALL be one text beside both lines, at half the height of the row like the button, and at the same
place whether the row has a button or not. A
group SHALL show the time of its file used last.

#### Scenario: Today
- **WHEN** a video was sent today at 14:32
- **THEN** its row shows "14:32"

#### Scenario: Yesterday
- **WHEN** a video was sent yesterday at 18:05
- **THEN** its row below "Yesterday" shows "18:05" and no date

#### Scenario: Older
- **WHEN** a video was sent on 14 November at 18:05
- **THEN** its row below "November 2026" shows "14 Nov" and no time

#### Scenario: 12 hours
- **WHEN** the phone uses the 12 hour clock and is set to American English
- **THEN** the row shows "2:32 PM"

#### Scenario: Deleted without a link
- **WHEN** a file with a "Send" button and a deleted one without any button were both used on 14 November
- **THEN** "14 Nov" ends at the same distance from the edge in both rows

### Requirement: Grouped by share
Ferry SHALL show the recent downloads either grouped, with one row for all files of one share, or as
single files. A switch at the top SHALL name both, mark the current one and change between them. Ferry SHALL start grouped and keep the
last mode used. A share with one file and nothing failed, also one
left with one after a removal, SHALL look the same in both modes. A row for several files SHALL differ from
a single file's at a glance: stacked pictures with the number of files on them.

#### Scenario: Post with nine items
- **WHEN** nine items of an Instagram post were sent together and the list is grouped
- **THEN** one row shows the post's title, the type of its items, and two stacked pictures with a 9 and Instagram's logo on them

#### Scenario: One file and one failed item
- **WHEN** one of two picked videos arrived
- **THEN** a tap on their row opens the share's page, with both

#### Scenario: Which mode is on
- **WHEN** the user opens Ferry and the list is grouped
- **THEN** the top shows "Groups" and "Files", with "Groups" marked

#### Scenario: One file left
- **WHEN** the user removes all but one file of a group and goes back to the list
- **THEN** its row is that of a single file, and a tap opens the file

#### Scenario: Mode kept
- **WHEN** the user switches to single files and opens Ferry the next day
- **THEN** the list shows single files

#### Scenario: File sent twice
- **WHEN** a file of an earlier share is sent again with another share
- **THEN** it is listed only with the later share

### Requirement: Entries outlive their files
When the file of an entry is gone, its row SHALL stay in the list, in its place, whether the user deleted the file elsewhere or Ferry deleted its copy because of the period or the
space. The row SHALL be greyed, SHALL say that the file was deleted, and SHALL offer no sending.

#### Scenario: Saved file deleted in the gallery
- **WHEN** the user deleted a saved video in the gallery and opens Ferry
- **THEN** its row is grey, says "Deleted" and has a button "Download again" in place of the send button

#### Scenario: Period over
- **WHEN** the period is one week and a sent video was last used eight days ago
- **THEN** Ferry's copy is deleted and the row is grey

#### Scenario: Space used up
- **WHEN** a new send goes over the chosen space and Ferry deletes the copies unused for longest
- **THEN** their rows turn grey

#### Scenario: Grey entry is no file
- **WHEN** the user shares the link of a grey entry again with the same type and quality
- **THEN** the sheet does not call it already downloaded, and Ferry downloads it

## ADDED Requirements

### Requirement: Site on the picture
A row SHALL show the logo of its site as a full disc in the site's colour, set off by a thin edge, in the lower corner of its picture where the row starts. It SHALL be readable in light and dark, SHALL NOT cover the number of files, and a screen reader SHALL read the site's name. A site
whose logo Ferry does not have SHALL be named at the start of the second line instead.

#### Scenario: Video from TikTok
- **WHEN** a video from TikTok is in the list in the dark theme
- **THEN** its picture carries TikTok's logo in white on a black disc, and its second line does not name the site

#### Scenario: Several files
- **WHEN** a row stands for five files of a Reddit post
- **THEN** Reddit's logo and the 5 stand in the two lower corners, and both can be seen in full

#### Scenario: Site without a logo
- **WHEN** a row's link is from a site Ferry has no logo for
- **THEN** its second line starts with the site's address

### Requirement: Details at a glance
The second line of a row SHALL show type, quality and format, and then "Saved" if it was saved, both with an icon and with the same dot between all parts. What was only sent SHALL have no mark. Where files were deleted, that SHALL stand in place of "Saved". A photo SHALL have "Photo" in place of quality and format. What does not fit SHALL be cut off at the end with "…".
A screen reader SHALL read the type, and "Sent" too.

#### Scenario: Video
- **WHEN** a video was saved in 1080p as MP4
- **THEN** its second line shows the icon for videos with "1080p · MP4", and the one for saving with "Saved"

#### Scenario: Song
- **WHEN** a song was sent with 320k as MP3
- **THEN** its second line shows the icon for music with "320k · MP3" and nothing else, and a screen reader also says "Audio" and "Sent"

#### Scenario: Deleted
- **WHEN** the file of a sent video is gone
- **THEN** its second line shows "1080p · MP4" and then the icon of a bin with "Deleted"

#### Scenario: Some files deleted
- **WHEN** two of nine saved videos are gone
- **THEN** their row ends with the icon of a bin and "2 deleted", but not "Saved"

#### Scenario: Different files in one share
- **WHEN** a share has a video and two photos, all sent
- **THEN** its row shows the icons for videos and for photos without quality or format

#### Scenario: Sent and saved
- **WHEN** two of five files of a share were saved and the others sent
- **THEN** its row ends with the icon for saving and "2 saved"

#### Scenario: Failed items
- **WHEN** one of 49 songs failed
- **THEN** the second line starts with "1 failed", and the details follow
