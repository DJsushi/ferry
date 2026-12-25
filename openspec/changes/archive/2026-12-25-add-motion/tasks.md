# Tasks

## 1. Motion

- [x] 1.1 Shared transitions, the duration scale and the "Animations" switch in the settings; verify unit tests for the scale (switch, Android's setting, kept after a restart) and a Compose UI test for the switch
- [x] 1.2 Recent downloads: selecting, removing, lists, group page and tabs; verify the existing list tests and frames from the emulator
- [x] 1.3 Share sheet and settings sheets, including closing and a second press; verify Compose UI tests and frames from the emulator
- [x] 1.4 Back gesture on a group's page previews the list; verify Compose UI tests for holding, cancelling and finishing it, and frames from the emulator

## 2. Integration

- [x] 2.1 Minified release on the API 37 emulator and a debug build on API 28, each with the switch on and off: select, remove, undo, open a group, save and send from the sheet; check for dropped frames

## 3. Follow-ups

- [x] 3.1 (confirmed by the user on 2026-12-25) See on the phone whether the motion feels right in speed and stays smooth; the emulator draws in software, so its dropped frames say little
