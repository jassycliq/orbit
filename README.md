# Orbit

A personal Reddit client for Android, inspired by the behavior of Apollo for Reddit and built with Kotlin
Multiplatform + Compose Multiplatform (Material 3 Expressive). Desktop (JVM) runs the same UI for fast
iteration with Compose Hot Reload.

Not affiliated with Reddit or Apollo. Bring your own API keys: Reddit no longer issues new ones, so Orbit
signs in with a client ID you supply in **Settings › API keys** (any redirect URI works on Android, since the
consent page runs in an in-app WebView that intercepts it). Without a key Orbit can't reach Reddit at all:
Reddit blocked its keyless `.json` endpoints in May 2026 and ended RSS in November, so screens show a
"needs an API key" state (`MissingApiKeyState`, shared by any data source that throws `ApiKeyMissingException`)
that opens Settings › API keys.

Lemmy and PieFed need no key: pick **Lemmy** or **PieFed** under **Settings › API keys**, enter your instance
(like `lemmy.world` or `piefed.social`), and sign in from the Profile tab with your username and password. Each
source, and each instance, keeps its own accounts.

## Stack

- Kotlin 2.5, Compose Multiplatform 1.13, Material 3 Expressive + adaptive layouts (list-detail on tablets
  and unfolded foldables, navigation rail on wide windows)
