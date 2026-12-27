# Spec Delta

## ADDED Requirements

### Requirement: Pick all
When a link holds several items, the sheet SHALL offer "Pick all", which picks every item. When all are picked, it SHALL offer "Pick none" in its place.
Both SHALL work in the thumbnails and in the list, and with a screen reader.

#### Scenario: Whole album
- **WHEN** an album with twelve songs is shared and the user presses "Pick all"
- **THEN** all twelve are picked and the button reads "Download 12" or "Send 12"

#### Scenario: Start over
- **WHEN** all items are picked and the user presses "Pick none"
- **THEN** no item is picked and the action button is disabled

#### Scenario: Single video
- **WHEN** a link with one video is shared
- **THEN** the sheet does not offer "Pick all"
