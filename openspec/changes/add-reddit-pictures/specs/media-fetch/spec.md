# Spec Delta

## MODIFIED Requirements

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

## ADDED Requirements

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
