# Spec Delta

## ADDED Requirements

### Requirement: Size estimate
The sheet SHALL show an estimated file size for the current choice on its action button, and SHALL
update it when the type, quality or format changes. The estimate SHALL be marked as approximate.
Finding it SHALL NOT delay the button or any other part of the sheet.

#### Scenario: Quality changed
- **WHEN** the button shows "Send - about 60 MB" for 1080p and the user picks 480p
- **THEN** the button shows the smaller estimate for 480p

#### Scenario: Estimate arrives late
- **WHEN** the link has been read but the size is still being asked for
- **THEN** the button is enabled and shows its label alone until the estimate is known

#### Scenario: No estimate possible
- **WHEN** neither a size nor a bitrate with a duration can be found
- **THEN** the button shows its label alone and still works

## MODIFIED Requirements

### Requirement: One action button
The sheet SHALL have a single button whose label matches the share entry: "Download" for
Ferry Save, "Send" for Ferry Send. A size estimate MAY follow the label.

#### Scenario: Opened from Ferry Send
- **WHEN** the sheet was opened from "Ferry Send"
- **THEN** its only action button's label is "Send", followed by the size estimate when one is known
