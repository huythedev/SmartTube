# Working on SmartTube Family

These instructions apply to `huythedev/SmartTube`, main branch `master`. Keep project guidance here. `CLAUDE.md` imports this file with `@AGENTS.md` so there is only one copy.

## Read before continuing

1. Read [HANDOFF.md](HANDOFF.md) for the latest state, test evidence, open issues and order of work. A new user request takes priority. Do not repeat finished steps just because an old note still mentions them.
2. Compare the branch and SHA in the notes with the checked-out code. Run the read-only commands below. If there are uncommitted changes, work out which belong to the user before editing.
3. Use section 3 to find the code, sections 4–5 for UI and DIAL, section 6 for tests, section 7 for CI and versions. For a specific bug, record how to reproduce it and run the closest test before fixing it.
4. At handoff, update [HANDOFF.md](HANDOFF.md) following section 8. Lasting guidance belongs in this file. Temporary state, SHAs, artifact paths and open work belong in HANDOFF.md.

```sh
git status --short --branch
git log -3 --oneline --decorate
git diff --stat
git diff --cached --stat
git submodule status --recursive
```

## 1. Goals and scope

SmartTube Family is a modified SmartTube for Android TV. Prioritize people sitting far from the screen and people who only use the arrow keys, OK and Back. Home, Kids, Pair phone and Settings must be easy to find on the main screen. Keep controls consistent between the stable and beta builds.

- Reply to the user in Vietnamese. Write everything else in English: documentation, agent instructions, handoff notes, code, comments, commit messages and release notes. App translations, including Vietnamese, stay in their locale files.
- Before editing, check `git status -sb`, `git diff`, `git submodule status --recursive` and any instructions near the files. Preserve other people's unfinished work.
- Find every caller before changing a function's behavior. Check Java, Kotlin, AndroidManifest, per-flavor XML and tests. Choose the smallest change that fixes the cause.
- Avoid changing shared libraries when an app-level fix is enough. Keep each file's current line endings. The repo has both LF and CRLF.
- Never put pairing codes, YouTube cookies, tokens, account details, signing keys or passwords in source, logs, screenshots or artifacts.
- Only push, tag or release when the user asks for that action. A push to `master` runs CI and, when the signing key is configured, automatically publishes the latest GitHub Release for the in-app updater.

## 2. Environment setup

Use JDK 17, Gradle Wrapper 7.5, Android SDK Platform 34 and Build Tools 30.0.3. Do not change the Gradle Wrapper to work around the machine selecting the wrong Java. Point `ANDROID_HOME` to the SDK or set `sdk.dir` in the local `local.properties`.

Example for macOS with Homebrew:

```sh
export JAVA_HOME="$(brew --prefix openjdk@17)/libexec/openjdk.jdk/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
git submodule update --init --recursive
./gradlew --version
```

On Linux, set `JAVA_HOME` and `ANDROID_HOME` to the JDK and SDK locations. With Android Command-line Tools in PATH, install missing packages with `sdkmanager "platforms;android-34" "build-tools;30.0.3"`. The first build needs Internet access and can take several minutes.

`MediaServiceCore`, `SharedModules` and `MediaServiceCore/SharedModules` must match the commits pinned by the parent repo. In `git submodule status --recursive`, a leading minus means the module has not been fetched, and a leading plus means its commit differs from the pinned one. Review the diff before changing it. Do not use `git submodule update --remote` for a normal build.

## 3. Where to look

| Task | Start here |
| --- | --- |
| Menu and default order | `common/.../app/presenters/service/SidebarService.java`, `BrowsePresenter.java` |
| OK key, navigation and menu UI | `smarttubetv/.../ui/browse/BrowseFragment.java`, `IconHeaderItemPresenter.java`, `res/layout/icon_header_item.xml` |
| Video cards and grid size | `VideoCardPresenter.java`, `GridFragmentHelper.java`, `MainUIData.java`, `smarttubetv/src/main/res/values/dimens.xml` |
| TV code screen | `AddDevicePresenter.java`, `AddDeviceActivity.java`, `res/layout/add_device.xml` |
| LAN discovery | `RemoteControlData.java`, `RemoteControlSettingsPresenter.java`, `Utils.updateRemoteControlService`, `RemoteControlService.java`, `DialServer.java` |
| Commands from the phone | `RemoteController.java` and the Lounge service in `MediaServiceCore/youtubeapi` |
| Update check | `SplashPresenter` → `BootDialogPresenter` → `AppUpdatePresenter` → `SharedModules/appupdatechecker2` |
| Packaging, signing and CI | `smarttubetv/build.gradle`, `.github/workflows/CI.yml` |

