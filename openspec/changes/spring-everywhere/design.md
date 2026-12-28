# Design

## Context

See proposal.md for the motivation. `TopSpring` takes the speed that a fling still has at the top and moves the finished layer of the list. At all other ends, and under a finger, Android's own stretch shows.

## Goals / Non-Goals

**Goals:** the same feeling at both ends of every long list.

**Non-Goals:** a button to the end; a tap on the open "Settings" tab that leads to the top.

## Decisions

### The same spring at both ends
Distance, speed and damping are those the user liked at the top: up to 24 dp, further the faster the list arrives, one swing back. At the end the list goes up too far, and its background shows below it for a moment.

### Only where a list arrives by itself
As at the top: a finger that pulls at an end gets Android's stretch. The handle for scrolling by date stops exactly at the end, as the finger holds it there.

### Lists that are long, and the settings
"Show all" can have many entries. The settings are short, but stand beside "Recent", so a difference would be noticed there. The help is text to read. A pull down in the link sheet closes it, and a spring would get in the way of that.
*Alternative:* everything that scrolls. More to test, for places where hardly anybody arrives with speed.

### A list that does not fill the screen
It cannot arrive anywhere, so it does not spring.

## Risks / Trade-offs

- [The last row and "Paste link" lie close together, and the list moves under the button] → only the list moves, and the button stays; looked at on a phone.
