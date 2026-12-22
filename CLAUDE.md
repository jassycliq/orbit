# Orbit — guide for AI sessions

Apollo-inspired Reddit client. Android is the primary target; desktop (JVM) exists for Compose Hot Reload
and fast tests. Read README.md for the module map.

## Conventions
- Each screen = `:feature:<name>:screen` (the `@CommonParcelize` Circuit `Screen`) + `:feature:<name>` with
  one class per file: `<Name>State`, `<Name>Event`, `<Name>Presenter` (`@CircuitInject(Screen, AppScope) @Inject`
  class that takes `Navigator`/its `Screen` as plain constructor params, which Metro's Circuit codegen fills from
  `Presenter.Factory.create()`; no `@Assisted`/`@AssistedFactory`), `<Name>Ui` (`@CircuitInject` composable), and
  `<Name>Components` for helper composables. No central screen factory: Metro aggregates them.
- Data sources: features talk to `:data:source:api` (`ContentRepository` etc.) and never to Reddit directly, so
  Reddit, Lemmy or another backend can sit behind it. Address items with `ContentRef`, keep API names (fullnames,
  sort paths) inside the source's impl, and gate features on `SourceCapabilities` rather than assuming Reddit.
- Features depend on `:data:*:api` and other features' `:screen` modules only, never on impls;
  `:screen` modules depend on `:core:*` only. Only `:shared` (the app root) may depend on feature or data impls,
  so no catch-all modules (tests go in the module they cover). `ModuleGraph` in build-logic, applied to every
  project, fails the build on a forbidden edge.
