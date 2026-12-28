# Design

## Context

See proposal.md for the motivation. What is there already:
- Compose has no scroll bar for lists on Android.
- All animations in Ferry go through `Motion`, which turns them off with Ferry's setting or Android's.
- The "Paste link" button stands at the bottom right, and each row has its button at the right edge.
- Swiping inwards from either edge is Android's back gesture. Since Android 10 an app can reserve up to 200 dp of each edge for itself.
- `RecentScreen` has three scroll states: groups, files and the results of a search. Rows and headers come from `parts`, keyed by `headerKey`; at the end stands an empty item of 88 dp for "Paste link".
- Running shares stand above the first date under a header "Downloading", and items being retried show in their old place. Both are `RunningRow`s and came after the prototype.

What was tried, and what was wrong:

| Tried | What was wrong |
|---|---|
| A long blob that follows the finger wherever it is | stretched far too much, and vanished instead of becoming the handle again |
| A flat blob above the finger, its speed growing steadily, its label changing between day, month and year | not centred, too long and too narrow; the label changed all the time, and nobody could tell the speed |
| A round blob of 86 dp with one to three arrows, built as a prototype on the branch `scroll-by-date` | on a phone the thumb covered the month |

The user liked the plain plate that the last one showed with animations off, and the labels with years in Google Photos. `mockup.html` beside this file puts both together and holds the exact sizes, springs and times, with the slowest speed at 3; its switch for that was only for choosing. The user tried
it on 2026-12-28: plate, distances, labels and hint are right. The plate then followed the finger all the way inwards; snapping, the arrows and the faster small scale were added after that, and the user agreed.

## Goals / Non-Goals

**Goals:** any date within one movement of the thumb, exact to a few rows without letting go, and always readable.

**Non-Goals:** the handle on a share's page, in the settings or in the sheet's list; a tap on a label that jumps there; choosing a date from a calendar.

## Decisions

### Three scales, chosen by pulling inwards
The list moves with the finger's way up or down, multiplied by a factor that depends on how far in the finger is from where it came down:

| Scale | From | Back below | Factor |
|---|---|---|---|
| small | 0 dp | | 3 |
| medium | 51 dp | 27 dp | the middle of the other two, as a ratio |
| large | 95 dp | 71 dp | what is left of the list divided by what is left of the finger's way, so the end can always be reached |

A scale is laid once, when it begins: through the finger's height and the place of the list at that moment, with one factor above and one below. Until the next change each height stands for one place. A finger above or below the handle's way counts as at its end. So the labels stand still
while the finger moves, and moving back leads back to the same row. The prototype worked the factor out anew at each movement, and labels would have drifted.
When rows come or go meanwhile, such as a finished download, the topmost row stays where it is and the same scale is laid anew from there, with new labels. The plate does not snap and nothing vibrates.

In languages from right to left all of this is mirrored: the handle is at the left edge, and inwards is to the right.
*Alternative:* the finger's height is the place in the list, as in Google Photos. Simpler, and enough for months, but in a list of 2,000 rows each dp skips about three.
*Alternative:* 1.5 or 5 for the small scale. Tried in the mock-up: 1.5 is no faster than a swipe, and at 5 a row is only 11 dp of the finger's way. The user chose 3, which is 19 dp.
*Alternative:* a joystick, where holding still scrolls on. Stopping at a date would be a matter of luck.

The scales began at 34 and 68 dp first, with the plate at 114 and 150 dp, and ended 10 dp further out. On a phone the user found them a little too close together, and a thumb that drifts sideways while it scrolls changed them by accident.
Now 24 dp lie between beginning and end. The user is content with both, on 2026-12-28.

### The plate
76 dp wide, with the short month and the year in the theme's main colour, and one to three arrows above and below, as many as the scale is large. Its middle is at the finger's height. It has one place for each scale, so that one feels
and sees which of the three is on:

| Scale | End of the plate from the edge | Height |
|---|---|---|
| small | 78 dp | 82 dp |
| medium | 124 dp | 96 dp |
| large | 170 dp | 110 dp |

A spring (stiffness 420, damping 26, for a mass of 1) moves it from one place to the next, together with the labels. Between two places it gives way like a rubber band, by `14 dp * (1 - e^(-way / 40 dp))`, where the way counts from
where the scale began. So one feels that there is more to come, and at the third place that there is not. With animations off it stands in its new place at once.
*Alternative:* follow the finger all the way, so that it never covers the plate. Tried: it stretches too far, and nothing tells which scale is on.

### The labels
They stand in a column with the plate and mark where each day, month or year begins. Shown is the finest unit of which at least 60 % and at least four labels find room, 34 dp apart. Where none does, months are shown if at least four
of them are within reach, else days, and those without room are left out. The first month of each year also says the year and is kept before others. No label shows within 15 dp of the plate.

When the scale changes, the labels move as if it was zoomed: old ones go on to their new height while they fade, new ones come from their old height. With animations off they change at once.

### The hint
A pill near the finger, "Pull inwards for bigger steps", with a dot that slides inwards. It comes 350 ms after the handle was grabbed. At the medium scale it says "Pull further for even bigger steps", and it goes when the large
scale is reached. From then on it never shows again. Until then it shows for the first three times the handle is held, so that it does not become a nuisance. A flag in Ferry's settings store keeps this. With animations off the dot stands still.
The user asked for the second step on 2026-12-28, after the mock-up, where the hint still goes with the first change.
*Alternative:* let it go with the first change of the scale. Then nobody is told that there is a third scale.
*Alternative:* explain it on the help page. Nobody looks there for a gesture they do not know of.

### Back while holding
The handle's own area, 48 x 64 dp, is reserved from the moment it is visible until it is gone, two seconds after the list has stopped or the handle was let go, so that nobody grabs it as it vanishes and swipes back instead. While it
is held, Ferry also takes and ignores every back, from the other edge or a button. Going home cannot be blocked, and should not be.
Without the handle on the screen, back works from both edges as ever.

### Jump by row, not by distance
Scrolling a lazy list by a long distance builds every row on the way. All rows are equally high, and so are all headers, so the place is computed and the list jumps to the row and its offset.
Running rows have the same least height, 56 dp, but another content; whether they are really as high as the others, also with the largest text, is checked first. If not, their height counts on its own.
"Downloading" is a part like any other, without a label. While it is at the top, the plate and the handle say the month of the first row with a date.

### When it appears
From three screens of content on, which is about 30 to 35 rows on a normal phone. Rows count, not files, so "Files" gets there sooner than "Groups". It ends above "Paste link". It does not take part in selecting: a selection stays while scrolling with it. Screen readers do not see it, as they move by headings.

### What is taken from the prototype
The branch `scroll-by-date` has tested code for the places of rows, the change between speeds, jumping and ignoring back. That is taken over by hand, as
`RecentScreen` has changed much since; the blob, its springs and the test build are not. The branch can go once this is built.

## Risks / Trade-offs

- [Scales, distances and sizes feel wrong in the hand] → the user tried the mock-up on a phone, and tries a test build before the rest is built.
- [A finger that is pulled in further than the third place covers the plate] → accepted by the user: pulling further does nothing, and the plate shows by stopping that this is the end.
- [Labels and plate cover rows while scrolling] → only while the handle is held.
- [A phone maker ignores the reserved area] → Ferry still ignores back once the handle is held.
- [Fast scrolling stutters while pictures load] → pictures load only for rows that stay; measured with 5,000 rows.
