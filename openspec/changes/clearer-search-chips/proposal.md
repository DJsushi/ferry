# Proposal

## Why

The chips of the search stand in one row and all look the same, although they belong to four kinds. Two chips of one kind widen what is found and two of different kinds narrow it, and nothing on the screen says so. With many sites most chips are off the screen.

## What Changes

- One chip for each kind takes the place of the many: "App", "Type", "Sent/Saved" and "No file". An arrow on it shows that it opens a menu.
- The menu has a checkbox for each choice, with the app's logo or the icon of the type. It stays open while the user ticks, and the results below change at once. What is ticked in one menu widens, a second chip narrows.
- A chip with a choice is filled and says what is chosen: "Reddit", "Reddit, X", "Reddit +2".
- Behind each choice stands how many files it would find with the text and the other chips as they are. So nobody has to try a choice that finds nothing.
- "Clear" in the menu takes back the choices of one kind, "Clear all" at the end of the row those of all.
- Choosing "Video" alone takes two taps in place of one.

`mockup.html` shows it, with made-up entries, and can be tried.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recent-search`: the chips, their menus, the numbers and clearing.

## Impact

- `recent/RecentSearch.kt`, `recent/SearchState.kt`, `recent/RecentScreen.kt`, `strings.xml`, one new icon for the arrow.
- Existing tests tap the chips that go away; `tasks.md` names them.
- What the search finds stays the same. Nothing stored changes, no new library.
- `ask-before-cleaning` changes the same requirement, "Chips", and adds "Cleaned up". Whichever is built second takes over the text of the first; "Cleaned up" and "File missing" then stand in the menu of "No file".
- Settles the open check of `search-in-shares` about "Saved" beside "Failed": once "Failed" is ticked, "Saved" has a 0 behind it.
