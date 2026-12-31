## MODIFIED Requirements

### Requirement: Pick one or more
The user SHALL be able to pick up to 100 items, photos and videos mixed. Where the link points at one of its
items, as a link to a story does, that one SHALL be picked when the sheet opens. Elsewhere no item SHALL be picked where the sheet offers
"Show all", and otherwise the first one. The action button SHALL say how many are picked, and SHALL be
disabled when none are.

#### Scenario: Two of five
- **WHEN** the user picks the first and third of five items
- **THEN** the button reads "Send 2" and only those two are fetched

#### Scenario: Nothing picked
- **WHEN** the user unpicks the last picked item
- **THEN** the button is disabled

#### Scenario: Post with five photos opens
- **WHEN** a post with five photos is shared
- **THEN** the first one is picked

#### Scenario: Playlist opens
- **WHEN** a playlist with 80 videos is shared
- **THEN** none is picked and the button is disabled

#### Scenario: Story opens
- **WHEN** a link to the third part of a story with five parts is shared
- **THEN** the third one is picked
