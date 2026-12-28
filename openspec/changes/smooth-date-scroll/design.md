# Design

## Context

See proposal.md for the motivation. While the handle is held, the list jumps to a new place with each movement of the finger. At the larger scales that is further than a screen, so each frame builds all rows anew. The measured phone had compiled all of the app, so this is real work and not a slow start.
What was measured does not tell the scales apart, and what in a row costs most is not known yet. Suspected: two animated parts and up to three fading pictures in each row, icons laid out within the text, and the animation of rows that come and go. Each picture that flies past is also loaded to its end.

## Goals / Non-Goals

**Goals:** scrolling by date without visible stutter on a fast phone at 120 Hz, and with as little as possible on a slow one.

**Non-Goals:** another look; other screens; a smaller list.

## Decisions

### Measure, change one thing, measure again
A recording of what each frame does comes first, with the same list of 5,000 files and the same movements by script for each scale. What does not help is taken back.

### Cheaper rows, not fewer
A row that is not selected, is not being retried and has its picture needs none of the animated parts. They are added only when they are needed. Which parts follow from the measurement.

### Pictures wait until the list is slower
While the list moves further than a screen at once, a row shows a picture only if it is in memory already. The others are loaded as soon as the finger slows down.

### Rules for the compiler
Ferry's libraries bring rules on what Android should compile at installation, Ferry itself brings none. A few lines in `baseline-prof.txt` add its own code. No benchmark module or plugin is needed for that.

### Plain bars only as a last resort
Rows as grey bars while flying past would be the cheapest, but they show less. Only if the goal is out of reach otherwise, and only after asking the user.

## Risks / Trade-offs

- [The goal is out of reach, as Compose builds a screen of rows in one go] → say so with the numbers, then ask about the bars.
- [Without its animated parts a row jumps when selecting begins] → the existing tests and a look at it.
- [An emulator draws in software and says little about a phone] → what counts is measured on a phone; a slow one is imitated with a slowed-down processor, as there is none at hand.
