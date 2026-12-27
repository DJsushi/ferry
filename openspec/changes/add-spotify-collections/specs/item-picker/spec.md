# Spec Delta

## MODIFIED Requirements

### Requirement: Show all as a list
For links with seven or more items, the sheet SHALL offer "Show all", which opens a screen with all items as a list, each with
title, length, thumbnail and, where Ferry knows it, artist. "Done" and going back SHALL lead back to the sheet.
Picks SHALL be kept in both directions.

#### Scenario: Six items
- **WHEN** a post with six items is shared
- **THEN** the sheet shows the thumbnails without "Show all"

#### Scenario: Long playlist
- **WHEN** a playlist with 80 videos is shared and the user presses "Show all"
- **THEN** a screen shows a scrolling list with titles and lengths, with the picks unchanged

#### Scenario: Scrolled past the top
- **WHEN** the user drags or flings the list down although it is at its top
- **THEN** the list stays open

#### Scenario: Back to the sheet
- **WHEN** the user picks three items in the list and presses "Done" or goes back
- **THEN** the sheet shows with these picks and the choices made before

#### Scenario: Covers of a Spotify playlist
- **WHEN** the list of a Spotify playlist is shown
- **THEN** each song on screen gets the cover of its own album, and a song whose cover cannot be loaded keeps a plain box

## ADDED Requirements

### Requirement: Search in the list
The list SHALL have a search field that keeps only the items whose title or artist matches every typed word.
It SHALL ignore case and accents and forgive small typos.
Items that match exactly SHALL come first. The matched part SHALL be highlighted. Searching SHALL NOT change any pick or use the network.

#### Scenario: Artist with an accent
- **WHEN** the user types "beyonce" in a playlist with songs by Beyoncé
- **THEN** her songs are listed, with "Beyoncé" highlighted

#### Scenario: Typo
- **WHEN** the user types "midnigth"
- **THEN** "Midnight Parade" is found, with "Midnight" highlighted

#### Scenario: Title and artist together
- **WHEN** the user types "tide mira"
- **THEN** "Golden Tide" by Mira Holt is found, and other songs by Mira Holt are not

#### Scenario: Picked item hidden by the search
- **WHEN** the user has picked a song and searches for another one
- **THEN** the song stays picked and is still counted

#### Scenario: Keyboard
- **WHEN** the list opens
- **THEN** the keyboard stays closed until the user taps the search field, and closes when the user scrolls the list

#### Scenario: Nothing found
- **WHEN** no item matches
- **THEN** the list says so, and there is nothing to pick

### Requirement: Pick all
When a link holds several items, the sheet SHALL offer "Pick all", which picks every item. When all are picked, it SHALL offer "Pick none" in its place.
Both SHALL be there in the sheet and in the list, and work with a screen reader. During a search they SHALL only pick or unpick the items found, and say how many.

#### Scenario: Whole album
- **WHEN** an album with twelve songs is shared and the user presses "Pick all"
- **THEN** all twelve are picked and the button reads "Download 12" or "Send 12"

#### Scenario: During a search
- **WHEN** a search in a playlist finds eight songs and the user presses "Pick these 8"
- **THEN** these eight are picked in addition to the earlier picks

#### Scenario: Start over
- **WHEN** all items are picked and the user presses "Pick none"
- **THEN** no item is picked and the action button is disabled

#### Scenario: Single video
- **WHEN** a link with one video is shared
- **THEN** the sheet does not offer "Pick all"
