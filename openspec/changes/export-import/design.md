# Design

## Context

See proposal.md for the motivation. The list and its settings are one DataStore, the defaults per site another. Copies of sent files lie in Ferry's own folder, which goes when Ferry is uninstalled. Saved files are in the gallery or the music; the list knows only their addresses. After an uninstall Android no longer
counts them as Ferry's, so that from Android 10 on Ferry should not see them without a permission. That and how to find them again is not tried yet (task 1.2).

## Goals / Non-Goals

**Goals:** everything that can be brought along to a new phone is there again, and nothing is there twice.

**Non-Goals:** exports by themselves at set times; a cloud; encryption; choosing by date; logins, downloads that are running, and what Ferry only stores to be faster.

## Decisions

### A plain ZIP file
`ferry-backup-2026-12-28.zip`. Android has no usual format for backups. A ZIP file opens on any computer, so that the media are of use without Ferry too. The list is JSON inside, with the number of its format. Ferry goes by what is inside and not by the name.
*Alternative:* an ending of its own, such as `.ferry.bkp`. No computer would open it, and Android's file picker cannot look for unknown endings.

### What the user chooses
"Sent files" and "Saved files", each with its size, and below them videos, audio and photos. List, settings and defaults are always in it, as they are small. The user did not ask for a limit by date when it was offered on 2026-12-28.

### Android's own file dialogs
They need no permission and reach a computer, a card or a cloud app.

### In the background
Gigabytes take minutes. A job with a notification does it, as for downloads, and can be cancelled. The media are only packed, not compressed, as that would gain nothing.

### Import adds
An entry that is there already stays; if its file is gone and the backup has it, it gets that. Before anything happens Ferry shows what is in the backup, with switches for settings, sent and saved files. Settings and defaults in the backup take the place of the present ones only with the switch on.

### Saved files are looked for first
With the permission to read media Ferry looks in its own folders for a file with the same name and size. If there is one, the entry leads to it. Only others are added. That works without media in the backup as well, so that after a new installation rows do not say "File missing" for files that are there.
*Alternative:* add all and look whether Android had to change the name. No permission, but it tells nothing about the file that was there, and the row could not lead to it.

### Imported copies are not cleaned up at once
A backup from last spring holds files that are over the period on the day of the import. So the period counts from the import for them, while their rows keep their old time and place. What goes over the space is named before the import and left out, the longest unused first.

### New numbers for the shares
Files of one share are held together by a number that another share may have here. So each share gets a new one.

### A backup is not to be trusted
It may be broken or made by somebody else. Names in it never lead out of Ferry's folder, addresses of files in it are not used, only web links are taken, and an entry that cannot be read makes no other fail. What is unpacked is measured while it is written, and not taken from what the file says.

## Risks / Trade-offs

- [Whoever has the file sees what was downloaded] → Ferry says so before an export.
- [Rows that lead to files Ferry found need the permission for good] → without it they say "File missing", as today.
- [A file that was renamed or edited is added a second time] → said in the import's text only if a test shows that it is common.
- [A type of site or format that an older Ferry does not know] → the number of the format; a newer one is refused with the advice to update.

## Open Questions

- Does Android 14's choice of only some pictures count as a no? Suggested: yes, with the same question as after a refusal.