- [Circuit](https://slackhq.github.io/circuit/) (Presenter/State/UI/Event), screens self-register via
  [Metro](https://zacsweers.github.io/metro/)'s Circuit codegen
- Ktor + kotlinx.serialization, DataStore, Coil 3

## Modules

| Module | What it holds |
| --- | --- |
| `build-logic` | Convention plugins: `orbit.kmp.library`, `orbit.compose`, `orbit.metro`, `orbit.feature`, `orbit.screen`, `orbit.app-root`, `orbit.design-tokens` (token lint + codegen), `orbit.compile-checks` (adds the compile-checks compiler plugin) |
| `build-logic/compile-checks` | Kotlin compiler plugin (FIR checkers) that fails the compile on rule breaks: `checks-core` (plugin, on every module) + rule-set modules (`checks-compose`, `checks-strings`, `checks-designsystem` added by `orbit.compose`; `checks-coroutines` and `checks-permissions` by `orbit.kmp.library`) |
| `:core:model` | Pure domain types + logic (posts, comment tree flattening, formatting). Unit tested. |
| `design/` | `DESIGN.md` (design spec), `orbit.tokens.json` (W3C DTCG tokens, the source of truth), `AUDIT.md` |
| `:core:designsystem` | M3 Expressive theme generated from the design tokens, swipe actions, vote controls, state views, peek-able media, window-size local |
| `:core:navigation` | `@CommonParcelize`, predictive-back bridge, `DeepLinkResolver` |
| `:core:keyboard` | Hardware-keyboard shortcuts: `KeyCommand`s and their keys, the `KeyCommandDispatcher` that hands them to the screen on show (deepest first), the root `KeyboardShortcutsHost` and keyboard back |
| `:core:coroutines` | Coroutine plumbing from DI: `OrbitDispatchers`, the `@AppCoroutineScope` app scope, `PresenterScopes` (presenter scopes whose failures go to the screen's `onError` instead of crashing) and the shared `CoroutineErrors` handler |
| `:core:permissions` | The permissions framework's API: `Permission` (each entry names its `<uses-permission>` with `@AndroidManifest`), `PermissionStatus` (Granted, Denied(canAsk), Unavailable(NotSetUp/Unsupported/NotDeclared)) and the injected `Permissions` (status, observe, suspend `request`, and the rationale/open-settings `prompt` that `PermissionPrompts` in `:feature:app` shows). Used by app lock, media saving and the updater |
| `:core:media` | Inline video/GIF player (Media3 ExoPlayer on Android, poster fallback on desktop) and playback memory |
| `:core:coil-media3` | Standalone Coil + Media3 library, nothing Orbit-specific: video stills as a Coil model (`VideoStill`) and `AsyncMedia`, which draws a still and its video in one place on one surface that moves between views (`PlayerStage`). `:core:media` plays every Android video on it |
| `:core:mediacache` | The one media cache budget from DI: Settings › Media cache size (default 1 GB) split a quarter to the image loader's disk cache (`ImageDiskCache`, owned here) and three quarters to the video cache (`VideoCache` in `:core:media`); every store registers as a `MediaStore` so `MediaCache` measures and clears them all |
| `:data:platform` | DataStore + Ktor engine per platform, app-wide singletons contributed to `AppScope` (`InfraBindings`), `SecretCipher` (tokens and API keys are AES-GCM encrypted at rest; Android Keystore key on Android) |
| `:data:source:api` | The source-neutral content API features use: `ContentRepository`, `InboxRepository`, `SubmitRepository`, plus `SourceCapabilities` (what the source can do) and `SourceStatus` (which source, and what it still needs set up). Items are addressed by `ContentRef`, never by a source's own ids. |
| `:data:source:impl` | Hands features the repositories (content, inbox, composer lookups, sign-in) of the source picked in **Settings › API keys**. Sources contribute theirs into `Map<SourceKind, …>` with `@SourceKey`, so a new source never touches features or the app root. Also the per-account cache of what they load (`ContentCache`), in memory and on disk. |
| `:data:reddit:impl` | Reddit's implementation of `:data:source:api` (fullnames, sort paths and JSON mapping stay in here). |
| `:data:lemmy:impl` | Lemmy's and PieFed's implementation (Lemmy's `/api/v3`, served by Lemmy 0.19 and 1.0; PieFed's Lemmy-style `/api/alpha`, picked per session by `LemmyDialect`): browsing, voting, saving, commenting, posting, inbox and messages, with username/password sign-in and accounts kept per instance. |
| `:data:{settings,auth}:{api,impl}` | Repositories. Features only see `api`. |
| `:data:{settings,source}:testing` | In-memory versions of the settings repositories and `ContentRepository` for other modules' tests, contributed to `AppScope` so a test graph (`FeedTestGraph`) picks them up. Test source sets only; never part of the app. |
| `:data:diagnostics:{api,impl}` | Crash reports: an uncaught-exception handler writes the stack trace to a file, and the next launch offers it through the share sheet (`CrashReportPrompt` in `:feature:app`). |
| `:data:update:{api,impl}` | Self-updates: reads the `latest.json` manifest each GitHub Release carries and installs the newer APK through a `PackageInstaller` session (SHA-256 checked first). Release builds on Android only; the prompt is `UpdatePrompt` in `:feature:app`. |
| `:data:permissions:impl` | `Permissions` on Android: the only code that calls the platform's permission APIs (checkSelfPermission, the request contract on the resumed activity, BiometricManager, canRequestPackageInstalls), never throws (a missing declaration reads as `NotDeclared`). Desktop grants saving and reports the rest unsupported |
| `:data:applock:{api,impl}` | Settings › App lock (Apollo's Passcode): the system BiometricPrompt with the screen lock as fallback, so Orbit stores no passcode; locks at launch and after the Require unlock delay, and keeps the Recents preview blank while on. The lock screen is `AppLockGate` in `:feature:app`. Android 10+ only. |
| `:data:imgur:{api,impl}` | Image uploads for posts and comments, with the user's own Imgur client id |
| `:feature:<name>` + `:feature:<name>:screen` | One feature each; other features navigate via the `:screen` module only |
| `:feature:app` | Root UI: `OrbitApp` (theme, window info, app-wide locals), the Circuit nav host, the `Circuit` built from every feature's factories |
| `:shared` | Composition root: only the Metro `AppGraph`. `orbit.app-root` depends on every `:feature:*`/`:data:*` module that isn't `:api`/`:screen`/`:testing`, so new modules join the graph without editing it. The only module allowed to depend on feature and data implementations (`ModuleGraph` in build-logic fails the build otherwise) |
| `:androidApp`, `:desktopApp` | Entry points |
| `:baselineprofile` | Records `:androidApp`'s baseline and startup profiles on a device (see "Release build"); depends on nothing but the APK it drives |
| `:core:screenshots` | Shared helpers for screenshot tests (runner setup, `snapshot()`, sample data in `Fixtures.kt`); used from test sources only |
| `.maestro/` | Maestro end-to-end flows run against the debug APK |

## Reddit links

Orbit opens reddit.com, redd.it and v.redd.it links, plus media links (Imgur, RedGIFs, Streamable, Giphy),
from other apps in a task of its own (`DeepLinkActivity`), with the linked post, subreddit, profile or media
viewer as the root screen: back on it returns to the app you came from, and launching Orbit from the home
screen still opens your normal session. Android only sends these links to apps the sites verify, which they
won't for Orbit, so turn them on once under **Settings › Open Reddit links in Orbit** (Android's "Open by
default" page: Add link, select all).

## Build

```bash
./gradlew jvmTest                       # unit tests
./gradlew :androidApp:assembleDebug     # Android APK
./gradlew :desktopApp:run               # desktop
./gradlew :desktopApp:hotRun            # desktop with Compose Hot Reload
```

CI builds the debug APK on every push; grab it from the workflow run's artifacts.

## Install and updates

Every green push to main is published as a signed release build (the `release-apk` and `publish*` jobs of
`.github/workflows/ci.yml`). The APK builds beside the tests. When the merged PR's own CI run already passed on exactly
the same files, it's published as soon as it's built; otherwise once every test on main has passed:

- APK: https://github.com/jassycliq/orbit/releases/latest/download/orbit.apk
- Manifest: https://github.com/jassycliq/orbit/releases/latest/download/latest.json

Orbit checks the manifest on launch and offers newer builds in an Update dialog, which downloads the APK and
hands it to Android's installer. The release job signs with the `ORBIT_KEYSTORE_BASE64` and
`ORBIT_KEYSTORE_PASSWORD` repository secrets (a PKCS12 keystore, alias `orbit`, one password for store and key);
versionCode is the CI workflow's run number. Debug builds, local builds and desktop never offer updates.

Build speed: the Gradle build cache, configuration cache (stored and loaded in parallel), parallel project
execution and Kotlin incremental compilation (common sources included) are all on in `gradle.properties`.
A module whose sources and dependencies didn't change gets its compile and `jvmTest` results from the cache, so
only the tests of changed modules (and modules that depend on them) run, locally and in CI. CI runs the JVM and
Android work as parallel jobs (`jvm`, `apk`, `screenshots` on two runners, then `smoke` and `e2e` on the APK, `e2e` on two), each
with a single Gradle call; the `build` job is the required check and passes when all of them but `e2e` do. PR branches
save their own Gradle cache, and the test jobs also share results between PRs and main through a build cache on
Cloudflare (`tools/build-cache/worker.js`, a Worker with an R2 bucket bound as `CACHE` and a `CACHE_PASSWORD` secret;
its `/cache/` address and password are the `ORBIT_BUILD_CACHE_URL` and `ORBIT_BUILD_CACHE_PASSWORD` repository
secrets). Release builds never read it. With only `ORBIT_BUILD_CACHE_URL` set, a build reads the cache but stores
nothing: Claude's cloud environment does that, with the sign-in saved there as a network secret. `orbit.screenshots` decides which modules' screenshots run on which runner
(`verifyScreenshotsShard1`/`2`); new modules join the second. CI doesn't reuse the configuration cache between runs
(`setup-gradle` v6 dropped that).

## Release build

`./gradlew :androidApp:assembleRelease` builds the optimized APK:

- **R8 full mode** (AGP 9's default) with resource shrinking. Keep rules are in `androidApp/proguard-rules.pro`;
  Metro and Circuit generate plain code (no reflection), and kotlinx.serialization, Ktor, Coil and Media3 ship
  their own rules. Check a release build with the Maestro flows (below) after adding a library.
- **Baseline profile** (`androidApp/src/main/generated/baselineProfiles/baseline-prof.txt`): the code on Orbit's
  main paths, compiled ahead of time at install (`profileinstaller` does that for APKs installed outside Play).
  Compose and the other libraries add their own profiles on top.
- **Startup profile** (`startup-prof.txt` next to it): with it R8 applies dex layout optimization, putting the
  classes startup touches first in `classes.dex`.

The profile files are committed, so builds and CI never need a device. To record them again after big UI or
startup changes, run the **Baseline profiles** workflow from the Actions tab: it boots a Gradle managed emulator
on GitHub's runner (KVM), runs the journeys in `:baselineprofile` (`BaselineProfileGenerator`) and opens a PR
with the new files. Locally: `./gradlew :androidApp:generateBaselineProfile` (needs KVM), or add
`-Porbit.profiles.connected` to record on a phone plugged into adb. apksim can't run instrumentation, so it can't
record profiles.
- **Scroll benchmark**: `FeedScrollBenchmark` in `:baselineprofile` times the frames of a slow and a fast scroll through
  a feed with videos on the minified build. Posts, pictures and videos come from a small Lemmy server on the device
  itself (`LocalLemmy`). Run the **Scroll benchmark** workflow and download its report and traces; the emulator has no
  GPU, so compare runs with each other, not with a phone. `:core:media` marks its main-thread work as `orbit:*` sections.

## Tests

```bash
./gradlew verifyRoborazziAndroidHostTest           # screenshot tests in every module: fail if a screen changed
./gradlew :feature:feed:verifyRoborazziAndroidHostTest   # just one module's screenshots
./gradlew :feature:feed:recordRoborazziAndroidHostTest   # accept a UI change: rewrite that module's goldens, then commit them
maestro test .maestro                              # e2e flows on an emulator/phone with the debug APK installed
maestro-runner --start-droidsim --disable-animations --app-file androidApp/build/outputs/apk/debug/androidApp-debug.apk \
  test .maestro --exclude-tags network             # what CI runs: same flows in apksim, no emulator (see below)
ANDROID_CLI_APKSIM=1 android apksim -- androidApp/build/outputs/apk/debug/androidApp-debug.apk --headless --fresh --timeout 20
                                                   # launch smoke test in apksim (no emulator); exit 124 = no crash
```

Screenshot tests live in the module they cover: apply `orbit.screenshots`, put `<Thing>Screenshots` classes
(extending `ScreenshotTest`) in `src/androidHostTest/kotlin` and their goldens land in
`src/androidHostTest/screenshots`. They build a screen's `<Name>Ui` from a hand-made State (sample data in
`:core:screenshots`' `Fixtures.kt`) and render it with Robolectric, so a change to one feature only re-runs that
feature's screenshots. Add one per new screen or notable state. On a failed run, CI uploads `screenshot-diffs-<runner>` with the `_compare.png` side-by-sides.
CI's `e2e` job runs the Maestro flows in apksim (droidsim, the in-process simulator in Google's `android` CLI, run
with `ANDROID_CLI_APKSIM=1`): about 10 seconds, no emulator or KVM. Stock Maestro can't drive apksim yet, so it
uses the unofficial [maestro-runner-droidsim](https://github.com/tajchert/maestro-runner-droidsim), built from the
commit pinned in `ci.yml` (`go build`, Go 1.26). Flows tagged `network` (reddit.com) are skipped there. Results
land in `maestro-results`. Flows run with the device's animations off (`.maestro/config.yaml`, plus
`--disable-animations` for maestro-runner): the runner taps where it last saw an element, so a tap while a sheet or
page was still sliding used to hit the wrong row. Flings still run, so flows scroll with the shared
`common/scroll_to.yaml` subflow (scroll, then wait for the list to stop) rather than a bare `scrollUntilVisible`.
Don't add `waitForAnimationToEnd` to single flows; if a step still races, fix it in the shared setup or in the app.
