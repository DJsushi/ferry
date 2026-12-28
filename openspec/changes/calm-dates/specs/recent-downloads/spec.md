# Spec Delta

## MODIFIED Requirements

### Requirement: Days and months as headers
Both lists SHALL be divided by headers: "Today", "Last 7 days" for the six days before that, and month and year for everything older. The day SHALL be that of the last use,
which also orders the list. There SHALL be no header without rows.

#### Scenario: This week and before
- **WHEN** it is Sunday, 27 December 2026, and files were sent today, yesterday, on Friday, on 14 December and on 28 November
- **THEN** the headers are "Today", "Last 7 days", "December 2026" and "November 2026"

#### Scenario: First day of a month's header
- **WHEN** it is 27 December 2026, and files were sent on 21 December and on 20 December
- **THEN** the first stands under "Last 7 days" and the second under "December 2026"

#### Scenario: Sent again
- **WHEN** the user sends a file again that was last used in November
- **THEN** it stands under "Today"

#### Scenario: Midnight
- **WHEN** the list is open while the day changes
- **THEN** what stood under "Today" stands under "Last 7 days" and shows its date, without leaving the list and without the list moving

#### Scenario: Last row removed
- **WHEN** the user removes the only row below a header
- **THEN** the header goes with it

### Requirement: Time on each row
Each row SHALL show when it was last used, in the phone's language and its 12 or 24 hour clock: the time below "Today", the date without the year below all other headers. It SHALL be one text at the end of the title's line, at the same
place whether the row has a button or not. A
group SHALL show the time of its file used last.

#### Scenario: Today
- **WHEN** a video was sent today at 14:32
- **THEN** its row shows "14:32"

#### Scenario: Yesterday
- **WHEN** it is 27 December and a video was sent on 26 December at 18:05
- **THEN** its row below "Last 7 days" shows "26 Dec" and no time

#### Scenario: Older
- **WHEN** a video was sent on 14 November at 18:05
- **THEN** its row below "November 2026" shows "14 Nov" and no time

#### Scenario: 12 hours
- **WHEN** the phone uses the 12 hour clock and is set to American English
- **THEN** the row shows "2:32 PM"

#### Scenario: Deleted without a link
- **WHEN** a file with a "Send" button and a deleted one without any button were both used on 14 November
- **THEN** "14 Nov" ends at the same distance from the edge in both rows
