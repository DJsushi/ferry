# Spec Delta

## ADDED Requirements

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
Each row SHALL show when it was last used, in the phone's language and its 12 or 24 hour clock: the time below the header of a day, the date and the time below that of a month. A
group SHALL show the time of its file used last.

#### Scenario: Today
- **WHEN** a video was sent today at 14:32
- **THEN** its row shows "14:32"

#### Scenario: Older
- **WHEN** a video was sent on 14 November at 18:05
- **THEN** its row below "November 2026" shows "14 Nov" and "18:05"

#### Scenario: 12 hours
- **WHEN** the phone uses the 12 hour clock and is set to American English
- **THEN** the row shows "2:32 PM"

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

## MODIFIED Requirements

### Requirement: Grouped by share
Ferry SHALL show the recent downloads either grouped, with one row for all files of one share, or as
single files. A switch at the top SHALL name both, mark the current one and change between them. Ferry SHALL start grouped and keep the
last mode used. A share with one file, also one
left with one after a removal, SHALL look the same in both modes. A row for several files SHALL differ from
a single file's at a glance: stacked pictures with the number of files on them.

#### Scenario: Post with nine items
- **WHEN** nine items of an Instagram post were sent together and the list is grouped
- **THEN** one row shows the post's title, "instagram.com · Sent", and two stacked pictures with a 9 on them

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

### Requirement: Compact rows
A row SHALL take two lines of text at most, whatever the length of a title, so that at least nine rows
and three headers fit on a screen 800 dp high.

#### Scenario: Long title
- **WHEN** a file has a title of 120 characters
- **THEN** its row is as high as the others, the title ends in "…", and the time can be read in full
