# Design

## Context

See proposal.md. Release builds are minified and unsigned today, with ABI splits for the two ARM ABIs; `x86_64`
is added only when a debug task is requested. Commits already follow Conventional Commits.

## Goals / Non-Goals

**Goals:** a release costs one merge; a broken build never reaches a user.

**Non-Goals:** F-Droid; Google's developer verification (the user does not want to register); an update check
inside Ferry; an `x86_64` release APK; a new app icon.

## Decisions

### Settled with the user on 2026-12-25
- GPL-3.0 for the source and the APK. The engine library youtubedl-android is GPL-3.0 and part of the APK.
  *Alternatives:* MIT + NO CLAUDE (now "MIT + No Capture"): it excludes a party, which the GPL forbids for a
  combined work, and its own README calls it incompatible with the GPL; MIT for the source with a GPL-3.0 APK:
  two licenses to explain.
- release-please makes the version, the changelog and the tag.
- An Obtainium button in the README.
- The debug build on the user's phone may be uninstalled; its data need not be kept.

### One workflow, three jobs
```
push to master --> test --> release-please --> (only when a release was made) build, sign, upload, publish
```
What release-please creates with the workflow's own token starts no other workflow, so the build runs in the same
one. As separate jobs, a failed build can be run again without making a new release. *Alternative:* a workflow
started by the tag, which needs a personal access token that expires.

### Draft first
release-please creates the release as a draft (`draft`) but the tag at once (`force-tag-creation`; without
the tag it would not find its last release). The build job attaches the APKs and then publishes. Obtainium skips
drafts. *Alternative:* publish at once and attach later; for some minutes the latest release would have no APK,
for good if the build fails.

### Version
- `versionName` in `app/build.gradle.kts` is the only place, marked for release-please (`extra-files`, type
  `simple`). `versionCode` = major * 10000 + minor * 100 + patch, so 0.0.1 is 1. It holds while minor and patch stay under 100.
- Tags are `v0.0.1`, without a component name, so Obtainium can compare them with the installed version.
- `initial-version` 0.0.1, because release-please would start at another. Before 1.0.0 a fix raises the
  last number, and a feature or a breaking change the middle one (`bump-minor-pre-major`).
- `bootstrap-sha` is the last commit before this change, so the first changelog does not list the 69 commits
  that nobody could have installed. One `feat:` commit after it starts the first release.

### Signing
- One PKCS12 key, made by the user, who alone knows its password. An offline backup exists before the first release.
- Gradle reads the key file and password from the environment. Without them the release build stays unsigned, as
  today, so nobody else needs a key.
- The workflow gets both from repository secrets, only in the build job. Actions of others are pinned to a commit.
- The build job compares the APK's certificate with the fingerprint in the README before it publishes.

### README
- The button is Obtainium's own badge, stored in `docs/`. It links to
  `https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/DJsushi/ferry`, because GitHub
  removes `obtainium://` links (checked with its Markdown API on 2026-12-25). That page is Obtainium's and
  carries ads and analytics; the guide also gives the manual way.
- Screenshots come from the emulator and show openly licensed content, such as Blender's films.
- The size table moves to the end.

## Risks / Trade-offs

- [The signing key is lost] -> no installed Ferry can be updated again; the backup is a task that blocks the release.
- [The signing key leaks from the secrets] -> someone could sign a false update, but would still need to
  get it to users; workflows from forks get no secrets.
- [The release build breaks where debug works] -> the signed APK of the draft is tried before the first release
  goes public (task 5.3).
- [GitHub's limit for requests without an account, shared with other apps in Obtainium] -> the guide mentions
  Obtainium's setting for a GitHub token.
- [Downloading breaks the sites' terms of service] -> stays stated in the README.

## Migration Plan

Create the key and its backup, create the repository with its secrets and settings, push, merge the release pull
request. To take back a bad release, publish a fixed one with a higher version; Android does not install
an older version over a newer one.
