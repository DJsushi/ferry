# Spec Delta

## ADDED Requirements

### Requirement: Leave out what cannot be had
"Pick next 100" SHALL leave out items that are listed as failed for a reason that a retry would not change, for the same action. Items that failed for another reason SHALL be picked. Every
item SHALL still be pickable by hand.

#### Scenario: Songs without a match
- **WHEN** two of the first 100 songs had no match, one had no answer in time, and the user shares the playlist again and presses "Pick next 100"
- **THEN** the one without an answer and songs 101 to 199 are picked, and the two without a match are not

#### Scenario: Another try for one of them
- **WHEN** the user removes the failed row of a song without a match and presses "Pick next 100" in its playlist again
- **THEN** this song is among the picked ones
