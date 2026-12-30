# Spec Delta

## MODIFIED Requirements

### Requirement: Help screen
The settings SHALL have a question mark in their top corner that opens a help screen. It SHALL say what Ferry does,
show the three steps (share, choose, get the file) with Ferry's own components as examples, tell "Ferry Save" and
"Ferry Send" apart, list the supported apps, and say that private posts work only on Instagram and X and only after signing in.

#### Scenario: Open and leave
- **WHEN** the user taps the question mark and then goes back
- **THEN** the help screen opens, and the settings are where they were

#### Scenario: Examples are only pictures
- **WHEN** the user taps "Send" in an example, or a screen reader reads the screen
- **THEN** nothing is sent, and the example is not read out as something to press
