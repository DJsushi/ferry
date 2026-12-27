# Spec Delta

## ADDED Requirements

### Requirement: Retry with the account
Before a retry uses the account, Ferry SHALL show the usual warning, unless it is turned off. A yes SHALL count for that retry only and SHALL go on with exactly the items retried, without
picking again. A paused account SHALL NOT be used for a retry.

#### Scenario: Retry all of a private post
- **WHEN** three items of a post that was read with the account failed, their addresses have expired, and the user presses "Retry all" and chooses "Try"
- **THEN** the post's page is opened once, and these three are downloaded

#### Scenario: No
- **WHEN** the user presses "Retry" for an item of such a post and chooses "Cancel"
- **THEN** nothing is requested through the account and the row stays as it was

#### Scenario: Warning turned off
- **WHEN** the warning is off for Instagram and the user retries an item of a private post
- **THEN** the retry starts without a question

## MODIFIED Requirements

### Requirement: Read the post's own page
With the account, Ferry SHALL only open the shared post's normal page, as Instagram shows it to a signed-in visitor, and
take the photos and videos from what that page holds. It SHALL open at most one such page per share, one more for each retry that the user starts, and one at a time,
and SHALL NOT try again by itself. It SHALL offer the qualities that the page holds, as for a public post. It SHALL NOT pose as Instagram's app or as another browser.

#### Scenario: Post with several videos
- **WHEN** the user agrees to use the account for a post with five videos and saves all of them
- **THEN** the post's page was opened once, and Ferry itself requested nothing else through the account

#### Scenario: Best quality
- **WHEN** the page offers a video as a file of 720x960 and in its manifest as 1080x1440
- **THEN** the sheet offers 1080p, and the download has picture and sound

#### Scenario: Page does not load
- **WHEN** the page has not loaded in time
- **THEN** Ferry reports that, and does not open it again unless the user shares the link again or presses "Retry"

#### Scenario: Addresses expired
- **WHEN** the user shares a post again that was read with the account days ago, chooses "Try", and picks an item that Ferry no longer has
- **THEN** Ferry opens the post's page once to get new addresses

#### Scenario: Job started again
- **WHEN** Android stops a job that has already used its page, and runs it again after the addresses expired
- **THEN** the job ends without opening the page, and Ferry says that the link has to be shared again
