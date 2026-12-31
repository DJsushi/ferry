# motion Specification

## Purpose

How Ferry moves between its states, and how the user turns that off.

## Requirements

### Requirement: Changes are animated
Ferry SHALL animate changes of what is on screen, following Material Design's motion patterns: starting
and ending a selection, removing downloads and undoing it, moving between lists, pages and tabs, and
opening, changing and closing its sheets. An animation SHALL NOT delay a download.

#### Scenario: Selection starts
- **WHEN** the user long-presses a file in the list
- **THEN** the checkboxes and the buttons for the selection move into place instead of appearing at once

#### Scenario: Group opened and left
- **WHEN** the user opens a group and goes back
- **THEN** the page comes in moving forward, and the list comes back moving backward

#### Scenario: Swiping back from a group
- **WHEN** the user starts the back gesture on a group's page and holds it
- **THEN** the page shrinks with the finger and the list shows behind it; letting go opens the list, and moving
  the finger back returns to the page

#### Scenario: Files removed
- **WHEN** the user removes files from the list
- **THEN** their rows fade out and the others close the gap

#### Scenario: Sheet closed by a button
- **WHEN** the user presses "Download" in the share sheet
- **THEN** the sheet slides away while the download starts

#### Scenario: Button pressed twice
- **WHEN** the user presses "Download" again while the sheet slides away
- **THEN** nothing is downloaded twice

### Requirement: Animations can be turned off
The settings SHALL offer a switch for animations, on by default. When it is off, Ferry SHALL change what is
on screen at once, in the share sheet too. Ferry SHALL also do so when animations are off in Android's
own settings, whatever its switch says.

#### Scenario: Turned off
- **WHEN** the user turns "Animations" off
- **THEN** everything in Ferry changes at once from then on, also after a restart

#### Scenario: Turned off in Android
- **WHEN** Android's settings have animations removed and Ferry's switch is on
- **THEN** Ferry changes what is on screen at once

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
