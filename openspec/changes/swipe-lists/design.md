# Design

## Context

See proposal.md for the motivation. `RecentScreen` has a place for each list, and `leadOther()` leads the hidden one to the same spot when the switch is tapped. An `AnimatedContent` fades from one to the other. Sideways movement already has a meaning in three places: the handle of
`scroll-by-date`, the drag after a long press, and Android's way back from both edges.

## Goals / Non-Goals

**Goals:** the switch can be used with the thumb wherever it is.

**Non-Goals:** swiping to the settings or between the pages of shares; swiping a single row to send or remove it, which the same movement can then not mean any more.

## Decisions

### Compose's own pager with two pages
`HorizontalPager` follows the finger, tells sideways from up and down, snaps on letting go and turns around for right-to-left languages. It stands only where the switch shows. The search, a page and a selection go without it or with its swipe turned off.
*Alternative:* only notice a swipe and then fade as now. Less code, but nothing tells the user that swiping works until it is over.

### The other list is led to its spot as the swipe begins
Else it would come in at an old place and jump on arrival. A swipe that is taken back must leave no trace: what `leadOther()` notes for the way back counts only once the other list has arrived.

### A tap on the switch slides too
Now that the lists lie beside each other, a fade would say something else than a swipe.

### Nothing explains it
The switch stays, so whoever does not find the swipe misses nothing. A hint would be one more thing in the way.

## Risks / Trade-offs

- [Swiping to the groups close to the left edge goes back and leaves Ferry] → Android's gesture, which stays as it is; the rest of the screen is free.
- [Someone changes the list by accident while scrolling] → the pager's own rule for the direction; the user tries it on a phone, and going back leads to exactly the same place.
- [Both lists are drawn during the swipe] → measured with 5,000 rows before it is done.
