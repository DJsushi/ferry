# Spec Delta

## ADDED Requirements

### Requirement: Button back to the top
When the user is more than four screens down in a list, on a group's page or in the results of a search, a button with an arrow SHALL show at the bottom right, and a tap on it SHALL lead to the top. Beside "Paste link" it SHALL stand towards the middle. It SHALL NOT show while files are selected. A screen reader SHALL call it "Back to top".

#### Scenario: Far down
- **WHEN** the user is at the rows of last spring and taps the arrow
- **THEN** the newest rows are on the screen, and the arrow is gone

#### Scenario: Not far
- **WHEN** the user has scrolled down by three screens
- **THEN** there is no arrow

#### Scenario: Page of a share
- **WHEN** the user is at the end of the page of a share with 100 songs and taps the arrow
- **THEN** the top of the page shows, and the page stays open

#### Scenario: Selecting
- **WHEN** the user long presses a file far down in the list
- **THEN** the arrow makes room for the selection's buttons, and comes back when selecting ends

#### Scenario: Animations off
- **WHEN** "Animations" is off and the user taps the arrow
- **THEN** the top shows at once

### Requirement: Tap on the open tab
A tap on "Recent" while the list shows SHALL lead to the top of what is on the screen, from any depth. From the settings it SHALL lead to the place where the list was, as before.

#### Scenario: One screen down
- **WHEN** the user has scrolled down by one screen and taps "Recent"
- **THEN** the top of the list shows

#### Scenario: From the settings
- **WHEN** the list is far down, the user opens the settings and taps "Recent"
- **THEN** the list is where it was, and a second tap leads to the top

#### Scenario: Files selected
- **WHEN** two files are selected and the user taps "Recent"
- **THEN** the top shows, and both are still selected

### Requirement: Spring at the top
When a list, a group's page or the results of a search arrive at the top by themselves, after the arrow, a tap on the open tab or a quick scroll, they SHALL go a little too far, by 24 dp at most, and swing back into place, dampened. This SHALL NOT happen under a finger that pulls at the top, nor with "Animations" off.

#### Scenario: Arrow or tab
- **WHEN** the user is far down and taps the arrow or "Recent"
- **THEN** the list goes a little too far at the top and comes back into place

#### Scenario: Quick scroll
- **WHEN** the user flings the list upwards and it runs into the top
- **THEN** it goes a little too far and comes back into place, without Android's own stretch in addition

#### Scenario: Pulling at the top
- **WHEN** the list stands at the top and the user slowly pulls it down
- **THEN** it does not spring, and nothing looks as if it could be refreshed

#### Scenario: Touched on the way
- **WHEN** the user touches the list while it swings back
- **THEN** it can be scrolled at once and ends in its right place

#### Scenario: Animations off, no spring
- **WHEN** "Animations" is off and the list arrives at the top in any way
- **THEN** it stands still there at once
