# Spec Delta

## ADDED Requirements

### Requirement: Wait for the connection
When a download fails or cannot start while the phone has no internet connection, Ferry SHALL wait for it and say so, in the notification, in the sheet and in its list. Once the connection is back
Ferry SHALL go on with the same item. After ten minutes without a connection it SHALL give up and report the items that are left as failed for that reason, without trying each. The user SHALL
be able to cancel while Ferry waits. When there is a connection, a failure SHALL be reported as before.

#### Scenario: Tunnel
- **WHEN** the connection drops during the 20th of 50 songs and is back after two minutes
- **THEN** Ferry says that it waits for the connection, then goes on with the 20th song, and all 50 are saved

#### Scenario: Connection stays away
- **WHEN** the connection drops during the 20th of 50 songs and does not come back
- **THEN** after ten minutes 19 are saved, and 31 are listed as failed because there is no internet connection

#### Scenario: Cancelled while waiting
- **WHEN** the user presses "Cancel" while Ferry waits
- **THEN** the download ends as with any other cancel

### Requirement: Stop when the site refuses
When a site refuses five items of a share in a row because it takes Ferry for a bot or limits the number of requests, Ferry SHALL ask it for no more items of that share. The items left SHALL be
reported as failed for that reason. Those that Ferry has already downloaded before SHALL still be saved or sent. Ferry SHALL NOT try to get around such a refusal.

#### Scenario: Blocked in the middle
- **WHEN** YouTube refuses songs 31 to 35 of 100 in this way
- **THEN** Ferry stops asking, 30 songs are saved, and 70 are listed as failed because YouTube refuses for now

#### Scenario: Now and then
- **WHEN** YouTube refuses songs 10 and 20 of 50 and sends the others
- **THEN** Ferry goes on to the end, and two are listed as failed

## MODIFIED Requirements

### Requirement: Fetch errors reported
When a fetch fails, Ferry SHALL tell the user in plain words why, distinguishing at least: no
network, content private or needs a login, content removed or unavailable, the site refusing Ferry for now, and the site's
extractor being broken. Where Ferry supports signing in, it SHALL offer that instead of only reporting
that a login is needed.

#### Scenario: Private post
- **WHEN** the shared link points to a private Instagram post and the user is not signed in
- **THEN** Ferry says that it can't read the post without signing in, and offers to sign in

#### Scenario: Private content elsewhere
- **WHEN** the shared link points to a private YouTube video
- **THEN** Ferry reports that the content is private or needs a login

#### Scenario: Taken for a bot
- **WHEN** YouTube answers "Sign in to confirm you're not a bot"
- **THEN** Ferry says that YouTube refuses downloads for now and to try again later, and does not say that the content is private
