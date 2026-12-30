# Handoff

## Checkpoint

2026-12-30, branch `master`, Family now has its own version, `1.0.<CI run number>`. The first is `1.0.6`, version code `2505`. It follows `33.07.2.5`, version code `2504`, and the code keeps counting up. The rules are in AGENTS.md, section 7.

Based on SmartTube 33.07 (`a4e27f4b`).

## Done

- `smarttubetv/build.gradle` excludes `conscrypt-android` from unit test classpaths. It hid the desktop build Robolectric needs, so all five `smarttubetv` tests failed on Linux with `no conscrypt_jni`. The APKs still contain it.
- Every push to `master` builds, signs and publishes the four update files as the latest GitHub Release. The CI run number raises `versionCode`.
- The four signing secrets are configured. Signing certificate SHA-256: `97a0b18c80bcb9aec6916646ecd48a85a86d0fa4be2c956817637cfd280ef437`. Keep this key.

## Evidence

- [Run 52737860516](https://github.com/huythedev/SmartTube/actions/runs/52737860516), a `push` event, passed tests, builds, signing, lint and release.
- The two JSON files and both APKs of release `family-3` download without a login. Both APKs have the certificate above and version code 2502.
- Sony BRAVIA, Android 12, signed stable `33.07.2`: a Mac on the same Wi-Fi received DIAL replies to 5 of 5 searches, and read `dd.xml` and the YouTube app status.
- On the same TV the app found and downloaded `33.07.2.3` and showed **Install update**. Android then asked to allow installs from this source.
- The user completed the in-app upgrade from `33.07.2` to `33.07.2.3` (version code 2502) on the TV.
- The original `org.smarttube.stable` was uninstalled at the user's request and the TV restarted. DIAL still answered 5 of 5 searches.
- The user then confirmed that casting from their phone works.

## Video cards

- `VideoCardPresenter` cards have no slab. `ComplexImageView` rounds the thumbnail and draws the focus ring, which uses `cardSelectedBackground`. Row and grid shadows and rounding stay off, because they would outline the whole card.
- `ComplexImageCardView` reserves the info height, so cards stay level while the subtitle follows a short title directly.
- Checked on the BRAVIA in the home rows, the live grid, Shorts, history and player suggestions. Search results, channel pages, other color schemes and rounded corners turned off were not checked on the TV.

## Updates in the sidebar

- **Updates** (`SECTION_CHECK_UPDATES`) is always in the sidebar, below Settings by default. OK runs the same forced check as Settings → About and opens the install dialog, or says the app is up to date. Older profiles get it once and can hide it.
- **New version** still appears at the top only when the startup check finds an update.
- Unit tests cover the position, one-time migration and removal. On the BRAVIA, the button in a local signed `1.0.5` found `1.0.6` and showed the install dialog.

## Card previews

- Resting on a video card for two seconds plays it in the card without sound. This upstream feature was off by default. `MainUIData` now defaults to `CARD_PREVIEW_MUTED`.
- Older profiles with previews off get it once. Saved field 14 marks that, so a later choice of **Disabled** stays. Profiles set to play with sound keep that. The setting is **Settings → User interface → Card preview**.
- Muted previews do not change watch history or position, and stop after five minutes.
- Unit tests cover the default and migration.

## Open

- Card previews have not been watched on a TV with the rounded cards. Check the corners, focus ring and badge over the playing video, scrolling speed, and casting while a preview plays.
- Pause, seek and disconnect from the phone were not reported separately.
- The display-over-other-apps permission was not granted when last checked. Casting while another app is open may not bring SmartTube Family to the front.

## Next

No required work. Commit and push these notes with the next app change, because every push to `master` publishes a release.

## Handoff scope

`smarttube-family.jks` and `keystore.properties` exist only on the user's machine and are ignored by git. They need a backup outside the repo.
