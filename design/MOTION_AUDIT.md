# Orbit motion audit

An audit of where animation would make Orbit feel better, and where it would make it worse. It applies
Emil Kowalski's design-engineering rules (the `emil-design-eng` skill) to this Compose app, against the
Motion section of [`DESIGN.md`](DESIGN.md). It was done on 2026-12-21 by reading the code on `main` after
PR 14, not on a device, so every timing below is a starting point to tune by hand.

## Status

Done (motion system PR): M24 (`OrbitMotion` specs and `animateListItem()` in `:core:designsystem`),
M1 (vote pop, haptic and shape morph), M2 (direction-aware score roll), M3, M4 and M6 (swipe icon, fill and
release on the motion scheme), M8 (feed, profile and inbox rows, plus the comments list), M16 (flick carries
the media off screen), M17 (animated double-tap zoom around the tap).

Done (shared elements PR): M27–M29 (one `SharedElementTransitionLayout` in `OrbitNavHost`, keys in
`:core:navigation` `SharedElementKeys.kt`, `orbitSharedElement` / `orbitSharedBounds` / `SharedRowElement` /
`DetailPaneContent` in designsystem `SharedElements.kt`), M30 (thumbnail ↔ viewer replaces `MediaOrigin` and
the custom zoom; a flick from a thumbnail-opened viewer flies back home, other viewers still fly out), M31
(feed and profile rows → post: media plus title), M32 (r/ links and search results → subreddit title, u/ links
→ profile name; `SharedElementSources` picks the tapped one among many), M33 (inbox subject → message thread,
pushed or in the pane), M35–M37 (two-pane feed, profile and inbox: ghost rows fly into the detail pane and
back), M39, M40–M43 (posters, not video surfaces; blurred media only matches blurred media), M44
(`SharedTransitionScreenshots`, frozen mid-flight on phone and tablet). Not done: M38. A test that resized
the window with a post open showed the panes already in their final place one frame later, with
`animateBounds` on the panes or not, so fold, unfold, rotation and resize keep the instant relayout. The
avatar part of M32 has no source (posts don't show avatars).

Changed on 2026-12-21 (dual-pane PR): M31, M32 and M33 no longer fly on a single pane, where a push only slides, and neither
do settings titles. M35–M37 became one card: the row grows into the pane and all its parts, not just media and
title, rearrange on it. Judged by the skill: picking the next post happens tens of times a session, so it lands in under
300 ms without overshoot (`OrbitMotion.paneFlight`), leaves faster than it arrives, and is a single motion (no spinner between
the old post leaving and the new one arriving). Parts fade as well as scale, since the row still shows its own copy.

Tab stacks slide with Orbit's own `TabSlideNavDecoration` (`:feature:home`), built on a seekable
`AnimatedContent` so shared elements (M31, M32, M33 on phones, settings titles) fly on a tap and follow the
finger on a swipe back or forward or a predictive back. CircuitX's `SlideOverNavDecoration` was dropped for tabs:
under it Compose measured each element's resting place off by the distance between its two ends, more every
frame, so titles jumped across the screen, hung mid-screen during a swipe and doubled up on landing. While a
finger drives the slide, `LocalNavigationGesture` switches flights and fades to linear `OrbitMotion.seekLinked`
specs so they stay in step with the screens.

Done (polish PR): the remaining P2/P3s, on new helpers in designsystem `OrbitTransitions.kt` (`OrbitCrossfade`,
`OrbitPopVisibility`, `Modifier.pressScale`, `LazyListState.jumpToItem`, `animateListItem(insertOrder)` with
`rememberInsertOrder`, `BodyPhase`) and pure math in `:core:model` `MotionMath.kt` (`rubberBand`, `ZoomLimits`,
`jumpSnapIndex`, unit tested). M5 (swipe toward a side with no action gives up to 24dp with friction, then
springs back), M9 (Hide Read FAB scales in from its bottom-end corner, folds to its icon while the bars are
hidden), M10 (loading, error and content fade into each other on feed, post, inbox and message thread), M12
(jumps more than 5 rows away snap to 2 rows short, then animate), M13 (jump button shrinks to 95% on press),
M14 (collapsed "+N" badge pops in on the fast spec), M15 (replies from "load more" cascade in 40ms apart, first
four rows), M18 (pinch to ~0.8x and ~5.5x with friction, springs back to 1x/5x on release), M19 (viewer chrome
fades with the video controls, top bar slides 8dp), M20 (scrub time label fades), M21 (message thread opens at
the newest message, animates only when one is added), M22 (every Orbit button's loading indicator pops in over
its content, the composer's Post button included), M23 (inbox rows already had `animateListItem()`; the Profile
tab's username crossfades on account switch), M25 (`NoMotion` + `snapshotFramesAfter` in `:core:screenshots`;
`FeedReducedMotionScreenshots` and `MediaViewerReducedMotionScreenshots` check that with animator duration
scale 0 the Hide Read button, the loaded feed and the hidden chrome are in their end state two frames later.
Hand-driven motion (swipes, pinch, dismiss drag) snaps to the finger and isn't scaled, so it still follows it).
Open: M38 stays instant (see above); the vote shape morph belongs to the design leftovers work.

## How the rules translate to Compose

The skill is written for the web. In Orbit the same ideas map like this:

| Skill rule | In Orbit |
| --- | --- |
| Ask how often the user sees it first: 100+ a day gets no animation, tens a day gets a tiny one | Votes, swipes, tab switches and comment collapses are tens or hundreds a day. They get fast feedback or nothing, never a show. |
| Custom ease-out curves, under 300 ms; sheets and drawers up to 500 ms | Use `MaterialTheme.motionScheme` (expressive): `fastSpatialSpec` / `fastEffectsSpec` for feedback, `defaultSpatialSpec` / `defaultEffectsSpec` for component changes, `slow*` only for screen-level moves. Don't write `tween(...)`. |
| Springs for anything a gesture can interrupt | Swipe snap-back, viewer dismiss, zoom and drags already use `Animatable`; keep them springs and carry the fling velocity into them. |
| Only animate transform and opacity | Use `graphicsLayer { scaleX / alpha / translationY }` and `Modifier.offset { }`, not size or padding, except where a list must reflow (`animateItem`, `animateContentSize`). |
| Never from scale(0); start at 0.9 to 0.95 with opacity | Applies to the Hide Read button, viewer chrome and badges. |
| Press feedback: scale 0.95 to 0.98 | M3 Expressive buttons already morph their shape on press. Custom `Surface` + `clickable` buttons (the jump button) don't. |
| Exit faster than enter | Enter on the default spec, exit on the fast spec. |
| Friction at boundaries instead of hard stops | Swipe rows with no action on one side and zoom limits currently stop dead. |
| Reduced motion means fewer moves, not zero | With "Remove animations" on, keep fades and color, drop slides and scale. |

## Findings

Priority: **P1** is wrong today or contradicts `DESIGN.md`; **P2** is a clear improvement; **P3** is polish.

### Votes, save and swipe actions (seen tens of times a day)

| # | P | Where | Before | After | Why |
| --- | --- | --- | --- | --- | --- |
| M1 | P1 | `VoteControls` | Arrow only changes tint; no haptic. `DESIGN.md` promises a spring with slight overshoot and a haptic tick | On toggle, scale the arrow 1 → 1.2 → 1 on `fastSpatialSpec` and fire `HapticFeedbackType.ToggleOn`/`ToggleOff`; adopt `IconButtonDefaults.toggleableShapes()` (audit item S6) | Feedback that the tap registered; the spec already says so. Keep it under ~150 ms because votes are constant. |
| M2 | P2 | `VoteControls` score | `AnimatedContent(score)` with its default fade and size change | Direction-aware roll: new number slides in from below on an upvote, from above on a downvote (`slideInVertically` + fade, `fastSpatialSpec`), `SizeTransform(clip = true)` | The direction of the roll tells you which way the vote went; the default fade just blinks. |
| M3 | P2 | `SwipeActions` icon | Icon scale jumps between 0.85 and 1.15 when a threshold is crossed | Animate the scale with `animateFloatAsState(fastSpatialSpec)`, and start from 0.9 with alpha, not 0.85 | A jump looks like a glitch; a spring reads as "armed". Pairs with the existing haptic tick. |
| M4 | P2 | `SwipeActions` fill | `animateColorAsState` with the default spec | `fastEffectsSpec` | One motion system; the default spring is slower than the haptic it pairs with. |
| M5 | P2 | `SwipeActions` drag toward a side with no action | `snapTo(0f)`: the row hits a wall | Rubber-band: let it move with resistance (e.g. `delta * 0.2`, capped at ~24dp) and spring back | Friction feels physical; a dead stop feels broken. |
| M6 | P2 | `SwipeActions` release | `animateTo(0f)` with the default spring and no velocity | `animateTo(0f, defaultSpatialSpec, initialVelocity = velocity)` | The row should keep the finger's momentum as it settles. |
| M7 | — | `SwipeActions` thresholds | Distance only | Keep distance only | Velocity-based firing (as the skill suggests for dismissals) would fire votes and hides by accident. Deliberate actions stay deliberate. |

### Feed

| # | P | Where | Before | After | Why |
| --- | --- | --- | --- | --- | --- |
| M8 | P1 | Feed `LazyColumn` items | No `animateItem()`. Hide read, Hide post, Hide posts above, filters and swipe-to-hide make rows vanish and the list jumps | `Modifier.animateItem(fadeInSpec = defaultEffectsSpec, placementSpec = defaultSpatialSpec, fadeOutSpec = fastEffectsSpec)` on each post row (with its divider inside the item) | Removal without motion looks broken and loses your place. The comments list already does this. Same for Profile and Inbox lists. |
| M9 | P2 | Hide Read FAB | Appears and disappears with an `if` | `AnimatedVisibility` with `scaleIn(0.9f) + fadeIn` / `scaleOut(0.9f) + fadeOut` (exit on the fast spec), origin bottom-end; also collapse it (`expanded = false`) while the bars are hidden on scroll | It pops in when you first read a post; an anchored scale makes it look like it came from its corner. |
| M10 | P3 | Loading → feed / error / empty | `when` swaps the whole body | `AnimatedContent` keyed on the state kind, fade only (`defaultEffectsSpec`), no slide | Prevents a hard cut; once per load, so a fade is enough. Applies to every screen using `LoadingState`. |
| M11 | — | Read-title dimming, tab switches | Instant | Keep instant | Seen hundreds of times; any animation here would make the app feel slower. |

### Comments

| # | P | Where | Before | After | Why |
| --- | --- | --- | --- | --- | --- |
| M12 | P2 | Jump button scroll | `animateScrollToItem(target)`, which crawls through every row on long jumps | If the target is more than ~5 rows away, `scrollToItem(target - 2)` first, then animate the last stretch | The jump is used constantly; it should land in under ~300 ms whatever the distance. |
| M13 | P2 | Jump button | `Surface` + `combinedClickable` with no press state | Press scale to 0.95 (`graphicsLayer`, `fastSpatialSpec`), or swap to an M3E `SmallFloatingActionButton` so it morphs | Confirms the tap before the list moves. |
| M14 | P3 | Collapsed comment "+N" badge | Pops in | `AnimatedVisibility(fadeIn + scaleIn(0.9f))` on the fast spec | Ties the badge to the collapse that caused it. Keep it short; collapses are frequent. |
| M15 | P3 | Newly loaded "more comments" rows | `animateItem()` default specs | Pass the motion-scheme specs, and stagger the first few inserted rows by 30 to 50 ms | Shows where the new replies came from, without slowing reading. |

### Media viewer

Coordinate with the media viewer extras thread, which owns the zoom-from-thumbnail opening animation.

| # | P | Where | Before | After | Why |
| --- | --- | --- | --- | --- | --- |
| M16 | P1 | Flick to dismiss | Past the threshold the screen pops at once, wherever the image is | Keep the image moving: `animateTo(±height, initialVelocity = velocity)` with the scrim fading to 0, then pop | `DESIGN.md` says release springs out. A flick that stops dead and disappears breaks the physical illusion. |
| M17 | P1 | Double-tap zoom | `setScale(2.5f)` snaps | Animate scale and offset together on `defaultSpatialSpec`, centered on the tap point | Snapping loses where you tapped; animated zoom keeps your spot. |
| M18 | P2 | Pinch past the limits | `coerceIn(1f, 5f)`: stops dead | Allow ~0.8x to ~5.5x with resistance during the pinch, spring back to the limit on release | Boundary friction, as in the skill and in Apollo. |
| M19 | P2 | Viewer chrome (top bar, counter) | `if (chromeVisible …)` cuts in and out, while the video controls fade | Same `AnimatedVisibility` as the controls: fade on `fastEffectsSpec`, top bar also slides 8dp | One consistent tap-to-toggle; the two parts currently disagree. |
| M20 | P3 | Scrubbing time label | Pops | Fast fade in, faster fade out | Small polish. |

### Other screens

| # | P | Where | Before | After | Why |
| --- | --- | --- | --- | --- | --- |
| M21 | P2 | Message thread | `animateScrollToItem(lastIndex)` on every size change, including the first load | `scrollToItem` on first load; animate only when a message is added | Opening a thread shouldn't replay the whole conversation scrolling past. |
| M22 | P3 | Composer Post button | Swaps to a `LoadingIndicator` with an `if` | `AnimatedContent` crossfade on `fastEffectsSpec` | The button turning into progress reads as one object changing state. |
| M23 | P3 | Inbox mark read, account switch | Instant swaps | `animateItem()` on inbox rows; a short crossfade of the tab label when the account changes | Small continuity wins; low frequency. |

## System-wide

| # | P | Before | After | Why |
| --- | --- | --- | --- | --- |
| M24 | P1 | No code reads `MaterialTheme.motionScheme`. Every animation uses library defaults (`fadeIn()`, `animateColorAsState`, `Animatable.animateTo`) | Pass motion-scheme specs everywhere; add a small `OrbitMotion` helper in `:core:designsystem` if the calls get long | `DESIGN.md` makes the expressive scheme the source of timing; today it isn't used. |
| M25 | P2 | Reduced motion is unverified | Check with Developer options › Animator duration scale off: springs should settle at once, and hand-driven motion (drags) still follows the finger. Add a Roborazzi run with `MotionDurationScale` 0 for the viewer and feed | The skill's rule: fewer moves, not zero. Fades can stay. |
| M26 | P3 | Screen pushes use Circuit's gesture decoration | Keep it as the base transition, with shared elements layered on top (next section) | Predictive back already works and shared elements ride on the same animated scope. |

## Shared element transitions

A Reddit client is mostly "tap a thing, see more of the same thing", so shared elements give the most
continuity per line of code. The skill's test still applies: an element is shared only when it really is
the same object on both screens (the same image, the same avatar), and the transition is spatial
consistency, not decoration.

### Setup (once)

| # | P | Before | After | Why |
| --- | --- | --- | --- | --- |
| M27 | P1 | No shared element support | Add `com.slack.circuit:circuit-sharedelements` (same version as Circuit). Wrap `NavigableCircuitContent` in `SharedElementTransitionLayout` in `OrbitNavHost`, so every pushed screen gets the `Navigation` animated scope from the existing gesture decoration, and the list-detail panes get their own scope from the same layout (M35) | One `SharedTransitionLayout` for the whole app, so pushes and panes can both match keys. Circuit's decorators, including predictive back, drive the push side; the back gesture scrubs the shared element. |
| M28 | P1 | n/a | Put the keys in one small, Compose-free place both sides can see, e.g. `:core:navigation` (`PostMediaKey(postId, index)`, `PostTitleKey(postId)`, `AvatarKey(name)`, `SubredditIconKey(name)`). Features keep depending only on `:screen` and core modules | Keys must match exactly on both screens; defining them in one feature would make the other depend on it and break the module rules. |
| M29 | P1 | n/a | A `Modifier.orbitSharedElement(key)` helper in `:core:designsystem` that uses the nearest animated scope: the detail pane's (M35) when the screen is inside a pane, otherwise Circuit's `Navigation` scope. It's a no-op when there's no scope or animations are off | Feature code is the same on phones and tablets; tests and previews keep working without scopes. |

### Where to use them

| # | P | From → to | Shared element | Notes |
| --- | --- | --- | --- | --- |
| M30 | P1 | Feed / profile / post header thumbnail → media viewer | The image (`sharedElement`, poster frame for videos) | This is Apollo's zoom-from-thumbnail. PR 17 (media viewer extras) builds it its own way: thumbnail bounds passed in `MediaOrigin` plus a custom nav decorator. Once M27–M29 land, move it onto the shared element keys so it gains the two-pane and posture handling below, and drop `MediaOrigin`. Dismissing (M16) should fly back into the thumbnail when the source is still on screen, and fall back to the fly-out when it scrolled away. |
| M31 | P2 | Feed row → post page (single pane) | Post media preview, and the title with `sharedBounds` | The card "opens" into the post. Keep the title on `sharedBounds` + `resizeMode = ScaleToBounds` so the type size change doesn't reflow mid-flight. |
| M32 | P2 | Author name / avatar → profile; subreddit chip / icon → subreddit feed; search result → subreddit | Icon or avatar (`sharedElement`); the name text with `sharedBounds` | Ties the header of the new screen to what you tapped. |
| M33 | P3 | Inbox row → message thread | The row's container (`sharedBounds`) into the thread | Container transform on phones; on tablets the row's avatar and subject fly into the detail pane (M35). |
| M34 | — | Comment → context view, feed → feed (sort change), tab switches | None | Content differs on each side or it's too frequent; a shared element would morph unrelated things. |

### Two-pane: the source stays visible

On tablets, unfolded foldables and desktop, Feed, Profile and Inbox open the detail in a
`ListDetailPaneScaffold` pane (through `CircuitContent`), not with a navigator push. The row you tapped
stays on screen, so a plain shared element has nothing to "leave". It still animates; it takes more work.
Circuit isn't the limit here: this path uses Compose's own shared transition APIs, and Circuit only
supplies the scope for pushes. Nothing here needs Circuit dropped.

| # | P | Problem | Approach |
| --- | --- | --- | --- |
| M35 | P1 | The detail pane has no animated scope per post: `AnimatedPane` animates the pane once, then later selections swap content inside it | Inside the detail `AnimatedPane`, wrap the post in `AnimatedContent(targetState = selectedPost)` and provide its `AnimatedVisibilityScope` to the nested `CircuitContent` through a local in `:core:designsystem` (read by M29). Every selection change now has an enter and an exit, so the incoming post's media and title have something to match against. |
| M36 | P1 | The source row never disappears, and a shared element only travels between a leaving and an arriving element | Leave the real thumbnail and title in the row, and draw a matching "ghost" on top of them that uses `sharedElementWithCallerManagedVisibility(visible = postId != selectedId)`. On select the ghost hides, so it flies into the detail pane while the row underneath stays put. On deselect, back or a new selection, it flies home. The row's selected highlight fades in as the ghost lands. |
| M37 | P1 | Changing the selection while a post is open | Both flights at once: the old post's media flies back to its row while the new row's media flies out, with the rest of the pane crossfading (`AnimatedContent`). If the old row has scrolled off, its flight drops and the old content just fades. |
| M38 | P2 | Fold, unfold, rotate or resize (split screen, desktop window) | Try to animate it; if a step can't be made smooth, keep the instant relayout. It's feasible because `MainActivity` handles size and orientation changes itself (`configChanges` in the manifest), so Compose stays alive and sees the new size in the same composition. (1) Give the list pane, detail pane and post content `Modifier.animateBounds(lookaheadScope)`, using the root `SharedTransitionLayout` as the `LookaheadScope`, so panes slide and resize into the new layout instead of jumping. (2) Unfold while a post is pushed full screen: the presenter moves it into the detail pane; key the post's root with `sharedBounds(PostKey(id))` on both paths so the full-screen post shrinks into its pane (and grows back out on fold). (3) Rotation: the system already plays its rotation animation; check the app animation on top of it on a device and drop step (1) for rotation if the two fight, keeping it for fold and resize. Test on foldable and tablet emulator profiles, including folding during a flight (a flight in progress should be cut and settle on the new layout). |
| M39 | P1 | Media opened from a post that is in the detail pane | Works as a normal push: the whole two-pane Home screen is the outgoing `Navigation` screen, so the pane's thumbnail matches the media viewer through the same root layout. Verify on a tablet. |

### Other rough edges

| # | P | Problem | Rule |
| --- | --- | --- | --- |
| M40 | P2 | Coming back to a feed that scrolled or reloaded: the source row may be off screen or gone | Restore the list position before the return transition starts (the list state is already saved); if the key isn't laid out, there's no match and Compose just fades. Never force-scroll to find it. |
| M41 | P2 | Inline video: a `SurfaceView` can't be drawn in the transition overlay | Share the poster image, not the video surface; start the viewer's player after the transition settles (it already resumes from the feed position). |
| M42 | P2 | Blurred NSFW/spoiler thumbnails | Share the blurred image only into screens that show it blurred; when the viewer reveals it, crossfade instead. |
| M43 | P2 | Text between different styles (title in feed vs. post page) | `sharedBounds` with `ScaleToBounds`, never `sharedElement` on text, or it reflows each frame. |
| M44 | P3 | Screenshot tests | Roborazzi renders the resting states, which don't change. Add one test per transition that pauses the clock mid-transition, on phone and tablet sizes. |

## Suggested order

1. M24, then M1, M8, M16, M17 (the P1s), which need one pass over `:core:designsystem`, `:feature:feed`
   and `:feature:media`.
2. The swipe and comment P2s (M3 to M6, M12, M13).
3. Shared elements: M27–M29 setup, then the media viewer (M30, with
   the media thread), then post, profile and subreddit (M31, M32), then the two-pane flights (M35 to M39).
4. The rest as polish, each with an updated Roborazzi screenshot where the resting state changes.
