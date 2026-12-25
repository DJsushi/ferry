# Spec Delta

## ADDED Requirements

### Requirement: No promise of a pop-up that will not come
When the user closes the sheet during a send while Do Not Disturb or another mode would hold Ferry's notification
back, the message SHALL say to look at the notifications instead of promising one.

#### Scenario: Do Not Disturb on
- **WHEN** the user closes the sheet during a send, Do Not Disturb is on and Ferry may not override it
- **THEN** the message says that Do Not Disturb is on and to check the notifications in a bit

#### Scenario: Ferry allowed
- **WHEN** Do Not Disturb is on and Ferry may override it
- **THEN** the usual message says that a notification will follow
