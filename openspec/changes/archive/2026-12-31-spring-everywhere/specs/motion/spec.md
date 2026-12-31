# Spec Delta

## ADDED Requirements

### Requirement: Spring at both ends of a list
When the recent downloads, a group's page, the results of a search, the list of all items of a link or the settings run into their top or their end after a quick scroll, they SHALL go a little too far, by 24 dp at most, and swing back into place, dampened. This SHALL take the place of Android's own stretch. It SHALL NOT happen under a finger that pulls at an end, nor with "Animations" off, nor in a list that does not fill the screen.

#### Scenario: End of the recent downloads
- **WHEN** the user flings the list towards its end and it runs into it
- **THEN** it goes a little too far up and comes back into place, and the last row is above "Paste link"

#### Scenario: All items of a link
- **WHEN** the user flings the list of a playlist with 100 songs to its end, and then back to its top
- **THEN** it springs at both

#### Scenario: Settings
- **WHEN** the user flings the settings to their end
- **THEN** they spring there

#### Scenario: Pulling at the end
- **WHEN** a list stands at its end and the user slowly pulls it further
- **THEN** it does not spring, and Android's own stretch shows

#### Scenario: Handle at the end
- **WHEN** the user leads the list to its end with the handle for scrolling by date
- **THEN** it does not spring

#### Scenario: Short list
- **WHEN** a link has three items and the user flings their list
- **THEN** it does not spring

#### Scenario: Animations off, no spring
- **WHEN** "Animations" is off and a list runs into one of its ends
- **THEN** it stands still there at once
