# Design

## Context

See proposal.md for the motivation. The search is a mode of the list: a field takes the place of the switch, an arrow that of the icon, and `RecentSearch` finds among the entries it gets. Text, chips and results are kept once, for the list. The page of a share is part of the same
screen, with a top bar of its own. The help opens by itself at the first start, and an empty list shows its three steps.

## Goals / Non-Goals

**Goals:** one place for the search, in the list and on a page.

**Non-Goals:** searching a share that is still downloading, whose rows are not files yet; a search over all shares from a page; the search in the share sheet, which stays as it is.

## Decisions

### Search on the right, help in the settings
The right corner is where Android's own apps have it, and it is nearer to the thumb of most people. The help was made for the first minutes, and these it covers by itself. In the settings it is one tap further away.
*Alternative:* both icons on the right. Then the switch between "Groups" and "Files" would no longer stand in the middle, and it gets tight at 360 dp. *Alternative:* a row at the end of the settings. It would be below the fold, while the corner always shows.

### A search of its own for the page
The page has its own text and chips, so that the results from which it was opened stay as they were. It uses the same field, chips and rows. Date and "Not downloaded" with "Retry all" leave while a text or chip is set, as they speak of the whole share.

### Only title and artist
In the list a match in the post's title counts for all of its files. On its page that would show all of them for the words one is most likely to type.

### Every page has it, however short
A share of two files hardly needs it, but an icon that comes and goes with the number of files has to be explained.

## Risks / Trade-offs

- [Someone looks for the question mark where it was] → the settings are one tap away, and the icon there is the same.
- [Two searches, one above the other] → going back ends one at a time; each way back has a scenario.
