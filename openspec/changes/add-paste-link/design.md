# Design

## Context

See proposal.md for the motivation. `ShareActivity` takes its action from the alias that started it
(`.ShareSave` or `.ShareSend`) and the link from `EXTRA_TEXT`. `SharedLink.parse` finds the first link in a text.
The bottom right corner of the recent list belongs to the buttons for selected files.

## Goals / Non-Goals

**Goals:** two ways in, one dialog, and nothing after it that differs from sharing.

**Non-Goals:** watching the clipboard; links without `http://` or `https://`; several links at once; shortcuts on the
launcher icon; an entry in the menu for selected text.

## Decisions

### Settled with the user on 2026-12-26
- Both a button in Ferry and a quick settings tile. *Alternative:* only the button; smaller, but the user has to leave the
  app they are in.
- Both open the same dialog with "Save" and "Send". The action must be known before the share sheet, because site
  defaults depend on it.
- The copied link is filled in but can be changed, so the dialog also works for a typed link.
- The clipboard is read only once the dialog is open. Android 12 and newer show a notice at each read, which would look
  like spying when Ferry merely starts.
- On Android 13 and newer the help screen offers to add the tile, since few people look for tiles by themselves.

### The dialog hands over to `ShareActivity` through its aliases
`PasteActivity` starts `.ShareSave` or `.ShareSend` explicitly with the text of the field as `EXTRA_TEXT`, then finishes.
`ShareActivity` does not change, and neither do its messages, defaults and notifications. *Alternative:* the choice in
the share sheet itself; that sheet has one button for a fixed action, and a site default skips it.

### The dialog is an activity of its own
A tile can only open an activity over another app. `PasteActivity` uses `Theme.Ferry.Share`, an empty `taskAffinity`,
`excludeFromRecents` and `noHistory`, and shows a Material `AlertDialog`. `noHistory` drops it once the user
goes elsewhere, so that no old dialog waits in a hidden task. The button in Ferry starts the same activity. *Alternative:* a
composable in `RecentScreen` for the button; that would be a second host for the same dialog.

### The clipboard is read when the dialog has the focus
From Android 10 on, an app without the focus gets an empty clipboard, and in `onCreate` there is no focus yet. The dialog
reads once its own window is focused, and remembers across a rotation that it did. It first looks at the
clipboard's description, which causes no notice, and leaves anything that is not text alone.

### The tile starts a new task
The tile is a `TileService` with the `BIND_QUICK_SETTINGS_TILE` permission. It exists from Android 7 on, Ferry's oldest version.
- From Android 14 on it must open the activity with a `PendingIntent`: the older call throws for apps that target 34
  or higher. Below 14 only the older call exists.
- `NEW_TASK` and `MULTIPLE_TASK` keep the dialog out of Ferry's own task and out of that of a share that is still running.
- On a locked phone the `PendingIntent` has Android ask for the unlock by itself. `unlockAndRun` is only used below
  Android 14: on Android 17 the phone unlocked, but nothing opened after it (checked 2026-12-26 on API 28 and API 37).
- It is not a switch, so it always looks inactive.

### Button and buttons for selected files share the corner
"Paste link" is an extended floating action button in the list's existing slot. It leaves as the buttons for selected
files come and the other way round. The free space below the last row, so far only there while selecting, is there
whenever one of them shows.

## Risks / Trade-offs

- [`noHistory` may close the dialog when the screen turns off, losing typed text] -> it does not, on API 28 and API 37
  (checked 2026-12-26). It closes only when the user goes elsewhere.
- [The dialog's focus may come late or not at all from the tile] -> checked first (task 1.3), on API 28 and API 37.
- [After several refusals Android may turn down the tile without asking] -> the row always says how to add it by hand.
- [Opening quick settings starts Ferry's process, which cleans up old files at each start] -> already so for every share,
  and it runs in the background.
- ["This link holds several items. Share it again to pick." is slightly off for a pasted link] -> left as it is.
