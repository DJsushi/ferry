# recent-downloads Specification

## Purpose

Lets the user find and send again what Ferry downloaded recently, without waiting for the download
a second time, while keeping the space this takes within limits the user sets.

## Requirements

### Requirement: List of recent downloads
Ferry SHALL list every finished send and save used within the chosen period, last used first, with title,
thumbnail, site, type, quality, format and whether it was sent or saved. It SHALL show an empty
state when there are none.

#### Scenario: One send and one save
- **WHEN** the user sent a Reddit video and saved a song this week, and opens the list
- **THEN** both are listed, the later one first

### Requirement: Send again
The user SHALL be able to send a listed item again, which opens the Android share menu with the file
at once, without a download.

#### Scenario: Same video to a second chat
- **WHEN** the user picks "Send" on a video sent yesterday
- **THEN** the Android share menu opens with that file and nothing is downloaded

### Requirement: Saved files are only referenced
For a saved item, Ferry SHALL remember where the file is and SHALL NOT keep a copy. When the entry
leaves the list by age, the saved file SHALL stay on the device.

#### Scenario: Saved item older than the period
- **WHEN** a saved item was not used for longer than the chosen period
- **THEN** it leaves the list and its file is still in the music or video library

#### Scenario: Saved file deleted elsewhere
- **WHEN** the user deleted a saved file in the gallery
- **THEN** its entry is no longer offered in the list

### Requirement: Reuse when the settings match
When a shared link leads to an item already in the list with the same type, quality and format, and
its file still exists, Ferry SHALL use that file instead of downloading, for Save and Send alike.
Links that differ only in form but lead to the same item SHALL count as the same item.

#### Scenario: Same video and settings
- **WHEN** a video sent in 720p MP4 is shared to "Ferry Send" again with 720p MP4 chosen
- **THEN** the share menu opens without a download

#### Scenario: Better quality wanted
- **WHEN** the same video is shared again and 1080p is chosen
- **THEN** Ferry downloads it in 1080p

#### Scenario: Saved after sending
- **WHEN** a sent video is shared to "Ferry Save" with the same settings
- **THEN** the file appears in the video library without a download

#### Scenario: Different link form
- **WHEN** a video sent from a `youtu.be` link is shared as a `youtube.com/watch` link with the same settings
- **THEN** the existing file is used

### Requirement: Same song under another Spotify link
When a song from a Spotify link leads to the same YouTube Music song as an earlier download, and title, artists, album and track number are the same too, Ferry SHALL treat
both as the same item, even if Spotify lists them as different songs. "Reuse when the settings match" then applies. A song that differs in one of these SHALL be downloaded.

#### Scenario: Album in two editions
- **WHEN** a song was saved from an artist's page, and then the album is saved with the same settings from a link to its other edition on Spotify
- **THEN** that song is not downloaded again, and the music library holds it once

#### Scenario: Shared once more
- **WHEN** that album is shared again from the same link after this
- **THEN** the song shows as already downloaded, like the others

#### Scenario: Song on another album
- **WHEN** a saved song is also on a "best of" album, and that album is saved with the same settings
- **THEN** Ferry downloads the song again, with the tags of the "best of" album

#### Scenario: Other format wanted
- **WHEN** a song was saved as MP3 and its other edition is saved as "Original"
- **THEN** Ferry downloads it

#### Scenario: File deleted
- **WHEN** the file of the earlier download no longer exists
- **THEN** Ferry downloads the song

#### Scenario: Both editions in one share
- **WHEN** a playlist holds both editions of a song and the user picks both
- **THEN** the song is saved or sent once, and Ferry does not report it as missing

#### Scenario: Downloaded before the update
- **WHEN** a song was saved by a version of Ferry that did not note this, and its other edition is saved
- **THEN** Ferry downloads it, and the list still shows the earlier download

