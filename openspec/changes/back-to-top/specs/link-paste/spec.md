# Spec Delta

## MODIFIED Requirements

### Requirement: Paste button in the list
Both lists of recent downloads SHALL have a "Paste link" button at the bottom right that opens the paste dialog. It
SHALL NOT show on a group's page or while files are selected, and SHALL NOT keep the last row from being used. While
the button back to the top shows, it SHALL shrink to its icon.

#### Scenario: Nothing downloaded yet
- **WHEN** the user opens Ferry for the first time
- **THEN** the "Paste link" button is there

#### Scenario: Selecting
- **WHEN** the user long presses a file
- **THEN** the buttons to remove and send take the place of "Paste link", which comes back when selecting ends

#### Scenario: End of a long list
- **WHEN** the user scrolls to the end of the list
- **THEN** the last row, with its send button, is above "Paste link"

#### Scenario: Far down in the list
- **WHEN** the user is more than four screens down
- **THEN** the button is only its icon, a tap on it still opens the paste dialog, and a screen reader still calls it "Paste link"
