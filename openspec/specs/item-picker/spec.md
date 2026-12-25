# item-picker Specification

## Purpose

Lets the user choose which items of a post or playlist to fetch when a link holds more than one,
without leaving the share sheet.

## Requirements

### Requirement: Items shown in the sheet
When a link holds several items, the sheet SHALL show their thumbnails in the post's order where the
single preview is otherwise shown, and how many of them are picked. A link with one item SHALL show
the sheet without a picker.

#### Scenario: Carousel with five items
- **WHEN** an Instagram post with five items is shared
- **THEN** the sheet shows five thumbnails in the post's order and "1 of 5"

#### Scenario: Single video
- **WHEN** a link with one video is shared
- **THEN** the sheet shows its preview and no picker

### Requirement: Pick one or more
The user SHALL be able to pick any number of items, photos and videos mixed. The first item SHALL be
picked when the sheet opens. The action button SHALL say how many are picked, and SHALL be disabled
when none are.

#### Scenario: Two of five
- **WHEN** the user picks the first and third of five items
- **THEN** the button reads "Send 2" and only those two are fetched

#### Scenario: Nothing picked
- **WHEN** the user unpicks the last picked item
- **THEN** the button is disabled

### Requirement: Show all as a list
For links with seven or more items, the sheet SHALL offer "Show all", which shows the items as a list with
title, length and thumbnail inside the same sheet. Picks SHALL be kept when switching between the
two views. Scrolling the list SHALL NOT close the sheet.

#### Scenario: Six items
- **WHEN** a post with six items is shared
- **THEN** the sheet shows the thumbnails without "Show all"

#### Scenario: Long playlist
- **WHEN** a playlist with 80 videos is shared and the user presses "Show all"
- **THEN** the same sheet shows a scrolling list with titles and lengths, with the picks unchanged

#### Scenario: Scrolled past the top
- **WHEN** the user drags or flings the list down although it is at its top
- **THEN** the sheet stays where it is

### Requirement: One choice for all picks
The chosen type, quality and format SHALL apply to every picked video. An item without the chosen
quality SHALL get the nearest lower one it has, or its lowest. Photos SHALL be fetched as they are.

#### Scenario: Mixed qualities
- **WHEN** 1080p is chosen and one of two picked videos has at most 720p
- **THEN** one file is 1080p and the other 720p

#### Scenario: Only photos picked
- **WHEN** only photos are picked
- **THEN** the sheet offers no type, quality or format

### Requirement: Some items fail
When some picked items cannot be fetched, Ferry SHALL deliver the others and say how many failed.
When all fail, it SHALL give the reason, as for a single item.

#### Scenario: One of three fails
- **WHEN** three items are picked and one is no longer available
- **THEN** the other two are delivered and Ferry says that one failed
