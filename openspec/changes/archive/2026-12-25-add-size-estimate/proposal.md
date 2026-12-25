# Proposal

## Why

Before sending or saving, the user cannot tell whether a file will be 5 MB or 500 MB. That matters
for mobile data, for free space and for apps that refuse large files.

## What Changes

- The sheet's action button shows an estimated file size next to its label, for example
  "Send - about 24 MB", for both Save and Send.
- The estimate follows the chosen type, quality and format.
- When no estimate is possible, the button shows its label alone rather than a wrong number.

Follows `add-share-download-v1`, which must be archived first: this change modifies one of its
requirements.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `share-sheet`: the action button may carry a size next to its label; new requirement for the
  estimate itself.

## Impact

- `media` (duration, and size or bitrate per format, read from yt-dlp's metadata), `share` (button).
- Up to four small extra requests per share, where a site does not state its files' sizes.
- No new dependencies.
