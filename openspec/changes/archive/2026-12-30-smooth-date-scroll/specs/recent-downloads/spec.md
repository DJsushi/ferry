# Spec Delta

## ADDED Requirements

### Requirement: Smooth scrolling by date
On a fast phone with a 120 Hz screen and a list of 5,000 files, at least 95 of 100 frames SHALL take the UI thread 10 ms at most while the user scrolls with the handle, at each of the three scales.

#### Scenario: Large scale
- **WHEN** the user holds the handle at the large scale and moves it from the top to the bottom and back within four seconds
- **THEN** at least 95 of 100 frames take the UI thread 10 ms at most

#### Scenario: Selecting begins
- **WHEN** the user long presses a row after that
- **THEN** the boxes to tick come in as before

### Requirement: Strip while scrolling fast
When the handle moves the list at the medium or the large scale faster than the phone can build rows, Ferry SHALL show a strip of real rows that runs without a break in the direction of the finger. Its rows SHALL stay in the order of the list; rows between them MAY be left out. The plate SHALL show the date of the finger's place all the time.

#### Scenario: Flying
- **WHEN** the user moves the handle quickly from the top towards the end at the large scale
- **THEN** rows run past without a break, none newer than the one above it

#### Scenario: Turning round
- **WHEN** the finger turns round in full flight
- **THEN** the rows run the other way, and the list ends at the right place

#### Scenario: Slow phone
- **WHEN** a phone needs longer for a row
- **THEN** the strip runs slower and leaves out more rows, and the handle still follows the finger

#### Scenario: Small scale
- **WHEN** the user moves the handle at the small scale, or scrolls with a finger on the list
- **THEN** no row is left out

#### Scenario: Animations off, no strip
- **WHEN** "Animations" is off and the user moves the handle quickly
- **THEN** the list jumps to each place as before

### Requirement: End of the strip
When the finger slows down, stops or lets go, the strip SHALL brake and end at the place of the finger, with no row left out on the screen.

#### Scenario: Stopping
- **WHEN** the finger stops in full flight
- **THEN** within a quarter of a second the list stands at the place the plate shows, with all its rows

#### Scenario: Letting go
- **WHEN** the user lets go of the handle in full flight
- **THEN** the list ends at the place where the finger was

#### Scenario: Both ends
- **WHEN** the user moves the handle quickly to the end of the list, and then to its top
- **THEN** the last row stands above "Paste link", and then the first one at the top

### Requirement: Pictures that fly past
While the list moves further than a screen at once, or the strip runs, Ferry SHALL NOT begin to load pictures. Those it has in memory SHALL show. When the list slows down or stands still, the pictures on the screen SHALL be loaded.

#### Scenario: From the top to the end
- **WHEN** the user moves the handle from the top to the end of 5,000 files in a second and stops there
- **THEN** Ferry loads the pictures of the rows at the end, and not those in between

#### Scenario: Slow
- **WHEN** the user scrolls with a finger on the list
- **THEN** pictures load as before
