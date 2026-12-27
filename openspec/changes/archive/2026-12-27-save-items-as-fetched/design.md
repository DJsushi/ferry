# Design

## Context

See proposal.md for the motivation. `FetchWorker` first fetches all picks into `cache/fetch/<job>`, then hands all of
them over in `deliver`, then records them together with `RecentDownloads.add`. A cancel during the hand-over takes
back the files already there. `add-item-picker` chose this ("One job per share, items inside it"), so that cancel,
progress and notification stay one each. That stays; only the moment of the hand-over changes, and only for saves.

What is already there and helps:
- `RecentDownloads.reuse` finds a file by item, choice and action before anything is downloaded. WorkManager runs a
  killed job again from its start, with the same id.
- A playlist video is recorded with the choice that fits it once it is read, which may be lower than the picked one.
  `FetchWorker.fetch` looks for a known file again after that reading, so a second run reads the video but does not download it.
- The result notification has the job's id, so a later one replaces an earlier one.

## Goals / Non-Goals

**Goals:** a finished item survives a cancel, a crash and a restart of the job.

**Non-Goals:** going on in the middle of a half-fetched file; fetching several items at once; any change to sends.

## Decisions

### Finished files stay after a cancel
Agreed with the user on 2026-12-26. It replaces "cancel leaves no file" from `add-item-picker` for saves of several items.

### Fetch, save, record, then the next item
For a save, each pick goes through all three steps before the next one starts, and its folder in the cache is deleted
after that. A send keeps today's order: fetch all, hand over all, record all.
*Alternative:* the same order for sends too; but their files are of no use before the share menu opens.

### Saving and recording cannot be interrupted
Both run in one `NonCancellable` block. An item that is fully fetched therefore ends up in the gallery and in the list,
or in neither. The copy takes seconds at most, so a cancel still feels immediate. Taking back saved files is no longer
needed, and the code for it goes (`undo` for saves, `MediaLibrary.delete`).
*Alternative:* let a cancel stop the copy. It could then hit between saving and recording, and leave a file that Ferry
does not know and would save a second time.

### One time for the whole job
Each record gets `used` = the job's start minus its position in the picks, and `place` = that position. The order in the
list is then right from the first item on, and no record has to be written again at the end.
*Alternative:* the time each item was finished; single files would then be listed in reverse.

### Clean up once, at the end
`RecentDownloads.add` also cleans up, which asks Android about every listed file. After each of up to 300 items that adds
up, so the items are recorded without it, and the clean-up runs once at the end. After a cancel, the next start of
Ferry does it, as always.

### A notification after a cancel
Confirmed by the user on 2026-12-26. Today a cancel is silent. Now it leaves files behind, so the user should learn which: "Stopped · 4 of 10 saved" and
"Saved · 4 videos · 13 MB". It opens Ferry's list, as the one for a finished save of several items does.

It is shown whenever the job is stopped with something saved, not only after "Cancel", because telling the two apart
is not needed: when Android runs the job again, the job first removes the notice, and its result takes the same place.
*Alternative:* stay silent; less code, but the user who pressed "Cancel" finds files they may not expect.

### A test of the job without the engine
`FetchWorker` has no unit test, because yt-dlp does not run there. Photos do not need it: with a kept reading of the link
(`ReadLinks`) and a small local web server for the pictures, `TestListenableWorkerBuilder` from the test library already
in use can run a whole save. The media store is a fake content provider, as in `NotificationsTest`. Not tried yet; if
the fake cannot do it, the scenarios are checked on the emulator only, and that goes into "Follow-ups".

## Risks / Trade-offs

- [Killed between saving a file and recording it] -> that one item is saved twice after the restart. The window is
  milliseconds; today it affects all items.
- [Android 9 and older may not index a saved file, so it is not recorded] -> it is fetched again after a restart. As today,
  such a file is missing in the list.
- [Killed during the copy] -> on Android 10 and newer the half file stays hidden and Android removes it itself; on older
  versions it stays visible, as today.
- [The user cancels in the last moment] -> the notice may say "10 of 10 saved". True, and rare.
- [The user removes entries or deletes files while the job runs] -> the job goes on; the last notification leaves out the
  size when a file is gone.