The app's Java classes are under `src/main/java/com/liskovsoft/smartyoutubetv2/` in each module, followed by `common/` or `tv/`. Use `rg --files | grep 'DialServer.java'` to find a full path. Most shared strings are in `common/src/main/res/values/strings.xml` and `values-vi/strings.xml`.

## 4. UI and data rules

1. Every button must be reachable with the D-pad, the selected item must be clearly visible, OK must activate it and Back must return to the correct screen. Check long press and touch when changing key handling.
2. Merely moving over Pair phone must not create a code or change a setting. Both the OK key and the button in the content pane must go through the Settings password check when one is set.
3. Check text and icon contrast on both normal and focused backgrounds. Do not tint channel images loaded from the network. Test accented Vietnamese, long labels, the 960 × 540 dp TV layout and large font sizes.
4. Add the default string and its Vietnamese translation together. Do not hardcode UI text in Java. Keep format specifiers and argument order when translating.
5. Respect items that were pinned, renamed, reordered or hidden per profile. Do not change saved numeric IDs. `SECTION_PAIR_PHONE` uses ID 29 and `SECTION_CHECK_UPDATES` uses ID 30. In `SidebarService`, the fourth and fifth saved fields mark that each button was added to an old profile. Do not pin a button again after the user unpins it.
6. Kids is a content category. When changing child features, check kids mode, the account password and the Settings password separately. Opening the category does not turn on parental controls.

## 5. Diagnosing casting

### Automatic TV discovery

On Android TV 5 and later, new installs enable DIAL. The saved option at index 8 of `device_link_data` is preserved. The device identifier at index 9 must stay stable across restarts. Do not re-enable a feature the user turned off. Phones on the same network can send video to the TV while DIAL is on, so tell users to turn it off on untrusted shared networks.

- Keep pairing by code and DIAL independent. The command service must keep running while either is enabled. When an option changes, send the intent again so `onStartCommand` applies it even if the service is already running.
- When neither is enabled, stop the service, close the sockets and release the multicast lock. Check the action that removes all linked devices.
- SmartTube receives SSDP M-SEARCH on UDP 1900 for group 239.255.255.250. The LOCATION in the reply must have the correct IPv4 address and the listening HTTP port. Prefer TCP 8765 and fall back to a port assigned by the OS if it is taken. Do not open router ports.
- The phone reads `/dd.xml`, then uses the `Application-URL` header to query `/apps/YouTube`. Serve only devices on a matching subnet. Keep the address checks, input limits, timeouts and shutdown on network change.
- If the phone cannot see the TV, open the app on the TV and check DIAL, YouTube's local network permission if the OS asks for one, a shared IPv4 subnet, guest Wi-Fi, VPN, device isolation and multicast forwarding between Ethernet and Wi-Fi. Turn DIAL off and on, then reopen the Cast list. Do not assume every YouTube version supports the same protocol.
- On an authorized test device, use `adb logcat -s DialServer RemoteControlService RemoteController` to tell apart socket failures, a missing LAN and control session errors. Logging may be off in release builds. Redact sensitive data before sharing.

### Pairing with a TV code

On the TV, choose **Pair phone → OK**. On the phone, choose **YouTube → Cast → Link with TV code**. The code comes from YouTube's service. Do not generate codes in the app. If it expires or the network fails, try **Get a new code**. Check that the old request is cancelled on reload and when the screen closes. The display-over-other-apps permission may be needed to bring the player up from the background.

If pairing by code works but the TV is not found, check SSDP and HTTP first. If the TV appears but does not play, check registration of the sender's code and the Lounge command flow. When reporting results, distinguish loopback tests, emulator tests and tests with a real phone and TV.

## 6. Build and test

Run from the repo root. Quick stable build:

```sh
./gradlew :smarttubetv:assembleStstableDebug
```

TV discovery tests only:

```sh
./gradlew :common:testStstableDebugUnitTest --tests '*Dial*'
```

Full CI checks:

```sh
./gradlew --no-daemon --max-workers=3 \
  :common:testStstableDebugUnitTest \
  :smarttubetv:testStstableDebugUnitTest :smarttubetv:testStbetaDebugUnitTest \
  :smarttubetv:assembleStstableDebug :smarttubetv:assembleStbetaDebug
./gradlew --no-daemon --max-workers=3 \
  :smarttubetv:lintStstableRelease :smarttubetv:lintStbetaRelease
```

