# Design

## Context

See proposal.md for the motivation. While the handle is held, the list jumps to a new place with each movement of the finger. At the larger scales that is further than a screen, so each frame builds all rows anew. The measured phone had compiled all of the app, so this is real work and not a slow start.
What was measured does not tell the scales apart, and what in a row costs most is not known yet. Suspected: two animated parts and up to three fading pictures in each row, icons laid out within the text, and the animation of rows that come and go. Each picture that flies past is also loaded to its end.

## Goals / Non-Goals

**Goals:** scrolling by date without visible stutter on a fast phone at 120 Hz, and with as little as possible on a slow one.

**Non-Goals:** another look for rows; other screens; a smaller list.

## Decisions

### Measure, change one thing, measure again
A recording of what each frame does comes first, with the same list of 5,000 files and the same movements by script for each scale. What does not help is taken back.

### A strip of real rows while the finger is too fast
Beyond a certain speed each frame shows a wholly different screen, so nobody can tell whether rows are missing. The list then gives way to a strip, a list of its own whose items have no fixed content: which row one shows is said when it comes in at the edge.
- *Moving:* the strip runs without a break in the direction of the finger. It joins on to the rows that are on the screen, so its beginning does not show.
- *Leaving out:* it takes some rows that follow each other, then goes on with those of the place where the finger is now. All stay in order. The first row of a group is chosen so that exactly one screen is left to run to the finger's place.
- *Braking:* as soon as the finger is slower than the strip, no more rows are left out. The last screen comes in whole while the strip slows down evenly, in about 150 ms.
- *Landing:* the list itself is built behind it, a few rows a frame, and takes over when both show the same.
- *Turning round:* the strip turns with the finger and goes on with rows from its place.
- The plate always shows the date of the finger's place, the header that of the topmost row.

*Alternatives:* all were tried in a test app on a phone. Grey bars looked bad to the user, a blurred picture of the rows too slow. Whole pages that change without movement seemed to lag, and pages that slide in were better, but not as smooth as the strip.

### The phone sets the pace
Ferry measures while the strip runs how long a row takes and what else a frame needs. Rows get 80 % of a frame less the rest. That gives the speed of the strip, and the strip takes over at 1.1 times that speed, where the list itself could no longer keep up. So the switch hardly shows, and a slow or hot phone gets a slower strip instead of a stuttering one. Speeds at which rows move by about a whole or half their height more in each frame are avoided, as rows then seem to stand still or to run backwards.

### The goal counts the work on the UI thread
At first it was 99 of 100 whole frames within 8 ms. That counts the time a frame waits too, and even the small scale, which looks smooth, hardly ever reaches it. The user changed it on 2026-12-28 to 95 of 100 frames with at most 10 ms of work on the UI thread, about what the test app reached on a phone.

### Groups of 3 to 10 rows
Single rows from everywhere would flicker, as neighbours often look alike. The size follows from how much faster the finger is than the strip: about 10 rows at 1.2 times, 3 from 4 times on, each by up to 2 more or fewer at random, so that no beat shows.

### Rows stay as they are
Making them cheaper was tried in two steps on 2026-12-28: one icon for all rows, and more rows kept to be used again. Neither made a difference that stood out from the noise, so both were taken back.

### Pictures wait until the list is slower
While the list moves further than a screen at once, or the strip runs, a row shows a picture only if it is in memory already, and else the plain square. The others are loaded as soon as the finger slows down.

### Rules for the compiler
Ferry's libraries bring rules on what Android should compile at installation, Ferry itself brings none. A few lines in `baseline-prof.txt` add its own code. No benchmark module or plugin is needed for that.

## Risks / Trade-offs

- [A single row takes longer than a frame on a slow phone at 120 Hz] → the strip runs slower there; the handle may still stutter a little.
- [The rows of the strip lag a little behind the plate] → a few hundredths of a second, accepted.
- [While the strip runs, a screen reader finds no rows in it] → the finger is on the handle then; the list is back when it lands.
- [Rows come or go while the strip runs] → it ends, and the list shows the right place.
- [An emulator draws in software and says little about a phone] → what counts is measured on a phone; a slow one is imitated with a slowed-down processor, as there is none at hand.
