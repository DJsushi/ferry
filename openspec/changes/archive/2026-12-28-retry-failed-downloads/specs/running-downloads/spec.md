# Spec Delta

## MODIFIED Requirements

### Requirement: Running shares in the list
While Ferry downloads, both lists SHALL show each running share as one row at the top, under a header of its own, with picture, title, which item of how many is being fetched, the estimated size where known,
the progress, and a button that cancels the share. The row SHALL be there as soon as the download was started, and SHALL NOT be selectable. A retry SHALL show in the failed rows instead.

#### Scenario: Save of five videos
- **WHEN** the second of five videos of a post is being fetched and the user opens Ferry
- **THEN** the top row shows the post's title, "2 of 5" and a bar

#### Scenario: Two shares
- **WHEN** a save and a send run at the same time
- **THEN** two rows stand at the top, the one started last first

#### Scenario: Link still being read
- **WHEN** a site default started a save and its link is still being read
- **THEN** a row shows the site and can be cancelled

#### Scenario: Done
- **WHEN** a running save ends
- **THEN** its row becomes a normal one under "Today", and it was never in the list twice

#### Scenario: Ferry killed
- **WHEN** Android kills Ferry during a save and later starts it again
- **THEN** the row is there again with the items that are left

#### Scenario: Retry
- **WHEN** the user presses "Retry" on a failed video further down in the list
- **THEN** its own row shows the progress, and no row appears at the top

### Requirement: Cancel single items
Each item that is waiting or being fetched SHALL have a button that cancels it. The other items SHALL go on. Nothing of a cancelled item SHALL be left on the phone or, unless it had failed before, in the list, and it SHALL NOT be reported as failed or
counted. An item that is already done SHALL stay.

#### Scenario: Waiting item
- **WHEN** the user cancels the fourth of five items while the second is being fetched
- **THEN** four items are downloaded, and Ferry says "2 of 4" from then on

#### Scenario: Item being fetched
- **WHEN** the user cancels the item that is being fetched
- **THEN** its download stops, and the next one starts

#### Scenario: Send without one item
- **WHEN** the user cancels one of three items of a send
- **THEN** the share menu gets the other two, and no failure is mentioned

#### Scenario: Last one cancelled
- **WHEN** four of ten videos are saved and the user cancels the other six one by one
- **THEN** the share ends as after "Cancel", with the notice that 4 of 10 were saved

#### Scenario: Started again by Android
- **WHEN** the user cancelled an item and Android then stops the job and runs it again
- **THEN** the cancelled item is not fetched

#### Scenario: Too late
- **WHEN** the user cancels an item in the moment it is finished
- **THEN** its file stays whole and its row shows it as done

#### Scenario: Item of a retry
- **WHEN** the user cancels an item that is being retried
- **THEN** it is listed as failed again, as before the retry
