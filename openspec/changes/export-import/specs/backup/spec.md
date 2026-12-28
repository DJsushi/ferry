# Spec Delta

## ADDED Requirements

### Requirement: Export to one file
The settings SHALL offer to export the list with its links, the settings and the defaults per site into one ZIP file, at a place the user chooses. Before that Ferry SHALL offer to add sent files and saved files, each with its size, and of these videos, audio or photos only. It SHALL say that whoever has the file can see what is in it.

#### Scenario: Only the list
- **WHEN** the user leaves sent and saved files out and exports
- **THEN** the file is small and holds all entries, also those without a file

#### Scenario: Sent music
- **WHEN** the user picks sent files and only audio
- **THEN** the ZIP file has the sent songs, which a computer can open, and no videos or photos

#### Scenario: Saved file deleted meanwhile
- **WHEN** a saved video was deleted in the gallery before the export
- **THEN** its entry is exported without a file, and the export goes on

### Requirement: No logins in the export
The exported file SHALL NOT hold any login, cookie or other access to an account.

#### Scenario: Signed in
- **WHEN** the user is signed in on Instagram, exports and imports on another phone
- **THEN** Ferry is not signed in there

### Requirement: Long exports and imports
Exports and imports SHALL go on when the user leaves Ferry, and SHALL show their progress in a notification with a button to cancel. If the space does not suffice, Ferry SHALL say so before it begins, as far as it can know. An export that was cancelled or failed SHALL leave no file that looks complete.

#### Scenario: Leaving Ferry
- **WHEN** the user exports 3 GB and opens another app
- **THEN** the export goes on, and a notification says when it is done

#### Scenario: Cancelled
- **WHEN** the user cancels an export halfway
- **THEN** the unfinished file is deleted, or is refused by an import where Android does not let Ferry delete it

#### Scenario: Import cancelled
- **WHEN** the user cancels an import halfway
- **THEN** what was imported until then works, and the same import can be done again without anything being there twice

### Requirement: Import adds to what is there
An import SHALL first show what the file holds, and let the user leave out settings, sent files and saved files. It SHALL add entries that are missing, in their old place and with their time, SHALL NOT remove any, and SHALL give a file to an entry that has none here. Shares SHALL stay together as they were.

#### Scenario: New phone
- **WHEN** the user imports a file with everything on a phone with a new Ferry
- **THEN** the list looks as on the old one, sent files can be sent, and saved ones are in the gallery or the music

#### Scenario: Same file twice
- **WHEN** the user imports the same file a second time
- **THEN** nothing changes

#### Scenario: Without media
- **WHEN** the file holds only the list
- **THEN** sent files say "Cleaned up", and "Download again" works for those with a link

#### Scenario: Settings left out
- **WHEN** the user leaves out the settings
- **THEN** period, space and defaults are as before

### Requirement: Saved files are not added twice
When the file lists saved files, the import SHALL ask for Android's permission to read media, look in Ferry's folders for files with the same name and size, and lead the entries to these. Only files that are not there SHALL be added. Without the permission Ferry SHALL ask whether to add them anyway, and say that some may then be there twice.

#### Scenario: Ferry installed anew
- **WHEN** the user exports, uninstalls Ferry, installs it again and imports, while the saved videos are still in the gallery
- **THEN** each video is there once, and its row opens and sends it

#### Scenario: List without media
- **WHEN** the same is done with a file that holds only the list
- **THEN** the rows of the saved videos work as well

#### Scenario: Permission refused
- **WHEN** the user refuses and chooses not to add the saved files
- **THEN** their entries say "File missing", and everything else is imported

### Requirement: Imported copies stay for the period
For imported copies of sent files the period SHALL count from the import. When they would go over the chosen space, Ferry SHALL say so before the import and leave out the ones unused for longest.

#### Scenario: Old backup
- **WHEN** the period is one week and the user imports a file from three months ago with 20 sent videos
- **THEN** all 20 can be sent for a week, and their rows stand under their old month

#### Scenario: Too much for the space
- **WHEN** the space is 2 GB and the file holds 3 GB of sent files
- **THEN** Ferry says so first, and imports the 2 GB used last

### Requirement: Files that are no backup
An import SHALL refuse a file that is no export of Ferry, is not complete, or comes from a newer format, say which it is, and change nothing. Files from all older versions SHALL work. Nothing in a file SHALL make Ferry write outside its own folder and its folders in the gallery and the music.

#### Scenario: Some other ZIP file
- **WHEN** the user picks a ZIP file with holiday pictures
- **THEN** Ferry says that it is no backup of Ferry, and nothing changes

#### Scenario: Renamed
- **WHEN** the user renamed the export to "phone.zip"
- **THEN** the import works

#### Scenario: Newer Ferry
- **WHEN** the file was made by a newer Ferry with another format
- **THEN** Ferry says that it has to be updated first

#### Scenario: Name with a path
- **WHEN** a file inside is called "../../recent.pb"
- **THEN** it is not written there, and nothing of Ferry's data is lost
