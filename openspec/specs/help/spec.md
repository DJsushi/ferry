# help Specification

## Purpose

Explains what Ferry is for and how to use it, to someone who has never shared a link to it.

## Requirements

### Requirement: Help screen
The list of recent downloads SHALL have a question mark in its top corner that opens a help screen. It SHALL say what Ferry does,
show the three steps (share, choose, get the file) with Ferry's own components as examples, tell "Ferry Save" and
"Ferry Send" apart, list the supported apps, and say that private posts work only on Instagram and X and only after signing in.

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

### Requirement: Pasting on the help screen
The first of the three steps SHALL say what to do when an app can only copy a link. The help screen SHALL also explain
the quick settings tile and how to add it by hand. On Android 13 and newer, a tap there SHALL ask Android to add
the tile.

#### Scenario: Add the tile
- **WHEN** the user taps the row about quick settings on Android 13 or newer and agrees to Android's question
- **THEN** Ferry's tile is in quick settings

#### Scenario: Tile already there
- **WHEN** the tile was added before and the user taps the row
- **THEN** Ferry says that it is already there

#### Scenario: Older Android
- **WHEN** the help screen is opened on Android 12 or older
- **THEN** the row says how to add the tile by hand and does nothing on a tap

### Requirement: Supported apps on the help screen
The help screen SHALL list every app whose links Ferry reads, each with its icon, its name and what works, including what does not:
YouTube, YouTube Music, Instagram, X, Reddit, TikTok, Facebook, SoundCloud and Spotify. It SHALL say that Spotify songs come from
YouTube Music, and that Ferry is not connected with these apps. The icons SHALL be readable in the light and the dark theme.

#### Scenario: Look up an app
- **WHEN** the user opens the help screen and scrolls past the three steps
- **THEN** a section "Supported apps" shows a row for each supported app

#### Scenario: App with limits
- **WHEN** the user reads the row of TikTok
- **THEN** it says that photo posts do not work

#### Scenario: Screen reader
- **WHEN** a screen reader reads the section
- **THEN** each row is read once with its name and what works, and the icon is not read out

#### Scenario: Large text on a narrow screen
- **WHEN** the screen is 360 dp wide and the text is set to its largest size
- **THEN** no name or text is cut off
