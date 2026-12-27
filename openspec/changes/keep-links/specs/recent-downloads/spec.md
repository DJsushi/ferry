# Spec Delta

## ADDED Requirements

### Requirement: Entries outlive their files
When the file of an entry is gone, its row SHALL stay in the list, in its place, whether the user deleted the file elsewhere or Ferry deleted its copy because of the period or the
space. The row SHALL be greyed, SHALL say that the file was deleted, and SHALL offer no sending.

#### Scenario: Saved file deleted in the gallery
- **WHEN** the user deleted a saved video in the gallery and opens Ferry
- **THEN** its row is grey, says "File deleted" and has a button "Download again" in place of the send button

#### Scenario: Period over
- **WHEN** the period is one week and a sent video was last used eight days ago
- **THEN** Ferry's copy is deleted and the row is grey

#### Scenario: Space used up
- **WHEN** a new send goes over the chosen space and Ferry deletes the copies unused for longest
- **THEN** their rows turn grey

#### Scenario: Grey entry is no file
- **WHEN** the user shares the link of a grey entry again with the same type and quality
- **THEN** the sheet does not call it already downloaded, and Ferry downloads it

### Requirement: Download again
"Download again" and a tap on a grey row SHALL share the entry's link with Ferry once more, with the same action. For an item of a playlist this SHALL be the item's own link, for an item of a
post the post's link. Once the item is downloaded with that action, its grey row SHALL be gone.

#### Scenario: Single video
- **WHEN** the user presses "Download again" on a video that was sent
- **THEN** the sheet of "Ferry Send" opens for its link

#### Scenario: Other quality
- **WHEN** a video was saved in 720p, its file is gone, and the user downloads it again in 1080p
- **THEN** the list has one row for it, with the new file

#### Scenario: Song of a playlist
- **WHEN** the user presses "Download again" on one song of a Spotify playlist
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

### Requirement: Groups with deleted files
A group with some files left SHALL look and send like others, with the files it still has, and SHALL say how many were deleted. Its page SHALL show the deleted ones in grey in their old
places. A group with no file left SHALL be grey, and "Download again" SHALL open the sheet for the link of the whole share.

#### Scenario: Two of nine deleted
- **WHEN** two of nine photos of a post were deleted in the gallery
- **THEN** the row says "2 deleted", and its send button sends the other seven

#### Scenario: All deleted
- **WHEN** all songs of a playlist that were sent together are gone
- **THEN** the group is one grey row, and "Download again" opens the sheet with the playlist

### Requirement: Deleted entries in a selection
Grey rows SHALL be selectable like others, and removing them SHALL be undoable. The send button SHALL count and send only files, and SHALL NOT be there when only grey rows are selected.

#### Scenario: Mixed selection
- **WHEN** the user selects three files and two grey rows
- **THEN** the button says "Send 3"

#### Scenario: Remove a grey row
- **WHEN** the user removes a grey row and then presses "Undo"
- **THEN** the row is back and "Download again" works

### Requirement: Space shown
The settings SHALL show how much space Ferry's copies of sent files take and how much is free on the phone. Saved files SHALL NOT count, as they belong to the user's gallery.

#### Scenario: Space with a limit
- **WHEN** the copies take 1.2 GB, the space is set to 2 GB and the phone has 14 GB left
- **THEN** the settings show all three numbers

#### Scenario: Space set lower
- **WHEN** the user sets a lower space and Ferry deletes copies
- **THEN** the number shown falls without leaving the settings

## MODIFIED Requirements

### Requirement: List of recent downloads
Ferry SHALL list every finished send and save until the user removes it, last used first, with title,
thumbnail, site, type, quality, format and whether it was sent or saved. It SHALL show an empty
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

### Requirement: Saved files are only referenced
For a saved item, Ferry SHALL remember where the file is and SHALL NOT keep a copy. Neither the
period nor the space SHALL ever delete a saved file.

#### Scenario: Saved item older than the period
- **WHEN** a saved item was not used for longer than the chosen period
- **THEN** its file is still in the music or video library, and its row looks as before

#### Scenario: Saved file deleted elsewhere
- **WHEN** the user deleted a saved file in the gallery
- **THEN** its row turns grey

### Requirement: Known links open at once
When a shared link was read within the chosen period and the last month, the sheet SHALL show its item and choices without
reading it first. Ferry SHALL read it again in the background and update what changed, keeping
the user's choice. Links that differ only in tracking parameters, and Reddit share links to one
post, SHALL count as the same. A link that was read with the user's account SHALL show the warning
first, unless it is turned off, and SHALL NOT be read again in the background.

#### Scenario: Same link again
- **WHEN** the user shares a link that was shared yesterday
- **THEN** the sheet shows the item and an enabled button at once

#### Scenario: No limit
- **WHEN** the period is "No limit" and the user shares a link that was shared yesterday
- **THEN** the sheet shows the item at once, also after a restart of Ferry

#### Scenario: New quality since
- **WHEN** a known video has gained 1080p since it was last read
- **THEN** the sheet offers 1080p once the link was read again

#### Scenario: Reading again fails
- **WHEN** the link cannot be read again, for example without a network connection
- **THEN** the sheet stays open and an already downloaded file can still be sent

#### Scenario: Read with the account before
- **WHEN** the user shares a private post again that was read with the account yesterday, and chooses "Try"
- **THEN** the sheet shows the post at once, without opening its page again

#### Scenario: X post shared twice
- **WHEN** the user shares the same X post twice from X's app, which adds other parameters each time
- **THEN** both shares count as the same link

### Requirement: Remove an entry
The user SHALL be able to remove selected entries. Removing a sent item SHALL delete Ferry's private copy;
removing a saved item SHALL leave the saved file on the device. Ferry SHALL forget the entry's link too. The next share of that item SHALL
download it afresh. Ferry SHALL offer to undo a removal for a few seconds, and delete private copies
only after that.

#### Scenario: Broken file
- **WHEN** the user removes a sent item and shares its link again with the same settings
- **THEN** Ferry downloads it again

#### Scenario: Nothing left
- **WHEN** the user removes an entry and lets the time to undo pass
- **THEN** no grey row is left of it, and Ferry has no trace of its link in the list

#### Scenario: Undo
- **WHEN** the user removes two entries and presses "Undo"
- **THEN** both are back in their place and can be sent without a download

#### Scenario: Ferry closed before the time is over
- **WHEN** the user removes an entry and leaves Ferry at once
- **THEN** the entry does not come back

### Requirement: Adjustable period and space
The user SHALL be able to set how long Ferry keeps its private copies after their last use (1 day, 3 days, 1 week, 2 weeks,
1 month or no limit), one week by default, and how much space
they may take (500 MB, 1, 2, 5 or 10 GB, or no limit), 2 GB by default. A lower setting SHALL take effect at once.

#### Scenario: Space lowered
- **WHEN** private copies take 1.5 GB and the user sets the space to 1 GB
- **THEN** the copies unused for longest are deleted until the rest fit in 1 GB

#### Scenario: Neither limit
- **WHEN** both are set to "No limit" and a video was sent a year ago
- **THEN** it can still be sent again without a download

#### Scenario: One limit
- **WHEN** the period has no limit and the space is 2 GB
- **THEN** copies are deleted only when the space is used up
