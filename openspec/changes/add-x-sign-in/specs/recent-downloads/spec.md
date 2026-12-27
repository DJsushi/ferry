# Spec Delta

## MODIFIED Requirements

### Requirement: Known links open at once
When a shared link was read within the chosen period, the sheet SHALL show its item and choices without
reading the link first. Ferry SHALL read it again in the background and update what changed, keeping
the user's choice. Links that differ only in tracking parameters, and Reddit share links to the same
post, SHALL count as the same link. A link that was read with the user's account SHALL show the warning
first, unless it is turned off, and SHALL NOT be read again in the background.

#### Scenario: Same link again
- **WHEN** the user shares a link that was shared yesterday
- **THEN** the sheet shows the item and an enabled button at once

#### Scenario: New quality since
- **WHEN** a known video has gained 1080p since it was last read
- **THEN** the sheet offers 1080p once the link was read again

#### Scenario: Reading again fails
- **WHEN** the link cannot be read again, for example without a network connection
- **THEN** the sheet stays open and an already downloaded file can still be sent

#### Scenario: Read with the account before
- **WHEN** the user shares a private post again that was read with the account yesterday, and chooses "Try"
- **THEN** the sheet shows the post at once, without opening its page again

#### Scenario: X post shared twice
- **WHEN** the user shares the same X post twice from X's app, which adds other parameters each time
- **THEN** both shares count as the same link
