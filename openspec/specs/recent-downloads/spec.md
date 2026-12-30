# recent-downloads Specification

## Purpose

Lets the user find and send again what Ferry downloaded recently, without waiting for the download
a second time, while keeping the space this takes within limits the user sets.

## Requirements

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

### Requirement: Send again
The user SHALL be able to send a listed item again, which opens the Android share menu with the file
at once, without a download.

#### Scenario: Same video to a second chat
- **WHEN** the user picks "Send" on a video sent yesterday
- **THEN** the Android share menu opens with that file and nothing is downloaded

### Requirement: Saved files are only referenced
For a saved item, Ferry SHALL remember where the file is and SHALL NOT keep a copy. Neither the
period nor the space SHALL ever delete a saved file.

#### Scenario: Saved item older than the period
- **WHEN** a saved item was not used for longer than the chosen period
- **THEN** its file is still in the music or video library, and its row looks as before

#### Scenario: Saved file deleted elsewhere
- **WHEN** the user deleted a saved file in the gallery
- **THEN** its row turns grey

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
Tapping a group SHALL open a page with its title, its failed items and its files. The failed items SHALL stand at the top, with "Retry all" above them from two
retryable ones on. Going back SHALL lead to the list where the user left it.

#### Scenario: Open and go back
- **WHEN** the user taps a group and then goes back
- **THEN** the page shows only that group's files, and the list is where it was

#### Scenario: Failed items on top
- **WHEN** the seventh and the thirtieth of 50 songs failed and the user opens the group
- **THEN** these two stand above the 48 files, in the playlist's order

#### Scenario: Last file removed
- **WHEN** the user removes all files and failed items on a group's page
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
and three headers fit on a screen 800 dp high.

#### Scenario: Long title
- **WHEN** a file has a title of 120 characters
- **THEN** its row is as high as the others, the title ends in "…", and the time can be read in full

### Requirement: Empty list
While nothing was downloaded yet, the list SHALL say so and show the three steps of the help screen.

#### Scenario: First start
- **WHEN** the user opens Ferry for the first time
- **THEN** the list says how to share a link to Ferry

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

### Requirement: Days and months as headers
Both lists SHALL be divided by headers: "Today", "Yesterday", weekday and date for the five days before that, and month and year for everything older. The day SHALL be that of the last use,
which also orders the list. There SHALL be no header without rows.

#### Scenario: This week and before
- **WHEN** it is Sunday, 27 December 2026, and files were sent today, on Friday, on 14 December and on 28 November
- **THEN** the headers are "Today", "Friday, 25 December", "December 2026" and "November 2026"

#### Scenario: Sent again
- **WHEN** the user sends a file again that was last used in November
- **THEN** it stands under "Today"

#### Scenario: Midnight
- **WHEN** the list is open while the day changes
- **THEN** what stood under "Today" stands under "Yesterday" without leaving the list

#### Scenario: Last row removed
- **WHEN** the user removes the only row below a header
- **THEN** the header goes with it

### Requirement: Current header stays
While the user scrolls, the header of the topmost row SHALL stay at the top of the list, and the next one SHALL push it away.

#### Scenario: Within a month
- **WHEN** the user scrolls through 40 rows of November
- **THEN** "November 2026" stays at the top all the time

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

### Requirement: Date on the page of a share
The page of a share SHALL show the full date and time of its last use once, above its files, and the day of the first download if that was another one. It SHALL have no headers.

#### Scenario: Sent twice
- **WHEN** a post was downloaded on 3 November and sent again on 14 November at 16:37
- **THEN** its page shows both dates

### Requirement: Headers are not rows
Headers SHALL NOT be selectable, and selecting by dragging SHALL pass over them. A screen reader SHALL announce them as headings.

#### Scenario: Drag over a header
- **WHEN** the user long presses the last row of today and drags to the first row of yesterday
- **THEN** both rows are selected and the count says 2

### Requirement: Number of files on the picture only
The text of a group's row SHALL NOT repeat the number of files that is on its picture, unless the group has no title. A screen reader SHALL read the number in either case, once.

#### Scenario: Group without a title
- **WHEN** nine items were sent together and their site gave no title for them all
- **THEN** the row's title is "9 items"

#### Scenario: Screen reader
- **WHEN** a screen reader reads the row of a post with nine items
- **THEN** it says the title and that there are nine

