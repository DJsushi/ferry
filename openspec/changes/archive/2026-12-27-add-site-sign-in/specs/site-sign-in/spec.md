# Spec Delta

## Purpose

An optional login for a site, so that Ferry can fetch posts that the user's own account can see, and the rules for when
Ferry may use that account. Instagram is the first site.

## ADDED Requirements

### Requirement: Sign in on the site's own page
Ferry SHALL let the user sign in to Instagram on Instagram's own page, shown inside Ferry, from the settings and from a
share that needs it. Ferry SHALL show the address of the page's site, and SHALL NOT read or store the password.

#### Scenario: Sign in from the settings
- **WHEN** the user opens the sign-in from the settings and signs in on Instagram's page
- **THEN** the page closes and the settings show Instagram as signed in

#### Scenario: Leaving the page
- **WHEN** the user goes back before signing in
- **THEN** Ferry is not signed in and the settings say so

### Requirement: Login stays on the phone
Ferry SHALL keep the login only in the private storage of the browser view that the user signed in with. It SHALL NOT
hand it to another part of Ferry, such as the download engine. It SHALL send it only to the site it belongs to, and
SHALL keep it out of Android's backups and out of transfers to another phone. It SHALL NOT write it to the log.

#### Scenario: New phone
- **WHEN** Ferry's data is restored on another phone
- **THEN** the site defaults are there and Ferry is not signed in

#### Scenario: Files of a private post
- **WHEN** Ferry downloads the photos and videos of a post that it read with the account
- **THEN** these requests carry no login

#### Scenario: Link of another site
- **WHEN** the user is signed in to Instagram and shares a YouTube link
- **THEN** the Instagram login is not sent anywhere

### Requirement: Sign out
The settings SHALL let the user sign out of a site. Signing out SHALL delete that site's login from the phone and
turn the warning for that site back on.

#### Scenario: Signed out
- **WHEN** the user signs out of Instagram and then shares a private post
- **THEN** Ferry uses no account and offers to sign in

### Requirement: First without the account
Ferry SHALL read an Instagram post or reel without the account first, and offer the account only when the answer is
that a login is needed. It SHALL NOT use the account for a link that can be read without it.

#### Scenario: Public post while signed in
- **WHEN** the user is signed in and shares a public post that Instagram shows to everyone
- **THEN** the sheet opens as usual, without a warning and without any request through the account

#### Scenario: Another reason for the failure
- **WHEN** a post cannot be read because there is no network
- **THEN** Ferry reports that and does not offer the account

#### Scenario: Link that this version does not support with a login
- **WHEN** the user is signed in and shares a link to an Instagram story that needs a login
- **THEN** Ferry reports that the content is private or needs a login, as before

### Requirement: Read the post's own page
With the account, Ferry SHALL only open the shared post's normal page, as Instagram shows it to a signed-in visitor, and
take the photos and videos from what that page holds. It SHALL open at most one such page per share and one at a time,
and SHALL NOT try again by itself. It SHALL offer the qualities that the page holds, as for a public post. It SHALL NOT pose as Instagram's app or as another browser.

#### Scenario: Post with several videos
- **WHEN** the user agrees to use the account for a post with five videos and saves all of them
- **THEN** the post's page was opened once, and Ferry itself requested nothing else through the account

#### Scenario: Best quality
- **WHEN** the page offers a video as a file of 720x960 and in its manifest as 1080x1440
- **THEN** the sheet offers 1080p, and the download has picture and sound

#### Scenario: Page does not load
- **WHEN** the page has not loaded in time
- **THEN** Ferry reports that, and does not open it again unless the user shares the link again

#### Scenario: Addresses expired
- **WHEN** the user shares a post again that was read with the account days ago, chooses "Try", and picks an item that Ferry no longer has
- **THEN** Ferry opens the post's page once to get new addresses

#### Scenario: Job started again
- **WHEN** Android stops a job that has already used its page, and runs it again after the addresses expired
- **THEN** the job ends without opening the page, and Ferry says that the link has to be shared again

