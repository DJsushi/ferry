# site-defaults Specification

## Purpose

Stored choices per site and per action that let a share run without the bottom sheet, and the
settings screen where the user reviews, edits and removes them.

## Requirements

### Requirement: Default keyed by site and action
A site default SHALL belong to one site and one action (save or send). A default for one
action SHALL NOT apply to the other action, and there is no inheritance between them.

#### Scenario: Save default only
- **WHEN** reddit.com has a save default and no send default, and the user shares a Reddit link to "Ferry Send"
- **THEN** the bottom sheet opens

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

### Requirement: Unavailable stored quality
When the stored quality is not available for an item, Ferry SHALL use the nearest lower quality
the item offers, or the lowest one if none is lower. When the stored type is video and the
item has no video, Ferry SHALL fetch audio with the item's best quality.

#### Scenario: Stored 1080p, item has 720p
- **WHEN** the stored default is video 1080p and the item is only available up to 720p
- **THEN** Ferry fetches 720p

### Requirement: Settings screen lists defaults
Ferry, opened from the launcher, SHALL offer a settings screen that lists every stored default,
grouped by site, with its action, type, quality and format. It SHALL show an empty state when
there are none.

#### Scenario: Two defaults for one site
- **WHEN** reddit.com has a save default and a send default
- **THEN** the settings screen shows one reddit.com group with a Save row and a Send row

### Requirement: Edit and remove a default
The user SHALL be able to edit a stored default with the same choices the sheet offers, and to
remove it. After removal, the next share for that site and action opens the sheet.

#### Scenario: Default removed
- **WHEN** the user removes the (reddit.com, save) default and then shares a Reddit link to "Ferry Save"
- **THEN** the bottom sheet opens

### Requirement: Defaults survive restarts and updates
Stored defaults SHALL persist across app restarts, device reboots and app updates.

#### Scenario: After reboot
- **WHEN** the device reboots after a default was stored
- **THEN** the default still applies to the next share
