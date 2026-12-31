## MODIFIED Requirements

### Requirement: First without the account
Ferry SHALL read an Instagram post or reel without the account first, and offer the account only when the answer is
that a login is needed. It SHALL NOT use the account for a link that can be read without it. Stories, which Instagram shows to nobody
without an account, SHALL be the exception: Ferry SHALL offer the account for them at once.

#### Scenario: Public post while signed in
- **WHEN** the user is signed in and shares a public post that Instagram shows to everyone
- **THEN** the sheet opens as usual, without a warning and without any request through the account

#### Scenario: Another reason for the failure
- **WHEN** a post cannot be read because there is no network
- **THEN** Ferry reports that and does not offer the account

#### Scenario: Link that this version does not support with a login
- **WHEN** the user is signed in and shares a link to an Instagram highlight that needs a login
- **THEN** Ferry reports that the content is private or needs a login, as before

## ADDED Requirements

### Requirement: Instagram stories
Ferry SHALL fetch the photos and videos of a shared Instagram story with the user's account, by the same rules as for a post that needs a login:
the question before it, one page per share, the pause at the first sign of trouble, and files downloaded without the login. It SHALL NOT press anything on the story's page.

#### Scenario: Photo story
- **WHEN** the user is signed in, shares a story whose only part is a photo, and chooses "Try"
- **THEN** the sheet shows this photo

#### Scenario: Video story
- **WHEN** the user is signed in, shares a story whose only part is a video, and chooses "Try"
- **THEN** the sheet offers it with the qualities that the page holds, and the download has picture and sound

#### Scenario: Not signed in
- **WHEN** the user shares a story and is not signed in to Instagram
- **THEN** the sheet offers to sign in, and goes on with the question for this story afterwards

#### Scenario: Story is over
- **WHEN** the story was online more than 24 hours ago, and the account opens its page
- **THEN** Ferry says that it was removed or isn't available, and does not pause the account

#### Scenario: Shared again
- **WHEN** a story that was downloaded is shared again from the app, with other parameters in the link
- **THEN** Ferry knows it and does not open its page again

### Requirement: All parts of a story
For a link to one part of a story Ferry SHALL offer all parts that this page holds, in their order, with the part that the link points at picked, also where there are so many that the sheet offers "Show all". A job that cannot ask SHALL take that part.

#### Scenario: One of several parts
- **WHEN** the user shares the third of five parts of a story and chooses "Try"
- **THEN** the picker shows all five, only the third is picked, and the page was opened once

#### Scenario: Long story
- **WHEN** the shared part is the fifteenth of twenty
- **THEN** it is picked and in view, and so is the one before it

#### Scenario: Shared part is gone
- **WHEN** the page holds other parts of the story, but no longer the shared one
- **THEN** Ferry says that it was removed or isn't available, and offers none of the others
