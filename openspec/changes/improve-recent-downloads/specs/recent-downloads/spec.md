# Spec Delta

## MODIFIED Requirements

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

## ADDED Requirements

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
In the list of single files and on a group's page, a long press SHALL start selecting, and taps SHALL
then add or remove files. While files are selected, Ferry SHALL show how many, a send button with that
count at the bottom right, and a remove button to its left. The grouped list SHALL NOT offer selecting.

#### Scenario: Two files from different sites
- **WHEN** the user long presses a Reddit video, taps an Instagram photo and presses "Send 2"
- **THEN** the share menu opens once with both files

#### Scenario: Nothing left selected
- **WHEN** the user takes the last file out of the selection, or goes back
- **THEN** selecting ends and a tap opens a file again

#### Scenario: One file is gone
- **WHEN** one of three selected files was deleted elsewhere and the user presses send
- **THEN** the share menu opens with the other two, and Ferry says that one no longer exists

### Requirement: Compact rows
A row SHALL take two lines of text at most, whatever the length of a title, so that at least nine rows
fit on a screen 800 dp high.

#### Scenario: Long title
- **WHEN** a file has a title of 120 characters
- **THEN** its row is as high as the others and the title ends in "…"
