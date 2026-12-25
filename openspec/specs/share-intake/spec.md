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

### Requirement: Spotify tracks only
Ferry SHALL accept links to single posts, videos and tracks, and to posts and playlists that hold
several items. Spotify album, playlist, artist and show links SHALL be turned away with a message
that they are not supported yet.

#### Scenario: Spotify playlist shared
- **WHEN** a `https://open.spotify.com/playlist/...` link is shared
- **THEN** Ferry shows "Albums and playlists aren't supported yet" and closes

### Requirement: Unsupported link
When the download engine cannot extract any media from a link, Ferry SHALL tell the user the
link is not supported and close, without saving or sending anything.

#### Scenario: Plain web page shared
- **WHEN** the user shares a link to a page with no extractable video or audio
- **THEN** Ferry shows "This link isn't supported" and closes
