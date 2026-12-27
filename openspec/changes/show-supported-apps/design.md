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
and SVG files, without a library. They are drawn black in the light theme and white in the dark one, never in Ferry's own colours: YouTube
asks for no custom colours and allows one-colour icons, Meta recommends black or white for the Instagram icon, and Spotify's black and
white versions are its official ones.
*Alternative:* the brands' colours. Livelier, but X and TikTok are black and vanish in the dark theme, and nine colours stand out
more than anything else on the screen.
*Alternative:* the icons of the installed apps. No icon for an app that is not installed, and Android 11 and newer ask for a permission to see them.

### After the steps, one row for each app
The section stands between the three steps and "Good to know", so that the steps stay the first thing a new user sees. Each row is a Material
list item with the icon in front, the name, and one line about what works. The row is read out as one, without the icon. It does nothing on a tap.
*Alternative:* only a grid of icons. Shorter, but it cannot say that TikTok's photo posts or Spotify's playlists do not work.

### One list in the code
The apps stand in one list next to the hosts in `SharedLink`, with the hosts that belong to each. So an app cannot be supported without being shown.
The README stays written by hand; a test compares its names with the list.

### SVG files that follow GitHub's theme
Each SVG in `docs/sites/` carries a `prefers-color-scheme` rule, so one file works in both themes.
*Alternative:* two files for each icon in a `<picture>`. It works as well, but doubles the files.

## Risks / Trade-offs

- [The logos are trademarks, and downloading breaks these services' terms, so an owner may object] → they only name the apps, unchanged and
  small, with the sentence that Ferry is not connected with them; removing one means deleting two files and a line.
- [An owner changes its logo] → the icon looks old until someone replaces it; nothing breaks.
- [The help screen gets longer by nine rows] → the steps stay on top.
