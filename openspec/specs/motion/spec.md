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
