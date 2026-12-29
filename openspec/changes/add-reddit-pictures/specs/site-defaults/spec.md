# Spec Delta

## MODIFIED Requirements

### Requirement: Default skips the sheet
When the site has a default for the chosen action and the link holds one item, Ferry SHALL skip the
choice sheet and use the stored type, quality and format. When the link holds several items, the
sheet SHALL open with the stored choice filled in, so the user can pick. When the site only offers a
preview of the item, the sheet SHALL open in the same way.

#### Scenario: Save with a default
- **WHEN** reddit.com has a save default and the user shares a link to a Reddit post with one video to "Ferry Save"
- **THEN** no choice sheet opens and the download starts with the stored options

#### Scenario: Picture with a default for videos
- **WHEN** reddit.com has a save default of video in 720p and the user shares a post with one picture to "Ferry Save"
- **THEN** no choice sheet opens and the picture is saved as it is

#### Scenario: Reddit gallery with a default
- **WHEN** reddit.com has a save default and a gallery with five pictures is shared to "Ferry Save"
- **THEN** the sheet opens with the picker

#### Scenario: Several items
- **WHEN** instagram.com has a send default of 720p and a post with four videos is shared to "Ferry Send"
- **THEN** the sheet opens with the picker and 720p already chosen

#### Scenario: Profile link
- **WHEN** tiktok.com has a save default and a link to a TikTok profile with several videos is shared to "Ferry Save"
- **THEN** the sheet opens with the picker and the stored choice filled in

#### Scenario: Only a preview
- **WHEN** soundcloud.com has a save default and a track is shared of which only a preview is offered
- **THEN** the sheet opens with the stored choice filled in and says that it is a preview
