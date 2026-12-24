# Ferry

Android app: share a link from any app to "Ferry Save" or "Ferry Send" to save or pass on its
video or audio. Spotify tracks are matched to YouTube Music.

- Specs and changes live in `openspec/` (OpenSpec, `spec-driven` schema). The first change is
  `openspec/changes/add-share-download-v1/`; its `design.md` holds the decisions and why.
- Build: `./gradlew :app:assembleDebug`. Package `dev.gaens.ferry`, minSdk 24, targetSdk 37.
- Every APK must stay under 100 MB; re-measure after any engine library bump.
- Commits: Conventional Commits, branch `master`.
