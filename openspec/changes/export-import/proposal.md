# Proposal

## Why

With a new phone, or after Ferry was installed anew, the list with its links, the defaults and the sent files are gone. Android's own backup may bring the list back, but not everybody has it, it leaves the files out, and nobody can see what is in it.

## What Changes

- The settings get "Export": one ZIP file with the list, the settings and the defaults per site, stored where the user wants. Sent and saved files come along if the user wants them, by type.
- "Import" adds such a file to what is there. Saved files that are still on the phone are found again and not added twice.
- Logins are never exported.

## Capabilities

### New Capabilities

- `backup`: exporting Ferry's data and media to a file, and importing it.

### Modified Capabilities

None.

## Impact

- A new package `backup`; `recent/RecentDownloads.kt`, `defaults/SiteDefaults.kt`, `settings/SettingsScreen.kt`, `delivery/MediaLibrary.kt`.
- New permissions to read videos, music and pictures, asked for only during an import. No new library: Android can write and read ZIP files.
