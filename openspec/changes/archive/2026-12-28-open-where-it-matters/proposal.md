# Proposal

## Why

A tap on the notification of a running download does nothing, and that of several finished files opens the whole list, where the user has to look for the share. And whoever opens Ferry for the
first time sees an empty list, although the help screen would explain what Ferry is for.

## What Changes

- A tap on the notification of a running download, of several saved files or of a cancelled save opens the page of that share.
- What leads further today stays: one saved file opens itself, "Ready to send" opens the share menu, and a failure that needs a login opens the offer to sign in.
- On a new installation Ferry opens with the help screen, with a button "Got it" that leads to the list. After an update it does not appear.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `media-delivery`: where a tap on a notification leads.
- `help`: the first start.

## Impact

- `fetch/Notifications.kt`, `MainActivity.kt`, `recent/RecentScreen.kt`, `help/HelpActivity.kt`, `help/HelpScreen.kt`, `strings.xml`.
- Until `show-running-downloads` is there, the page of a running save shows only the files that are already saved.
- No new library or permission.
