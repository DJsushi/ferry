# media-fetch Specification

## Purpose

Fetching the audio or video behind a link with the chosen type, quality and format, producing
a tagged file, reporting progress and errors, and keeping the download engine current.

## Requirements

### Requirement: Fetch with chosen options
Ferry SHALL fetch the item behind the link as the chosen type, at the chosen quality, in the
chosen format, producing one file.

#### Scenario: Video 720p MP4
- **WHEN** the user chooses video, 720p, MP4
- **THEN** Ferry produces one MP4 file with video at 720p height and its audio track

#### Scenario: Audio MP3 192
- **WHEN** the user chooses audio, 192 kbit/s, MP3
- **THEN** Ferry produces one MP3 file at 192 kbit/s

### Requirement: Separate streams joined
When a site serves video and audio as separate streams, Ferry SHALL join them into one file so
the result has both picture and sound.

#### Scenario: Reddit video
- **WHEN** a Reddit video whose picture and sound are served separately is fetched as video
- **THEN** the resulting file plays with both picture and sound

### Requirement: Reddit without an account
Ferry SHALL fetch the videos, pictures and GIFs of public Reddit posts without a Reddit account, including links shared
from the Reddit app as `/r/<sub>/s/<code>` short links. A post that holds several SHALL give all of them, in the order in which
the post shows them, each once.

#### Scenario: Public video from the Reddit app
- **WHEN** a `https://www.reddit.com/r/<sub>/s/<code>` link to a public video post is shared
- **THEN** Ferry fetches the video with sound without asking for a login

#### Scenario: Picture
- **WHEN** a post with one picture is saved
- **THEN** Ferry saves the picture as it was uploaded, not the smaller copy that the page shows

#### Scenario: GIF
- **WHEN** a post with a GIF is saved
- **THEN** the saved file still moves

#### Scenario: Gallery
- **WHEN** a gallery with 20 pictures is shared
- **THEN** the picker shows all 20 in the gallery's order

#### Scenario: Gallery with a GIF
- **WHEN** a gallery holds pictures and GIFs
- **THEN** the picker shows both, and the GIFs are fetched as GIFs

#### Scenario: Pictures and videos in a text
- **WHEN** a text post or a poll with a picture and two videos in its text is shared
- **THEN** the picker shows the picture and both videos in the order of the text, and not the videos' preview pictures

#### Scenario: One video cannot be read
- **WHEN** one of two videos of a post cannot be read
- **THEN** the picker still shows both, and the one is reported as failed when it is downloaded

#### Scenario: Crosspost
- **WHEN** a crosspost of a gallery is shared
- **THEN** Ferry reads the pictures of the gallery

#### Scenario: Adult content
- **WHEN** a public post that Reddit marks as adult content is shared
- **THEN** Ferry reads it like any other

#### Scenario: Post without a Reddit video
- **WHEN** a shared Reddit post has no video, picture or GIF either, but only text or a link to a page that Ferry does not read
- **THEN** Ferry shows "This link isn't supported" and closes

#### Scenario: Post that was removed
- **WHEN** the pictures of a shared gallery were deleted
- **THEN** Ferry shows "This link isn't supported" and closes

#### Scenario: Video downloaded before
- **WHEN** a Reddit video was saved with an earlier version of Ferry and its post is shared again
- **THEN** it counts as already downloaded

### Requirement: Audio files tagged
Audio files SHALL carry title, artist and cover art when the source provides them. For music
resolved from a Spotify link, the tags SHALL come from the Spotify track (title, artists,
album, track number, release year, cover).

#### Scenario: Spotify-resolved track
- **WHEN** a Spotify track is fetched as MP3
- **THEN** the file's title, artist, album, track number, year and cover match the Spotify track

#### Scenario: Album in a music app
- **WHEN** all songs of a Spotify album were saved
- **THEN** a music app that sorts by track number lists them in the album's order

### Requirement: File name
The file name SHALL be built from the item's title (and artist, for audio), with characters
that are not allowed in file names replaced, and SHALL NOT overwrite an existing file.

#### Scenario: Title with a slash
- **WHEN** an item titled "AC/DC - Back In Black" is saved
- **THEN** the file name contains no slash and no existing file is replaced

### Requirement: Progress and cancel
Ferry SHALL show progress while it fetches and SHALL let the user cancel. A cancelled fetch
SHALL leave no partial file behind. In a save of several items, a cancel SHALL keep the items that were
already fetched completely.

#### Scenario: User cancels
- **WHEN** the user cancels a fetch halfway
- **THEN** the fetch stops and no partial file remains in shared storage or the cache

#### Scenario: Save of several items cancelled
- **WHEN** the user cancels a save while the fifth of ten videos is being fetched
- **THEN** the first four stay in the gallery, and nothing of the fifth remains

#### Scenario: Send of several items cancelled
- **WHEN** the user cancels a send while the fifth of ten videos is being fetched
- **THEN** no file of that send remains, except those of earlier shares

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

