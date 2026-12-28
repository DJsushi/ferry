# Spec Delta

## MODIFIED Requirements

### Requirement: Time on each row
Each row SHALL show when it was last used, in the phone's language and its 12 or 24 hour clock: the time below the header of a day, the date without the year below that of a month. It SHALL be one text at the end of the title's line, at the same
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
