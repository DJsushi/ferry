# Proposal

## Why

Ferry works, but only as a debug build on the author's phone. It needs a public home where anyone can read what
it does, install it, and get updates without Google Play, which rejects apps like it.

## What Changes

- Ferry is published as `DJsushi/ferry` on GitHub under GPL-3.0, starting with version 0.0.1.
- Each release holds one signed APK per ABI and a changelog. release-please keeps the next release ready as a
  pull request; merging it publishes the release.
- Obtainium installs and updates Ferry from the repository with its default settings.
- The README explains what Ferry does and how to use it, with screenshots, an Obtainium button and an
  installation guide.
- From 0.0.1 on, an update keeps what an older version stored.

## Capabilities

### New Capabilities
- `releases`: what a published release contains, how versions follow each other, and how users install and update Ferry.

### Modified Capabilities

None.

## Impact

- `app/build.gradle.kts` (version, signing), a GitHub Actions workflow, release-please's two configuration files,
  `LICENSE`, `README.md`, `docs/` for pictures, `AGENTS.md`. No app code changes.
- A signing key that only the user holds, with a copy in the repository's secrets.
- The whole git history becomes public, including the commit email address.
