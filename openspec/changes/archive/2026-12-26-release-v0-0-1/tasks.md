# Tasks

## 1. License and rules

- [x] 1.1 Add the GPL-3.0 text as `LICENSE`; verify it equals the text on gnu.org
- [x] 1.2 In `AGENTS.md`, replace "Not released yet" with the rule that updates keep stored data, and describe how a release is made; verify by reading it against design.md

## 2. Signed release build

- [x] 2.1 Derive `versionCode` from `versionName` and mark the version for release-please; verify the built APK reports 0.0.1 and 1
- [x] 2.2 Sign release builds when the key is in the environment; verify with a throwaway key that `apksigner verify` passes, and that the build without a key still works
- [x] 2.3 The user creates the real key and an offline backup with the commands given to them; verify the user confirms the backup, and that the key is not inside the repository
- [x] 2.4 Check that a newer signed build installs over an older one and keeps settings and list; verify on the emulator with two versions of the minified release

## 3. Release workflow

- [x] 3.1 Add release-please's configuration and manifest; verify a dry run proposes 0.0.1 with a short changelog (after 5.1 if it needs the repository)
- [x] 3.2 Add the workflow with its test, release-please and build jobs, actions pinned to commits; verify `actionlint` passes and that the build job's commands run locally and give two APKs with the expected names

## 4. README

- [x] 4.1 Take screenshots of the share menu, the sheet, the list and the help screen on the emulator with openly licensed content; verify by looking at each
- [x] 4.2 Write the README: what Ferry does, use, sites, installation with Obtainium (button and manual steps) and without, certificate fingerprint, how to build, license and the projects it builds on, sizes last; verify GitHub's Markdown API keeps the button's link, and that every supported site named is covered by the specs

## 5. Publish

- [x] 5.1 Look through the files and the history for secrets and personal data once more, then create the public repository `DJsushi/ferry` with a description, let Actions create pull requests, and push; verify the test job passes on GitHub
- [x] 5.2 The user sets the two secrets with the commands given to them; verify `gh secret list` shows both
- [x] 5.3 Try the minified release signed with the real key on the user's phone: save, send, a Spotify track; verify the user confirms it (confirmed by the user on 2026-12-26 with the published 0.0.1)
- [x] 5.4 After the user's go-ahead, merge the release pull request; verify `v0.0.1` is public with both APKs and that their certificate matches the README

## 6. Integration

- [x] 6.1 Add Ferry in Obtainium with default settings through the button and through the address; verify it installs the right APK and then offers no update (emulator if it runs ARM apps, else the user's phone) (confirmed by the user on 2026-12-26 with the published 0.0.1)
- [x] 6.2 Verify on GitHub's page that pictures, button and links of the README work on a computer and a phone

## 7. Follow-ups

- [x] 7.1 With the second release, check that Obtainium offers it and that the update keeps settings and list (confirmed by the user on 2026-12-26 with 0.0.2)
- [x] 7.2 With the second release pull request, check that it raises the version in `app/build.gradle.kts`; the first one had nothing to change there
