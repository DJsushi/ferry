# Spec Delta

## MODIFIED Requirements

### Requirement: Fetch errors reported
When a fetch fails, Ferry SHALL tell the user in plain words why, distinguishing at least: no
network, content private or needs a login, content removed or unavailable, and the site's
extractor being broken. Where Ferry supports signing in, it SHALL offer that instead of only reporting
that a login is needed.

#### Scenario: Private post
- **WHEN** the shared link points to a private Instagram post and the user is not signed in
- **THEN** Ferry says that it can't read the post without signing in, and offers to sign in

#### Scenario: Private content elsewhere
- **WHEN** the shared link points to a private YouTube video
- **THEN** Ferry reports that the content is private or needs a login
