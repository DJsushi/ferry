# Spec Delta

## ADDED Requirements

### Requirement: Update button follows the newest version
When the user opens the settings, Ferry SHALL ask which stable version of its download engine is the
newest, and enable "Update now" only if that is newer than the installed one. It SHALL say so when the
newest version is already there. While the answer is not known, the button SHALL be disabled.

#### Scenario: Newer version exists
- **WHEN** the user opens the settings and a newer stable engine version exists
- **THEN** "Update now" can be pressed

#### Scenario: Already the newest
- **WHEN** the user opens the settings and the installed engine is the newest
- **THEN** "Update now" is disabled and the settings say that this is the newest version

#### Scenario: No connection
- **WHEN** the user opens the settings without an internet connection
- **THEN** "Update now" is disabled

#### Scenario: After an update
- **WHEN** the user pressed "Update now" and the update was installed
- **THEN** the button is disabled again and the settings show the new version
