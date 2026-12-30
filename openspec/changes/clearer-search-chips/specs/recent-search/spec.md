# Spec Delta

## MODIFIED Requirements

### Requirement: Chips
The search SHALL offer one chip each for the app (each site in the list), for the type (Video, Audio, Photo), for what was done (Sent, Saved) and for entries without a file (Deleted, Failed). Several choices of one chip SHALL show entries that
fit any of them; different chips and the text SHALL all have to fit. A chip whose choices cannot tell the entries apart SHALL NOT be offered.

#### Scenario: Two types and a site
- **WHEN** the user chooses "Audio", "Photo" and "Reddit"
- **THEN** the audio files and photos from Reddit show, and no videos

#### Scenario: Chips without text
- **WHEN** the user chooses only "Deleted"
- **THEN** all grey entries show

#### Scenario: Only videos
- **WHEN** the list holds nothing but videos
- **THEN** there is no chip for the type

#### Scenario: Text and chip
- **WHEN** the user types "harbour" and chooses "Spotify"
- **THEN** only songs from Spotify with that word show

#### Scenario: Only failed ones
- **WHEN** the user chooses "Failed"
- **THEN** all failed downloads show, and no files

#### Scenario: Nothing failed
- **WHEN** no failed download is in the list
- **THEN** there is no choice "Failed"

### Requirement: What the text finds on a page
On the page of a share, the text SHALL be looked for in titles and artists only, as the title of the post and the site are the same for all entries. The rules about case, accents, typos and marks SHALL be those of the search in the list. Chips SHALL be offered only where they can
tell the entries of this share apart.

#### Scenario: Word in the title of the post
- **WHEN** a post called "Harbour walk" has nine photos, one of them titled "Old harbour", and the user types "harbour" on its page
- **THEN** only this photo shows

#### Scenario: Photos and videos
- **WHEN** a post has photos and videos, all sent
- **THEN** its search offers a chip for the type with "Video" and "Photo", and none for the app or for what was done

## ADDED Requirements

### Requirement: Menu of a chip
A tap on a chip SHALL close the keyboard and open a menu below it, with a checkbox for each choice, and with the logo of an app or the icon of a type. The menu SHALL stay open while the user ticks, and the results SHALL follow each tick. Tapping beside it or going back SHALL close only the menu.

#### Scenario: Two apps
- **WHEN** the user opens "App" and ticks "Reddit" and "X"
- **THEN** the menu is still open, and the results show entries from both

#### Scenario: Back
- **WHEN** a menu is open and the user goes back
- **THEN** the menu closes, and the search stays with its text and choices

### Requirement: What a chip says
A chip without a choice SHALL show its name. With choices it SHALL stand out and name them: one, or two, or the first and how many more. The chips SHALL keep their order.

#### Scenario: One and two
- **WHEN** the user ticks "Reddit" and then "X"
- **THEN** the chip says "Reddit" and then "Reddit, X"

#### Scenario: Three
- **WHEN** Reddit, X and YouTube are ticked and Reddit is the first in the menu
- **THEN** the chip says "Reddit +2"

### Requirement: Number behind a choice
Each choice SHALL show how many files fit it together with the text and the other chips, whatever is ticked in the same menu. A choice that fits none SHALL be pale and SHALL still be possible. The choices SHALL NOT move while the menu is open.

#### Scenario: Another chip narrows
- **WHEN** the list has five videos and two songs from Reddit, "Audio" is chosen and the user opens "App"
- **THEN** a 2 stands behind "Reddit"

#### Scenario: Saved and failed
- **WHEN** "Failed" is chosen and the user opens "Sent/Saved"
- **THEN** a 0 stands behind both, and they are pale

#### Scenario: Download ends meanwhile
- **WHEN** a menu is open and a download from Reddit ends
- **THEN** the number behind "Reddit" grows, and all choices stay in their places

### Requirement: Clearing choices
While something is chosen, its menu SHALL offer "Clear" for this chip, and the row of chips SHALL end with "Clear all". Neither SHALL change the text.

#### Scenario: One chip
- **WHEN** "Reddit" and "Audio" are chosen and the user presses "Clear" in the menu of the app
- **THEN** "Audio" is still chosen, and "Reddit" is not

#### Scenario: All chips
- **WHEN** the user typed "harbour", chose "Reddit" and "Audio" and presses "Clear all"
- **THEN** no chip has a choice, and all that fits "harbour" shows

### Requirement: Chips and screen readers
A screen reader SHALL hear of a chip its name and its choices, and of a choice whether it is ticked and its number of files.

#### Scenario: Chip with two choices
- **WHEN** a screen reader reaches the chip of the app with Reddit and X chosen
- **THEN** it says the name "App" and both choices

#### Scenario: Choice in the menu
- **WHEN** a screen reader reaches the ticked "Reddit" in the menu
- **THEN** it says that it is ticked, and how many files it has
