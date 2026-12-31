# Ferry

Android app: share a link from any app to "Ferry Save" or "Ferry Send" to save or pass on its
video or audio. Spotify tracks are matched to YouTube Music.

- Specs live in `openspec/specs/`, changes in `openspec/changes/` (OpenSpec, `spec-driven` schema).
  v1 is archived in `openspec/changes/archive/2026-12-25-add-share-download-v1/`; its `design.md`
  holds the decisions and why.
- Code: one package per feature under `dev.gaens.ferry` (`share`, `recent`, `search`, `resolve` with `spotify` and
  `reddit`, `media`, `engine`, `ui.theme`); a new feature gets its own package, tests mirror it.
  No clean-architecture layers or DI framework: an interface only where a test needs a seam.
- Build: `./gradlew :app:assembleDebug`. Package `dev.gaens.ferry`, minSdk 24, targetSdk 37.
- Every APK must stay under 100 MB; re-measure after any engine library bump.
- After an engine library bump also check on a fresh installation that Ferry still compiles its engine (`engine/EngineFile`):
  `adb logcat -s FerryEngine FerryUpdate` must say `prepared=true`. If it fails, links work but are slow.
- Released since 0.0.1: an update must keep the settings and the recent list that older versions stored.
- Releases: release-please keeps a release pull request open from the commits on `master`; merging it
  tags, builds, signs and publishes (`.github/workflows/release.yml`). Merge it only when the user says so. The version
  lives in `app/build.gradle.kts` and is changed only by release-please. `feat:` and `fix:` subjects
  become the public changelog, so word them for users.
