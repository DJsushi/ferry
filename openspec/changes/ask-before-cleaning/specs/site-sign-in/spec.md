# Spec Delta

## MODIFIED Requirements

### Requirement: Retry with the account
Before a retry uses the account, Ferry SHALL show the usual warning, unless it is turned off. A yes SHALL count for that retry only and SHALL go on with exactly the items retried, without
picking again. A paused account SHALL NOT be used for a retry. Downloading missing files again SHALL follow the same rules. Where Ferry
no longer knows whether their post took the account, and the user is signed in to that site, it SHALL show the warning too, and SHALL still try without the account first.

#### Scenario: Retry all of a private post
- **WHEN** three items of a post that was read with the account failed, their addresses have expired, and the user presses "Retry all" and chooses "Try"
- **THEN** the post's page is opened once, and these three are downloaded

#### Scenario: No
- **WHEN** the user presses "Retry" for an item of such a post and chooses "Cancel"
- **THEN** nothing is requested through the account and the row stays as it was

#### Scenario: Warning turned off
- **WHEN** the warning is off for Instagram and the user retries an item of a private post
- **THEN** the retry starts without a question

#### Scenario: Missing files of a forgotten post
- **WHEN** Ferry cleaned up the files of a private post and forgot what it had read, the user is signed in and presses "Download all again" and chooses "Try"
- **THEN** the post is read without the account first, then its page is opened once, and the files are downloaded

#### Scenario: Forgotten public post
- **WHEN** the same happens with a public post
- **THEN** the warning shows as well, and after "Try" the files are downloaded without the account

#### Scenario: Not signed in
- **WHEN** the user is not signed in to the site of such a post
- **THEN** there is no warning, and Ferry tries without the account
