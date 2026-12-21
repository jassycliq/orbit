# Orbit component and ergonomics audit

Audit of the shared components and the feature screens against [`DESIGN.md`](DESIGN.md), done on
2026-12-20 by reading the code on `main` (after PR 5). It covers component states (loading, empty, error,
pressed, disabled), contrast, touch targets and thumb reach. "Fixed" items changed in the design-system PR;
"Follow-up" items live in feature modules that other work was touching, so they are listed for later.

## Contrast

| # | Finding | Before | Status |
| --- | --- | --- | --- |
| C1 | Upvote orange `#FF8B60` as the score text and icon tint on a light surface | 2.2:1 (needs 4.5:1) | Fixed. `upvote` is now tone 45 in light (`#B94504`, 5.1:1) and tone 80 in dark. |
| C2 | Downvote `#9494FF`, save `#4CAF50`, reply `#42A5F5` on a light surface | 2.5:1, 2.6:1, 2.5:1 | Fixed the same way; all are at least 4.5:1 on `surface` in both themes. |
| C3 | White icon on swipe fills (upvote, save, reply) | 2.3:1 to 2.8:1 (needs 3:1) | Fixed. `SwipeActions` uses the matching `on*` color (4.5:1 or better). |
| C4 | Thread rails: the yellow rail `#FFF176` on a light surface | 1.1:1 | Fixed. Rails are tone 55 in light and 70 in dark, at least 3:1 on `surface`. |
| C5 | One hard-coded dark palette, no light palette (light fell back to Material's baseline purple) | n/a | Fixed. Light, dark and pure-black schemes all come from tokens. |
| C6 | Media viewer overlays use black at 60 to 70% with white text | passes on any photo | Keep. Documented as the one allowed use of literal colors. |

The build now fails if any of these pairs regress (see the `contrast` entries in `orbit.tokens.json`).

## Component states

| # | Component or screen | Finding | Status |
| --- | --- | --- | --- |
| S1 | Shared state views | `LoadingState` and `ErrorState` existed; there was no shared empty state, so screens wrote their own or showed nothing | Fixed. Added `EmptyState(title, message, action)`. |
| S2 | Feed | A subreddit with no posts (or everything filtered out) shows a blank list | Follow-up: show `EmptyState` ("No posts here", "Pull to refresh or change the sort"). |
| S3 | Inbox, Profile, Search, Message thread | Each has its own inline empty text | Follow-up: switch to `EmptyState` for one look. |
| S4 | Feed, Inbox, Profile | Error with content already on screen is a snackbar, error with no content is `ErrorState` | Good. Keep this rule everywhere. |
| S5 | Vote buttons | `IconToggleButton` gives pressed, focused and disabled states; the M3E shape morph on toggle is not enabled | Follow-up: pass `IconButtonDefaults.toggleableShapes()` so the press and checked states morph. |
| S6 | Swipe actions | Armed and long-armed states have color, icon scale and haptics. No keyboard or TalkBack alternative for the four actions | Follow-up: add `customActions` semantics on rows so each swipe action is reachable without a gesture. |
| S7 | Buttons while a request runs (composer Post, sign in) | Disabled with a `LoadingIndicator` next to them | Good. |
| S8 | Loading | Every screen uses the M3E `LoadingIndicator`; no legacy spinners found | Good. |

## Touch targets

| # | Where | Finding | Status |
| --- | --- | --- | --- |
| T1 | Post page header: `r/subreddit` and `u/author` | `Text` with `clickable`, about 20dp tall and adjacent to each other | Follow-up: give each `minimumInteractiveComponentSize()` or make them chips. |
| T2 | Comment author name | Same pattern, about 16dp tall, inside a row that is itself tappable | Follow-up: same fix; mis-taps here collapse the comment instead. |
| T3 | Inline video mute button | 36dp visible surface | Follow-up in `:core:media`: keep the 36dp look, add `minimumInteractiveComponentSize()` for a 48dp target. |
| T4 | Vote buttons, app bar actions, overflow menus | Material `IconButton`s, 48dp | Good. |
| T5 | Flair and autocomplete rows in the composer | `clickable` rows with padding; height depends on text | Follow-up: enforce `heightIn(min = Dimens.touchTarget)`. |

## Thumb reach

| # | Where | Finding | Status |
| --- | --- | --- | --- |
| R1 | Feed: New post | A `+` icon in the top app bar, the hardest corner to reach one-handed | Follow-up: make it the screen's FAB (bottom end), hidden on scroll down. Composer extras already use an extended FAB elsewhere. |
| R2 | Feed and profile: Sort | Top-bar dropdown with a nested time-range step | Follow-up: move to a bottom sheet or an M3E floating toolbar; one tap for sort, a second row for time range. |
| R3 | Per-post overflow | Top-anchored `DropdownMenu` on a `MoreVert` button | Acceptable, since the four swipe actions cover the frequent ones. Consider a bottom sheet on compact windows. |
| R4 | Swipe thresholds | Short action at 72dp, long at half the row width | Good on phones. On tablets half the row is a long drag; cap the long threshold (for example 240dp). Follow-up in `SwipeActions` once the feed gestures thread lands. |
| R5 | Inbox: Refresh | Top-bar icon in addition to pull to refresh | Fine as a secondary path. |
| R6 | Navigation | `NavigationSuiteScaffold`: bottom bar on compact, rail on wider windows | Good. |

## Type and scaling

- Sizes come from `MaterialTheme.typography` nearly everywhere. The post page title sets
  `fontWeight = SemiBold` inline on `headlineSmall`; prefer `headlineSmallEmphasized`. Follow-up.
- Inline status glyphs (saved star in comment metadata) are 14dp and not tappable, which is fine; the size
  is now the `iconInline` token.
- Not yet verified on a device: 200% font scale and TalkBack order. Add a large-font Roborazzi variant
  once the screenshot tests land.
