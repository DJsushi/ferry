# Spec Delta

## MODIFIED Requirements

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