### Requirement: Failed downloads listed
Ferry SHALL list every download that failed after the user started it, or after a site default did, with its title, or the link where no title is known, and the reason.
It SHALL look different from a file at a glance, and not by colour alone. Cancelled downloads and links that could not be read in the sheet SHALL NOT be listed.
An item SHALL be listed as failed at most once for each action. The row SHALL go when the item is downloaded with that action, by a retry or by sharing it again.

#### Scenario: Single video
- **WHEN** the download of a video fails because the site's answer broke off
- **THEN** the list has a row with the video's title, the reason and "Retry"

#### Scenario: Save with a site default
- **WHEN** a site default starts a save whose link cannot be read
- **THEN** the list has a row with the link and the reason

#### Scenario: Cancelled
- **WHEN** the user cancels a download
- **THEN** no failed row appears

#### Scenario: Shared again
- **WHEN** a song failed, and the user shares its link again and the download works
- **THEN** the failed row is gone and the song is listed as a file

#### Scenario: Offer to sign in on screen
- **WHEN** a send needs a login while its sheet is open, and the sheet offers to sign in
- **THEN** no failed row appears

### Requirement: What a failed row offers
A failed row SHALL offer "Retry" when trying again may help, such as after a lost connection or a broken download. It SHALL offer "Sign in" when an account that Ferry
supports is needed or wants attention. Otherwise, such as for a song without a match or a removed video, it SHALL show only the reason. An unknown reason SHALL
count as one where trying again may help.

#### Scenario: No match
- **WHEN** a Spotify song has no match on YouTube Music
- **THEN** its row says so and offers no "Retry"

#### Scenario: Instagram complained
- **WHEN** a download failed because Instagram wants the user's attention
- **THEN** its row offers "Sign in" and no "Retry", and it leads to the sheet's offer for that link

### Requirement: Whole reason on a tap
A tap on a failed row SHALL show the whole reason, as the row may cut it off.

#### Scenario: Long reason
- **WHEN** the reason does not fit into the row and the user taps the row
- **THEN** Ferry shows the whole reason

### Requirement: Retry
"Retry" SHALL download the item again with the same action, type, quality and format, without opening the sheet, and SHALL touch no other item. A retried item SHALL return to its
share, in its old place. When it fails again, the row SHALL stay, with the new reason. The share menu SHALL NOT open by itself.

#### Scenario: One song of fifty
- **WHEN** 49 of 50 songs arrived and the user presses "Retry" on the missing one, which was the seventh
- **THEN** only this song is downloaded, and it stands in the same group as the seventh of 50

#### Scenario: Fails again
- **WHEN** a video failed without a connection, and the retry finds that it was removed
- **THEN** the row says that it isn't available and no longer offers "Retry"

#### Scenario: Failed send
- **WHEN** the user retries a failed send and it works
- **THEN** the row becomes that of a file with a send button, and the share menu does not open by itself

### Requirement: Retry all
From two failed items of a share on that offer "Retry", Ferry SHALL offer "Retry all", which retries these and leaves out the others.

#### Scenario: Retry all
- **WHEN** five songs of a playlist failed, one of them without a match, and the user presses "Retry all"
- **THEN** the four others are tried again

### Requirement: While a retry runs
Rows being retried SHALL show in their place that Ferry is trying, with the progress and a button that cancels this item, and SHALL NOT be selectable. When the user cancels, the row SHALL be back with
the reason from before, and the other items of the retry SHALL go on.

#### Scenario: Pressed twice
- **WHEN** an item is being retried
- **THEN** it cannot be started a second time

#### Scenario: One of four cancelled
- **WHEN** four songs are being retried and the user cancels the second
- **THEN** its row offers "Retry" again with the old reason, and the other three are fetched

#### Scenario: Ferry closed during a retry
- **WHEN** the user leaves Ferry during a retry and comes back
- **THEN** the row still shows that Ferry is trying, or how it ended

### Requirement: One row for the failures of a share
While the list shows single files, several failed items of one share SHALL share one row that says how many are missing and offers "Retry all". A tap on it SHALL open the
share's page.

#### Scenario: Connection lost early
- **WHEN** 96 of 100 songs failed, and the list shows single files
- **THEN** it has four files and one row "96 not downloaded" of that playlist

### Requirement: Failed items in a selection
Failed rows and groups with failed items SHALL be selectable like files, and removing them SHALL be undoable. The send button SHALL count and send only files, and SHALL
NOT be there when only failed items are selected.

