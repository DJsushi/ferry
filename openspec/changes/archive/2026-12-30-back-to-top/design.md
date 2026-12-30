# Design

## Context

See proposal.md for the motivation. At the bottom right stands "Paste link", or the buttons for a selection. The handle for scrolling by date runs along the edge above them. Tapping the open tab does nothing now.

## Goals / Non-Goals

**Goals:** the top with one tap, from any depth.

**Non-Goals:** a way back to where one was; a button to the end of the list.

## Decisions

### Both the tab and a button
Material describes that a tap on the open tab resets its scroll position, but not everybody knows it. The button is the visible way. Material has no rule for such a button; other design systems put it at the bottom right.

### Beside "Paste link", which shrinks
The corner belongs to "Paste link", and above it runs the handle. As an icon it leaves room, so the arrow can stand right beside it. Material's wide button is made to shrink like that. The arrow is the smaller and calmer of the two, as pasting stays the main action.
*Alternative:* above "Paste link". It would stand in the way of the handle.

### After four screens
Before that, a swipe is as quick. The Nielsen Norman Group names the same number for web pages.

### A jump, then a short glide
Gliding past thousands of rows takes long and has to build them. So the list jumps to near the top and glides the rest. With "Animations" off it jumps all the way.

### Not while selecting
There the corner is full, and the selection's own buttons matter more. The tab still works, and the selection stays.

### A spring at the top
The user wished for it after trying the button on a phone: the list goes a little too far and comes back, dampened, so that one feels where it ends. It comes after the arrow, the tab and a quick scroll that runs into the top by itself. The faster the list arrives, the further it goes, 24 dp at most.
It must not look like pulling down to refresh, as there is nothing to refresh. So it never follows a finger: whoever pulls at the top gets Android's own stretch, as before. After a quick scroll the spring takes the place of that stretch, or both would show.

## Risks / Trade-offs

- [The arrow is tapped by accident in place of "Paste link"] → they stand apart by the usual gap; looked at in the test on a phone.
- [The spring looks like pulling down to refresh] → short, over at once, and never under a finger; judged on a phone.
