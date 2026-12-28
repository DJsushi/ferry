# Design

## Context

See proposal.md for the motivation. On 2026-12-28 the user found the dates "here and there" awkward. Fewer headers ("Today", "Last 7 days", months) were drawn up first, but the user prefers those there are. `mockup.html` beside this file
shows the list before and after.

- `Dates.kt` holds the rules for headers and times. `Entry` takes a list of up to two texts, one for each line.
- `SupportedApp` has the logos of all nine sites, which the help screen shows in one colour. A site without one is possible in old entries.

## Goals / Non-Goals

**Goals:** one short text for each row, always at the same place; site, type and sent or saved seen without reading.

**Non-Goals:** the headers; the notifications, the share sheet and the settings; the page of a share; rows that are still downloading; a failed row with "Retry" or "Sign in", whose button is wider and pushes the text further in.

## Decisions

### Headers stay
Recent entries are looked for by day, older ones rather by month, as `show-dates` says. The header of a day also keeps weekday and time for the whole week.
*Alternative:* "Last 7 days" in place of the days. Fewer headers and the date always in the row, but weekday and time go. The user decided against it.

### The time of older entries goes
"14 Nov, 18:05" would take a third of the title's width on a small phone, and a second line for the time is what looks crowded now. The list is ordered by time in any case.

### Level with the button
Beside the title alone the time hangs above the middle of the button, which shows most where title and details are short. The user noticed it in the mock-up on 2026-12-28. Halfway up the row both stand on one line.
The second line loses about 45 dp to it. What it says of a file fits beside that at 360 dp.

### Rows without a button keep its space
Else the text jumps to the edge there. The titles of these rows lose 36 dp. While the user selects, all buttons are gone and all texts stand at the edge, as before.

### The logo on the picture, in colour
The user's idea of 2026-12-28. It frees enough of the second line to keep quality and format. It stands at the start, as the number of files and the sign of a failure stand at the end. It fills the whole disc, as the user asked
after seeing a small logo on a white one: Spotify's and Reddit's logos are discs themselves, the others stand white on their colour. So those of X and TikTok, which are black, can be seen in the dark theme too, which is why
`show-supported-apps` had taken one colour. An edge in the colour of the list sets the disc off from the picture. The help screen stays as it is.
*Alternative:* the site's name in the second line, without a logo, breaks no owner's rule, but quality and format would have to go. *Alternative:* chips. Calm rows get many outlines, and chips look as if they could be tapped. Both are in the mock-up.

### Icon and word together
Only an icon for "Sent" beside the send button would look like a second button, and one for "Saved" like "Download again". So the word stays. The type has no word, as "1080p" and "320k" say enough beside the icon.

### One place for what became of the file
"Sent", "Saved" and "Deleted" share the last place, so the line reads the same way in every row and is never longer than two parts. For a deleted file it no longer says whether it was sent or saved; the filters of the search still know. A wider gap between the
parts looked like a mistake to the user in the mock-up, so the same dot stands everywhere. What failed still comes first, in red, as something can be done about it.

### Groups
The type stands with quality and format if all files of a share have the same, else alone, one icon for each type. As today, a share with both sent and saved files says neither.

## Risks / Trade-offs

- [The owners' rules for their logos, listed in `show-supported-apps`: TikTok wants written permission, others at least 16 to 30 px or space around it] → the user decided on 2026-12-27 to show them in the help screen anyway; here they are shown more often and smaller. Taking them out again means the
  site's name in the second line.
- [The disc covers a part of the picture] → 18 of 40 dp wide, partly outside.
- [With the largest text the line does not fit] → it is cut off at the end, where "Sent", "Saved" or "Deleted" stands. A deleted row is grey as well.

- [Someone needs the time of an old single file] → it is still stored; showing it again somewhere is a change of its own.
