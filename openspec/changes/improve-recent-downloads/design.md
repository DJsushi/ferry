# Design

## Context

See proposal.md for the motivation. Each stored record already names the job that handed the file over
last (`job`), and files of one share have the same one. `SentFiles.shareMenu` takes several files.
A notification is shown either by the job or by a sheet the user just left, so both must be able to
build the same one.

## Goals / Non-Goals

**Goals:** one small addition to the stored record; old records stay readable.

**Non-Goals:** selecting in the grouped list; "select all"; search; groups across several shares.

## Decisions

### Settled with the user on 2026-12-25
- Both modes, switched at the top by "Groups | Files" in place of the title; the tab already says "Recent".
  The first version had one icon there, and neither the mode nor the groups were obvious. Ferry starts grouped and keeps the last mode.
- A group's row has stacked pictures with the number of files on them. *Alternative:* a tinted card; it stands
  out more, but needs space around every group in a list that should be compact.
- A group opens on its own page. *Alternative:* unfold in place; one step less, but then some rows
  could be selected and others not, and a long group pushes the rest away.
- Selecting starts with a long press, only where rows are single files. Send is at the bottom right,
  remove to its left, smaller and plain. Rows have no remove button.
- Removing shows "Undo" for a few seconds.
- An Instagram post is named by its account and the first line of its caption, "natgeo - Monkeys & humans…", without
  a leading credit such as "Videos by @someone |", which would fill the line. Without a caption it stays "Post by natgeo".
  Groups stored before keep their name; Ferry is not released, so old data needs no care.
- Only the bar moves in the progress notification. Numbers that change twice a second cannot be read.

### A group is a job
Records with the same `job` form a group, so nothing new is stored for that. The record gains the
post's title and the item's place in the post, which keeps the order when only some files are sent again.
*Alternative:* a separate table of shares; more to keep in step for no gain.

### Remove the record at once, the file later
The record goes when the user presses remove, and "Undo" writes it back. The file is deleted when the
message with "Undo" goes. If Ferry dies in between, the entry stays gone, and the existing clean-up
deletes the file after the chosen period.
*Alternative:* hide the entry and remove it later; it would come back when Ferry is closed too early.

### Contents are read from the files
How many videos and photos there are and how big they are is asked from the files' own addresses, so
the job and the sheet need not pass it around. The estimate for the progress comes from the sheet.

## Risks / Trade-offs

- [A file sent twice is listed only in its later group] -> the group's count says how many it still has.
- [Pictures of old entries expire on some sites] -> a plain box, as today.
- [Without the notification permission none of this is seen] -> as today; the list has the files.
- [A cancelled share that reused files of an earlier one] -> those files stay split off from their old
  group, because the job claims them before it downloads the rest; that protects them from the clean-up.
