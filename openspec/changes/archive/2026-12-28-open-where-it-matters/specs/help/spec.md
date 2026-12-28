# Spec Delta

## ADDED Requirements

### Requirement: Help at the first start
When Ferry is opened from the launcher for the first time after it was installed, it SHALL show the help screen, with a button "Got it" that is always in sight and no arrow back. The button SHALL
lead to the list, and the help SHALL NOT open by itself again. It SHALL NOT appear after an update from an older version.

#### Scenario: New installation
- **WHEN** the user opens Ferry for the first time, reads the help and presses "Got it"
- **THEN** the list of recent downloads opens, and the next start opens it at once

#### Scenario: Left without the button
- **WHEN** the user goes back on this help screen
- **THEN** Ferry closes, and the next start shows the help again

#### Scenario: Update
- **WHEN** someone updates Ferry from a version without this help screen and opens it
- **THEN** the list opens as before

#### Scenario: Opened again by hand
- **WHEN** the user later taps the question mark
- **THEN** the help screen has its arrow back and no "Got it"

### Requirement: Help does not stand in the way
Sharing a link to Ferry, its quick settings tile and its notifications SHALL work before the help was confirmed.

#### Scenario: Shared before the first start
- **WHEN** Ferry was just installed and the user shares a video to "Ferry Save"
- **THEN** the sheet opens and the video is saved

#### Scenario: First start by a notification
- **WHEN** the user then taps the notification of several saved files
- **THEN** the page of this share opens, and the help shows when Ferry is next opened from the launcher
