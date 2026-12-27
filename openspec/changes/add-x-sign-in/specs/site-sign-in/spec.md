# Spec Delta

## ADDED Requirements

### Requirement: Sites are kept apart
Ferry SHALL support signing in to Instagram and to X. Each site SHALL have its own login, its own question with its own tick box, and its own
pause. What happens to one SHALL NOT change the other.

#### Scenario: Sign out of one
- **WHEN** the user is signed in to both and signs out of X
- **THEN** Ferry is still signed in to Instagram

#### Scenario: One is paused
- **WHEN** X is paused and the user shares an Instagram post that needs a login
- **THEN** Ferry asks whether to try with the Instagram account

### Requirement: X posts with the account
Ferry SHALL offer the X account for a single post that X shows only to signed-in people: posts of protected accounts and posts with
sensitive content. It SHALL NOT offer it for other X links, nor when X merely refuses to answer for a moment.

#### Scenario: Protected post
- **WHEN** the user is signed in to X and shares a post of a protected account that they follow, and chooses "Try"
- **THEN** the sheet shows the photos and videos of that post, in the post's order

#### Scenario: Sensitive post
- **WHEN** the user shares a public post that X shows only to signed-in people because of its content
- **THEN** Ferry offers the account, without calling the post private

#### Scenario: X refuses for a moment
- **WHEN** X answers the reading without the account with "403 Forbidden"
- **THEN** Ferry reports an error and does not offer the account

#### Scenario: Post that quotes or answers another
- **WHEN** the page also shows other posts with photos or videos
- **THEN** the sheet shows only what belongs to the shared post

### Requirement: Question for X
The question before the X account is used SHALL also say that X has suspended accounts that were only used for reading in other apps.

#### Scenario: First post
- **WHEN** the user is signed in to X and shares a post that needs a login
- **THEN** the question names this risk and recommends a second account, before anything is opened with the account

### Requirement: X shows something else
When the post's page opens with the X account but does not show the post, Ferry SHALL tell apart that the login is gone and that the
account cannot see the post. For anything it does not recognise, including the post's own address without the post, it SHALL pause the X account.

#### Scenario: Account does not follow the owner
- **WHEN** X says on the post's page that the account cannot see this post
- **THEN** Ferry says that the account can't see it, and does not pause the account

#### Scenario: Locked account
- **WHEN** X leads to a page where it asks for a confirmation or says that the account is locked or suspended
- **THEN** Ferry pauses the X account, downloads nothing, and offers to show X's page

#### Scenario: Unknown page
- **WHEN** the post's address opens, but Ferry finds neither the post nor a known message
- **THEN** Ferry pauses the X account and offers to show X's page
