# Spec Delta

## MODIFIED Requirements

### Requirement: Sent files cleaned up
Ferry SHALL NOT keep sent files indefinitely. Sent files not sent for longer than the chosen period
SHALL be deleted the next time Ferry runs. When sent files take more than the chosen space, the ones
unused for longest SHALL be deleted first, but never the one sent last.

#### Scenario: Next day
- **WHEN** Ferry runs a day after a file was sent and the chosen period is one week
- **THEN** that file is still in Ferry's storage

#### Scenario: Period over
- **WHEN** Ferry runs after a file was not sent for longer than the chosen period
- **THEN** that file is no longer in Ferry's storage

#### Scenario: Sent again
- **WHEN** a file downloaded eight days ago was sent again yesterday and the chosen period is one week
- **THEN** that file is still in Ferry's storage

#### Scenario: Space used up
- **WHEN** a new sent file brings the total over the chosen space
- **THEN** the sent files unused for longest are deleted until the total fits

#### Scenario: One file larger than the space
- **WHEN** a single new sent file is larger than the chosen space
- **THEN** that file is kept and can be sent, and all older sent files are deleted
