# Spec Delta

## ADDED Requirements

### Requirement: TikTok videos
Ferry SHALL fetch public TikTok videos without an account, from full links and from the short links that the TikTok app
shares. A TikTok photo post SHALL be turned away as not supported.

#### Scenario: Public video
- **WHEN** a `https://www.tiktok.com/@<user>/video/<id>` link to a public video is saved
- **THEN** Ferry saves one video file with picture and sound

#### Scenario: Short link from the app
- **WHEN** a `https://vm.tiktok.com/<code>` link to a public video is shared
- **THEN** Ferry reads the same video as from its full link

#### Scenario: Photo post
- **WHEN** a `https://www.tiktok.com/@<user>/photo/<id>` link is shared
- **THEN** Ferry shows "This link isn't supported" and closes

### Requirement: Facebook videos
Ferry SHALL fetch public Facebook videos and reels without an account. The title SHALL NOT start with the numbers of
views and reactions that Facebook puts there.

#### Scenario: Link shared from the Facebook app
- **WHEN** a `https://www.facebook.com/share/r/<code>`, `https://www.facebook.com/share/v/<code>` or `https://fb.watch/<code>` link to a public video is shared
- **THEN** Ferry reads the same video as from its full link

#### Scenario: Title with numbers
- **WHEN** Facebook names a reel "9.9K views · 339 reactions | Cats | Dogs"
- **THEN** the sheet and the file name say "Cats | Dogs"

#### Scenario: Title that only looks similar
- **WHEN** a video is named "Best views | Alps"
- **THEN** the title stays as it is

#### Scenario: Video without technical details
- **WHEN** Facebook does not tell the codecs and the size of a video
- **THEN** the sheet still offers it as a video

#### Scenario: Video for friends only
- **WHEN** a link to a Facebook video that needs a login is shared
- **THEN** Ferry reports that the content is private or needs a login

### Requirement: SoundCloud tracks and sets
Ferry SHALL fetch public SoundCloud tracks as audio only. For a set, the picker SHALL show each track's title, cover and
length as SoundCloud gives them. A track that is picked from a set SHALL count as the same item as when it is shared by
itself.

#### Scenario: Single track
- **WHEN** a link to a public track is shared
- **THEN** the sheet offers audio qualities and formats, and no video

#### Scenario: Link shared from the SoundCloud app
- **WHEN** a `https://on.soundcloud.com/<code>` link to a public track or set is shared
- **THEN** Ferry reads the same as from the full link

#### Scenario: Set with six tracks
- **WHEN** a set with six tracks is shared
- **THEN** the picker shows six covers with lengths, and each tile has its track's title for a screen reader

#### Scenario: No details from SoundCloud
- **WHEN** SoundCloud does not answer the question for a set's details
- **THEN** the picker still shows every track, with names made from the tracks' addresses

#### Scenario: Track downloaded before
- **WHEN** a track was saved from its own link and then its set is shared
- **THEN** that track counts as already downloaded

### Requirement: SoundCloud previews marked
When SoundCloud only offers a preview of a track, the sheet SHALL say so before the download.

#### Scenario: Only a preview
- **WHEN** a track is shared for which SoundCloud only offers 30 seconds
- **THEN** the sheet says that only a preview is available, and the user can still download it

#### Scenario: Preview among full tracks
- **WHEN** a picked track of a set is a preview and another is not
- **THEN** the sheet says that some of the picked tracks are only previews