#### Scenario: Group with a failed item
- **WHEN** the user selects a group of nine files and one failed item
- **THEN** the button says "Send 9", and the share menu opens with these nine

#### Scenario: Remove a failed row
- **WHEN** the user removes a failed row and then presses "Undo"
- **THEN** the row is back with its reason and its button

### Requirement: Failed rows stay
A failed row SHALL stay until the item is downloaded or the user removes it, whatever the chosen period, and SHALL NOT count towards the space. It SHALL stand in the list by the time of its last
failure, and show that time like other rows.

#### Scenario: Period over
- **WHEN** the period is one week and a download failed eight days ago
- **THEN** its row is still there with its button

#### Scenario: Update from an older version
- **WHEN** the user installs the first version with failed rows over an older one
- **THEN** all entries that were listed before are still listed

### Requirement: Failed instead of deleted
When an item whose file is gone fails to download again with the same action, its failed row SHALL replace the grey one.

#### Scenario: Download again fails
- **WHEN** the user presses "Download again" on a grey row, starts the download, and the connection stays away
- **THEN** the list has one row for the item, with the reason and "Retry"

### Requirement: Groups with failed items
A group with failed items SHALL say how many, before its other details, and beside the number of deleted ones where it has those too. Its send button SHALL send its files. A group with nothing but failed items SHALL offer
"Retry all" in the button's place, where that helps.

#### Scenario: One of fifty failed
- **WHEN** 49 of 50 songs of a playlist arrived and the list is grouped
- **THEN** one row shows the playlist's title, a 49 on its pictures, "1 failed" and a send button

#### Scenario: Failed and deleted
- **WHEN** one of 50 songs failed, and two others were deleted later
- **THEN** the row says "1 failed" and "2 deleted", and its send button sends the other 47

#### Scenario: Nothing arrived
- **WHEN** all three items of a post failed without a connection
- **THEN** its row says "3 failed" and offers "Retry all"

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

### Requirement: Button back to the top
When the user is more than four screens down in a list, on a group's page or in the results of a search, a button with an arrow SHALL show at the bottom right, and a tap on it SHALL lead to the top. Beside "Paste link" it SHALL stand towards the middle. It SHALL NOT show while files are selected. A screen reader SHALL call it "Back to top".

#### Scenario: Far down
- **WHEN** the user is at the rows of last spring and taps the arrow
- **THEN** the newest rows are on the screen, and the arrow is gone

#### Scenario: Not far
- **WHEN** the user has scrolled down by three screens
- **THEN** there is no arrow

#### Scenario: Page of a share
- **WHEN** the user is at the end of the page of a share with 100 songs and taps the arrow
- **THEN** the top of the page shows, and the page stays open

#### Scenario: Selecting
- **WHEN** the user long presses a file far down in the list
- **THEN** the arrow makes room for the selection's buttons, and comes back when selecting ends

#### Scenario: Animations off
- **WHEN** "Animations" is off and the user taps the arrow
- **THEN** the top shows at once

### Requirement: Tap on the open tab
A tap on "Recent" while the list shows SHALL lead to the top of what is on the screen, from any depth. From the settings it SHALL lead to the place where the list was, as before.

#### Scenario: One screen down
- **WHEN** the user has scrolled down by one screen and taps "Recent"
- **THEN** the top of the list shows

#### Scenario: From the settings
- **WHEN** the list is far down, the user opens the settings and taps "Recent"
- **THEN** the list is where it was, and a second tap leads to the top

#### Scenario: Files selected
- **WHEN** two files are selected and the user taps "Recent"
- **THEN** the top shows, and both are still selected

### Requirement: Spring at the top
When a list, a group's page or the results of a search arrive at the top by themselves, after the arrow, a tap on the open tab or a quick scroll, they SHALL go a little too far, by 24 dp at most, and swing back into place, dampened. This SHALL NOT happen under a finger that pulls at the top, nor with "Animations" off.

#### Scenario: Arrow or tab
- **WHEN** the user is far down and taps the arrow or "Recent"
- **THEN** the list goes a little too far at the top and comes back into place

#### Scenario: Quick scroll
- **WHEN** the user flings the list upwards and it runs into the top
- **THEN** it goes a little too far and comes back into place, without Android's own stretch in addition

#### Scenario: Pulling at the top
- **WHEN** the list stands at the top and the user slowly pulls it down
- **THEN** it does not spring, and nothing looks as if it could be refreshed

