# Design

## Context

See proposal.md for the motivation. What is there already:
- `RecentDownloads` keeps one record per item, choice and action in a DataStore, with `job`, the share it belongs to, and `place`, its place there. Clean-up, reuse, "already
  downloaded" and handing over all expect a file behind each record: they see `all`, which has only files. The list shows `entries`, which has those whose file is gone too. Records that cannot be read are skipped, also by older versions.
- `FetchWorker` goes on after a failed item, but keeps only the exception and the first three titles. It knows title, link, choice and reason of each failed item.
- `FetchRequest` can fetch single items of a link by the hashes of their ids. `ReadLinks` keeps the items of a link for the chosen period, and for a month at most.
- Since `keep-links` entries stay until the user removes them. Those whose file is gone are records of their own under keys that start with `gone`, and offer "Download again".
- Since `show-running-downloads` a running job tells the app its items and their state, running shares stand at the top of the list, and single items can be cancelled.
- Since `open-where-it-matters` a notification can open the page of its share.
- Reasons are string resources: a number that changes with each build.
- Tried on a phone on 2026-12-27: of 50 songs one was lost to a timeout. On an emulator YouTube refused every music track with "Sign in to confirm you're
  not a bot", which Ferry reports as "This content is private or needs a login".

## Goals / Non-Goals

**Goals:** a failure can be put right with one tap, and nothing that failed is mistaken for a file.

**Non-Goals:** retries by Ferry itself, apart from waiting for the connection; going on with cancelled downloads; getting around a refusal; retrying in another quality,
for which the link is shared again; "Retry" for entries whose file was deleted, which have "Download again".

## Decisions

### Failures are records of their own
They live in the same DataStore under keys that start with `failed`, so that a finished retry can remove the failure and add the file in one step. All code that looks for files never sees
them. A record holds the item's id, the link, title, picture, site, action, choice, post, share, place, reason and time. Its key is action and item, or action and
link where the item was never known: a second failure replaces the first and moves to the newer share, as a file sent twice does.
*Alternative:* a file record without a location. Each place that expects a file would need an exception, and one forgotten would offer to send nothing.

### Reasons get names, and each name an offer
The reason is stored under a fixed name. One table maps it to the text and to the offer:

| Offer | Reasons |
|---|---|
| "Retry" | no connection, no answer in time, download failed, link, Spotify track or page unreadable, page too slow, engine cannot read the site, address expired, site refuses for now |
| "Sign in" | login needed on a site that Ferry can sign in to, login ended by the site, account paused |
| nothing | no matching song, removed, private on other sites, playlist may be private, not supported, podcast, account cannot see it, link holds several items |

An unknown name, for example after going back to an older version, reads as "The download failed" with "Retry".

"Sign in" opens the same sheet as the notification does today (`ShareActivity.ask`). The share goes on from there as a new one, and its success removes the failed row.

### What counts as failed
Records are written when the job ends, where it reports a failure today: for each item that is missing, and for the whole link when it could not be read. Until then the page of the running share
shows the failure in the item's place, without a button. A cancelled share writes none. A login that is needed while the
sheet is on screen is no failure yet, because the sheet goes on with the offer to sign in. If the user then closes the sheet, that is a decision, as a cancel is.
Links that fail in the sheet before "Download" are not recorded either: nothing was started, and the message is on the screen.

### A retry is a job that knows its share
The request carries the share it belongs to. The job fetches the picked items like any other, takes post and place from the failure records, and stores the files under
the old share. For this the place has to be that of the pick. A save does that already; a send numbers only the files that arrived, and changes to the same.
The share moves to the top of the list, as after sending a file again.

The failure record notes the id of the job that retries it. While that job is not finished, the row shows progress and an X instead of the button, also after Ferry was closed. Several
retries run side by side, as shares do.

