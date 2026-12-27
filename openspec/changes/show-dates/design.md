# Design

## Context

See proposal.md for the motivation. What is there already:
- `Download.used` is when an item was downloaded or last sent. The list is sorted by it, and a group stands where its last used file would.
- Rows are 56 dp high and have two lines. Nine of them fit on a screen 800 dp high with 104 dp to spare; a test checks that.
- The number on a group's picture is hidden from screen readers, because the second line says it.
- `DragSelect` looks for the row nearest to the finger among the keys it was given, so it passes over anything else in the list.

A mock-up with 620 made-up shares was made on 2026-12-27, with both kinds of headers.

## Goals / Non-Goals

**Goals:** the day of any row can be told without a tap, and the list stays as calm as it is.

**Non-Goals:** sorting or filtering by date; a calendar; dates in the notifications.

## Decisions

### Days for a week, then months
A header for every day would stand above nearly every row where someone downloads once a day. Recent entries are looked for by day, older ones rather by month. The date moves into the row there, so
nothing is lost. In the last seven days such a user still sees a header for each row; this was accepted, as it is a few rows at most.
*Alternative:* one header for "This week". Calmer, but the rows of these days would need their date too.

### The time of the last use
Sending a file again moves it to the top, so its time has to change with it, or the days would be out of order. The time of the first download is shown on the share's page.

### Two short lines at the end of the row
The date stands beside the title and the time beside the details. In one line, "14 Nov, 16:37" would take a third of the title's width on a small phone.

### Look
Headers use the style of the headings in the settings, without lines or boxes, on the list's own background so that rows pass below them. They are 34 dp high: nine rows and three headers then
fit where nine rows have to fit today.

### Languages and clocks
Android formats all dates and times in the phone's language and its 12 or 24 hours. A header changes when the day does, also while the list is open.

### The number on the picture is read out
As the second line no longer says it, a screen reader gets the number from the picture. A group without a title keeps "9 items" as its title, because it has no other name; there the picture stays
silent.

## Risks / Trade-offs

- [Titles are cut off earlier] → at 360 dp a title loses about 45 dp; checked on the emulator, also with the largest text.
- [The phone's clock was wrong once] → entries from the future stand under "Today".
