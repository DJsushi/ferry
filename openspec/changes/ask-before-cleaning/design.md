# Design

## Context

See proposal.md for the motivation. `RecentDownloads.setLimits` stores both limits and cleans up at once. The same clean-up runs whenever Ferry comes to the front. Ferry's copies of sent files lie in a folder that only Ferry can reach; saved files belong to the gallery or the music, and
Ferry never deletes them. A grey row keeps its link, and "Download again" opens the sheet with it.

## Goals / Non-Goals

**Goals:** no file goes by a slip of the finger, and a row tells who deleted its file.

**Non-Goals:** a question before the usual clean-up, which does what the user has set; an undo for it; asking when Ferry is told to remove entries, which has its "Undo".

## Decisions

### Ferry asks only when files would go
A question each time would soon be answered without reading. The clean-up and the question use the same function to tell which files go, so they cannot disagree. It is a dialog like the one for signing out, with "Delete" and "Cancel". The word is "Delete" and not "Clean up", as it cannot be undone.

### Sent and gone means cleaned up
Nobody but Ferry can delete a copy of a sent file, and nobody but the user a saved one. So the row can tell it from what is stored already, and it is right for entries from before the update as well.
*Alternative:* store the reason with each entry. More to keep, and unknown for old entries.

### "File missing" in place of "Deleted"
"Deleted" sounds like something done in Ferry, where removing makes the row go. "Not in gallery" would be wrong for music. The user chose the word on 2026-12-28. The bin stays, as someone deleted the file.

### Both in one share
There is one place for what became of the files. "2 cleaned up · 1 missing" would be too long for it, so the row says "3 missing", which is true for all, and the page tells them apart.

### All missing files of a group at once
The user wants one button for it (2026-12-28). It stands on the group's page, above the files, where "Retry all" stands for failed ones, and works like that: same type, quality and format, each file back in its place, no sheet and no share menu. The row in the list keeps its send button for the files that are left.
Files that were sent together mostly get too old together, so a tap on a group without any file opens its page too, where the button is (the user's choice on 2026-12-30). Its "Download again" still opens the sheet, for another quality or only some of the files.
*Alternative:* open the sheet with the link of the whole share. Whoever misses three of a hundred songs would have to find them there.

### One missing file on the page comes back without the sheet
The sheet for the link of a post shows all of its items, so whoever pressed the icon of one photo had to find it there again (the user, after trying it on a phone on 2026-12-30). On the page the file is known, so Ferry fetches exactly that one, the way the button for all does.
In the list the sheet stays, for another type or quality.

### Ask about the account when Ferry has forgotten the post
Ferry forgets what it read of a post after as many days as it deletes the files. Private posts would then nearly always end as failed rows with "Sign in", although the user is signed in. So Ferry asks first (the user's choice on 2026-12-30). Public posts are asked about too, as Ferry cannot tell them apart; their files still come without the account.

### The brush is Material's `cleaning_services`
Material's `brush` is one for painting and stands for editing in other apps.

### A choice of its own
With one choice "File missing" for both, rows would show up that say "Cleaned up". Whoever wants all grey rows chooses both.

## Risks / Trade-offs

- [After moving to a new phone the list may come along without the files, and sent ones then say "Cleaned up"] → "Download again" helps the same way.
- [Files may reach the new period while the question shows] → those go as well, as they would a moment later.
- [The brush is hard to make out at that size] → looked at on the emulator, and the words stand beside it.
