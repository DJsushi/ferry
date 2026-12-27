# share-intake Specification

## Purpose

Receives links that other apps share to Ferry, works out which action the user picked and
which site the link belongs to, and turns away text Ferry cannot handle.

## Requirements

### Requirement: Two share entries
Ferry SHALL appear in the Android share menu as two entries, "Ferry Save" and "Ferry Send". The
entry the user picks SHALL fix the action (save or send) for that share; nothing later in the
flow asks for it again.

#### Scenario: User picks Ferry Save
- **WHEN** the user shares a link and picks "Ferry Save"
- **THEN** Ferry handles the share with the save action

#### Scenario: User picks Ferry Send
- **WHEN** the user shares a link and picks "Ferry Send"
- **THEN** Ferry handles the share with the send action

### Requirement: Shared text only
Ferry SHALL offer its entries for shared plain text only. It SHALL NOT offer them when an app
shares images, videos or other files.

#### Scenario: App shares a photo
- **WHEN** an app shares an image file
- **THEN** neither Ferry entry is offered in the share menu

### Requirement: Link found inside shared text
Ferry SHALL take the first http or https link from the shared text, ignoring any words around
it.

#### Scenario: Link wrapped in a sentence
- **WHEN** the shared text is "Check out this song https://open.spotify.com/track/abc?si=x"
- **THEN** Ferry uses `https://open.spotify.com/track/abc?si=x` as the link

#### Scenario: Text without a link
- **WHEN** the shared text contains no http or https link
- **THEN** Ferry shows a short "No link found" message and closes without opening the sheet

### Requirement: Site of a link
Ferry SHALL name the site of a link by its host, lower-cased, without a leading `www.` or `m.`
label, so that the same site shared from an app or a browser gets the same site defaults.

#### Scenario: Mobile and desktop links
- **WHEN** the links `https://m.reddit.com/r/x/comments/1` and `https://www.reddit.com/r/x/comments/1` are shared
- **THEN** both are treated as site `reddit.com`

#### Scenario: YouTube Music kept apart from YouTube
- **WHEN** a `https://music.youtube.com/watch?v=x` link is shared
- **THEN** it is treated as site `music.youtube.com`, not `youtube.com`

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

### Requirement: Links with one or several items
Ferry SHALL accept links to single posts, videos and tracks, and to posts, playlists, albums and sets that hold several items. On Spotify it SHALL accept
links to tracks, albums, playlists and artists. Links to Spotify shows and episodes SHALL be turned away at once, without using the network, with a
message that podcasts are not supported.

#### Scenario: Spotify playlist shared
- **WHEN** a `https://open.spotify.com/playlist/...` link is shared
- **THEN** the sheet opens with the songs of the playlist

#### Scenario: Spotify link with a language
- **WHEN** a `https://open.spotify.com/intl-de/album/...?si=x` link is shared
- **THEN** the sheet opens with the songs of the album

#### Scenario: Podcast shared
- **WHEN** a `https://open.spotify.com/show/...` or `https://open.spotify.com/episode/...` link is shared
- **THEN** Ferry shows "Podcasts aren't supported" and closes