#### Scenario: Touched on the way
- **WHEN** the user touches the list while it swings back
- **THEN** it can be scrolled at once and ends in its right place

#### Scenario: Animations off, no spring
- **WHEN** "Animations" is off and the list arrives at the top in any way
- **THEN** it stands still there at once

### Requirement: Handle while scrolling
While a list with at least three screens of rows scrolls, a handle SHALL show at its end edge, at the height of the place in the list, with the month and year of the topmost row. It SHALL
disappear two seconds after the list has stopped or the handle was let go. It SHALL NOT cover "Paste link".

#### Scenario: Long list
- **WHEN** the user swipes through a list with 200 rows to the rows of November
- **THEN** the handle is at the edge and says "November 2026", and is gone two seconds after the list has stopped

#### Scenario: Short list
- **WHEN** the list has 12 rows
- **THEN** no handle appears

#### Scenario: Page of a share
- **WHEN** the user scrolls the page of a share with 100 songs
- **THEN** no handle appears

#### Scenario: Results of a search
- **WHEN** a search in the list finds 200 rows and the user scrolls them
- **THEN** the handle appears and leads through the results

#### Scenario: Held again
- **WHEN** the user lets go and grabs the handle again a second later
- **THEN** the list goes on from where it is, at the smallest scale

### Requirement: Scrolling with the handle
While the user holds the handle, the list SHALL move with the finger's way up and down, at one of three scales. Pulling the finger inwards SHALL choose the larger ones, and moving it back the smaller
ones. At the small scale single rows SHALL be reachable; at the large one, the first and the last row SHALL be reachable in one movement. Moving only sideways SHALL NOT scroll. Within one scale, the same height
of the finger SHALL always lead to the same place.

#### Scenario: Exact
- **WHEN** the user grabs the handle and moves the finger down by the height of a row
- **THEN** the list moves by about three rows

#### Scenario: To the end
- **WHEN** the list has 2,000 rows and the user pulls inwards to the large scale and then moves to the bottom
- **THEN** the last row is on the screen

#### Scenario: Large, then exact
- **WHEN** the user goes to last spring at the large scale and moves the finger back to the edge without lifting it
- **THEN** the list stays where it is and then moves in small steps again

#### Scenario: There and back
- **WHEN** the user moves the finger down at the large scale and back up to where it was
- **THEN** the list is where it was

#### Scenario: Between two scales
- **WHEN** a scale has just changed and the finger drifts back sideways by 20 dp while it scrolls
- **THEN** the scale does not switch back and forth

#### Scenario: Selecting
- **WHEN** rows are selected and the user scrolls with the handle
- **THEN** they stay selected and no others are

#### Scenario: Download finishes meanwhile
- **WHEN** the user holds the handle still in last spring and a download adds a row at the top
- **THEN** the rows on the screen stay where they are, and the labels are true for the longer list

#### Scenario: Running downloads
- **WHEN** a share is being downloaded and the user scrolls to the very top with the handle
- **THEN** its row is on the screen, and the plate says the month of the first row with a date

### Requirement: Plate beside the finger
While the handle is held, a plate SHALL tell the month and year of the topmost row, in the same form at every scale. It SHALL show the scale with one, two or three arrows and with a place of its own for each, further inwards for a larger
one, into which it snaps. Between these places it SHALL give way to the finger only a little, and beyond the last one it SHALL stop. The finger SHALL NOT cover it until it is pulled in further than the large scale needs.

#### Scenario: At the edge
- **WHEN** the user holds the handle at the edge
- **THEN** the plate stands beside the finger, further in, at the same height, with one arrow up and one down

#### Scenario: Next scale
- **WHEN** the user pulls inwards slowly until the scale changes
- **THEN** the plate first gives way a little, then snaps to its next place and has two arrows up and two down

#### Scenario: Pulled to the other side
- **WHEN** the user pulls the finger to the opposite edge
- **THEN** the plate stays near the place of the large scale

#### Scenario: Within a month
- **WHEN** the user scrolls slowly through 40 rows of November 2026
- **THEN** the plate says "Nov 2026" all the time

#### Scenario: Animations off
- **WHEN** "Animations" is off and the scale changes
- **THEN** the plate stands in its next place at once

### Requirement: Labels along the way
While the handle is held, labels SHALL show at which height which day, month or year is reached at the present scale. They SHALL be finer at a smaller scale, SHALL NOT overlap each other or the plate, and SHALL stand still
while the scale stays. Each change of the scale SHALL change them and come with a light vibration, unless the phone has vibration for touches turned off.

