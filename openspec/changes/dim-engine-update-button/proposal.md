# Proposal

## Why

"Update now" can always be pressed, although Ferry updates its download engine by itself every day, so
the press mostly leads to "Already the newest version".

## What Changes

- "Update now" can only be pressed when a newer stable version of yt-dlp exists. Ferry asks GitHub for
  the newest version when the settings are opened.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `media-fetch`: when the manual update is offered.

## Impact

- `engine` (asks for the newest version), `settings`, `MainActivity`.
- One small request to GitHub each time the settings are opened. No design document: nothing to decide
  beyond this.
