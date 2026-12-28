# Design

## Context

See proposal.md for the motivation. `RecentDownloads.clean` deletes copies over the period or the space. The change `ask-before-cleaning` adds a function that tells beforehand which files go, a question, and "Cleaned up" for what Ferry deleted.

## Goals / Non-Goals

**Goals:** free space at once, without changing the limits.

**Non-Goals:** deleting saved files, as they belong to the gallery and the music (the user's decision on 2026-12-28); removing entries; cleaning up by site or type, for which the search and a selection are there.

## Decisions

### Below the two limits
There the space that is taken stands already. A tap opens a sheet like those of the limits.

### By the last use
A file that was sent again last week is not old. The period counts the same way. A month is 30 days here too, 3 months are 90 and a year is 365.

### The numbers before the choice
Each choice shows its number of files and their size. One without files cannot be chosen, so that nobody asks for something that does nothing. With the usual limit of a week that is so for all but the date.

### The date is a day
Files that were last used before that day go, in the phone's time zone. Material's date picker is part of the library already; days to come cannot be picked.

### Then the same question
"Delete 12 sent files?" with the size, as for a lower limit. The same function names the files and deletes them.

## Risks / Trade-offs

- [Another app is still reading a file that was sent just now] → every choice keeps what was used today, so only a send shortly before midnight could be hit.
