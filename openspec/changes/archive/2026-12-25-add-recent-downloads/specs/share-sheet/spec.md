# Spec Delta

## ADDED Requirements

### Requirement: Already downloaded notice
When the current choice matches a file Ferry can reuse, the sheet SHALL say that it is already
downloaded.

#### Scenario: Choice matches, then not
- **WHEN** the sheet shows "Already downloaded" for 720p and the user picks 1080p
- **THEN** the notice disappears
