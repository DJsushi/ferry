# link-paste Specification

## Purpose

Lets the user save or send what is behind a link they copied, for apps that offer no way to share it to Ferry.

## Requirements

### Requirement: Paste button in the list
Both lists of recent downloads SHALL have a "Paste link" button at the bottom right that opens the paste dialog. It
SHALL NOT show on a group's page or while files are selected, and SHALL NOT keep the last row from being used. While
the button back to the top shows, it SHALL shrink to its icon.

#### Scenario: Nothing downloaded yet
- **WHEN** the user opens Ferry for the first time
- **THEN** the "Paste link" button is there

#### Scenario: Selecting
- **WHEN** the user long presses a file
- **THEN** the buttons to remove and send take the place of "Paste link", which comes back when selecting ends

#### Scenario: End of a long list
- **WHEN** the user scrolls to the end of the list
- **THEN** the last row, with its send button, is above "Paste link"

#### Scenario: Far down in the list
- **WHEN** the user is more than four screens down
- **THEN** the button is only its icon, a tap on it still opens the paste dialog, and a screen reader still calls it "Paste link"

### Requirement: Quick settings tile
Ferry SHALL offer a quick settings tile that closes the panel and opens the paste dialog over the app the user is in.
On a locked phone it SHALL have the user unlock first.

#### Scenario: Over another app
- **WHEN** the user copies a link in an app, opens quick settings and taps Ferry's tile
- **THEN** the paste dialog appears over that app with the link filled in

#### Scenario: Dialog dismissed
- **WHEN** the user opens the dialog from the tile and dismisses it
- **THEN** the app they were in is shown again, not Ferry's list

#### Scenario: Locked phone
- **WHEN** the phone is locked and the user taps the tile
- **THEN** Android asks to unlock, and the dialog appears after that

### Requirement: Copied link filled in
The paste dialog SHALL have an editable field that starts with the first http or https link of the copied text. Without
such a link the field SHALL start empty.

#### Scenario: Link within copied text
- **WHEN** the copied text is "Look at this https://www.reddit.com/r/x/comments/1 lol" and the dialog opens
- **THEN** the field holds `https://www.reddit.com/r/x/comments/1`

#### Scenario: Something else copied
- **WHEN** a picture, words without a link or nothing at all was copied and the dialog opens
- **THEN** the field is empty and ready for typing

#### Scenario: Rotation
- **WHEN** the user changes the text in the field and rotates the phone
- **THEN** the changed text is still there

### Requirement: Clipboard read only on request
Ferry SHALL read the clipboard only when the user opens the paste dialog, and only once for each time it is opened.

#### Scenario: Ferry opened
- **WHEN** the user copies a link and opens Ferry without tapping "Paste link"
- **THEN** Ferry does not read the clipboard, and Android shows no notice that it did

### Requirement: Save or send a pasted link
The paste dialog SHALL have the buttons "Save" and "Send", enabled only while the field holds an http or https link.
Each SHALL close the dialog and handle the link as if it had been shared to "Ferry Save" or "Ferry Send".

#### Scenario: Send
- **WHEN** the field holds a link to a video and the user presses "Send"
- **THEN** the dialog is gone and the same sheet opens as after sharing the link to "Ferry Send"

#### Scenario: Site default
- **WHEN** a default for saving from the link's site is stored and the user presses "Save"
- **THEN** the download starts without the choice sheet

#### Scenario: No link in the field
- **WHEN** the field is empty or holds only words
- **THEN** "Save" and "Send" cannot be pressed

#### Scenario: Link that is turned away
- **WHEN** the field holds a link to a Spotify playlist and the user presses "Save"
- **THEN** Ferry shows "Albums and playlists aren't supported yet"
