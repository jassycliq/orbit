# Orbit

A personal Reddit client for Android, inspired by the behavior of Apollo for Reddit and built with Kotlin
Multiplatform + Compose Multiplatform (Material 3 Expressive). Desktop (JVM) runs the same UI for fast
iteration with Compose Hot Reload.

Not affiliated with Reddit or Apollo. Bring your own API keys: Reddit no longer issues new ones, so Orbit
signs in with a client ID you supply in **Settings › API keys** (any redirect URI works on Android, since the
consent page runs in an in-app WebView that intercepts it). Without a key, Orbit browses read-only.

## Stack

- Kotlin 2.5, Compose Multiplatform 1.13, Material 3 Expressive + adaptive layouts (list-detail on tablets
  and unfolded foldables, navigation rail on wide windows)
- [Circuit](https://slackhq.github.io/circuit/) (Presenter/State/UI/Event), screens self-register via
  [Metro](https://zacsweers.github.io/metro/)'s Circuit codegen
- Ktor + kotlinx.serialization, DataStore, Coil 3

## Modules

| Module | What it holds |
| --- | --- |
| `build-logic` | Convention plugins: `orbit.kmp.library`, `orbit.compose`, `orbit.metro`, `orbit.feature`, `orbit.screen`, `orbit.design-tokens` (token lint + codegen) |
| `:core:model` | Pure domain types + logic (posts, comment tree flattening, formatting). Unit tested. |
| `design/` | `DESIGN.md` (design spec), `orbit.tokens.json` (W3C DTCG tokens, the source of truth), `AUDIT.md` |
| `:core:designsystem` | M3 Expressive theme generated from the design tokens, swipe actions, vote controls, state views, peek-able media, window-size local |
| `:core:navigation` | `@CommonParcelize`, predictive-back bridge |
| `:core:media` | Inline video/GIF player (Media3 ExoPlayer on Android, poster fallback on desktop) and playback memory |
| `:data:platform` | DataStore + Ktor engine per platform, `SecretCipher` (tokens and API keys are AES-GCM encrypted at rest; Android Keystore key on Android) |
| `:data:{settings,auth,reddit}:{api,impl}` | Repositories. Features only see `api`. |
| `:data:imgur:{api,impl}` | Image uploads for posts and comments, with the user's own Imgur client id |
| `:feature:<name>` + `:feature:<name>:screen` | One feature each; other features navigate via the `:screen` module only |
| `:shared` | Composition root (Metro `AppGraph`), `OrbitApp`, nav host |
| `:androidApp`, `:desktopApp` | Entry points |

## Build

```bash
./gradlew jvmTest                       # unit tests
./gradlew :androidApp:assembleDebug     # Android APK
./gradlew :desktopApp:run               # desktop
./gradlew :desktopApp:hotRun            # desktop with Compose Hot Reload
```

CI builds the debug APK on every push; grab it from the workflow run's artifacts.
