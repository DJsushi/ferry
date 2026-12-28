# Design

## Context

See proposal.md for the motivation. What is there already:
- Each share is a job of WorkManager. Several run side by side; the items of one share are fetched one after another.
- A job tells its percentage as WorkManager's progress data, which holds 10 KB at most. The titles of 100 songs do not always fit.
- A save records each finished item at once under the job's number, a send all of them at the end.
- Cancelling works for the whole job: the engine's process ends, and what is half done is deleted. Moving a finished file to its place is never interrupted.
- When Android kills Ferry, WorkManager later starts the job anew with the same input.
- The input of a job names its items only by hashes; the job finds title and picture in what the sheet read.

## Goals / Non-Goals

**Goals:** a look into the app tells what is going on, and one unwanted item does not cost the others.

**Non-Goals:** pausing; changing the order; adding items to a running share; undoing a cancel, for which the link is shared again; speed and time left.

## Decisions

### The job tells the app directly
Jobs and app run in one process. A running job keeps its title, picture, action and items with their state in memory, where the list and the page follow it. `Fetches.start` enters the share before the job begins, so the
row is there at once, first with the site's name.
If Android kills Ferry, this memory is gone together with the job. When the job is started again, it enters itself anew.
*Alternative:* WorkManager's progress data. It survives, but has no room for the items, and there is nothing to show without a job anyway.

### Cancelling an item
The page adds the item to a set that the job watches. A waiting item is skipped when its turn comes. For the one being fetched, the job ends that fetch in the way a whole job is ended, deletes what is half done and goes on with
the next. If the file is already being moved to its place, it stays: the cancel came too late, and the row shows it as done.

Cancelled items are no failures. They count neither in "2 of 5" nor in the notice at the end, and leave no entry. When the last item that is not done is cancelled, a send hands over the
items that are ready, as if the others had been cancelled earlier: the X means "not this one", and the whole share has its own "Cancel". A save, and a send with nothing ready, is cancelled as a whole. For a save with
finished items the usual notice "4 of 10 saved" follows.

The set is also written to a small file for the job, which is deleted when the job ends. Without it, a job that Android starts again would fetch what the user has cancelled.

### Where running shares stand
Above the first date, under a header "Downloading", in both lists. The newest is on top. A row has the picture, the title, "2 of 5 · about 13 MB", a bar and an X in the send button's place. It cannot be selected.
While a save runs, its finished files are only on its page; when it ends, the row moves down to "Today" as a normal one. Otherwise the same share would stand in the list twice.

### One page before and after
The page of a running share is the page it has afterwards. Finished files of a save look and work as usual. Items still to come are paler and have an X. The one being fetched has a bar. When all is done, only the date is added at the top.
A share with one item has no page, as after the download: its row has the bar and the X.

### No question before cancelling
Sharing the link again brings an item back, and a save finds what it already has. The notification's "Cancel" asks nothing either.

## Risks / Trade-offs

- [The X is hit by mistake] → 48 dp large, and the item can be had again by sharing the link.
- [The bar jumps when items are cancelled] → with fewer items the finished part only gets larger, so it jumps forward, never back.
- [Fast updates make the list stutter] → the job tells changes twice a second at most, as for the notification.