- Reports are in `common/build/reports/tests/`, `smarttubetv/build/reports/tests/` and `smarttubetv/build/reports/lint-results-*.html`. Add regression tests for behavior changes. Do not remove tests or disable lint to make CI pass.
- Robolectric turns Conscrypt off on Apple Silicon, so a local pass does not prove that Conscrypt loads on the Linux CI runner.
- `DialDiscoveryTest` uses loopback and simulates an HTTP port already used by another app. If it fails, check TCP 8765 and UDP 1900 on the test machine. Do not stop the user's processes to free a port.
- Test APKs are in `smarttubetv/build/outputs/apk/ststable/debug/` and `stbeta/debug/`. Choose the file ending in `_universal.apk` if the TV's architecture is unknown. Install only on authorized devices.
- When a device is available, test a clean install, an upgrade from the previous signed build, profile switching, menu navigation, code entry, casting, pause, seek, disconnect, turning DIAL off while code pairing stays on, changing networks and waking the TV. Repeat on a wired network if possible.
- For `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, check the package name and certificate. Do not uninstall the app or delete data to work around it.

## 7. GitHub Actions, APK signing and updates

Every push to a branch runs **Build SmartTube Family APK**. To run it manually, use **Actions → Build SmartTube Family APK → Run workflow**. Local commits do not trigger Actions. A newer push cancels an unfinished run on the same branch. Check that the run has the right SHA, then download artifacts from its Summary page.

- `SmartTube-Family-debug-<run>` contains two universal test APKs. CI machines may create a new debug key each time. Never put debug APKs in a GitHub Release.
- `reports-<run>` contains the generated test and lint reports.
- `SmartTube-Family-release-<run>` is created only on master with signing configured. CI reads four **Actions secrets** from **Settings → Secrets and variables → Actions**. `SIGNING_KEY` is the keystore as one line of Base64, `ALIAS` is the key alias, and `KEY_STORE_PASSWORD` and `KEY_PASSWORD` are the matching passwords. Base64 does not protect a secret. Only an administrator may configure keys. Never post their values in issues, chat or logs.
- Without `SIGNING_KEY`, CI still builds debug APKs. If the key exists but other values are missing, fix the secrets and rerun. Never replace the signing key in use to work around a build failure.
- Local builds use `keystore.properties` in the repo root, with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. A relative `storeFile` is resolved from `smarttubetv/`. Back up the keystore and passwords in secure storage outside the repo. Do not commit these files.

### Releases

On a push to `master`, CI builds with its run number, and the `release` job publishes all four files as Latest. See **Version numbers** below before touching the version. The first line of the commit message becomes the changelog shown in the app. Do not change the package names, signing key or Android TV search addresses in a normal update.

For a manual release:

1. Build with `./gradlew :smarttubetv:familyRelease -PbuildNumber=<number> -Pchangelog="Description"`, using a number higher than the latest CI run. The output is in `smarttubetv/build/outputs/family/<versionName>/`. Later CI runs must produce a higher `versionCode`, or the TV will not see them.
2. Check each APK with `apksigner verify --verbose --print-certs <apk>` and `aapt dump badging <apk>`. Compare the certificate with the published build, match the package name, version and file name with the JSON, and check `package.downloadUrl`.
3. When asked to publish, upload **all four files** to one public GitHub Release in `huythedev/SmartTube`. Keep the file names and do not upload a ZIP instead. Mark it Latest once all files are present. Do not use a draft or prerelease for the Latest URL.

After any release, check that the JSON and APK download without a GitHub login. On a TV with an older build signed with the same key, go to **Settings → About → Check for updates**. Confirm that the upgrade keeps profiles and that the new build does not offer itself again.

| Channel | Package name | Files under `https://github.com/huythedev/SmartTube/releases/latest/download/` |
| --- | --- | --- |
| Stable | `io.github.huythedev.smarttube.stable` | `latest.json` and `SmartTube_stable_<versionName>_universal.apk` |
| Beta | `io.github.huythedev.smarttube.beta` | `latest-beta.json` and `SmartTube_beta_<versionName>_universal.apk` |

