# Ferry

Android app: share a link from any app to "Ferry Save" or "Ferry Send" to save or pass on its
video or audio. Spotify tracks are matched to YouTube Music.

- Specs and changes live in `openspec/` (OpenSpec, `spec-driven` schema). The first change is
  `openspec/changes/add-share-download-v1/`; its `design.md` holds the decisions and why.
- Code: one package per feature under `dev.gaens.ferry` (`share`, `resolve` with `spotify` and
  `reddit`, `media`, `engine`, `ui.theme`); a new feature gets its own package, tests mirror it.
  No clean-architecture layers or DI framework: an interface only where a test needs a seam.
- Build: `./gradlew :app:assembleDebug`. Package `dev.gaens.ferry`, minSdk 24, targetSdk 37.
- Every APK must stay under 100 MB; re-measure after any engine library bump.
- Commits: Conventional Commits, branch `master`.
- Pure-Kotlin logic (parsing, scoring, fallback, file names, engine arguments, error mapping) is
  test-first: write the spec scenario as a failing test, then the code. Parsers of outside data
  start from a real saved fixture. UI, WorkManager, MediaStore and engine work is tested after,
  plus emulator checks.
- Never change an existing test's expectation just to make it pass; tell the user why first.
