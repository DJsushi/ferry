# Spec Delta

## ADDED Requirements

### Requirement: Several files handed on together
When several items were picked for a send, Ferry SHALL open the Android share menu once, with all
fetched files and a media type that covers them, after the last one is ready.

#### Scenario: Two videos and a photo
- **WHEN** two videos and a photo sent through "Ferry Send" are ready
- **THEN** the share menu opens once with all three files, for apps that accept photos and videos together

### Requirement: Saved photos in shared media
Saved photos SHALL appear in the device's photo library, in a "Ferry" folder, visible to other apps.

#### Scenario: Photo saved
- **WHEN** a photo from a post is saved
- **THEN** the file is in `Pictures/Ferry` and shows up in the gallery