Update sources are set in `common/src/ststable/res/values/update_urls.xml` and `common/src/stbeta/res/values/update_urls.xml`. Do not mix the two channels or change the F-Droid update source. If a manual check returns 404, check that the Latest release has all its files. If a run on `master` did not create a release, check the four signing secrets and the `release` job.

### Version numbers

SmartTube Family has its own version and does not follow SmartTube's. Both values are in `defaultConfig` of `smarttubetv/build.gradle`:

| Value | Formula | Who uses it |
| --- | --- | --- |
| `versionName` | `<major>.<minor>.<CI run number>`, for example `1.0.6` | People: the About screen, update dialog, APK file name and JSON key |
| `versionCode` | `2499 + <CI run number>`, for example `2505` | Android and the in-app updater. Only this integer decides which build is newer |

Rules:

1. A normal push needs no version edit. CI raises the last part of `versionName` and the `versionCode` together.
2. Change `major.minor` only when the user asks or agrees. Suggest a minor bump (`1.1`) for a notable new feature and a major bump (`2.0`) for a large redesign or a break in compatibility. Fixes and small UI changes need neither. Edit only the `"1.0."` part of the string.
3. The last number is the CI run number and never resets. After `1.0.20`, a minor bump gives `1.1.21`, not `1.1.0`. Failed and cancelled runs, and runs on other branches, also use up numbers, so gaps are normal.
4. Never lower or reset the `versionCode` base `2499`, even when `versionName` looks smaller than before. `1.0.6` replaced `33.07.2.5` because its code is higher. TVs do not see a build with a lower code as an update, and Android refuses to install it over the current one.
5. The run number belongs to the workflow file. Renaming or replacing `.github/workflows/CI.yml`, or moving to another repo, restarts it at 1. In that case, raise the base in the same commit so that `base + 1` is higher than every published `versionCode`. Check that the `family-<run>` release tags do not collide with old ones.
6. A build without `-PbuildNumber` is `1.0.0` with code `2499`. It is for local testing and cannot be installed over a published build. To test an upgrade on a TV, pass the latest published run number. A higher number makes the TV ignore the CI release with the same number.
7. Do not put the upstream version in `versionName`. Record it in the HANDOFF.md checkpoint as `Based on SmartTube <version> (<upstream SHA>)`.

To confirm the live version, read `versionCode` in the published `latest.json`.

### Merging upstream SmartTube

Merge only when the user asks. Upstream is `https://github.com/yuliskov/SmartTube.git`, branch `master`.

1. Start from a clean tree on a new branch, then run `git fetch https://github.com/yuliskov/SmartTube.git master` and `git merge FETCH_HEAD`. Never use **Discard commits** on GitHub or reset to upstream, because that deletes the Family changes.
2. Upstream changes `versionCode` and `versionName` in most releases, so expect a conflict there. Keep the Family `buildNumber`, `versionCode` and `versionName` lines. Check them even if Git reports no conflict.
3. Also keep the Family package names, update URLs, signing setup, CI workflow and the Conscrypt test exclusion.
4. Run `git submodule update --init --recursive`, then the full checks in section 6.
5. If upstream's `versionCode` has passed ours, do nothing. The package names differ, so the two apps never compare versions.
6. Update the `Based on SmartTube` line in HANDOFF.md. Merge into `master` and push only with the user's approval, because that publishes a release.

## 8. Handoff

Before committing, check `git diff --stat`, `git diff --cached --name-status` and `git -c core.whitespace=cr-at-eol diff --cached --check`. Do not stage generated files, personal test data or out-of-scope submodule pointer changes. After pushing, follow that commit's workflow until it finishes, read the log of any failed step and check the artifact list. Report the SHA, run link, where to get the APK, test results and anything not verified on a real TV.

### Notes for the next agent

Update the matching section of HANDOFF.md. Remove disproved theories and replace old state with verified results. Before stating a result, check the exact commit, flavor, build type and device.

- **Checkpoint** — date, branch, app code commit, version name, version code, upstream version and SHA it is based on.
- **Done** — changed behavior, related files, decisions to keep and why.
- **Evidence** — commands run, test counts, error codes if any, run URL, event type, artifact names and public signature if relevant.
- **Open** — observed symptom, how to reproduce it, steps tried, what is unknown. Distinguish local, Actions and TV failures.
- **Next** — one concrete action that can be done now and how to tell it is finished. State when it needs a real TV, administrator access or a request to publish.
- **Handoff scope** — uncommitted changes, files that exist only on this machine and data that must not enter the repo. Do not copy secrets into the notes.
