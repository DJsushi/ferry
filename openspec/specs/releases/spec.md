# releases Specification

## Purpose

Defines what a published Ferry release contains, how its versions follow each other, and how people install
and update Ferry outside Google Play.

## Requirements

### Requirement: Contents of a release
Each published release SHALL hold one signed APK for `arm64-v8a` and one for `armeabi-v7a`, each named with
Ferry's version and its ABI and each under 100 MB, together with the changes since the release before.

#### Scenario: Release is published
- **WHEN** version 0.0.1 is published
- **THEN** its release holds `ferry-0.0.1-arm64-v8a.apk`, `ferry-0.0.1-armeabi-v7a.apk` and a changelog

### Requirement: Only complete releases are public
A release SHALL become public only after the tests have passed and all its signed APKs are attached.

#### Scenario: Build fails
- **WHEN** the build of a release fails
- **THEN** no new release is visible to the public, and the one before stays the latest

#### Scenario: Tests fail
- **WHEN** a test fails on the default branch
- **THEN** no release is made from that commit

### Requirement: Matching version
The version Android shows for an installed Ferry SHALL be the release's tag without its leading `v`, and every
release SHALL count as newer than all releases before it.

#### Scenario: Tag and app agree
- **WHEN** the APK of release `v0.0.1` is installed
- **THEN** Android shows version 0.0.1

#### Scenario: Next minor version
- **WHEN** 0.1.0 is installed over 0.0.9
- **THEN** Android accepts it as an update

### Requirement: Updates install over older versions
Every release SHALL be signed with the same key and SHALL keep the settings and the list of recent downloads that
an older release stored.

#### Scenario: Update
- **WHEN** a newer release is installed over an older one
- **THEN** it installs without uninstalling first, and the settings and the list are still there

### Requirement: Install and update through Obtainium
Obtainium SHALL find, install and update Ferry from the address of its repository with its default settings,
and pick the APK that fits the phone.

#### Scenario: Add by address
- **WHEN** the user adds `https://github.com/DJsushi/ferry` in Obtainium on an arm64 phone and changes no option
- **THEN** Obtainium installs the `arm64-v8a` APK of the latest release

#### Scenario: Already up to date
- **WHEN** the latest release is installed and Obtainium checks for updates
- **THEN** it offers no update

### Requirement: Readme for new users
The README SHALL say what Ferry does and which sites it reads, show it in screenshots, and explain the
installation with and without Obtainium. It SHALL have an Obtainium button and name the fingerprint of the
signing certificate.

#### Scenario: Obtainium button
- **WHEN** the user taps the button on a phone that has Obtainium
- **THEN** Obtainium opens with Ferry's address filled in

#### Scenario: Checking an APK
- **WHEN** a user compares the certificate of a downloaded APK with the README
- **THEN** the fingerprints are the same
