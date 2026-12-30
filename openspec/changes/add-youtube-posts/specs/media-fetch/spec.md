## ADDED Requirements

### Requirement: YouTube posts
Ferry SHALL fetch the photos of public YouTube posts, shared as `https://youtube.com/post/<id>`, without an account, in their original size
and uncropped. A post that holds several SHALL give all of them in the order of the post. A post with a video SHALL be read as if the video's
own link had been shared.

#### Scenario: Post with one photo
- **WHEN** a link to a post with one photo is shared to "Ferry Save"
- **THEN** the photo is saved in its original size, not cropped to a square

#### Scenario: Post with several photos
- **WHEN** a link to a post with 10 photos is shared
- **THEN** the picker offers 10 photos in the order of the post

#### Scenario: Post with a video
- **WHEN** a link to a post that shows a video is shared
- **THEN** the sheet offers that video, as for its own link

#### Scenario: Post without photo or video
- **WHEN** a link to a post with only text or a poll is shared
- **THEN** Ferry shows "This link isn't supported"

#### Scenario: Deleted post
- **WHEN** a link to a post that no longer exists is shared
- **THEN** Ferry shows "This content was removed or isn't available"

#### Scenario: Post shared again
- **WHEN** a photo of a post was saved and the post is shared again from the app, with other parameters in the link
- **THEN** Ferry knows that the photo was already downloaded
