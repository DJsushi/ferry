# Design

## Context

See proposal.md for the motivation. What is there already:
- `RecentSearch` knows what each file fits, and `find` already treats one kind as "any of" and several kinds as "all of". Only the look hides it.
- `RecentSearch.chips` leaves out what cannot tell the entries apart and keeps what is chosen. The search on the page of a share uses the same.
- `SearchState.chosen` is a set of `Chip`s that survives a turned screen.
- `SupportedApp` has the logos, and there are icons for video, audio and photo.

Material's guidelines, of which only excerpts could be read, let a filter chip open a menu and show that by an arrow. In narrow windows the whole chip is to open it, as an arrow alone is too small a target. All chips on a screen are to allow one choice, or all of them several.

## Goals / Non-Goals

**Goals:** who sees the chips for the first time knows what two choices together do, and sees what is chosen without scrolling through all choices.

**Non-Goals:** other filters, as by date or size; remembering choices after the search; changing what the text finds; the switches in the share sheet.

## Decisions

### One chip for each kind, with a menu
| Chip | Choices |
|---|---|
| App | one per app or address in the list, the most frequent first |
| Type | Video, Audio, Photo |
| Sent/Saved | Sent, Saved |
| State | Deleted, Failed |

"App" comes first, as it has the most choices. The chips never change their places. Checkboxes are known to mean "any of these", and chips side by side read like a sentence: "Reddit, X" and "Audio".
*Alternatives:* joined buttons for the small kinds save a tap, but look like the switches of the share sheet, which allow one choice only, and Material has replaced that style. The present chips with gaps and headings between the kinds need the most room and still do not show what is "or" and what is "and".

### A menu, not a sheet
It opens right below its chip, so that it is clear what it belongs to, and leaves the other chips and the rows below it in sight. The keyboard closes first to make room; a long menu scrolls. Tapping beside it or going back closes only the menu.
*Alternative:* a sheet as in the settings. It has more room, but stands far from the chip and covers more of the results.

### Several choices everywhere
"Sent/Saved" allows both too, although that leaves out only the failed ones. One chip that worked differently would have to be learned.
*Alternative:* two chips, "Sent" and "Saved", which save a tap. As an entry is either sent or saved, each would have to turn the other off, which nothing shows beforehand and no other chip does. The user chose the one chip on 2026-12-30.

### "State" for deleted and failed
The user chose the name on 2026-12-30, over "No file" and "Problems". "Cleaned up" of `ask-before-cleaning` fits it too.

### What a chip says
Its name while nothing is chosen, then the choices in the order of the menu: one, two with a comma, from three on the first and "+2". A long address is cut off. It is filled then, and its width changes smoothly.

### Numbers behind the choices
Each counts the files that fit the text, the other kinds and this choice, whatever else is ticked in the same menu. With groups on there may be fewer rows than that, as a share is one row.
A choice with 0 is pale but can be ticked, as a text typed later may change that. It stays in its place, and so do all choices while the menu is open, also when a download ends meanwhile.
They are counted beside the drawing, together with the results, from one look at the text.

### Clearing
"Clear" stands at the bottom of a menu, "Clear all" behind the last chip, each only while there is something to clear. "Clear filters" below "Nothing found" stays, as "Clear all" may be off the screen.

### Screen readers
A chip says its name and what is chosen, as "App, Reddit and X chosen", and that it opens a menu. A choice is a checkbox with its number of files.

## Risks / Trade-offs

- [One kind of file takes two taps] → the icons and the numbers make the menu quick to read; the text also finds apps by their name.
- [The menu covers most of the first rows, with six apps about seven of them] → the numbers tell what to expect, and one tap beside it shows the rows.
- [The four chips need about 440 dp in the mock-up, more than a phone of 360 dp has] → the row scrolls sideways as before, but over four chips in place of up to 16.
- [Counting makes typing slower] → measure with 5,000 entries as `search-recent` did.
- [The largest text makes the chips wide] → the row scrolls sideways as before.

## Measured

5,000 made-up entries in the minified release on the emulator with Android 17, with an app and a type chosen, on 2026-12-30:

| | Results | Numbers, after the results |
|---|---|---|
| No text | 24 ms | 17 to 24 ms |
| Letters of "harbor" | 13 to 29 ms | 3 to 5 ms |
| A text with a typo | 59 to 86 ms | 1 to 6 ms |

`search-recent` measured 47 to 57 ms for the first letter, 13 to 51 ms for further ones and 44 to 60 ms for typos. The numbers come after the results, so they hold up no letter. The typo's first search took longer than then, 86 ms, the second one 59 ms.

## Open Questions

- "Clear" is always in a menu, pale without a choice, so that the choices do not move with the first tick. Does the user want it so, or gone without a choice as decided above?
