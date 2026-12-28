# Spec Delta

## ADDED Requirements

### Requirement: Smooth scrolling by date
On a fast phone with a 120 Hz screen and a list of 5,000 files, at least 99 of 100 frames SHALL be done within 8 ms while the user scrolls with the handle, at each of the three scales.

#### Scenario: Large scale
- **WHEN** the user holds the handle at the large scale and moves it from the top to the bottom and back within four seconds
- **THEN** at least 99 of 100 frames take 8 ms at most

#### Scenario: Selecting begins
- **WHEN** the user long presses a row after that
- **THEN** the boxes to tick come in as before

### Requirement: Pictures that fly past
While the list moves further than a screen at once, Ferry SHALL NOT begin to load pictures. Those it has in memory SHALL show. When the list slows down or stands still, the pictures on the screen SHALL be loaded.

#### Scenario: From the top to the end
- **WHEN** the user moves the handle from the top to the end of 5,000 files in a second and stops there
- **THEN** Ferry loads the pictures of the rows at the end, and not those in between

#### Scenario: Slow
- **WHEN** the user scrolls with a finger on the list
- **THEN** pictures load as before
