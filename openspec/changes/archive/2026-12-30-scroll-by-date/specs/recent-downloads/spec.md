# Spec Delta

## ADDED Requirements

### Requirement: Handle while scrolling
While a list with at least three screens of rows scrolls, a handle SHALL show at its end edge, at the height of the place in the list, with the month and year of the topmost row. It SHALL
disappear two seconds after the list has stopped or the handle was let go. It SHALL NOT cover "Paste link".

#### Scenario: Long list
- **WHEN** the user swipes through a list with 200 rows to the rows of November
- **THEN** the handle is at the edge and says "November 2026", and is gone two seconds after the list has stopped

#### Scenario: Short list
- **WHEN** the list has 12 rows
- **THEN** no handle appears

#### Scenario: Page of a share
- **WHEN** the user scrolls the page of a share with 100 songs
- **THEN** no handle appears

#### Scenario: Results of a search
- **WHEN** a search in the list finds 200 rows and the user scrolls them
- **THEN** the handle appears and leads through the results

#### Scenario: Held again
- **WHEN** the user lets go and grabs the handle again a second later
- **THEN** the list goes on from where it is, at the smallest scale

### Requirement: Scrolling with the handle
While the user holds the handle, the list SHALL move with the finger's way up and down, at one of three scales. Pulling the finger inwards SHALL choose the larger ones, and moving it back the smaller
ones. At the small scale single rows SHALL be reachable; at the large one, the first and the last row SHALL be reachable in one movement. Moving only sideways SHALL NOT scroll. Within one scale, the same height
of the finger SHALL always lead to the same place.

#### Scenario: Exact
- **WHEN** the user grabs the handle and moves the finger down by the height of a row
- **THEN** the list moves by about three rows

#### Scenario: To the end
- **WHEN** the list has 2,000 rows and the user pulls inwards to the large scale and then moves to the bottom
- **THEN** the last row is on the screen

#### Scenario: Large, then exact
- **WHEN** the user goes to last spring at the large scale and moves the finger back to the edge without lifting it
- **THEN** the list stays where it is and then moves in small steps again

#### Scenario: There and back
- **WHEN** the user moves the finger down at the large scale and back up to where it was
- **THEN** the list is where it was

#### Scenario: Between two scales
- **WHEN** a scale has just changed and the finger drifts back sideways by 20 dp while it scrolls
- **THEN** the scale does not switch back and forth

#### Scenario: Selecting
- **WHEN** rows are selected and the user scrolls with the handle
- **THEN** they stay selected and no others are

#### Scenario: Download finishes meanwhile
- **WHEN** the user holds the handle still in last spring and a download adds a row at the top
- **THEN** the rows on the screen stay where they are, and the labels are true for the longer list

#### Scenario: Running downloads
- **WHEN** a share is being downloaded and the user scrolls to the very top with the handle
- **THEN** its row is on the screen, and the plate says the month of the first row with a date

### Requirement: Plate beside the finger
While the handle is held, a plate SHALL tell the month and year of the topmost row, in the same form at every scale. It SHALL show the scale with one, two or three arrows and with a place of its own for each, further inwards for a larger
one, into which it snaps. Between these places it SHALL give way to the finger only a little, and beyond the last one it SHALL stop. The finger SHALL NOT cover it until it is pulled in further than the large scale needs.

#### Scenario: At the edge
- **WHEN** the user holds the handle at the edge
- **THEN** the plate stands beside the finger, further in, at the same height, with one arrow up and one down

#### Scenario: Next scale
- **WHEN** the user pulls inwards slowly until the scale changes
- **THEN** the plate first gives way a little, then snaps to its next place and has two arrows up and two down

#### Scenario: Pulled to the other side
- **WHEN** the user pulls the finger to the opposite edge
- **THEN** the plate stays near the place of the large scale

#### Scenario: Within a month
- **WHEN** the user scrolls slowly through 40 rows of November 2026
- **THEN** the plate says "Nov 2026" all the time

#### Scenario: Animations off
- **WHEN** "Animations" is off and the scale changes
- **THEN** the plate stands in its next place at once

### Requirement: Labels along the way
While the handle is held, labels SHALL show at which height which day, month or year is reached at the present scale. They SHALL be finer at a smaller scale, SHALL NOT overlap each other or the plate, and SHALL stand still
while the scale stays. Each change of the scale SHALL change them and come with a light vibration, unless the phone has vibration for touches turned off.

#### Scenario: From days to years
- **WHEN** the list goes back five years and the user holds the handle and pulls inwards in two steps
- **THEN** the labels show days, then months, then years

#### Scenario: A label is true
- **WHEN** a label says "2024" and the user moves the finger to its height
- **THEN** the plate says the last month of 2024 that has entries

#### Scenario: Less than two years
- **WHEN** the list goes back one year and the user pulls inwards to the large scale
- **THEN** the labels show months, and those without room are left out

#### Scenario: Animations off
- **WHEN** "Animations" is off and the scale changes
- **THEN** the new labels stand in their places at once

### Requirement: Hint for pulling inwards
Until the user has reached the large scale once, Ferry SHALL show a short hint near the finger that pulling inwards gives bigger steps, but SHALL do so for the first three times the handle is held only. At the
medium scale the hint SHALL say that pulling further gives even bigger ones. It SHALL disappear as soon as the large scale is reached, and SHALL NOT cover the plate.

#### Scenario: First time
- **WHEN** the user holds the handle for the first time
- **THEN** a moment later the hint "Pull inwards for bigger steps" shows, with a dot that moves inwards

#### Scenario: Halfway
- **WHEN** the hint shows and the user pulls inwards to the medium scale
- **THEN** the hint stays and says "Pull further for even bigger steps"

#### Scenario: Understood
- **WHEN** the user pulls inwards to the large scale
- **THEN** the hint disappears and never shows again, also after Ferry was closed

#### Scenario: Ignored
- **WHEN** the user has held the handle three times without reaching the large scale
- **THEN** the hint does not show the fourth time

### Requirement: No back while holding
While the handle is held, going back SHALL do nothing, whether by a gesture from either edge or by a button. Grabbing the visible handle SHALL never count as Android's back gesture. At all other times
going back SHALL work as usual.

#### Scenario: Pulling inwards
- **WHEN** gestures are on and the user grabs the handle at the edge and pulls it inwards
- **THEN** the scale changes, and Ferry stays open

#### Scenario: Other hand
- **WHEN** the user holds the handle and swipes from the opposite edge
- **THEN** Ferry stays open and the list stays where it is

#### Scenario: Handle gone
- **WHEN** no handle is on the screen and the user swipes from the same edge
- **THEN** Ferry goes back as usual

### Requirement: Handle and screen readers
A screen reader SHALL NOT find the handle, the plate, the labels or the hint, as the headers of the list lead to every date.

#### Scenario: Reading the list
- **WHEN** a screen reader goes through the list after scrolling
- **THEN** it finds headers and rows only
