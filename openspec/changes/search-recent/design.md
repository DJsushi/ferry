# Design

## Context

See proposal.md for the motivation. What is there already:
- `share/Search.kt` finds items by title and artist, ignores case, accents and punctuation, allows a typo or two when nothing matches exactly, and tells which letters matched. The
  list of a playlist's songs uses it.
- `ItemList.kt` has a search field and tells a screen reader the number of finds once typing pauses.
- `RecentScreen` shows groups or files, with one top bar for the list, a group's page and a selection.
- `SupportedApp.of` gives the name of the app behind a site.
- Entries from before `keep-links` have no artist.

## Goals / Non-Goals

**Goals:** anything in the list is found within a few letters or taps, and a result can do all that a row can do.

**Non-Goals:** filtering by date, for which the handle of `scroll-by-date` is there; sorting; remembering earlier searches; searching on the sites; a button that selects all results.

## Decisions

### A mode of the list, not a screen of its own
The icon stands at the left of the top bar, opposite the question mark. In the search, the field takes the place of the switch between groups and files, and the arrow the place of the icon. The list below
stays the same list, so rows, dates, selecting and the handle need nothing new. "Paste link" leaves meanwhile, as it does while selecting.
Going back once ends the search and shows the list where it was. A page opened from a result leads back to the results.

### One kind of chip widens, two kinds narrow
| Kind | Chips |
|---|---|
| Type | Video, Audio, Photo |
| What was done | Sent, Saved |
| File | Deleted |
| Site | one per app in the list, by its name, the most frequent first |

"Audio", "Photo" and "Reddit" together mean audio or photos from Reddit. A kind is only offered when it can tell rows apart: with nothing but videos in the list there are no chips for the type, and
without a deleted file no "Deleted". The chips stand in one row that scrolls sideways, chosen ones keep their place.
Chips alone are a search too, without any text.

### Each word may match somewhere else
Every word must be found in the file's title, its artist, the title of its post or playlist, or the name or address of its site. So "natgeo harbour" finds a photo by its post and its caption. Matching letters are
marked in the title, as in the list of songs.
`Search` therefore takes any number of texts for each entry instead of two. It moves to a package of its own, as two features use it now.

### Groups in the results
With "Groups" on, a share whose files all match is one row, as in the list. If only some match, these are rows of their own. A match in the post's title counts for all of its files, so searching for a post
shows one row and searching for a song shows the song. With "Files" on, all are single rows.
*Alternative:* always show the group with "3 of 50 match". The user would have to open it to see which three.

### While selecting, the search stands still
The number of selected rows takes the place of the field, and the chips cannot be used. Otherwise a row could stay selected without being seen and be removed with the others.

### Not on the main thread
With 5,000 entries each letter means a look at each of them. The texts are prepared once when the search opens, and the finding runs beside the drawing; an answer that is overtaken by
the next letter is dropped.
Measured on 2026-12-28 on the emulator (x86_64) in the minified release build as installed, with 5,000 made-up entries in 1,580 shares:

| | Time beside the drawing |
|---|---|
| Preparing the texts when the search opens | 58 to 73 ms |
| First letter, 1,850 rows left | 47 to 57 ms, with "Files" on 84 ms |
| Further letters | 13 to 51 ms |
| A letter with which nothing matches exactly, so that typos are tried | 44 to 60 ms |

Preparing took 1,560 ms at first, nearly all of it for taking accents off single letters. Plain letters now skip that, and a text that several entries share is prepared once.
No frame waits for any of this: the longest frame after a letter keeps the main thread busy for 29 to 43 ms, which is the drawing of a screen full of new rows, and takes as long with 300 entries (35 to 45 ms).

## Risks / Trade-offs

- [Songs from before the update are not found by their artist] → often the title or the file's post has the name; nothing else can be done.
- [Typing stutters on slow phones] → measured on the emulator with 5,000 entries.
