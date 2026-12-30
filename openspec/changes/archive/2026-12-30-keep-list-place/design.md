# Design

## Context

See proposal.md for the motivation. What is there already:
- `Tabs` shows the list or the settings with `AnimatedContent`, which throws away what it no longer shows. Everything on the list's screen that has to survive a turned screen is in `rememberSaveable`.
- `RecentScreen` has one scroll state for groups and one for files, and a third one for the results of a search. The switch is hidden during a search.
- Both lists have the same headers with the same keys, as a group counts with its newest file. One exception: when a single file of an older share is sent again, its group moves to that day, while the other files stay below the old header, which the groups may then not have. A running share has the same row in both.

## Goals / Non-Goals

**Goals:** nobody has to look for a place twice.

**Non-Goals:** keeping the place after Ferry was closed; "Groups" and "Files" during a search.

## Decisions

### All of the screen is kept, not only the place
A `SaveableStateHolder` around both tabs keeps what `rememberSaveable` holds, so the settings keep their place too.
*Alternative:* lift only the scroll states out of `RecentScreen`. Then an open page or a search would still be lost, and the list would come back at a place of a page that is no longer open.

### The topmost row leads to the same spot
When the switch is used, the topmost row that shows decides:

| From | To |
|---|---|
| a group | its first file in the list of files |
| a file, or the row for the failures of a share | the group of its share |
| a header, or a running share | the same one |

It stands at the same height as before. A list at its very top leads to the top.
If the other list does not have the topmost header, the row below it decides.
Who switches there and back without scrolling comes to exactly where they were, not to the first file of the group.
*Alternative:* the same date instead of the same row. Simpler to say, but several shares of one day would be mixed up.

## Risks / Trade-offs

- [Near the end the other list is too short to put the row at the top] → it scrolls to its end, and the row is on the screen.
- [A selection survives the visit to the settings and surprises] → its bar at the top shows it at once, and back ends it.
