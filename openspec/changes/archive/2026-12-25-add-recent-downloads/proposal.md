# Proposal

## Why

A user who wants to send the same video again has to share the link and wait for the whole download
again, because Ferry forgets a file once it is handed on.

## What Changes

- A "Recent downloads" screen inside Ferry lists what was sent and saved in the past week, and lets
  the user send any of it again without waiting.
- The period (one week) and the space for private copies (2 GB) are settings.
- Private copies of sent files are kept until unused for that period, instead of 24 hours.
- Sharing the same item again with the same type, quality and format reuses the file; any other
  choice downloads as usual, so a better quality is always one share away.

Follows `add-share-download-v1`, which must be archived first: this change modifies its requirements.

## Capabilities

### New Capabilities
- `recent-downloads`: remembering finished downloads, the screen that lists them, sending them
  again, reusing a matching file, and the limits on age and space.

### Modified Capabilities
- `media-delivery`: sent files are kept for the chosen period and space instead of 24 hours.
- `share-sheet`: says when the current choice is already downloaded.
- `site-defaults`: the settings screen is reached inside Ferry next to the recent downloads.

## Impact

- `delivery` (where sent files live), `fetch` (record and reuse), `share` (notice), `settings`,
  `MainActivity`, a new package for the list.
- Ferry can hold up to 2 GB of private files by default.
