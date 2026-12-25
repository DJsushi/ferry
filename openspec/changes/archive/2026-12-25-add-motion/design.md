# Design

## Context

Ferry uses baseline Material 3 (Compose Material3 1.4.0). Its components already animate themselves
with the theme's motion scheme; Ferry's own layout changes do not.

## Goals / Non-Goals

**Goals:** motion that shows what changed and where it went; one switch that turns all of it off.

**Non-Goals:** the Expressive motion scheme, a container transform from a group to its page (its
Compose API is still experimental), choosing speeds.

## Decisions

### Material's patterns and springs
- Between the tabs, and between the grouped and the single-file list: fade through (top-level places).
- Into and out of a group's page: shared axis, forward and backward.
- Selecting: checkboxes expand into the row while the send icons leave; the two buttons scale in; the top
  bar fades. Rows that are removed fade, and the others close the gap.
- Sheets slide away before they are gone, also when a button closed them. What appears inside fades in.
- Speeds are the springs of Material's standard motion scheme: spatial ones for what moves or changes size,
  effects ones for fading, so Ferry's motion matches the components around it. Material3 1.4.0 keeps the
  scheme internal, so `ui/Motion.kt` repeats its values (read from the library).

*Alternative:* own durations and easings, which would drift from the components.

### Back gesture previews the list
On a group's page the gesture drives the way back (Material's predictive back): the page, its top bar included,
shrinks to 90 % with rounded corners over the list, and letting go plays the rest. With the back button, or with
animations off, there is no preview. Leaving Ferry and closing sheets already have theirs, from Android and
from Material's sheet; those follow the finger whatever Ferry's switch says. The manifest opts in for Android 13
to 15; from 16 on it is the default.

### One switch through Compose's duration scale
Every Compose animation, those inside Material's components included, multiplies its duration by the
window's `MotionDurationScale`; this is how Android's "Remove animations" works. Ferry gives its windows
one that is 0 when its own switch is off and the system's value otherwise. Android's setting therefore
always wins.

*Alternative:* a motion scheme without durations; it misses whatever does not ask the scheme.

### Stored in SharedPreferences
The share sheet needs the value before it first slides in. SharedPreferences answers at once, where
DataStore would make the sheet wait for a flow.

### The activity waits for the sheet
The share activity ends only once the sheet has slid away, but after a second at the latest, since
animations stand still in a window that is not visible. A download starts before the wait.

## Risks / Trade-offs

- [Taps while a sheet slides away] -> a second "Download" is ignored.
- [Loading indicators stand still while animations are off] -> the text beside them says what happens;
  Android's own setting does the same.
