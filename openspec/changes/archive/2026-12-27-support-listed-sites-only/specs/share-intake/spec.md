# Spec Delta

## MODIFIED Requirements

### Requirement: Unsupported link
Ferry SHALL only read links to the sites it names as supported: YouTube, YouTube Music, Instagram, X, Reddit, Spotify,
TikTok, Facebook and SoundCloud, with the short links that their apps share. For any other link it SHALL say at once,
without using the network, that the link is not supported, and close without saving or sending anything. It SHALL say and
do the same when it finds no media behind a link to a supported site.

#### Scenario: Plain web page shared
- **WHEN** the user shares a link to a news article
- **THEN** Ferry shows "This link isn't supported" and closes

#### Scenario: Site that only the download engine knows
- **WHEN** the user shares a link to a Vimeo video
- **THEN** Ferry shows "This link isn't supported" at once and closes

#### Scenario: No connection
- **WHEN** the phone is offline and the user shares a link to a site that is not supported
- **THEN** Ferry says that the link isn't supported, not that there is no network

#### Scenario: Address that only looks similar
- **WHEN** the user shares a link to `notreddit.com` or `reddit.com.example.org`
- **THEN** Ferry shows "This link isn't supported" and closes

#### Scenario: Supported site without media
- **WHEN** the user shares a TikTok photo post
- **THEN** Ferry shows "This link isn't supported" once it has looked, and closes