- Version numbers follow SemVer, see "Versioning" below.
- The signing key is the user's: never ask for its password, never put the key into the repository.
- Reminder: from 2027-01-10 on, remind the user to add the release key to Bitwarden. Delete this line once they have.
- Change in `openspec/changes/`: `save-sent-files`, built on 2026-12-31 with the user's yes; open is a try on a phone. Remove its name here once it is archived.
- Change in `openspec/changes/`: `add-instagram-stories`, built on 2026-12-31 with the user's yes; tried on a phone and released in 0.2.4; open is the page of a story that is over. Remove its name here once it is archived.
- Change in `openspec/changes/`: `ask-before-cleaning`, built on 2026-12-30 with the user's yes; open is a try on a phone. Remove its name here once it is archived.
- Change in `openspec/changes/`: `spring-everywhere`, built on 2026-12-31 with the user's yes; open is a try on a phone. Remove its name here once it is archived.
- Plans in `openspec/changes/`: `clean-up-by-hand`, `export-import`. Written on 2026-12-28 as the user asked; not a yes to building yet. Build `clean-up-by-hand` after `ask-before-cleaning`. Remove their names here once they are archived.
- Change in `openspec/changes/`: `view-files-in-ferry`, built on 2026-12-31 with the user's yes; open is a try on a phone. Remove its name here once it is archived.
- Change in `openspec/changes/`: `clearer-search-chips`, built on 2026-12-30 with the user's yes; open is a try on a phone. It and `ask-before-cleaning` change the same requirement, "Chips"; the text there builds on this one, so archive this one first. Remove its name here once it is archived.
- Change in `openspec/changes/`: `add-youtube-posts`, built on 2026-12-30 with the user's yes; open are a post with a video and a try on a phone. Remove its name here once it is archived.
- Planned, as a change of its own: sign-in for Reddit. After Instagram stories (the user's choice on 2026-12-31).
  What is known about them is in the archived change `2026-12-27-add-site-sign-in`, `proposal.md` and `research.md`.
- Archived changes may have open checks in their `tasks.md`; the user goes through them bit by bit:
  `grep -rn "^- \[ \]" openspec/changes/archive/*/tasks.md`.
- To do later, the user wants it (2026-12-27): automated daily tests against the real sites, to notice when one breaks. Suggested:
  one public link per site and case, without an account; run them on GitHub first and see which sites refuse its servers, as the
  user has no computer that is always on. Posts that need a login: one test account, by hand before a release, no burner accounts.
- Commits: Conventional Commits, branch `master`. End their messages with the Claude co-author line from
  `.claude/settings.json`; the user wants it in this repository.
- Pure-Kotlin logic (parsing, scoring, fallback, file names, engine arguments, error mapping) is
  test-first: write the spec scenario as a failing test, then the code. Parsers of outside data
  start from a real saved fixture. UI, WorkManager, MediaStore and engine work is tested after,
  plus emulator checks.
- Nothing personal in commits, neither in files nor in messages: no account names of private people, nothing about the user's own
  accounts, phone or habits. Write "a phone", "an account". Check the diff for it before every push.
- Never change an existing test's expectation just to make it pass; tell the user why first.

## Versioning

| | Breaking | Feature | Fix |
|---|---|---|---|
| Before 1.0.0 | 0.1.0 to 0.2.0 | 0.1.0 to 0.1.1 | 0.1.0 to 0.1.1 |
| From 1.0.0 on | 1.0.0 to 2.0.0 | 1.0.0 to 1.1.0 | 1.0.0 to 1.0.1 |

- Breaking is what takes something away from users (a site, a link type, a function, an Android version) or makes an update lose
  data. Mark its commit with `feat!:` or `fix!:` and a `BREAKING CHANGE:` line. release-please counts by these marks only
  (`release-please-config.json`).
- Before merging a release, read all commits since the last tag for breaking changes, also unmarked ones, and compare the proposed
  number with the table. Tell the user the number and whether anything breaks.
- Never force a number with `Release-As`. If the number looks wrong, the marks or the settings are wrong: fix those. If the user asks
  for a number that does not fit the table, say so before releasing.
- Why: on 2026-12-27 a release with breaking changes was forced to 0.0.3 instead of taking the middle number, and nobody was
  told. It was taken back and released as 0.1.0.

## Working agreements

- Never skip the spec unless the user says so. Code changes start as an OpenSpec change that the user has reviewed, also
  when they look like small fixes. Liking an idea is not a go-ahead: write the proposal, then wait for a yes before
  touching code. If unsure whether something needs a spec, or whether the user said yes, ask.
- Work through `openspec/changes/<change>/tasks.md` with the openspec-apply-change skill; tick a
  task only after its check passed. Commit after each finished task.
- Anything left unverified goes into the change's "Follow-ups" section of `tasks.md` right away;
  open decisions go into `design.md` "Open Questions". `shortcut:` comments only for code limits.
- Ask before a `design.md` edit that changes or adds a decision; recording something already
  agreed needs no ask.
- The app icon (ferry whose smoke is the share sign) is a placeholder. The user will design the real one
  and does not want AI-made art, so do not design another or polish this one unasked.
- UI follows Material 3 as recorded in `design.md` ("Sheet layout follows Material 3").

## Running it on this machine (NixOS)

- Gradle needs to run outside the sandbox (its home is read-only inside).
- Emulator, headless:
  `steam-run ~/Android/Sdk/emulator/emulator -avd Medium_Phone_API_37.0 -no-snapshot-save -no-boot-anim -no-window -gpu swiftshader_indirect`
  then `adb wait-for-device` and wait for `getprop sys.boot_completed` = 1. Stop it when done.
- Second AVD `Ferry_API_28` (Android 9, storage permission and media scan); add `-port 5556` to run
  both, then pick one with `adb -s emulator-5556`. Grant storage through Ferry's own dialog:
  `pm grant` of the write permission alone leaves the storage unwritable there.
- The minified release breaks where debug works (reflection in the engine library, see
  `app/proguard-rules.pro`), so run it after dependency changes: `./gradlew :app:assembleRelease
  :app:assembleDebug` also builds an unsigned x86_64 release APK; sign it with
  `~/.android/debug.keystore`.
- Install: `adb install -r app/build/outputs/apk/debug/app-x86_64-debug.apk`.
- Test builds on a phone (the user's rule, 2026-12-30): always the app name "Ferry Test", always Ferry's own icon, and only one such app on the phone. So every
  test build, whatever it is for, has the application id `dev.gaens.ferry.test` and is signed with `~/.android/debug.keystore`, and `adb install -r` replaces the one before. Never use another id or name for a
  second one. First look for older test apps (`adb shell pm list packages | grep -i ferry`) and ask before uninstalling any, as their list and settings go with them. The released Ferry, `dev.gaens.ferry`, is not a test build: leave it alone.
  To build it: in a temporary worktree change only `applicationId` and, in `strings.xml`, `app_name` ("Ferry Test"), `share_save` ("Ferry Test Save") and `share_send` ("Ferry Test Send"), then
  `./gradlew :app:assembleRelease` and `bash <build-tools>/apksigner sign` (its first line needs `/bin/bash`, which NixOS does not have). None of these changes goes onto `master`.
- Share a link to Ferry:
  `adb shell am start -a android.intent.action.SEND -t text/plain -n dev.gaens.ferry/.ShareSave --es android.intent.extra.TEXT "'<url>'"`
  (`.ShareSend` for Send). Logs: `adb logcat -s FerryShare`. Screenshots: `adb exec-out screencap -p`.
- The published ARM APKs install on the API 37 emulator (good for checking Obtainium), but cannot download there: its ARM
  translator ignores `LD_LIBRARY_PATH`, so Python does not start (`libandroid-support.so` not found). Use x86_64 or a phone.
- Start the emulator with `-read-only` to throw away everything a check changes.
- A "System UI isn't responding" dialog shows up now and then on the emulator: tap Wait.
- 360 dp wide screen for layout checks: `adb shell wm density 480`; undo with `wm density reset`.
