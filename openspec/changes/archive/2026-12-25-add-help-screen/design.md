# Design

## Context

See proposal.md. Android holds a notification back in a mode unless its channel may override Do Not Disturb. Only
the user can allow that, on the channel's page in Android's settings. Ferry can read it without a permission.

## Goals / Non-Goals

**Goals:** nobody waits for a pop-up that cannot come; a new user can share a first link after one look.

**Non-Goals:** a tour; asking for the override at the start; a row in the settings.

## Decisions

### Settled with the user on 2026-12-25
- A help screen. *Alternative:* a tour; it could only point at Ferry's own screens, but the first step
  happens in another app, and a tour is hard to find again.
- It shows Ferry's own components with example content. *Alternative:* screenshots; they ignore the user's
  colours and dark mode and go out of date.
- No button on the "Ready to send" notification: a notification is a snapshot, and a button about a system
  setting would go stale and look like a switch. The state is shown only where it is read afresh: in the message when
  the sheet closes, and on the help screen each time it comes back to the front.
- The row on the help screen has no switch, because the setting is Android's.

### How Ferry knows
Measured on Android 17 with a real notification in eight cases; the reading matched Android's behaviour each time:

| Mode | Channel may override | Policy lets apps through | Held back |
|---|---|---|---|
| none, or one that allows everything | any | any | no |
| priority | no | any | yes |
| priority | yes | yes | no |
| priority | yes | no (the user's own mode without apps) | yes |
| alarms only, total silence | any | any | yes |

The interruption filter and the channel's override are public. Whether the policy lets apps through is only in the
policy's text (`allowPriorityChannels=false`). When a later Android words it differently, that one case is missed and the usual message shows.

### An activity of its own
It gets Android's back gesture and its preview without code of ours.

## Risks / Trade-offs

- [The mode changes after the message] -> the notification is in the shade and the file in the list either way.
- [Who never opens the help does not learn of the setting] -> the message still says where to look.