### Requirement: Known links open at once
When a shared link was read within the chosen period, the sheet SHALL show its item and choices without
reading the link first. Ferry SHALL read it again in the background and update what changed, keeping
the user's choice. Links that differ only in tracking parameters, and Reddit share links to the same
post, SHALL count as the same link. A link that was read with the user's account SHALL show the warning
first, unless it is turned off, and SHALL NOT be read again in the background.

#### Scenario: Same link again
- **WHEN** the user shares a link that was shared yesterday
- **THEN** the sheet shows the item and an enabled button at once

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
removing a saved item SHALL leave the saved file on the device. The next share of that item SHALL
download it afresh. Ferry SHALL offer to undo a removal for a few seconds, and delete private copies
only after that.

#### Scenario: Broken file
- **WHEN** the user removes a sent item and shares its link again with the same settings
- **THEN** Ferry downloads it again

#### Scenario: Undo
- **WHEN** the user removes two entries and presses "Undo"
- **THEN** both are back in their place and can be sent without a download

#### Scenario: Ferry closed before the time is over
- **WHEN** the user removes an entry and leaves Ferry at once
- **THEN** the entry does not come back

### Requirement: Adjustable period and space
The user SHALL be able to set how long unused items stay listed (1 day, 3 days, 1 week, 2 weeks or
1 month), one week by default, and how much space
private copies may take (500 MB, 1, 2, 5 or 10 GB), 2 GB by default. A lower setting SHALL take effect at once.

#### Scenario: Space lowered
- **WHEN** private copies take 1.5 GB and the user sets the space to 1 GB
- **THEN** the copies unused for longest are deleted until the rest fit in 1 GB

### Requirement: Grouped by share
Ferry SHALL show the recent downloads either grouped, with one row for all files of one share, or as
single files. A switch at the top SHALL name both, mark the current one and change between them. Ferry SHALL start grouped and keep the
last mode used. A share with one file, also one
left with one after a removal, SHALL look the same in both modes. A row for several files SHALL differ from
a single file's at a glance: stacked pictures with the number of files on them.

#### Scenario: Post with nine items
- **WHEN** nine items of an Instagram post were sent together and the list is grouped
- **THEN** one row shows the post's title, "9 items", and two stacked pictures with a 9 on them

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

### Requirement: Name of an Instagram post
Where Ferry names an Instagram post, it SHALL use the account and the first line of the caption, without a leading credit of
the pictures. Without a caption it SHALL say whose post it is.

#### Scenario: Post with a caption
- **WHEN** several items of a post by natgeo with the caption "Videos by @michaelgeorge | Monkeys & humans, humans & monkeys." are sent
- **THEN** the group is called "natgeo - Monkeys & humans, humans & monkeys."

#### Scenario: No caption
- **WHEN** the post has no caption
- **THEN** the group is called "Post by natgeo"

### Requirement: Send a group again
A group's row SHALL have a send button that opens the Android share menu once with all of its files, in
the post's order, without a download.

#### Scenario: Whole post to a second chat
- **WHEN** the user presses send on a group of nine files
- **THEN** the share menu opens with all nine and nothing is downloaded

### Requirement: Page of a group
Tapping a group SHALL open a page with its title and its files. Going back SHALL lead to the list where
the user left it.

#### Scenario: Open and go back
- **WHEN** the user taps a group and then goes back
- **THEN** the page shows only that group's files, and the list is where it was

#### Scenario: Last file removed
- **WHEN** the user removes all files on a group's page
- **THEN** the page closes

### Requirement: Select several files
In both lists and on a group's page, a long press SHALL select a row and start selecting. Taps and long presses
SHALL then add or remove rows. A selected group SHALL stand for all of its files. While files are selected,
Ferry SHALL show how many, a send button with that count at the bottom right, and a remove button to its left.

#### Scenario: Two files from different sites
- **WHEN** the user long presses a Reddit video, taps an Instagram photo and presses "Send 2"
- **THEN** the share menu opens once with both files