- Accounts: every service holds several. `SourceSessionScope` is one server (its accounts' list and tokens, signing in);
  `ActiveUserScope`, a Metro graph extension nested in it, is the account in use there, or browsing it signed out.
  Anything that belongs to a person (content, inbox, history, favorites) is bound in `ActiveUserScope` and sends that
  account's own token, never "the active one's". Switching closes the old account's graph. `PerAccountPresenter`
  (`:feature:app`) restarts every presenter on a switch and the tab stacks close pushed screens, so presenters don't
  handle it themselves; a screen that shows nothing of the account implements `AccountFreeScreen` (`:core:navigation`).
- Content cache: whatever `ContentRepository`/`InboxRepository` load is kept per account (`AccountContentCache` in
  `:data:source:impl`, in memory and in the app's cache folder; `Caching*Repository` wraps every source, so sources know
  nothing of it). Reads always go to the source; a screen shows `ContentCache` (`peek`/`latestThread`/`post` on its first
  frame, `get` for the disk) until the answer comes, and never moves what's being read: new comments wait behind a pill
  (`CommentTree.refresh`). A new listing gets a `CacheKey` (its `id` names a file, so keep it stable), a new write a
  `ContentEdit`. A changed `@Serializable` model shape bumps the folder version in `ContentDisk`.
- Test stand-ins: one in-memory version per data API interface, in `:data:<name>:testing` (`InMemorySettingsRepository`,
  `InMemoryContentRepository`), not a private fake per test; for an odd case (a slow write) delegate to it and override. Only the test source sets of features and data impls may
  depend on one (`ModuleGraph`), and `orbit.app-root` skips them. Presenter tests get their presenter from a small
  `@DependencyGraph(AppScope::class)` in the module's `commonTest` (`FeedTestGraph`), which picks up the module's own
  contributions plus the stand-ins; it leaves out `CoroutinesBindings` and takes the test's `OrbitDispatchers`.
  Anything a platform module already contributes is overridden with `@ContributesBinding(..., priority = 1)`.
- Compile speed: new code goes in a module of the right layer (or a new one). `:shared` is the only module
  that sees everything and holds only `AppGraph`: bind things where they live (`@ContributesBinding`,
  `@ContributesTo` binding containers, `@CircuitInject`), never in the graph. `orbit.app-root` adds every
  `:feature:*`/`:data:*` module except `:api`/`:screen`/`:testing` ones, and Metro's hidden-dependency check runs with
  each compile. App-level UI (theme, nav host) lives in `:feature:app`.
  Android resource processing runs only in modules that have `res/` or `composeResources/`, so add those
  folders only where a module really ships resources.
- No hard-coded user-facing text: it goes in the module's `src/commonMain/composeResources/values/strings.xml`
  (`stringResource` in UI, `getString` in presenter coroutines). Labels shared across features (actions, sorts,
  profile sections) live in `:core:designsystem` (`DsRes`, `ModelLabels.kt`); model enums carry no display text,
  so map them to resources in the module that shows them. The `ui-strings` compile check fails on new
  literals; a line that really isn't UI text (icon vector name, HTTP header) takes `// not-ui-text: <why>`.
- Coroutines come from DI (`:core:coroutines`): presenters inject `PresenterScopes` and use
  `scopes.rememberScope { message = it.userMessage() }`, then `scope.launch {}` / `scope.LaunchedEffect(keys) {}`;
  a failure goes to that handler (or a call's own `onError`, e.g. to roll back an optimistic edit), never a
  try/catch. App-lifetime work takes `@AppCoroutineScope CoroutineScope`; classes `@SingleIn(SourceSessionScope)` take
  `@SessionCoroutineScope` instead (the session graph cancels it on close, when the user switches source), and
  `@SingleIn(ActiveUserScope)` ones `@ActiveUserCoroutineScope`; dispatchers come from `OrbitDispatchers`
  (`LocalOrbitDispatchers` in non-DI composables), and an expected failure uses `runSuspendCatching`.
  The `coroutine-scopes` compile check fails on self-made scopes, raw `Dispatchers`, `rememberCoroutineScope`
  in a presenter and `catch (CancellationException)` (escape: `// coroutines-ok: <why>`); UI code may keep
  `rememberCoroutineScope` for animations.
- Presenter state survives the back stack: a screen leaves composition while something covers it (the composer
  opens over the whole tab shell; tab switches swap stacks out), so presenters keep state in
  `rememberRetained`/`rememberSaveable` and collect flows with `collectAsRetainedState` (a `StateFlow`'s
  `collectAsState()` is fine). Loads and once-per-screen work use `scope.LaunchedRetainedEffect(keys)`, which skips
  keys it already finished (put a reload counter in the keys to refresh); live polls stay `LaunchedEffect`. An
  in-flight flag whose job dies with the screen (`appending`, `sending`) stays `remember` with
  `// presenter-state-ok: in flight, cancelled with the screen`. The `presenter-state` compile check
  (`checks-presenters`, `orbit.feature`) fails on `remember { mutableStateOf/...StateOf/mutableStateListOf }`,
  `collectAsState(initial)` and `produceState` in `*Presenter.kt`. Composable helpers a presenter calls live in a
  `*Presenter.kt` file too, so the check covers them.
- Permissions: check and request them through the injected `Permissions` (`:core:permissions`; Android impl in
  `:data:permissions:impl`), never the platform APIs (`checkSelfPermission`, `RequestPermission`,
  `BiometricManager.canAuthenticate`, `canRequestPackageInstalls`, ...). `request` suspends, shows Orbit's
  rationale/open-settings prompt (`PermissionPrompts` in `:feature:app`) when needed and never throws. The module that
  passes a `Permission` declares its `<uses-permission>` in its own `src/androidMain/AndroidManifest.xml`, not the
  app shell. The `permissions` rule set (`checks-permissions`, every library module) fails the compile on an
  undeclared `Permission` (`permission-manifest`) or a platform permission call (`permission-apis`; escape
  `// permissions-ok: <why>`). New permission: a `Permission` entry with `@AndroidManifest`, its status/request in
  `AndroidPermissions`/`DesktopPermissions`, `manifestName`, and its texts in `PermissionPrompts`.
- Metro: contributed classes need no `@Inject` (`contributesAsInject`). Profiling builds pass `-Porbit.metroTracing=true`
  to trace every binding the graph creates (Metro runtime tracing; the AppGraph takes an AndroidX `Tracer`).
- `:core:model` stays pure (no Compose/DI) and gets unit tests for logic.
- Lambda style: trailing-lambda syntax is for multi-line UI blocks; a one-line lambda for a `@Composable` slot goes
  in as a named argument (`OrbitButton(onClick = save, content = { Text(label) })`). Non-UI lambdas (`launch`,
  `map`, `remember`, `LaunchedEffect`, click handlers) are unaffected. The `one-line-slot-lambda` compile check
  enforces it.
- Compile checks: repo rules that need types belong in `build-logic/compile-checks`, a Kotlin compiler plugin
  (FIR checkers) so a break fails `compileKotlin*` in the IDE and CI. `checks-core` (the plugin, no rules) is on
  every module via `orbit.kmp.library`; each rule set is its own module that a convention adds with
  `orbitChecks { ruleSet("<name>") }`: `checks-coroutines` (`orbit.kmp.library`, all but `:core:coroutines`), `checks-permissions` (`orbit.kmp.library`), `checks-presenters` (`orbit.feature`),
  `checks-compose`, `checks-strings` and `checks-designsystem` (`orbit.compose`; the app shells add `compose`).
  Rules about shipped code set `checksTests = false` and skip test compilations. A line-comment escape
  (`// not-ui-text`) uses `hasMarker` from `checks-core`. New rule: a `CompileCheck`
  in the rule set that fits (or a new `checks-<name>` module with a `CompileCheckSet` in META-INF/services), with a
  test there using `CheckHarness` (checks-core test fixtures; add the module to the root `jvmTest` list). Opt a module out with `orbitChecks { disable("<rule>") }`, one
  site with `@Suppress("<DIAGNOSTIC>")`. Its Kotlin version is the app's; rerun its tests on a Kotlin bump.
- Material 3 Expressive everywhere (`MaterialExpressiveTheme`, flexible app bars, LoadingIndicator, button
  groups). Expressive/experimental opt-ins are set project-wide in `orbit.compose`.
- Design system: `design/DESIGN.md` is the spec and `design/orbit.tokens.json` (W3C DTCG) the source of
  truth; the build lints it (references, orphans, WCAG contrast, OKLCH/hex consistency) and generates
  `OrbitTokens`. Change a value in the JSON, then run `./gradlew :core:designsystem:updateDesignMd`. In UI
  code use `MaterialTheme.colorScheme`, `OrbitColors` (votes, swipe actions, rails, read titles) and `Dimens`;
  no color literals, 48dp minimum touch targets, menus as bottom sheets, and loading/empty/error states
  (`LoadingState`, `EmptyState`, `ErrorState`). Animations take their specs from `OrbitMotion` (the expressive motion
  scheme), never `tween(...)`; lazy list rows use `animateListItem()`, whole-state swaps `OrbitCrossfade`, small pop-ins `OrbitPopVisibility` and edge friction `rubberBand` (`OrbitTransitions.kt`, `MotionMath.kt`). `design/AUDIT.md` lists the UI fixes still open; `design/MOTION_AUDIT.md` the animation ones.
- Taps: buttons are the designsystem `OrbitButton`/`OrbitFilledTonalButton`/`OrbitOutlinedButton`/`OrbitTextButton`/
  `OrbitIconButton`/`OrbitFilledTonalIconButton`/`OrbitGlassIconButton` (over media)/`OrbitExtendedFab`, which throttleFirst the click (`ThrottleFirst` in
  `:core:model`) and take `loading = true` while the action they started waits on the network (send, submit, sign in).
  Other taps use `Modifier.throttledClickable`/`throttledCombinedClickable` or `rememberThrottleFirst`.
  A `pointerInput` never takes a callback as a key (a redraw would restart the gesture and lose the tap); read it through
  `rememberUpdatedState`. The `pointer-input-lambda-key` compile check (`checks-compose`) enforces it.
  The `design-system-imports` compile check fails on raw imports listed in `DesignSystemWrappers.BANNED`
  (`checks-designsystem`); a wrapper's own import of the raw API takes `// ds-wrapper`.
- Components: screens are built from the designsystem `Orbit*` wrappers, not raw Material: `OrbitScaffold`
  (snackbar + top-bar scroll wired in; its content takes `Modifier.scaffoldPadding(padding)`, never `Modifier.padding`, so media still
  flying home moves with the page as the bar collapses), `OrbitTopBar` (+ `rememberOrbitTopBarScroll`), `OrbitTextField`, `OrbitCard`,
  `OrbitListItem`, `OrbitFilterChip`/`OrbitSuggestionChip`/`OrbitInputChip`/`OrbitTagChip`, `OrbitAlertDialog`,
  `OrbitBottomSheet` (menus: `ActionSheet`), `OrbitTabRow`, `OrbitChoiceGroup`, `OrbitLoadingIndicator`/`OrbitLoadingRow`,
  `OrbitProgressBar`, `OrbitPullToRefresh` (off inside an `OrbitBottomSheet`, where a pull down drags the sheet), `OrbitSwitch`, `OrbitScrubBar` (seek bar for media), `OrbitDivider`, `OrbitBadgedBox`. Raw on
  purpose: `MaterialTheme`, `Text`, `Icon`, `Surface`, snackbar state types and the adaptive navigation scaffold.
  Need something new? Add a wrapper to designsystem, ban the raw API in `DesignSystemWrappers.BANNED`, and mark the wrapper's own import
  `// ds-wrapper`. One-line lambdas go in named parameters (`content = { Text(x) }`); trailing lambdas are for blocks.
- Rows lay out from the width they get, never the window: the same row sits on a phone, in a list pane and at a 200% font
  size. A row's details ("r/x · name · 5h") are an `OrbitMetaLine` (designsystem), one `item` each, never a `Row` of texts or a
  joined string: whole items wrap, a `flexible` name is cut first, and it draws the dots. Buttons beside them go in an
  `OrbitAdaptiveRow`, which moves them below when there's no room. A new row type gets a `widthsSnapshot`
  (`:core:screenshots`) with `Fixtures.longNamePosts`.
- Shared elements (designsystem `SharedElements.kt`; keys in `:core:navigation`): what flies is decided there by the window,
  never per screen. Single pane (phones, foldables under 840dp): a pushed screen only slides, nothing flies with it.
  Two panes (`OrbitListDetail`): the picked row grows into the detail pane as one card (`SharedRow(card = ...)`
  on the row, `Modifier.orbitSharedPage` on the page) and its parts (`SharedRowElement`, `PostPartKey`) rearrange on it,
  fading as they scale, while the row keeps its own copy; the post being left shrinks to its row and fades. A back gesture shrinks
  the detail under the finger, and it flies home from that size and place (`DetailPreview`), however quick the swipe. A new part of a row that
  its page shows too gets a `PostPart`. Keys of an item a list opens are `OpenedItemKey`s: they never fly along with a pushed page, which slides whole
  over a pane that may show the same item. Media flies into overlays in every window. Dragging it out of one is the start of its
  flight home: `rememberFlightDrag`/`OrbitFlyingMedia` shrink it toward its thumbnail under the finger. A page only has something to land on if it
  shows its content on the first frame, which it takes from `ContentCache` (a post any list has loaded is there: `ContentCache.post`).
- Media in text: `MarkdownText(linkedMedia = ...)` shows what a comment or self text links to where it's linked (`withLinkedMedia`
  in `:core:model` finds it, `LinkedMediaTile` in `:core:media` draws it, under the post's own blur and autoplay settings).
  A tile takes the same room before and after its picture loads, so lists never jump; `InlineTurns` lets one video on the page
  play at a time. It opens with `Media.toLinkedViewerScreen(from)` and flies from its own `LinkedMediaKey(ownerId, index)`,
  never a key made of the url. Tests that need pictures use the `PlainPictures` rule (`:core:screenshots`).
- Overlays: a screen that opens over the one it came from instead of replacing it (the media viewer) implements
  `OverlayScreen` (`:core:navigation`). `OverlayNavDecoration` (`:feature:app`) keeps the screen underneath composed
  (its record isn't current, so `isScreenShowing` is false and inline video pauses), and shared elements fly between
  them through `OverlayCoverScope`/`OverlayUnderlay` (designsystem `SharedElements.kt`); back seeks that flight.
  While an overlay is on the stack it owns back and the keyboard: the screen underneath runs inside
  `BackHandlersEnabled(false)` (`:core:navigation`) and `KeyCommandsEnabled(false)` (`:core:keyboard`). Once it's popped,
  its flight home only draws: touches pass through it to the screen underneath, and nothing a touch hits may leave
  composition with it (Compose cancels everything after it in the hit path, so the gesture underneath dies too). Screens keep
  taking input mid-transition; something that shouldn't start then (a sheet over a viewer flying home) checks
  `isScreenSettled` (designsystem). An overlay's controls don't wait for that: they show from the first frame, above the
  flying media (`Modifier.drawAboveFlights`), and go when its flight `isLeaving`.
  An overlay's media has one `MediaFlight` (designsystem), from its first frame until it's gone: `currentMediaFlight()` gives its
  `phase` (Opening, Open, Held under a finger, Landing, Landed). Anything that depends on whether the media still flies (which
  picture shows, the video, bar icons, rotation) reads that, and `OnFlightLanded` says when it's home by its own place, whatever else
  is flying. A flight always has an ending (`FlightEnding`): when its home goes (row gone, pane closed, page left) or other media opens, the media
  shrinks and fades where it is, drawn by the shared element host from that very frame, and with no home at closing time it does so in the overlay.
  It carries what the viewer shows (`MediaFlight.carry`: zoom, a half-swiped page), drawn on top of the flight and fading out on the way home, so
  nothing snaps back first; don't size or place the flying media for it. An album's pictures are `PostMediaKey(id, image = n)`: each flies to and from its own
  tile, and one without a tile lands on the album's cover (`rememberFlightKey`), fading into it. A place that shows single pictures of an album gives each that key.
  A place that's leaving never counts as a home. Everything that closes the overlay goes through `MediaFlight.close`, so two ways out at once never close the screen
  underneath too. The `raw-flight-state` compile check (`checks-compose`) fails on reading Compose's own answers
  (`isTransitionActive`, a `Transition<EnterExitState>`'s states) outside designsystem. `MediaFlightScreenshots` (`:shared`)
  takes the real viewer through every phase; a new way to close it or a new phase-dependent thing gets a case there.
  Nav decorations a finger can drive (`OverlayNavDecoration`, `TabSlideNavDecoration`) run on
  `rememberInterruptibleTransition` (designsystem), not a raw `SeekableTransitionState`: a dismiss or back swipe turns
  a screen around while it's still on its way in. Awaiting `seekTo` in a gesture waits for the running animation to end.
- Video (`:core:media`): every view of a stream borrows the one player from `SharedVideoPlayers`
  (`rememberSharedVideoPlayer`, `InlineVideo`), never its own. The playing video itself flies between a row and the
  viewer: any poster that can fly takes `Modifier.videoInFlight(media)` (null while blurred). In a detail pane `InlineVideo`
  does the same by itself while its post flies in or out, so whatever else plays over a poster goes inside the shared element. A row
  whose post is open in the pane takes no part in any of that (`rowItemPlace`): the pane's copy flies, the row keeps its picture. Rows call
  `PreloadVideo(media)` when autoplay is allowed, and whatever opens the viewer takes `Modifier.warmVideoOnPress(media)`,
  so the player is ready by the tap. The ExoPlayers underneath are reused (`ExoPlayerPool`): a player nobody watches any
  more is retired with `VideoPlayer.retire`, which copies its last frame and stops it on the playback thread. Never copy a
  frame, take a surface away or release a player on the main thread while a list may be scrolling. On Android a player has one lasting surface (`PlayerStage`,
  `:core:coil-media3`) that moves between its views, and a posterless video's still reads through the video cache.
  A video that stops leaves its last frame on its posters. Once its flight home has landed (`SharedVideoPlayers.land`) it's paused and that
  frame is final: nothing may replace it until another view takes the video. Image loader components go in OrbitApp's one `components {}` block: Coil keeps
  only the last block.
- Adaptive: a list that opens its items beside it on wide windows is an `OrbitListDetail` (designsystem), never a raw
  `ListDetailPaneScaffold` (the `design-system-imports` check fails on it). It owns the panes, their keyboard scopes and
  back: back (button, predictive gesture, keyboard) closes the open detail through `onCloseDetail` before it reaches the
  tab's stack. Anything else reads `LocalWindowAdaptiveInfo` (provided in `OrbitApp`).
- Folding: folding, unfolding and resizing keep what's open open. A list screen is a `PaneListScreen` that names what it
  `opensBeside` itself, what it opens a `PaneDetailScreen` (`:core:navigation`); the list's presenter keeps its selection
  in `rememberOpenDetail()`, never in state of its own, and opens items with its `open(screen, navigator)`, which picks pane or page by the window
  (events never say which), and `TabStack.arrange` moves it between pane and page. State a
  detail must not lose on the way (what it loaded, scroll, a draft) goes in `rememberCarried`/`rememberCarriedSaveable`:
  pane and page are different places in the composition, so `rememberRetained`/`rememberSaveable` don't follow. The
  motion is one spring for the whole shell (`FoldMotion`, designsystem; Appearance › Fold and unfold animation): layouts
  are measured once at their final size and only drawn on the way, so don't animate a pane's or a bar's size on a fold.
- Behavior target: Apollo's UX, catalogued in the project's apollo-behaviors checklist (gestures, media viewer,
  comments). Don't copy Apollo's assets or visual design.
- API keys are user-entered at runtime and stored in DataStore. Never commit keys; the repo is public.

- Release build: R8 full mode + resource shrinking, keep rules in `androidApp/proguard-rules.pro`. Baseline and startup
  profiles are committed in `androidApp/src/main/generated/baselineProfiles`, recorded by `:baselineprofile` (the
  "Baseline profiles" workflow, on an emulator); add a journey there when you add a main screen.

## Verify
`./gradlew jvmTest :androidApp:assembleDebug :desktopApp:compileKotlin verifyRoborazziAndroidHostTest :core:media:testAndroidHostTest :core:coil-media3:testAndroidHostTest`
(same as CI). Screenshot tests live in the module they cover (`orbit.screenshots`; `<Thing>Screenshots` classes in
`src/androidHostTest/kotlin`, helpers from `:core:screenshots`). A UI change that's intended:
`:<module>:recordRoborazziAndroidHostTest` and commit the PNGs; new screens get a screenshot test. User-visible flows get a Maestro flow in `.maestro/` (CI runs them in apksim; see README).
