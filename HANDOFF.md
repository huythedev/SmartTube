# Handoff

## Checkpoint

2026-12-30, branch `master`, app code commit `3958d430`. Published version `33.07.2.3`, version code `2502` (base `2499` plus CI run number 3). Level with upstream `a4e27f4b`.

## Done

- `smarttubetv/build.gradle` excludes `conscrypt-android` from unit test classpaths. It hid the desktop build Robolectric needs, so all five `smarttubetv` tests failed on Linux with `no conscrypt_jni`. The APKs still contain it.
- Every push to `master` builds, signs and publishes the four update files as the latest GitHub Release. The CI run number raises `versionCode`.
- The four signing secrets are configured. Signing certificate SHA-256: `97a0b18c80bcb9aec6916646ecd48a85a86d0fa4be2c956817637cfd280ef437`. Keep this key.

## Evidence

- [Run 52737860516](https://github.com/huythedev/SmartTube/actions/runs/52737860516), a `push` event, passed tests, builds, signing, lint and release.
- The two JSON files and both APKs of release `family-3` download without a login. Both APKs have the certificate above and version code 2502.
- Sony BRAVIA, Android 12, signed stable `33.07.2`: a Mac on the same Wi-Fi received DIAL replies to 5 of 5 searches, and read `dd.xml` and the YouTube app status.
- On the same TV the app found and downloaded `33.07.2.3` and showed **Install update**. Android then asked to allow installs from this source.

## Open

- The in-app upgrade was not completed. It needs the user to allow installs from SmartTube Family on the TV. Profile preservation is therefore untested.
- Casting from a real phone is untested: pairing, playback, pause, seek and disconnect.
- The display-over-other-apps permission is not granted on the TV. Casting while another app is open may not bring SmartTube Family to the front.
- One update check, before any release existed, logged a JSON error. This is expected without a release.

## Next

On the TV, choose **Update → Install update**, allow the source and finish the install. Done when the installed version code is 2502 or higher and settings are kept. Then cast from a phone to **SmartTube Family (BRAVIA 3)**, not the original app's **BRAVIA 3 (SmartTube)**.

## Handoff scope

`smarttube-family.jks` and `keystore.properties` exist only on the user's machine and are ignored by git. They need a backup outside the repo.
