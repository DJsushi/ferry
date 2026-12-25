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

### Requirement: Known links open at once
When a shared link was read within the chosen period, the sheet SHALL show its item and choices without
reading the link first. Ferry SHALL read it again in the background and update what changed, keeping
the user's choice. Links that differ only in tracking parameters, and Reddit share links to the same
post, SHALL count as the same link.

#### Scenario: Same link again
- **WHEN** the user shares a link that was shared yesterday
- **THEN** the sheet shows the item and an enabled button at once

#### Scenario: New quality since
- **WHEN** a known video has gained 1080p since it was last read
- **THEN** the sheet offers 1080p once the link was read again

#### Scenario: Reading again fails
- **WHEN** the link cannot be read again, for example without a network connection
- **THEN** the sheet stays open and an already downloaded file can still be sent

### Requirement: Remove an entry
The user SHALL be able to remove an entry. Removing a sent item SHALL delete Ferry's private copy;
removing a saved item SHALL leave the saved file on the device. The next share of that item SHALL
download it afresh.

#### Scenario: Broken file
- **WHEN** the user removes a sent item and shares its link again with the same settings
- **THEN** Ferry downloads it again

### Requirement: Adjustable period and space
The user SHALL be able to set how long unused items stay listed (1 day, 3 days, 1 week, 2 weeks or
1 month), one week by default, and how much space
private copies may take (500 MB, 1, 2, 5 or 10 GB), 2 GB by default. A lower setting SHALL take effect at once.

#### Scenario: Space lowered
- **WHEN** private copies take 1.5 GB and the user sets the space to 1 GB
- **THEN** the copies unused for longest are deleted until the rest fit in 1 GB
