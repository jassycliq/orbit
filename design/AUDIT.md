# Orbit component and ergonomics audit

An audit of the shared components and the feature screens against [`DESIGN.md`](DESIGN.md) and the
project's Apollo behavior checklist. It was done on 2026-12-20 by reading the code on `main` after PR 12
(feed polish), not on a device, so the touch and reach findings are risks to confirm by hand. It covers
contrast, component states (loading, empty, error, pressed, disabled), touch targets and thumb reach.

"Fixed" items changed in the design-system PR. "Follow-up" items live in feature modules, which that PR
left alone.

## Contrast

Ratios are WCAG 2.x. Text needs 4.5:1; icons and other non-text UI need 3:1. "Before" is measured on the
light surface the app shipped with (`#FEF7FF`) unless noted.

| # | Finding | Before | Status |
| --- | --- | --- | --- |
| C1 | Upvote orange `#FF8B60` as the score text and icon tint | 2.2:1 | Fixed. `upvote` is tone 45 in light (`#B94504`, 5.1:1) and tone 80 in dark. |
| C2 | Downvote `#9494FF`, save `#4CAF50`, reply `#42A5F5` as tints | 2.5:1, 2.6:1, 2.5:1 | Fixed the same way; all are at least 4.5:1 on `surface` in both themes. |
| C3 | White icon on the upvote, downvote, save and reply swipe fills | 2.3:1 to 2.8:1 | Fixed. `SwipeActions` uses the matching `on*` color (4.5:1 or better). |
| C4 | Thread rails: the yellow rail `#FFF176` | 1.1:1 | Fixed. Rails are tone 55 in light and 70 in dark, at least 3:1 on `surface`. |
| C5 | One hard-coded dark palette and no light palette (light fell back to Material's baseline purple) | n/a | Fixed. Light, dark and pure-black schemes all come from tokens. |
| C6 | Read post titles are `onSurface` at 50% alpha (`titleColor` in the feed) | 3.3:1 light, 4.4:1 dark | Fixed. The feed uses `OrbitColors.OnSurfaceRead` (5.1:1 light, 6.9:1 dark); unread titles use `titleMediumEmphasized`. |
| C7 | Media viewer overlays use black at 60 to 70% with white text | passes on any photo | Keep. This is the one allowed use of literal colors. |

The build now fails if any checked pair regresses (the `contrast` entries in `orbit.tokens.json`, and
`OrbitTokenContrastTest`).

## Component states

| # | Component or screen | Finding | Status |
| --- | --- | --- | --- |
| S1 | Shared state views | `LoadingState` and `ErrorState` existed; there was no shared empty state | Fixed. Added `EmptyState(title, message, action)`. |
| S2 | Feed | No posts and no error draws a blank list. Hide Read, filters and empty subreddits all lead here | Fixed. `EmptyState` ("Nothing left to read", with Refresh), inside the list so pull to refresh still works. |
| S3 | Search | A query with no matches shows nothing under the field | Fixed. `EmptyState` ("No subreddits match", with Go to r/<query>). |
| S4 | Inbox, Profile | Each draws its own centered empty text | Fixed. Both use `EmptyState`; Profile's error uses `ErrorState`. |
| S5 | Feed, Inbox, Profile | An error with content on screen is a snackbar; an error with nothing to show is `ErrorState` | Good. Keep this rule everywhere. |
| S6 | Vote buttons | `IconToggleButton` gives pressed, focused and disabled states. The M3 Expressive shape morph on toggle is not used | Done (motion system PR): `IconButtonDefaults.toggleableShapes()` morphs on press and between the round unvoted and the rounded-square voted shape, plus a pop and haptic on toggle. |
| S7 | Swipe actions | Armed and long-armed states have color, icon scale and haptics. Nothing exposes the four actions to TalkBack or a keyboard (no `customActions` anywhere) | Fixed. `SwipeActions` exposes its actions as accessibility custom actions on every swipeable row. |
| S8 | Composer | While a post is submitting, the Post button is replaced by a `LoadingIndicator`, so it can't be sent twice | Good. |
| S9 | Loading | Screens use the M3 Expressive `LoadingIndicator` and search the wavy progress bar; no legacy spinners | Good. |

## Menus and reach

The checklist's action menus are bottom sheets of icon rows (section 3), and Submit Post is the first row
of the feed's ••• menu (section 1).

| # | Where | Finding | Status |
| --- | --- | --- | --- |
| R1 | Menus | Comment actions, the flair picker and the account switcher are bottom sheets. The post ••• menus (feed, profile and post page), feed options, the three sort pickers, the profile ••• menu, the message thread menu and the media viewer menus are `DropdownMenu`s, most of them anchored to the top bar | Fixed. `ActionSheet` / `ActionSheetButton` (icon rows, checked choice, destructive rows) and `SortSheetButton` (time-range follow-up sheet) replace every `DropdownMenu`, the account switcher's row menu included. |
| R2 | Feed top bar | Three actions (New post, Sort, Feed options) plus Back. `DESIGN.md` allows two | Fixed. New post is the first row of the Feed options sheet; the bar has Sort and Feed options. |
| R3 | Floating buttons | Hide Read (feed) and the jump button (comments) are at the bottom, and the jump button's position is a setting | Good. |
| R4 | Swipe thresholds | Short action at 72dp; long at the larger of 144dp and half the row. A single-pane tablet row can be 840dp wide, so a long swipe needs a 420dp drag | Fixed. `LongSwipeTrigger` (Settings › Gestures: Short, Normal, Far) sets a share of the row, capped at 160, 220 or 300dp. |
| R5 | Inbox top bar | Refresh and Mark all read. Refresh duplicates pull to refresh | Fine. |
| R6 | Navigation | Five destinations in `NavigationSuiteScaffold`: a bottom bar on phones, a rail on wider windows, hidden on scroll when that setting is on | Good. |

## Touch targets

Compose widens the tap area of any `clickable` smaller than 48dp, without reserving the space. So small
targets do respond, but their invisible tap areas overlap neighbors and the row they sit in.

| # | Where | Finding | Status |
| --- | --- | --- | --- |
| T1 | Post header: `r/subreddit` and `u/author` | Two text links about 20dp tall and 4dp apart. Their widened tap areas overlap, so a tap between them goes to the nearer one | Fixed. `OrbitTextLink(reach = LinkReach.Slot)`: each link has its own 48dp-tall slot with 8dp inside it on either side, so the two no longer share a tap area. |
| T2 | `r/subreddit` in feed and profile rows, the author's name in a comment | A text link 16dp tall inside a row that is itself tappable. The link's widened tap area takes taps aimed at the row around it | Fixed by shrinking the reach (not yet checked on a device). `OrbitTextLink` (default `LinkReach.Inline`) turns off Compose's widening for the link, so it answers only on its text plus 4dp above and below; a tap beside it goes to the row. Go to r/… stays in the ••• sheet as the larger target. |
| T3 | Inline video mute button | 36dp circle; the widened tap area has no competing neighbor | Fine. |
| T4 | Vote buttons, app bar actions, ••• buttons, list rows, composer pickers | Material `IconButton`s and `ListItem`s, 48dp or taller | Good. |

## Type and scaling

- Sizes come from `MaterialTheme.typography` everywhere; no screen sets a font size. A few set a weight
  inline (the post page title and unread feed titles are `SemiBold`). Prefer the `*Emphasized` styles
  where one fits.
- Inline status glyphs (the saved star in comment metadata) are 14dp and not tappable, which is fine. The
  size is now the `iconInline` token.
- 200% font scale: covered by screenshot tests (`feed_large_font_200`, `feed_compact_font_200`,
  `post_comments_font_200`; `snapshot(fontScale = LARGEST_FONT_SCALE)`). The test scales text linearly,
  which is harsher than Android's nonlinear curve.
- Not verified: TalkBack reading order.

## Theme settings

The checklist's theme manager (section 7) needs Light, Dark and System, pure black, and a comments theme.
Settings has Theme, Wallpaper colors (Material You, off by default so the Orbit palette shows), Pure black
(also over wallpaper colors) and Comments theme: Spectrum (the original seven rails) or Ocean (a second
set from green through blue to violet), with a preview of the seven rails under the choice. Done.
