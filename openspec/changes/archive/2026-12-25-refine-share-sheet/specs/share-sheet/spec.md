# Spec Delta

## MODIFIED Requirements

### Requirement: Sheet over the sharing app
When no site default applies, Ferry SHALL open a bottom sheet over the app the user shared
from, without a full-screen window. Dismissing the sheet before
pressing its button SHALL cancel the share. Dismissing it always returns to that app.

#### Scenario: Sheet opens
- **WHEN** the user shares a link to a Ferry entry and the site has no default for that action
- **THEN** a bottom sheet opens over the sharing app

#### Scenario: Sheet dismissed
- **WHEN** the user swipes the sheet away or presses back before pressing "Send" or "Download", without having changed anything
- **THEN** nothing is downloaded and the sharing app is shown again

## ADDED Requirements

### Requirement: Ask before choices are lost
When the user has picked items or changed a choice in the sheet and then dismisses it before pressing its
button, Ferry SHALL ask whether to leave. Staying SHALL keep everything as it was.

#### Scenario: Stay
- **WHEN** the user picks a second photo, swipes the sheet down and answers "Stay"
- **THEN** the sheet is still open with both photos picked

#### Scenario: Leave
- **WHEN** the user changes the quality, presses back and answers "Leave"
- **THEN** nothing is downloaded and the sharing app is shown again

#### Scenario: After the button
- **WHEN** the user changes the quality, presses "Send" and then closes the sheet
- **THEN** Ferry does not ask, and the send goes on
