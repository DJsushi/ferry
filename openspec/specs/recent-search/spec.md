# recent-search Specification

## Purpose

Lets the user find a download in a long list by what it is called, who made it, where it is from and what kind of file it is.

## Requirements

### Requirement: Search in Recent
Both lists of recent downloads SHALL have a search icon at the end of their top bar, unless the list is empty. It SHALL open a text field, ready to type in, with chips below. While neither text nor
chip is set, the whole list SHALL show. Going back SHALL end the search and show the list where it was.

#### Scenario: Open and leave
- **WHEN** the user scrolls to November, taps the search icon, types "harbour" and goes back
- **THEN** the field and the chips are gone, and the list is at November again

#### Scenario: Empty list
- **WHEN** nothing was downloaded yet
- **THEN** there is no search icon

#### Scenario: Look at a result
- **WHEN** the user opens a file or a share's page from the results and comes back
- **THEN** the text, the chips and the results are as before

### Requirement: What the text finds
Every word of the text SHALL be found in an entry's title, artist, title of its post or playlist, or site, in any order and in different ones of these. Case, accents and punctuation SHALL NOT matter. When
nothing matches exactly, entries with small typos SHALL be found. Matching letters SHALL be marked in the title.

#### Scenario: Artist and title
- **WHEN** the user types "beyonce halo"
- **THEN** the song "Halo" by Beyoncé is found

#### Scenario: Post and site
- **WHEN** the user types "natgeo instagram"
- **THEN** the files of posts by natgeo are found

#### Scenario: Typo
- **WHEN** the user types "harbor" and there is only "Harbour Lights"
- **THEN** it is found

#### Scenario: Deleted file
- **WHEN** the title of a grey entry matches
- **THEN** it is found too, and "Download again" works

### Requirement: Chips
The search SHALL offer chips for the type (Video, Audio, Photo), for what was done (Sent, Saved), for entries whose file was deleted or whose download failed (Deleted, Failed), and for each site in the list. Several chips of one kind SHALL show entries that
fit any of them; chips of different kinds and the text SHALL all have to fit. A kind of chip that cannot tell the entries apart SHALL NOT be offered.

#### Scenario: Two types and a site
- **WHEN** the user chooses "Audio", "Photo" and "Reddit"
- **THEN** the audio files and photos from Reddit show, and no videos

#### Scenario: Chips without text
- **WHEN** the user chooses only "Deleted"
- **THEN** all grey entries show

#### Scenario: Only videos
- **WHEN** the list holds nothing but videos
- **THEN** there are no chips for the type

#### Scenario: Text and chip
- **WHEN** the user types "harbour" and chooses "Spotify"
- **THEN** only songs from Spotify with that word show

#### Scenario: Only failed ones
- **WHEN** the user chooses "Failed"
- **THEN** all failed downloads show, and no files

#### Scenario: Nothing failed
- **WHEN** no failed download is in the list
- **THEN** there is no chip "Failed"

### Requirement: Results
Results SHALL be rows like in the list, in the same order, with dates, and SHALL offer the same: open, send, select, remove and download again. With groups on, a share whose files all match SHALL be one row;
of any other share, only the matching files SHALL show, one row each.

#### Scenario: Title of a post
- **WHEN** groups are on and the user types the title of a post with nine photos
- **THEN** one row shows the post

#### Scenario: One song of a playlist
- **WHEN** groups are on and only one of 50 songs of a playlist matches
- **THEN** one row shows this song, and a tap plays it

#### Scenario: Download finishes meanwhile
- **WHEN** a download that matches finishes during the search
- **THEN** it appears among the results

### Requirement: Selecting in the results
A selection SHALL work in the results as in the list. While rows are selected, the text and the chips SHALL NOT be changeable, so that no selected row can be out of the results. Ending the selection
SHALL lead back to the results.

#### Scenario: Remove all deleted ones
- **WHEN** the user chooses "Deleted", drags over all rows and presses remove
- **THEN** these are removed, no others are, and "Undo" brings them back

#### Scenario: Back while selecting
- **WHEN** rows are selected in the results and the user goes back
- **THEN** the selection ends and the search stays

### Requirement: Nothing found
When nothing fits, the search SHALL say so. If chips are chosen, it SHALL offer to clear them. A screen reader SHALL hear the number of finds once typing pauses.

#### Scenario: Chip in the way
- **WHEN** "Photo" is chosen, the user types the title of a video and presses "Clear filters"
- **THEN** the chips are off and the video shows

#### Scenario: Screen reader
- **WHEN** the user types with a screen reader and pauses
- **THEN** it says how many were found

### Requirement: Failed items in the results
The text SHALL find failed items like files. In the results each failed item that fits SHALL be a row of its own with its reason and its button, unless its whole share fits and is one row.

#### Scenario: One failed song
- **WHEN** five songs of a playlist failed and the user types the title of one of them
- **THEN** one row shows this song, and "Retry" downloads only this one

### Requirement: Search on the page of a share
The page of a share SHALL have the search icon at the same place. The search there SHALL show only entries of this share, in the order of the page, and offer the same as the page and the search in the list do: open, send, select, remove, download again and retry. While the
share is still downloading, there SHALL be no search icon.

#### Scenario: One song of a playlist
- **WHEN** the user opens a playlist with 50 songs, taps the search icon and types a word of one title
- **THEN** only this song shows, and a tap plays it

#### Scenario: Select in the results
- **WHEN** the user finds three songs on the page, selects them and presses "Send 3"
- **THEN** these three are sent, and no others

#### Scenario: Still downloading
- **WHEN** the page of a share is open whose items are still being fetched
- **THEN** there is no search icon, and it comes once the last item is done

### Requirement: What the text finds on a page
On the page of a share, the text SHALL be looked for in titles and artists only, as the title of the post and the site are the same for all entries. The rules about case, accents, typos and marks SHALL be those of the search in the list. Chips SHALL be offered only where they can
tell the entries of this share apart.

#### Scenario: Word in the title of the post
- **WHEN** a post called "Harbour walk" has nine photos, one of them titled "Old harbour", and the user types "harbour" on its page
- **THEN** only this photo shows

#### Scenario: Photos and videos
- **WHEN** a post has photos and videos, all sent
- **THEN** its search offers the chips "Video" and "Photo", and none for the site or for what was done

### Requirement: Way back from the search on a page
Going back SHALL first end the search on the page and show the page where it was, and then lead to the list or to the results from which the page was opened, as they were. The search on a page SHALL start empty.

#### Scenario: From the results of the list
- **WHEN** the user searches the list for "natgeo", opens a post, searches it for "lion" and goes back twice
- **THEN** the page shows first with all its files, and then the results for "natgeo"

#### Scenario: Settings meanwhile
- **WHEN** a page is being searched and the user goes to the settings and back
- **THEN** the page, the text and the chips are as before
