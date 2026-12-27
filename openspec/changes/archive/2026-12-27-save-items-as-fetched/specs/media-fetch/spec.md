# Spec Delta

## MODIFIED Requirements

### Requirement: Progress and cancel
Ferry SHALL show progress while it fetches and SHALL let the user cancel. A cancelled fetch
SHALL leave no partial file behind. In a save of several items, a cancel SHALL keep the items that were
already fetched completely.

#### Scenario: User cancels
- **WHEN** the user cancels a fetch halfway
- **THEN** the fetch stops and no partial file remains in shared storage or the cache

#### Scenario: Save of several items cancelled
- **WHEN** the user cancels a save while the fifth of ten videos is being fetched
- **THEN** the first four stay in the gallery, and nothing of the fifth remains

#### Scenario: Send of several items cancelled
- **WHEN** the user cancels a send while the fifth of ten videos is being fetched
- **THEN** no file of that send remains, except those of earlier shares
