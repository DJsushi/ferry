# Spec Delta

## MODIFIED Requirements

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

## ADDED Requirements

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
