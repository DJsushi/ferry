# Design

## Context

See proposal.md for the motivation. Sharing a link to "Ferry Save" already uses a file that was sent before, without a download, but the list then has two entries, and the phone the file twice. A selection has two buttons, "Remove" and "Send" with the number.

## Goals / Non-Goals

**Goals:** a sent file becomes a saved one in two taps.

**Non-Goals:** saving what Ferry has cleaned up already, which has to be downloaded again; turning saved files into sent ones; changing what sharing a link again does.

## Decisions

### In the selection
A long press on a row is how everything else is done to files, and it works for a group and for many. The button has the icon that "Saved" has, and a screen reader calls it "Save". Three buttons fit at 360 dp, as two of them have no text.
*Alternative:* a button on each row. It would stand beside the send button on most rows and take the room of the title. *Alternative:* a question after sending. It would come each time, for something that is wanted now and then.

### The entry is converted, not copied
One row before, one row after, with the same time, share and links. Its place in the list stays, as saving is no use like sending.

### No undo
Nothing is lost by it, and whoever changes their mind deletes the file in the gallery.

### Each file for itself
One after the other: into the gallery, then the entry, then Ferry's copy goes. Whatever stops it, a file is always in one of the two places.

## Risks / Trade-offs

- [Another app is still reading Ferry's copy, as for a large upload] → the same can happen with "Remove" today. To be tried with a large video in a chat app.
- [Saving is hard to find] → a long press already is the way to remove and to send several.