#### Scenario: From days to years
- **WHEN** the list goes back five years and the user holds the handle and pulls inwards in two steps
- **THEN** the labels show days, then months, then years

#### Scenario: A label is true
- **WHEN** a label says "2024" and the user moves the finger to its height
- **THEN** the plate says the last month of 2024 that has entries

#### Scenario: Less than two years
- **WHEN** the list goes back one year and the user pulls inwards to the large scale
- **THEN** the labels show months, and those without room are left out

#### Scenario: Animations off
- **WHEN** "Animations" is off and the scale changes
- **THEN** the new labels stand in their places at once

### Requirement: Hint for pulling inwards
Until the user has reached the large scale once, Ferry SHALL show a short hint near the finger that pulling inwards gives bigger steps, but SHALL do so for the first three times the handle is held only. At the
medium scale the hint SHALL say that pulling further gives even bigger ones. It SHALL disappear as soon as the large scale is reached, and SHALL NOT cover the plate.

#### Scenario: First time
- **WHEN** the user holds the handle for the first time
- **THEN** a moment later the hint "Pull inwards for bigger steps" shows, with a dot that moves inwards

#### Scenario: Halfway
- **WHEN** the hint shows and the user pulls inwards to the medium scale
- **THEN** the hint stays and says "Pull further for even bigger steps"

#### Scenario: Understood
- **WHEN** the user pulls inwards to the large scale
- **THEN** the hint disappears and never shows again, also after Ferry was closed

#### Scenario: Ignored
- **WHEN** the user has held the handle three times without reaching the large scale
- **THEN** the hint does not show the fourth time

### Requirement: No back while holding
While the handle is held, going back SHALL do nothing, whether by a gesture from either edge or by a button. Grabbing the visible handle SHALL never count as Android's back gesture. At all other times
going back SHALL work as usual.

#### Scenario: Pulling inwards
- **WHEN** gestures are on and the user grabs the handle at the edge and pulls it inwards
- **THEN** the scale changes, and Ferry stays open

#### Scenario: Other hand
- **WHEN** the user holds the handle and swipes from the opposite edge
- **THEN** Ferry stays open and the list stays where it is

#### Scenario: Handle gone
- **WHEN** no handle is on the screen and the user swipes from the same edge
- **THEN** Ferry goes back as usual

### Requirement: Handle and screen readers
A screen reader SHALL NOT find the handle, the plate, the labels or the hint, as the headers of the list lead to every date.

#### Scenario: Reading the list
- **WHEN** a screen reader goes through the list after scrolling
- **THEN** it finds headers and rows only

### Requirement: Place kept in the settings
When the user goes to the settings and back, the list SHALL show what it showed before, at the same place, with an open page of a share, a search and a selection as they were.

#### Scenario: Settings and back
- **WHEN** the user scrolls to the rows of last spring, opens the settings and goes back to the list
- **THEN** the same rows are at the same height

#### Scenario: Page of a share
- **WHEN** the page of a share is open and the user opens the settings and goes back
- **THEN** the page is open, and going back from it leads to the same place in the list

#### Scenario: Notification meanwhile
- **WHEN** the settings are open and the user taps the notification of a finished share with several files
- **THEN** the page of that share opens

### Requirement: Same place in groups and files
Switching between groups and single files SHALL lead to the same spot: the topmost row's share, or its first file, SHALL be at the height where that row was, as far as the length of the list allows. A list at its top
SHALL lead to the top. Switching there and back without scrolling SHALL lead to exactly the same place.

#### Scenario: To the files
- **WHEN** a share of March with nine songs is the topmost row and the user switches to files
- **THEN** the first of these songs is the topmost row

#### Scenario: To the groups
- **WHEN** the fourth of these songs is the topmost row and the user switches to groups
- **THEN** that share is the topmost row

#### Scenario: There and back
- **WHEN** the fourth song is the topmost row and the user switches to groups and at once back to files
- **THEN** the fourth song is the topmost row again

#### Scenario: At the top
- **WHEN** the list is at its top and the user switches
- **THEN** the other list is at its top

### Requirement: Swipe between groups and files
Where the switch between groups and single files shows, swiping sideways on the list SHALL change between them, with "Files" beyond the end edge and "Groups" beyond the start edge. The other list SHALL come in with the finger, already at the same spot. The switch at the top SHALL stay and move the lists the
same way.

