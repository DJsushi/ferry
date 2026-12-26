# Proposal

## Why

Some apps can only copy a link, not share it. Ferry can then not be reached at all, because the share menu
is its only way in.

## What Changes

- Ferry's list of recent downloads gets a "Paste link" button.
- A new quick settings tile does the same from any app, without opening Ferry first.
- Both open a small dialog with the copied link filled in and the buttons "Save" and "Send". From there everything
  works as if the link had been shared to "Ferry Save" or "Ferry Send".
- The help screen, the first of its three steps and the README explain pasting. On Android 13 and newer the help
  screen can add the tile.

## Capabilities

### New Capabilities
- `link-paste`: starting a save or a send from a copied or typed link, from Ferry's list or from quick settings.

### Modified Capabilities
- `help`: a new requirement that the help screen explains pasting and offers the tile.

## Impact

- New package `paste` with the dialog's activity and the tile's service, both in the manifest.
- `recent/RecentScreen.kt`, `MainActivity.kt`, `help/`, `strings.xml`, a new icon and the README.
- Built after `improve-selecting`, which changes `RecentScreen.kt` too.
- No new dependency or app permission, and nothing stored changes.
