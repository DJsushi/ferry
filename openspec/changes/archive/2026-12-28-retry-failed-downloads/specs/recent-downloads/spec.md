# Spec Delta

## ADDED Requirements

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

## MODIFIED Requirements

### Requirement: Grouped by share
Ferry SHALL show the recent downloads either grouped, with one row for all files of one share, or as
single files. A switch at the top SHALL name both, mark the current one and change between them. Ferry SHALL start grouped and keep the
last mode used. A share with one file and nothing failed, also one
left with one after a removal, SHALL look the same in both modes. A row for several files SHALL differ from
a single file's at a glance: stacked pictures with the number of files on them.

#### Scenario: Post with nine items
- **WHEN** nine items of an Instagram post were sent together and the list is grouped
- **THEN** one row shows the post's title, "instagram.com · Sent", and two stacked pictures with a 9 on them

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
