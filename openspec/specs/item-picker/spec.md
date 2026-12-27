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
The user SHALL be able to pick any number of items, photos and videos mixed. Where the sheet offers "Show all", no item SHALL be
picked when it opens; otherwise the first item SHALL be picked. The action button SHALL say how many are picked, and SHALL be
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

### Requirement: Show all as a list
For links with seven or more items, and for links with two or more items that are all audio, the sheet SHALL offer "Show all". It opens a
screen with all items as a list, each with title, length, thumbnail and, where Ferry knows it, artist. In a link that mixes photos and videos
each row SHALL say which it is. "Done" and going back SHALL lead back to the sheet. Picks SHALL be kept in both directions.

#### Scenario: Six items
- **WHEN** a post with six photos is shared
- **THEN** the sheet shows the thumbnails without "Show all"

#### Scenario: Album with four songs
- **WHEN** an album with four songs is shared
- **THEN** the sheet offers "Show all", and the list shows their titles

#### Scenario: Long playlist
- **WHEN** a playlist with 80 videos is shared and the user presses "Show all"
- **THEN** a screen shows a scrolling list with titles and lengths, with the picks unchanged

#### Scenario: Scrolled past the top
- **WHEN** the user drags or flings the list down although it is at its top
- **THEN** the list stays open

#### Scenario: Back to the sheet
- **WHEN** the user picks three items in the list and presses "Done" or goes back
- **THEN** the list moves away and shows the sheet beneath it, with these picks and the choices made before

#### Scenario: Covers of a Spotify playlist
- **WHEN** songs of a Spotify playlist are on screen, in the sheet or in the list
- **THEN** each gets the cover of its own album, and a song whose cover cannot be loaded keeps a plain box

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

### Requirement: Search in the list
The list SHALL have a search field that keeps only the items whose title or artist matches every typed word, ignoring case and accents.
When no item matches exactly, it SHALL show those that match with small typos. The matched part SHALL be highlighted. A screen reader SHALL
hear how many were found. Searching SHALL NOT change any pick, and SHALL NOT need the network, though covers may load. Where the items have
no names of their own, there SHALL be no search field.

#### Scenario: Artist with an accent
- **WHEN** the user types "beyonce" in a playlist with songs by Beyoncé
- **THEN** her songs are listed, with "Beyoncé" highlighted

#### Scenario: Typo
- **WHEN** the user types "midnigth"
- **THEN** "Midnight Parade" is found, with "Midnight" highlighted

#### Scenario: Similar word
- **WHEN** the user types "love" in a playlist with "Love Letters" and "Live Forever"
- **THEN** only "Love Letters" is listed

#### Scenario: Title and artist together
- **WHEN** the user types "tide mira"
- **THEN** "Golden Tide" by Mira Holt is found, and other songs by Mira Holt are not

#### Scenario: Picked item hidden by the search
- **WHEN** the user has picked a song and searches for another one
- **THEN** the song stays picked and is still counted

#### Scenario: Keyboard
- **WHEN** the list opens
- **THEN** the keyboard stays closed until the user taps the search field, and closes when the user scrolls the list

#### Scenario: Back during a search
- **WHEN** the search field holds text, the keyboard is closed, and the user goes back
- **THEN** the search is cleared and the whole list shows; going back again leads to the sheet

#### Scenario: Rotation during a search
- **WHEN** the user turns the phone during a search
- **THEN** the typed text, the picks and the place in the list are kept

#### Scenario: Nothing found
- **WHEN** no item matches, even with typos
- **THEN** the list says so, a screen reader hears it, and nothing is offered to pick

#### Scenario: Photos without names
- **WHEN** the list shows a post with ten photos
- **THEN** there is no search field

### Requirement: Pick all
When a link holds several items, the sheet SHALL offer "Pick all", which picks every item. When all are picked, it SHALL offer "Pick none" in its place.
Both SHALL be there in the sheet, right above the thumbnails and below the title, and in the list, and work with a screen reader. During a search they SHALL only pick or unpick the items found, and say
how many. After each of these Ferry SHALL offer "Undo" for a short time, which brings back the picks from before.

#### Scenario: Whole album
- **WHEN** an album with twelve songs is shared and the user presses "Pick all"
- **THEN** all twelve are picked and the button reads "Download 12" or "Send 12"

#### Scenario: During a search
- **WHEN** a search in a playlist finds eight songs and the user presses "Pick these 8"
- **THEN** these eight are picked in addition to the earlier picks

#### Scenario: Nothing else comes along
- **WHEN** a playlist was just opened and the user searches and presses "Pick these 8"
- **THEN** exactly eight songs are picked

#### Scenario: Start over
- **WHEN** all items are picked and the user presses "Pick none"
- **THEN** no item is picked and the action button is disabled

#### Scenario: Undo
- **WHEN** the user picked 31 songs by hand, presses "Pick all" and then "Undo"
- **THEN** these 31 are picked again

#### Scenario: Single video
- **WHEN** a link with one video is shared
- **THEN** the sheet does not offer "Pick all"

### Requirement: Pick by dragging
In the list, a long press SHALL pick a row, or unpick it if it was picked. When the finger stays down and moves, Ferry SHALL do the same to every
row up to the one at the finger. Rows the finger moves back from SHALL return to how they were before the drag, and near the top or bottom edge the
list SHALL scroll on, as when files are selected in the list of downloads. During a search only the rows found SHALL count.

#### Scenario: Ten songs in a row
- **WHEN** the user long presses the third song, moves to the twelfth and lifts the finger
- **THEN** these ten songs are picked in addition to the earlier picks, and "Done" shows the new number

#### Scenario: Unpick a range
- **WHEN** all songs are picked and the user long presses the second and drags to the fifth
- **THEN** songs two to five are no longer picked

#### Scenario: Longer than the screen
- **WHEN** the user drags to the bottom edge of the list and holds the finger still there
- **THEN** the list scrolls on and picks the songs that come up, until its end

#### Scenario: During a search
- **WHEN** a search found eight songs and the user drags from the first to the third
- **THEN** only these three are picked, and none of the hidden songs between them

#### Scenario: Tap
- **WHEN** the user taps a row
- **THEN** only this row is picked or unpicked, as before