### Requirement: Engine stays current
Ferry SHALL check for a newer stable version of its download engine at most once a day, install
it without an app update, and offer a manual "Update now" in settings. A failed update SHALL
leave the current engine working.

#### Scenario: Daily check finds an update
- **WHEN** a newer stable engine version exists and the last check was over a day ago
- **THEN** Ferry installs it and uses it for the next fetch

#### Scenario: Update fails
- **WHEN** the engine update download fails
- **THEN** Ferry keeps using the version it had

### Requirement: Update button follows the newest version
When the user opens the settings, Ferry SHALL ask which stable version of its download engine is the
newest, and enable "Update now" only if that is newer than the installed one. It SHALL say so when the
newest version is already there. While the answer is not known, the button SHALL be disabled.

#### Scenario: Newer version exists
- **WHEN** the user opens the settings and a newer stable engine version exists
- **THEN** "Update now" can be pressed

#### Scenario: Already the newest
- **WHEN** the user opens the settings and the installed engine is the newest
- **THEN** "Update now" is disabled and the settings say that this is the newest version

#### Scenario: No connection
- **WHEN** the user opens the settings without an internet connection
- **THEN** "Update now" is disabled

#### Scenario: After an update
- **WHEN** the user pressed "Update now" and the update was installed
- **THEN** the button is disabled again and the settings show the new version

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

### Requirement: Engine prepared ahead
Ferry SHALL prepare its download engine in the background, so that links do not wait for work that is the same every
time. It SHALL do so once for each engine version: after Ferry was installed, and after each engine update. Preparing
SHALL NOT change what the engine can read, and a link SHALL never depend on it.

#### Scenario: After an engine update
- **WHEN** Ferry has installed a newer engine version
- **THEN** it prepares that version without the user doing anything, and the settings show the same version as before preparing

#### Scenario: Already prepared
- **WHEN** Ferry starts, or checks for an engine update and finds none, and the engine is prepared
- **THEN** it does not prepare it again

#### Scenario: Link shared while preparing
- **WHEN** the user shares a link while the engine is being prepared
- **THEN** the link is read and downloaded as usual

#### Scenario: Preparing fails or is interrupted
- **WHEN** the storage is full or Android stops Ferry while the engine is being prepared
- **THEN** the engine keeps working as before, and Ferry tries again later, at the latest when it is started the next time

#### Scenario: Ferry update with another Python version
- **WHEN** an update of Ferry brings another Python version than the one the engine was prepared with
- **THEN** links still work, and Ferry prepares the engine again when it is started

### Requirement: Link read once
When Ferry has just read a link for the sheet, the download SHALL use that reading. When the reading is too old or the
site no longer accepts its addresses, Ferry SHALL read the link again by itself, without telling the user.

#### Scenario: Download right after the sheet
- **WHEN** the user presses the sheet's button for a link that was just read
- **THEN** the download starts without reading the link again, and the file is the same as with a second reading

#### Scenario: Address no longer accepted
- **WHEN** the site refuses the addresses of the earlier reading
- **THEN** Ferry reads the link again and the download succeeds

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

### Requirement: Reddit posts that link elsewhere
When a Reddit post is a link to a picture on another server, Ferry SHALL fetch that picture, and if it is no longer there, the copy that
Reddit shows. When a Reddit post is a link to a site that Ferry reads, Ferry SHALL read that link as if it had been shared
itself. Links inside the text of a post SHALL NOT be followed.

#### Scenario: Picture on Imgur
- **WHEN** a post that links to `https://i.imgur.com/<code>.jpg` is saved
- **THEN** Ferry saves that picture

#### Scenario: Picture gone from its server
- **WHEN** the server of the linked picture answers that it is not there, and Reddit still shows it
- **THEN** Ferry saves Reddit's copy

#### Scenario: YouTube video
- **WHEN** a post that links to a YouTube video is shared, and that video was saved from YouTube before
- **THEN** the sheet shows the video, and it counts as already downloaded

#### Scenario: Link in a text
- **WHEN** a text post without media of its own mentions a YouTube video
- **THEN** Ferry shows "This link isn't supported" and closes

### Requirement: Kinds of Reddit links
Ferry SHALL read a post from its full address, from `https://redd.it/<id>`, `https://www.reddit.com/gallery/<id>` and
`https://www.reddit.com/comments/<id>`. It SHALL read a single picture from its address on `i.redd.it` or `preview.redd.it`, also inside
`https://www.reddit.com/media?url=<address>`.

#### Scenario: Short address
- **WHEN** a `https://redd.it/<id>` link to a gallery is shared
- **THEN** Ferry reads the same pictures as from the full address

#### Scenario: Address of a preview
- **WHEN** a `https://preview.redd.it/<name>?width=640&…` link is saved
- **THEN** Ferry saves the picture as it was uploaded
