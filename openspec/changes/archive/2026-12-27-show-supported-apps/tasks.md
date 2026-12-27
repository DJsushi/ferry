# Tasks

## 1. Icons

- [x] 1.1 Copy the nine icons from Simple Icons as vector drawables and as SVG files in `docs/sites/`; verify each against its source by eye, in light and dark
- [x] 1.2 Check each owner's own rules for its icon (size, colour, space around it), record in `design.md` what was found, and tell the user before going on if one forbids this use

## 2. Help screen

- [x] 2.1 Put the apps and their hosts into one list; verify tests written first: every host belongs to an app, and the same links as before are supported
- [x] 2.2 Show the section "Supported apps" with icon, name, what works and the closing sentence, and drop the Spotify row; verify UI tests written first: nine rows, TikTok's and Spotify's limits, nothing new to press, icons not read out
- [x] 2.3 Look at it on the emulator at 360 dp with the largest text, in light and dark

## 3. README

- [x] 3.1 Add the icons and the closing sentence to the table; verify a test that the README names the same apps as the list, and look at the pushed page on GitHub in light and dark

## 4. Integration

- [x] 4.1 Run the full test suite, look at the help screen in the minified release build, and check the size of the APKs

## Follow-ups

- 3.1: on GitHub "YouTube Music" broke away from its icon in the narrow column. The table now has a column for the icons, and looks right on GitHub in light and dark.
- X's icon next to the name "X" reads as "X X", in the README and on the help screen. Suggested: the name "X (Twitter)" in both. The README test takes the names
  from `SupportedApp`, so one change covers both.
