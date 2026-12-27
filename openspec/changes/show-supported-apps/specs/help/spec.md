# Spec Delta

## ADDED Requirements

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

## MODIFIED Requirements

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
