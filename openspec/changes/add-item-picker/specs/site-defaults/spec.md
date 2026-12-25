# Spec Delta

## MODIFIED Requirements

### Requirement: Default skips the sheet
When the site has a default for the chosen action and the link holds one item, Ferry SHALL skip the
choice sheet and use the stored type, quality and format. When the link holds several items, the
sheet SHALL open with the stored choice filled in, so the user can pick.

#### Scenario: Save with a default
- **WHEN** reddit.com has a save default and the user shares a Reddit link to "Ferry Save"
- **THEN** no choice sheet opens and the download starts with the stored options

#### Scenario: Several items
- **WHEN** instagram.com has a send default of 720p and a post with four videos is shared to "Ferry Send"
- **THEN** the sheet opens with the picker and 720p already chosen
