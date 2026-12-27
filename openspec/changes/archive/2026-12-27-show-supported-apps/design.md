# Design

## Context

The supported hosts are a private list in `SharedLink`. The README names the sites in a table by hand. The help screen has the three
steps and then rows under "Good to know".

## Goals / Non-Goals

**Goals:** a user sees at a glance which apps work, and with what limits.

**Non-Goals:** opening the apps from the list, marking which ones are installed, or showing icons elsewhere in Ferry (sheet, settings, recent list).

## Decisions

### Icons from Simple Icons, in one colour
[Simple Icons](https://github.com/simple-icons/simple-icons) has all nine as single paths, under CC0. They are copied in as vector drawables
and SVG files, without a library. They are drawn black in the light theme and white in the dark one, never in Ferry's own colours.
*Alternative:* the brands' colours. Livelier, but X and TikTok are black and vanish in the dark theme, and nine colours stand out
more than anything else on the screen.
*Alternative:* the icons of the installed apps. No icon for an app that is not installed, and Android 11 and newer ask for a permission to see them.

### Shown although some owners' rules forbid it
Checked on 2026-12-27, on the pages the owners publish:

| Owner | Rule |
|---|---|
| TikTok | No logo or icon without written permission |
| Facebook | The colour of the logo must not be changed; at least 16 px wide, a quarter of its width as space around it |
| YouTube | Small one-colour icons exist, unchanged; an icon in an app has to link to YouTube, and none may be shown by an app that breaks its terms. No separate rules found for YouTube Music |
| SoundCloud | Black and white are official; at least 30 px wide; a link back where its data is shown |
| Spotify | Black and white are official; at least 21 px, half the icon's height as space around it |
| Instagram | Only logos from Meta's own page. The page with the rules for the icon was gone (404) |
| X, Reddit | Their pages could not be read |

Simple Icons is under CC0, but says itself that this does not settle the owners' rights. Permission is unlikely, as downloading breaks these
services' terms. The user was told on 2026-12-27 and decided to show all nine icons anyway.
*Alternative:* names without icons. It breaks no rule and says the same, but is slower to scan.
*Alternative:* icons only where the rules allow them. That leaves about two of nine.

### After the steps, one row for each app
The section stands between the three steps and "Good to know", so that the steps stay the first thing a new user sees. Each row has
the icon in front, the name, and below it what works. The icon stands between the name and the first line below it in every row, as the
user prefers. Material's list item cannot do that: it centres the icon in a short row and puts it at the top of a long one.
The row is read out as one, without the icon. It does nothing on a tap.
*Alternative:* only a grid of icons. Shorter, but it cannot say that TikTok's photo posts or Spotify's playlists do not work.

### One list in the code
The apps stand in one list next to the hosts in `SharedLink`, with the hosts that belong to each. So an app cannot be supported without being shown.
The README stays written by hand; a test compares its names with the list.

### SVG files that follow GitHub's theme
Each SVG in `docs/sites/` carries a `prefers-color-scheme` rule, so one file works in both themes.
*Alternative:* two files for each icon in a `<picture>`. It works as well, but doubles the files.

## Risks / Trade-offs

- [The logos are trademarks, and downloading breaks these services' terms, so an owner may object, and the rules above are on its
  side] → they only name the apps, small and in their own shape, with the sentence that Ferry is not connected with them; removing one means deleting two files and a line.
- [An owner changes its logo] → the icon looks old until someone replaces it; nothing breaks.
- [The help screen gets longer by nine rows] → the steps stay on top.
