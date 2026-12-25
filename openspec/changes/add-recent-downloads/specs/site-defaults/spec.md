# Spec Delta

## MODIFIED Requirements

### Requirement: Settings screen lists defaults
Ferry, opened from the launcher, SHALL offer a settings screen that lists every stored default,
grouped by site, with its action, type, quality and format. It SHALL show an empty state when
there are none.

#### Scenario: Two defaults for one site
- **WHEN** reddit.com has a save default and a send default
- **THEN** the settings screen shows one reddit.com group with a Save row and a Send row
