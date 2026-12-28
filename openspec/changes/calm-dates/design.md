# Design

## Context

See proposal.md for the motivation. `show-dates` weighed one header for the week against one for each day, and took the days because the rows would need their own date otherwise. On a phone with a long list the user found the dates "here and there"
awkward, and chose this way on 2026-12-28 from three. `mockup.html` beside this file shows the list before and after.

- `Dates.kt` holds the rules for headers and times. `headerKey` keeps the key of a header when "Today" becomes "Yesterday".
- `Entry` takes a list of up to two texts, one for each line.
- The handle of `scroll-by-date` takes the month from the rows and only the height of the headers, so it needs no change.

## Goals / Non-Goals

**Goals:** one place for the day of an entry, and fewer headers.

**Non-Goals:** the page of a share; rows that are still downloading; a failed row with "Retry" or "Sign in", whose button is wider and pushes the date further in; sorting or filtering by date.

## Decisions

### The header says roughly when, the row says exactly
One rule for the whole list. A row's text is a time only where the day is known from "Today".
*Alternatives:* a header for every day down to the oldest entry keeps every time, but costs about a third of the rows on a screen. A column with the day on the left, as in a calendar, keeps both, but takes about 45 dp from every title.

### "Last 7 days" rather than "This week"
It is the same span as now, and does not depend on which day a week starts with. "Yesterday" gets no header: it would often stand above a single row.

### The time of older entries goes
"26 Dec, 18:05" would take a third of the title's width on a small phone, and a second line for the time is what looks crowded now. The list is ordered by time in any case.

### Rows without a button keep its space
Else the date jumps to the edge there. The titles of these rows lose 36 dp. While the user selects, all buttons are gone and all dates stand at the edge, as before.

### Midnight
"Today" and "Last 7 days" get a fixed key each. Rows then move from one header to another at midnight. The list keeps its place by the topmost row, so it must not move; there is a test for that already.

## Risks / Trade-offs

- [Someone needs the time of an old single file] → it is still stored; showing it again somewhere is a change of its own.
- [Headers of days helped screen readers to jump from day to day] → they now jump from month to month, and each row says its date.