#### Scenario: Nothing left selected
- **WHEN** the user takes the last file out of the selection, or goes back
- **THEN** selecting ends and a tap opens a file again

#### Scenario: One file is gone
- **WHEN** one of three selected files was deleted elsewhere and the user presses send
- **THEN** the share menu opens with the other two, and Ferry says that one no longer exists

#### Scenario: Group removed
- **WHEN** the user long presses a group of nine files, presses remove and then "Undo"
- **THEN** the group leaves the list as a whole and comes back with all nine files

#### Scenario: Group and single file sent
- **WHEN** the user selects a group of nine files and a single file in the grouped list and presses "Send 10"
- **THEN** the share menu opens once with all ten files

#### Scenario: Tap on a group while selecting
- **WHEN** a row is selected and the user taps a group
- **THEN** the group is selected and its page does not open

#### Scenario: Long press on a selected row
- **WHEN** the user long presses a row that is already selected
- **THEN** it is taken out of the selection

### Requirement: Select by dragging
When the finger stays down after the long press and moves, Ferry SHALL select every row from the one
first pressed to the one at the finger, or deselect them if the row first pressed was selected. Rows the
finger moves back from SHALL return to how they were before the drag. Lifting the finger SHALL keep the selection.

#### Scenario: Drag down
- **WHEN** the user long presses the third row, moves to the fifth and lifts the finger
- **THEN** rows three to five are selected, and a tap on another row adds it

#### Scenario: Drag back
- **WHEN** the user drags from the third row to the fifth and back to the fourth
- **THEN** only rows three and four are selected

#### Scenario: Past the start
- **WHEN** the user drags from the third row to the fifth and then up to the second
- **THEN** only rows two and three are selected

#### Scenario: Selected before
- **WHEN** row five is selected, and the user drags from the third row to the sixth and back to the third
- **THEN** rows three and five are selected

#### Scenario: Drag from a selected row
- **WHEN** rows one to five are selected, and the user drags from the second row to the fifth and back to the third
- **THEN** rows one, four and five are selected

#### Scenario: Download finishes during the drag
- **WHEN** a new row appears at the top of the list while the user drags
- **THEN** the drag still starts at the row first pressed

### Requirement: Scrolling while dragging
While the finger is near the top or bottom edge of the list during such a drag, the list SHALL scroll that
way, and the rows that come to the finger SHALL be selected. It SHALL scroll only towards an edge that the
finger has moved towards from where it came down. The bottom edge SHALL lie above the buttons for the selection.

#### Scenario: More rows than fit
- **WHEN** the user drags from a row to just above the buttons and holds the finger still there
- **THEN** the list scrolls on and selects the rows that come up, until its end

#### Scenario: Drag away from the edge
- **WHEN** the user long presses a row just above the buttons and moves up to the row before it
- **THEN** the list does not scroll, and only these two rows are selected

### Requirement: Count of a selection with groups
While a group is selected, the top bar SHALL show both the number of selected rows and the number of files
they hold. The send button SHALL show the number of files.

#### Scenario: Group and single file
- **WHEN** a group of nine files and a single file are selected
- **THEN** the top bar shows "2 selected · 10 files" and the button "Send 10"

#### Scenario: Single files only
- **WHEN** two single files are selected
- **THEN** the top bar shows "2 selected" and the button "Send 2"

### Requirement: Compact rows
A row SHALL take two lines of text at most, whatever the length of a title, so that at least nine rows
fit on a screen 800 dp high.

#### Scenario: Long title
- **WHEN** a file has a title of 120 characters
- **THEN** its row is as high as the others and the title ends in "…"

### Requirement: Empty list
While nothing was downloaded lately, the list SHALL say so and show the three steps of the help screen.

#### Scenario: First start
- **WHEN** the user opens Ferry for the first time
- **THEN** the list says how to share a link to Ferry
