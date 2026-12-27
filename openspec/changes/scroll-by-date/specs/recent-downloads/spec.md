# Spec Delta

## ADDED Requirements

### Requirement: Handle while scrolling
While a list with at least three screens of rows scrolls, a handle SHALL show at its end edge, at the height of the place in the list, with the month and year of the topmost row. It SHALL
disappear two seconds after the list has stopped. It SHALL NOT cover "Paste link".

#### Scenario: Long list
- **WHEN** the user swipes through a list with 200 rows to the rows of November
- **THEN** the handle is at the edge and says "November 2026", and is gone two seconds after the list has stopped

#### Scenario: Short list
- **WHEN** the list has 12 rows
- **THEN** no handle appears

#### Scenario: Page of a share
- **WHEN** the user scrolls the page of a share with 100 songs
- **THEN** no handle appears

### Requirement: Scrolling with the handle
While the user holds the handle, the list SHALL move with the finger's way up and down, at one of three speeds. Pulling the finger inwards SHALL choose the faster ones, and moving it back the slower
ones. At the slow speed single rows SHALL be reachable; at the fast one, the first and the last row SHALL be reachable in one movement. Moving only sideways SHALL NOT scroll.

#### Scenario: Exact
- **WHEN** the user grabs the handle and moves the finger down by the height of a row
- **THEN** the list moves by one or two rows

#### Scenario: To the end
- **WHEN** the list has 2,000 rows and the user pulls inwards to the fast speed and then moves to the bottom
- **THEN** the last row is on the screen

#### Scenario: Fast, then exact
- **WHEN** the user goes to last spring at the fast speed and moves the finger back to the edge without lifting it
- **THEN** the list stays where it is and then moves slowly again

#### Scenario: Selecting
- **WHEN** rows are selected and the user scrolls with the handle
- **THEN** they stay selected and no others are

### Requirement: Speed can be seen
While held, the handle SHALL show the speed with one, two or three arrows and SHALL be larger at a faster speed. Each change of the speed SHALL come with a light vibration, unless the phone has
vibration for touches turned off.

#### Scenario: Faster
- **WHEN** the user pulls the held handle inwards
- **THEN** it goes from one arrow to two and then to three, and grows each time

#### Scenario: Between two speeds
- **WHEN** the finger trembles where one speed changes to the next
- **THEN** the speed does not switch back and forth

### Requirement: Month in the handle
While held, the handle SHALL tell the month and year of the topmost row, in the same form at every speed. The finger SHALL NOT cover it.

#### Scenario: Within a month
- **WHEN** the user scrolls slowly through 40 rows of November 2026
- **THEN** the handle says "Nov 2026" all the time

### Requirement: Blob
While held, the handle SHALL turn into a round blob that stays joined to the edge, is centred on the finger's height when the finger rests, and follows it with a slight delay. It SHALL NOT take more
than half of a screen 360 dp wide. With animations turned off, only the month and the arrows SHALL show beside the finger, and scrolling SHALL work the same.

#### Scenario: Finger rests
- **WHEN** the user holds the finger still
- **THEN** the blob reaches as far above the finger as below it

#### Scenario: Pulled far in
- **WHEN** the user pulls the finger to the middle of the screen
- **THEN** the blob stays near the edge, no longer than at the fast speed

#### Scenario: Animations off
- **WHEN** "Animations" is off and the user holds the handle
- **THEN** month and arrows follow the finger at once and there is no blob

### Requirement: Blob becomes the handle again
When let go, the blob SHALL shrink back into the handle, at the height of the place in the list. The handle SHALL then stay for two seconds before it disappears, and SHALL be ready to be held again.

#### Scenario: Let go
- **WHEN** the user lets go of the blob
- **THEN** it turns back into the handle without a gap, and the handle disappears two seconds later

#### Scenario: Held again
- **WHEN** the user lets go and grabs the handle again a second later
- **THEN** it turns into the blob again, and the list goes on from where it is

### Requirement: No back while holding
While the handle is held, going back SHALL do nothing, whether by a gesture from either edge or by a button. Grabbing the visible handle SHALL never count as Android's back gesture. At all other times
going back SHALL work as usual.

#### Scenario: Pulling inwards
- **WHEN** gestures are on and the user grabs the handle at the edge and pulls it inwards
- **THEN** the blob follows, and Ferry stays open

#### Scenario: Other hand
- **WHEN** the user holds the handle and swipes from the opposite edge
- **THEN** Ferry stays open and the list stays where it is

#### Scenario: Handle gone
- **WHEN** no handle is on the screen and the user swipes from the same edge
- **THEN** Ferry goes back as usual

### Requirement: Handle and screen readers
A screen reader SHALL NOT find the handle or its label, as the headers of the list lead to every date.

#### Scenario: Reading the list
- **WHEN** a screen reader goes through the list after scrolling
- **THEN** it finds headers and rows only
