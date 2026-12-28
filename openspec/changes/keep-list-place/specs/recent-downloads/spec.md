# Spec Delta

## ADDED Requirements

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