### Requirement: Stop at the first sign of trouble
When the account leads to any page other than the post, its owner's profile or the login, such as a warning or a request to confirm something,
Ferry SHALL pause the account: it SHALL NOT use it again, SHALL turn the warning for that site back on, and SHALL
offer to show Instagram's page. The settings SHALL show that the account is paused. The pause SHALL end once the user has
opened that page from Ferry.

#### Scenario: Instagram suspects automated use
- **WHEN** the post's address leads to a page where Instagram asks for a confirmation
- **THEN** Ferry says that Instagram wants the user's attention and offers to open its page, and nothing is downloaded

#### Scenario: Next share while paused
- **WHEN** the account is paused and the user shares another post that needs a login
- **THEN** Ferry opens nothing with the account and offers to show Instagram's page

#### Scenario: After the user looked at it
- **WHEN** the user opened Instagram's page from Ferry, closed it, and shares a post that needs a login
- **THEN** Ferry shows the warning, even if it was turned off before

### Requirement: Offer to sign in
When a post or reel needs a login and the user is not signed in to Instagram, the sheet SHALL offer to sign in. After
signing in, the same share SHALL go on without sharing the link again.

#### Scenario: Sign in during a share
- **WHEN** the user shares a private post, takes the offer and signs in
- **THEN** the sheet is still there and shows the warning for this post

#### Scenario: Offer declined
- **WHEN** the user closes the sheet instead
- **THEN** the share ends and nothing is downloaded

### Requirement: Warning before the account is used
Before the first request through the account, Ferry SHALL ask whether to try with it. The question SHALL say that this
works only if the account can see the post, that Instagram can see Ferry's name and may restrict or ban the account, and
that a second account is safer. It SHALL NOT claim that the post is private. A yes SHALL cover the whole share, including its download.

#### Scenario: Yes
- **WHEN** the user chooses "Try" and the account can see the post
- **THEN** the sheet shows the post and its choices, and the download asks nothing more

#### Scenario: No
- **WHEN** the user chooses "Cancel"
- **THEN** the share ends without any request through the account

#### Scenario: Next post
- **WHEN** the user said yes for one post and shares another one that needs a login
- **THEN** Ferry asks again

### Requirement: Turn the warning off
The warning SHALL have a tick box "Don't ask again" for its site, which counts only together with "Try". The settings
SHALL show whether Ferry asks for that site and let the user change it.

#### Scenario: Ticked
- **WHEN** the user ticks the box, chooses "Try" and later shares another post that needs a login
- **THEN** Ferry uses the account without asking

#### Scenario: Ticked and cancelled
- **WHEN** the user ticks the box and chooses "Cancel"
- **THEN** Ferry asks again the next time

#### Scenario: Turned back on
- **WHEN** the user turns the question back on in the settings
- **THEN** the next post that needs a login shows the warning

### Requirement: Background jobs do not ask
A job without a sheet on the screen SHALL NOT use the account unless the user said yes for this share or turned the
warning off, and SHALL NOT use a paused account. Otherwise it SHALL stop with the notification "Ferry can't read this
post without signing in". Tapping it SHALL open the offer or the warning for the same link and action.

#### Scenario: Save with a site default
- **WHEN** instagram.com has a save default and the user shares a private post to "Ferry Save"
- **THEN** nothing is saved, the notification appears, and a tap on it opens the warning

#### Scenario: Yes after the notification
- **WHEN** the user then chooses "Try" and the account can see the post, which holds one item
- **THEN** Ferry saves it with the stored default

#### Scenario: Warning turned off
- **WHEN** the warning is off for Instagram and the same post is shared
- **THEN** the save runs through without a question

### Requirement: Account cannot help
When the try with the account fails, Ferry SHALL say why: the account cannot see the post, the login is no longer valid,
Ferry could not read Instagram's page, or the usual reason such as no network. For an invalid login it SHALL offer to sign in again.

#### Scenario: Account does not follow the owner
- **WHEN** the user chooses "Try" for a post of a private account that their account does not follow, and Instagram shows the owner's profile
- **THEN** Ferry says that the account can't see this post, and that the user may not follow this person or the post was removed, and does not pause the account

#### Scenario: Login expired
- **WHEN** Instagram no longer accepts the stored login
- **THEN** Ferry says that the user has been signed out of Instagram and offers to sign in
