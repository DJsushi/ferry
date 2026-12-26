# Spec Delta

## ADDED Requirements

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