A retry tells the app its state like any running job, but the list shows it in the failed rows and leaves it out at the top. Otherwise the same item would stand there twice, and nobody would look
for it at the top after pressing a button further down. The X cancels one item, as for a running share, and the row is a failed one again.
Rows being retried cannot be selected, like other running ones. So none can be removed while its file is on the way.

If the link's items are no longer kept, the job reads the link again. For a long playlist that takes a while, but happens only after the period or when Android has cleared the cache.
*Alternative:* store the whole item with the failure. Faster in that rare case, but a second form of the same data that later versions have to read.

### A retried send stays quiet
The moment for the chat may be over when it is ready, and several retries would open several share menus. So it becomes a row with a send button. The user chose this.

### Waiting for the connection inside the job
When an item fails or the link cannot be read, and Android reports no network with internet access, the job waits for one, up to ten minutes, and tries the same item again. With a
network present the failure counts, so a site that is down does not hold up anything. The bar stands still and the text says "Waiting for connection".
*Alternative:* let WorkManager run the job only with a network. It would wait for days, but it stops the job and starts it anew: the sheet of a send would lose
its progress, and since Android 12 a job started in the background may not become a foreground service.
*Alternative:* wait without an end. The time counts towards the six hours a day that Android allows.

If Android allowed no foreground service in the first place, the job has ten minutes in all. Android then runs it again later, and the finished items are kept, as today.

### Stop after five refusals in a row
"Sign in to confirm you're not a bot" and YouTube's message about too many requests become a reason of their own, checked before the words that mean a login. After five in a row the
job asks for nothing more; asking on would achieve nothing and might prolong the refusal. Items that Ferry already has are still handed over. One that is
downloaded in between starts the count anew. Five is a guess: one or two refusals can be chance.

### Failures in the list
Failed rows are as high as others, with an error icon in place of the picture's corner count, the reason in the second line in the error colour, and the button at the end. In a share's page
they come first, because nobody would find one among 50. Deleted ones stay in their old places, as `keep-links` has it. In "Files" the failures of a share are one row, so that even 100 of them do not bury the files.
A tap shows the whole reason in a snackbar, as two lines are often too short for it.

### The account
Retrying may need the post's page again, when the addresses from the first reading have expired after an hour. The rule so far was one page for each share, and no other unless the
link is shared again. A retry is the same decision by the user, made with a button. So it gets the same treatment: the warning, unless turned off, one page for all retried items, and none
for a paused account. The sheet for the warning exists; it gets the retry to start after the yes instead of the choices.

### Songs without a match in "Pick next 100"
They are failed records whose reason offers nothing. The sheet reads them together with the downloads. Should such a song get a match later, it can be picked by hand, or comes up again once its
failed row is removed.

### In the search
"Failed" is a chip of the same kind as "Deleted", so both together show all entries without a file. Failed items that fit are rows of their own in the results, also with "Files" on, where
the list has one row for all failures of a share: someone who looks for one song wants to retry that one.

### Failed rows stay
The user decided this on 2026-12-27 for all entries: only "Remove" makes Ferry forget one. So the clean-up passes over failures.

### A deleted file and a failed download of the same item
Someone presses "Download again" on a grey row, and the download fails. Two rows for one item would be confusing, so the failure takes the place of the grey record, in one step. Its
row offers more: the reason, and "Retry" with the same choice. A file that is still there stays beside it, for example in another quality.

## Risks / Trade-offs

- [YouTube changes the words of its refusal] → it is then reported as today, and nothing else breaks. The words are kept in tests.
- [Failed rows clutter the list] → one row for each share, and removable, many at once by dragging.
- [The reason is wrong, and "Retry" is missing where it would help] → sharing the link again always works.
- [A share is removed as a whole while one of its items is retried] → the retry goes on, and the file then appears as a new row. Rare, and nothing is lost.
- [Waiting uses up Android's time for background downloads] → ten minutes at most for each interruption.

## Migration Plan

Nothing is converted: older records stay, and no failures exist yet. An older version installed over this one skips the new records. The commits are plain `feat:`, as nothing is taken away.
