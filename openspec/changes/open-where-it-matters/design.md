# Design

## Context

See proposal.md for the motivation. What is there already:
- A notification's id is the hash of its job's id, and `Download.job` holds the same number. So a notification knows its group.
- `Notifications.openList()` starts `MainActivity` without saying more. A second `MainActivity` then lies over one that is already open.
- Which group's page is open is kept inside `RecentScreen`, and which tab is shown inside `Tabs`.
- `HelpActivity` is an activity of its own and is opened from the question mark.

## Goals / Non-Goals

**Goals:** one tap leads to what the notification is about, and nobody meets an empty list without an explanation.

**Non-Goals:** a tour through the app; asking for permissions at the first start; showing the help again after changes to it.

## Decisions

### The intent names the share
`openList()` gets the job's number and hands it over with the intent. `MainActivity` is opened as a single one, so a Ferry that is already open comes to the front and gets the number there. It
shows the tab with the downloads, ends a selection and opens the page. Each intent counts once: turning the screen or coming back later does not open the page again.
Other apps can start `MainActivity` with such a number too. All they get is a page of Ferry on the screen.

### No page for a single file
A share with one file has no page in Ferry. Its row is what there is, so the list opens at its top, where the newest rows are. The same holds for a share that was removed or
whose files went over to a later share.

### The help comes instead of the list, not over it
`MainActivity` decides before it draws anything. It starts the help screen with a mark for the first start and ends itself; "Got it" stores that it was pressed and starts `MainActivity` again. So the
list does not flash up, and back leaves Ferry. Whoever leaves this way sees the help again the next time.
*Alternative:* the help over the list, as with the question mark. Back would then lead to the list without a "Got it", and the button would be decoration.

### Only new installations
Android tells when an app was installed and last updated; if both are the same, the installation is new. The answer is stored at the first look, so a later update changes nothing.
*Alternative:* show it whenever the list is empty. People who removed all entries would see it again.

### Only from the launcher
Sharing a link, the tile and a tap on a notification work without the help. Someone who has just shared something wants that file, and has already understood the main thing.

## Risks / Trade-offs

- [Ferry was installed but not opened before its next update] → no help screen by itself; the empty list still shows the three steps.
