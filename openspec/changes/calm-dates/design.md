# Design

## Context

See proposal.md for the motivation. On 2026-12-28 the user found the dates "here and there" awkward. Fewer headers ("Today", "Last 7 days", months) were drawn up first, but the user prefers those there are. `mockup.html` beside this file
shows the list before and after.

- `Dates.kt` holds the rules for headers and times. `Entry` takes a list of up to two texts, one for each line.

## Goals / Non-Goals

**Goals:** one short text for each row, always at the same place.

**Non-Goals:** the headers; the page of a share; rows that are still downloading; a failed row with "Retry" or "Sign in", whose button is wider and pushes the text further in.

## Decisions

### Headers stay
Recent entries are looked for by day, older ones rather by month, as `show-dates` says. The header of a day also keeps weekday and time for the whole week.
*Alternative:* "Last 7 days" in place of the days. Fewer headers and the date always in the row, but weekday and time go. The user decided against it.

### The time of older entries goes
"14 Nov, 18:05" would take a third of the title's width on a small phone, and a second line for the time is what looks crowded now. The list is ordered by time in any case.

### Rows without a button keep its space
Else the text jumps to the edge there. The titles of these rows lose 36 dp. While the user selects, all buttons are gone and all texts stand at the edge, as before.

## Risks / Trade-offs

- [Someone needs the time of an old single file] → it is still stored; showing it again somewhere is a change of its own.
