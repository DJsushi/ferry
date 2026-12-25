# help Specification

## Purpose

Explains what Ferry is for and how to use it, to someone who has never shared a link to it.

## Requirements

### Requirement: Help screen
The list of recent downloads SHALL have a question mark in its top corner that opens a help screen. It SHALL say what Ferry does,
show the three steps (share, choose, get the file) with Ferry's own components as examples, tell "Ferry Save" and
"Ferry Send" apart, and say that private posts do not work and that Spotify songs come from YouTube Music.

#### Scenario: Open and leave
- **WHEN** the user taps the question mark and then goes back
- **THEN** the help screen opens, and the list is where it was

#### Scenario: Examples are only pictures
- **WHEN** the user taps "Send" in an example, or a screen reader reads the screen
- **THEN** nothing is sent, and the example is not read out as something to press

### Requirement: Do Not Disturb on the help screen
The help screen SHALL show whether "Ready to send" pops up during Do Not Disturb, read afresh each time the screen
comes to the front, and open Android's setting for it on a tap. While a mode that lets no apps through is on,
it SHALL say so and open Android's modes instead. It SHALL NOT look like a switch.

#### Scenario: Allowed in Android's settings
- **WHEN** the user taps the row, turns on "Override Do Not Disturb" there and comes back
- **THEN** the row says that the notification pops up

#### Scenario: Mode without apps
- **WHEN** a mode of the user's own that allows no apps is on
- **THEN** the row says that this mode blocks all apps, and a tap opens Android's modes
