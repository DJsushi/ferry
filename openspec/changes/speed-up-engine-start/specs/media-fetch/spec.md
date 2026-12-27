# Spec Delta

## ADDED Requirements

### Requirement: Engine prepared ahead
Ferry SHALL prepare its download engine in the background, so that links do not wait for work that is the same every
time. It SHALL do so once for each engine version: after Ferry was installed, and after each engine update. Preparing
SHALL NOT change what the engine can read, and a link SHALL never depend on it.

#### Scenario: After an engine update
- **WHEN** Ferry has installed a newer engine version
- **THEN** it prepares that version without the user doing anything, and the settings show the same version as before preparing

#### Scenario: Already prepared
- **WHEN** Ferry starts, or checks for an engine update and finds none, and the engine is prepared
- **THEN** it does not prepare it again

#### Scenario: Link shared while preparing
- **WHEN** the user shares a link while the engine is being prepared
- **THEN** the link is read and downloaded as usual

#### Scenario: Preparing fails or is interrupted
- **WHEN** the storage is full or Android stops Ferry while the engine is being prepared
- **THEN** the engine keeps working as before, and Ferry tries again later, at the latest when it is started the next time

#### Scenario: Ferry update with another Python version
- **WHEN** an update of Ferry brings another Python version than the one the engine was prepared with
- **THEN** links still work, and Ferry prepares the engine again when it is started

### Requirement: Link read once
When Ferry has just read a link for the sheet, the download SHALL use that reading. When the reading is too old or the
site no longer accepts its addresses, Ferry SHALL read the link again by itself, without telling the user.

#### Scenario: Download right after the sheet
- **WHEN** the user presses the sheet's button for a link that was just read
- **THEN** the download starts without reading the link again, and the file is the same as with a second reading

#### Scenario: Address no longer accepted
- **WHEN** the site refuses the addresses of the earlier reading
- **THEN** Ferry reads the link again and the download succeeds
