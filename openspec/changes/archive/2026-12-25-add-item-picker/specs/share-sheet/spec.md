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
- **WHEN** the user swipes the sheet away or presses back before pressing "Send" or "Download"
- **THEN** nothing is downloaded and the sharing app is shown again