#### Scenario: To the files
- **WHEN** the list is grouped and the user swipes to the left in the middle of it
- **THEN** the single files come in from the right, the top shows "Files" marked, and the next start shows files

#### Scenario: Same spot
- **WHEN** a share of March is the topmost row and the user swipes to the files
- **THEN** the first file of this share comes in at the height of that row

#### Scenario: Taken back
- **WHEN** the user drags the list a little to the side and back, or lets go early
- **THEN** the same list stays, at the same place, and nothing opens

#### Scenario: Nothing further
- **WHEN** the single files show and the user swipes to the left
- **THEN** nothing changes

#### Scenario: Right-to-left language
- **WHEN** the phone's language is written from right to left and the user swipes to the right on the groups
- **THEN** the single files come in from the left

### Requirement: Other gestures come first
A swipe SHALL NOT change the list when it starts as scrolling up or down, on the handle for scrolling by date, or at an edge where Android goes back. While selecting, in the search and on the page of a share, where the switch does not show, it SHALL do nothing.

#### Scenario: Slanted scrolling
- **WHEN** the user scrolls down and the finger drifts to the side
- **THEN** the list only scrolls

#### Scenario: Holding the handle
- **WHEN** the user holds the handle and pulls inwards for bigger steps
- **THEN** the steps change, and the list does not

#### Scenario: Dragging to select
- **WHEN** the user long-presses a row and moves the finger to the side
- **THEN** the row stays selected and the list does not change

#### Scenario: Animations off
- **WHEN** animations are off and the user swipes to the files
- **THEN** the list follows the finger, and on letting go the files are there at once

### Requirement: Smooth scrolling by date
On a fast phone with a 120 Hz screen and a list of 5,000 files, at least 95 of 100 frames SHALL take the UI thread 10 ms at most while the user scrolls with the handle, at each of the three scales.

#### Scenario: Large scale
- **WHEN** the user holds the handle at the large scale and moves it from the top to the bottom and back within four seconds
- **THEN** at least 95 of 100 frames take the UI thread 10 ms at most

#### Scenario: Selecting begins
- **WHEN** the user long presses a row after that
- **THEN** the boxes to tick come in as before

### Requirement: Strip while scrolling fast
When the handle moves the list at the medium or the large scale faster than the phone can build rows, Ferry SHALL show a strip of real rows that runs without a break in the direction of the finger. Its rows SHALL stay in the order of the list; rows between them MAY be left out. The plate SHALL show the date of the finger's place all the time.

#### Scenario: Flying
- **WHEN** the user moves the handle quickly from the top towards the end at the large scale
- **THEN** rows run past without a break, none newer than the one above it

#### Scenario: Turning round
- **WHEN** the finger turns round in full flight
- **THEN** the rows run the other way, and the list ends at the right place

#### Scenario: Slow phone
- **WHEN** a phone needs longer for a row
- **THEN** the strip runs slower and leaves out more rows, and the handle still follows the finger

#### Scenario: Small scale
- **WHEN** the user moves the handle at the small scale, or scrolls with a finger on the list
- **THEN** no row is left out

#### Scenario: Animations off, no strip
- **WHEN** "Animations" is off and the user moves the handle quickly
- **THEN** the list jumps to each place as before

### Requirement: End of the strip
When the finger slows down, stops or lets go, the strip SHALL brake and end at the place of the finger, with no row left out on the screen.

#### Scenario: Stopping
- **WHEN** the finger stops in full flight
- **THEN** within a quarter of a second the list stands at the place the plate shows, with all its rows

#### Scenario: Letting go
- **WHEN** the user lets go of the handle in full flight
- **THEN** the list ends at the place where the finger was

#### Scenario: Both ends
- **WHEN** the user moves the handle quickly to the end of the list, and then to its top
- **THEN** the last row stands above "Paste link", and then the first one at the top

### Requirement: Pictures that fly past
While the list moves further than a screen at once, or the strip runs, Ferry SHALL NOT begin to load pictures. Those it has in memory SHALL show. When the list slows down or stands still, the pictures on the screen SHALL be loaded.

#### Scenario: From the top to the end
- **WHEN** the user moves the handle from the top to the end of 5,000 files in a second and stops there
- **THEN** Ferry loads the pictures of the rows at the end, and not those in between

#### Scenario: Slow
- **WHEN** the user scrolls with a finger on the list
- **THEN** pictures load as before
