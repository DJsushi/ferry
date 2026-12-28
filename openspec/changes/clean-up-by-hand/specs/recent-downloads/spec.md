# Spec Delta

## ADDED Requirements

### Requirement: Clean up by hand
The settings SHALL offer to delete Ferry's copies of sent files that were last used more than a week, a month, 3 months or a year ago, or before a day the user picks. Each choice SHALL tell how many files and how much space that is, and one without files SHALL NOT be possible. Ferry SHALL ask before it deletes. The limits SHALL stay as they are.

#### Scenario: Older than a month
- **WHEN** the period is "No limit", 40 sent files with 900 MB were last used more than a month ago, and the user chooses "a month" and presses "Delete"
- **THEN** these 40 are deleted, the settings show 900 MB less, and the period is still "No limit"

#### Scenario: Before a day
- **WHEN** the user picks 1 November
- **THEN** files last used on 31 October go, and those last used on 1 November stay

#### Scenario: Sent again
- **WHEN** a file was downloaded a year ago and sent again yesterday
- **THEN** it does not count as older than a week

#### Scenario: Nothing that old
- **WHEN** no sent file is older than a year
- **THEN** "a year" says so and cannot be chosen

#### Scenario: Cancelled
- **WHEN** the user answers the question with "Cancel"
- **THEN** all files are there

### Requirement: What cleaning up by hand leaves
Entries of files deleted this way SHALL stay in the list, say "Cleaned up" and offer "Download again" like others. Saved files SHALL NOT be deleted or counted.

#### Scenario: Saved and sent
- **WHEN** a video from last year was saved, another from the same day was sent, and the user cleans up what is older than a month
- **THEN** only the sent one goes, and its row says "Cleaned up"
