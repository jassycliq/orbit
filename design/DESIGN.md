---
version: alpha
name: Orbit
description: >-
  Material 3 Expressive design system for Orbit, a personal Reddit client with Apollo's behaviors.
  Tokens below are generated from orbit.tokens.json (W3C DTCG), which is the source of truth.
# BEGIN GENERATED from design/orbit.tokens.json (./gradlew :core:designsystem:updateDesignMd)
colors:
  light:
    primary: "#6D47B8"
    on-primary: "#FFFFFF"
    primary-container: "#E5DEFF"
    on-primary-container: "#562D9C"
    inverse-primary: "#CDBDFF"
    secondary: "#934B04"
    on-secondary: "#FFFFFF"
    secondary-container: "#FEDCC6"
    on-secondary-container: "#713700"
    tertiary: "#056A62"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#8CF4E7"
    on-tertiary-container: "#015049"
    error: "#B91C1E"
    on-error: "#FFFFFF"
    error-container: "#FEDBD6"
    on-error-container: "#93000C"
    background: "#FAF9FF"
    on-background: "#1C1B1F"
    surface: "#FAF9FF"
    on-surface: "#1C1B1F"
    surface-variant: "#E4E0F1"
    on-surface-variant: "#484552"
    surface-tint: "#6D47B8"
    inverse-surface: "#313034"
    inverse-on-surface: "#F1F0F6"
    outline: "#787584"
    outline-variant: "#C8C4D4"
    scrim: "#000000"
    surface-bright: "#FAF9FF"
    surface-dim: "#DAD9DF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F4F3F9"
    surface-container: "#EEEDF3"
    surface-container-high: "#E8E7ED"
    surface-container-highest: "#E3E2E8"
    primary-fixed: "#E5DEFF"
    primary-fixed-dim: "#CDBDFF"
    on-primary-fixed: "#280056"
    on-primary-fixed-variant: "#562D9C"
    secondary-fixed: "#FEDCC6"
    secondary-fixed-dim: "#FFB785"
    on-secondary-fixed: "#301400"
    on-secondary-fixed-variant: "#713700"
    tertiary-fixed: "#8CF4E7"
    tertiary-fixed-dim: "#6FD8CB"
    on-tertiary-fixed: "#01201D"
    on-tertiary-fixed-variant: "#015049"
    upvote: "#B94504"
    on-upvote: "#FFFFFF"
    downvote: "#545FCE"
    on-downvote: "#FFFFFF"
    save: "#027B37"
    on-save: "#FFFFFF"
    reply: "#066FAF"
    on-reply: "#FFFFFF"
    collapse: "#81654E"
    on-collapse: "#FFFFFF"
    rail1: "#D0625C"
    rail2: "#BE7205"
    rail3: "#958404"
    rail4: "#409547"
    rail5: "#0B90AE"
    rail6: "#657FD9"
    rail7: "#AD6ABD"
    ocean-rail1: "#18956D"
    ocean-rail2: "#0A938E"
    ocean-rail3: "#0390A8"
    ocean-rail4: "#2E8BC3"
    ocean-rail5: "#6182CD"
    ocean-rail6: "#8679CA"
    ocean-rail7: "#A370B9"
    on-surface-read: "#6B6A6F"
  dark:
    primary: "#CDBDFF"
    on-primary: "#410C81"
    primary-container: "#562D9C"
    on-primary-container: "#E5DEFF"
    inverse-primary: "#6D47B8"
    secondary: "#FFB785"
    on-secondary: "#4F2500"
    secondary-container: "#713700"
    on-secondary-container: "#FEDCC6"
    tertiary: "#6FD8CB"
    on-tertiary: "#033732"
    tertiary-container: "#015049"
    on-tertiary-container: "#8CF4E7"
    error: "#FEB4AB"
    on-error: "#680106"
    error-container: "#93000C"
    on-error-container: "#FEDBD6"
    background: "#141317"
    on-background: "#E3E2E8"
    surface: "#141317"
    on-surface: "#E3E2E8"
    surface-variant: "#484552"
    on-surface-variant: "#C8C4D4"
    surface-tint: "#CDBDFF"
    inverse-surface: "#E3E2E8"
    inverse-on-surface: "#313034"
    outline: "#928F9E"
    outline-variant: "#484552"
    scrim: "#000000"
    surface-bright: "#39393D"
    surface-dim: "#141317"
    surface-container-lowest: "#0E0E11"
    surface-container-low: "#1C1B1F"
    surface-container: "#201F23"
    surface-container-high: "#2A292E"
    surface-container-highest: "#353439"
    primary-fixed: "#E5DEFF"
    primary-fixed-dim: "#CDBDFF"
    on-primary-fixed: "#280056"
    on-primary-fixed-variant: "#562D9C"
    secondary-fixed: "#FEDCC6"
    secondary-fixed-dim: "#FFB785"
    on-secondary-fixed: "#301400"
    on-secondary-fixed-variant: "#713700"
    tertiary-fixed: "#8CF4E7"
    tertiary-fixed-dim: "#6FD8CB"
    on-tertiary-fixed: "#01201D"
    on-tertiary-fixed-variant: "#015049"
    upvote: "#FEB599"
    on-upvote: "#591D00"
    downvote: "#B7C4FF"
    on-downvote: "#241C89"
    save: "#6ADD88"
    on-save: "#013916"
    reply: "#93CCFE"
    on-reply: "#023354"
    collapse: "#E1C1A8"
    on-collapse: "#442B15"
    rail1: "#FD8A83"
    rail2: "#EA9941"
    rail3: "#BFAC2D"
    rail4: "#69BD6E"
    rail5: "#35B9DC"
    rail6: "#8DA8FF"
    rail7: "#D792E7"
    ocean-rail1: "#4FBE94"
    ocean-rail2: "#22BEB7"
    ocean-rail3: "#2CBAD7"
    ocean-rail4: "#5BB3EE"
    ocean-rail5: "#87AAF8"
    ocean-rail6: "#ADA0F5"
    ocean-rail7: "#CC98E4"
    on-surface-read: "#9E9DA3"
typography:
  display-large: { fontFamily: Roboto, fontSize: 57px, fontWeight: 400, lineHeight: 64px, letterSpacing: -0.2px }
  display-medium: { fontFamily: Roboto, fontSize: 45px, fontWeight: 400, lineHeight: 52px, letterSpacing: 0px }
  display-small: { fontFamily: Roboto, fontSize: 36px, fontWeight: 400, lineHeight: 44px, letterSpacing: 0px }
  headline-large: { fontFamily: Roboto, fontSize: 32px, fontWeight: 400, lineHeight: 40px, letterSpacing: 0px }
  headline-medium: { fontFamily: Roboto, fontSize: 28px, fontWeight: 400, lineHeight: 36px, letterSpacing: 0px }
  headline-small: { fontFamily: Roboto, fontSize: 24px, fontWeight: 400, lineHeight: 32px, letterSpacing: 0px }
  title-large: { fontFamily: Roboto, fontSize: 22px, fontWeight: 400, lineHeight: 28px, letterSpacing: 0px }
  title-medium: { fontFamily: Roboto, fontSize: 16px, fontWeight: 500, lineHeight: 24px, letterSpacing: 0.2px }
  title-small: { fontFamily: Roboto, fontSize: 14px, fontWeight: 500, lineHeight: 20px, letterSpacing: 0.1px }
  body-large: { fontFamily: Roboto, fontSize: 16px, fontWeight: 400, lineHeight: 24px, letterSpacing: 0.5px }
  body-medium: { fontFamily: Roboto, fontSize: 14px, fontWeight: 400, lineHeight: 20px, letterSpacing: 0.2px }
  body-small: { fontFamily: Roboto, fontSize: 12px, fontWeight: 400, lineHeight: 16px, letterSpacing: 0.4px }
  label-large: { fontFamily: Roboto, fontSize: 14px, fontWeight: 500, lineHeight: 20px, letterSpacing: 0.1px }
  label-medium: { fontFamily: Roboto, fontSize: 12px, fontWeight: 500, lineHeight: 16px, letterSpacing: 0.5px }
  label-small: { fontFamily: Roboto, fontSize: 11px, fontWeight: 500, lineHeight: 16px, letterSpacing: 0.5px }
rounded:
  none: 0px
  extra-small: 8px
  small: 12px
  medium: 16px
  large: 24px
  extra-large: 32px
  full: 9999px
spacing:
  x0: 0px
  x2: 2px
  x4: 4px
  x8: 8px
  x12: 12px
  x16: 16px
  x24: 24px
  x32: 32px
  x48: 48px
  page: 16px
  thread-indent: 10px
# END GENERATED
components:
  button-primary:
    backgroundColor: "{colors.light.primary}"
    textColor: "{colors.light.on-primary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    height: 48px
  floating-button:
    backgroundColor: "{colors.light.primary-container}"
    textColor: "{colors.light.on-primary-container}"
    typography: "{typography.label-large}"
    rounded: "{rounded.large}"
    height: 56px
  action-sheet:
    backgroundColor: "{colors.light.surface-container-low}"
    textColor: "{colors.light.on-surface}"
    typography: "{typography.body-large}"
    rounded: "{rounded.extra-large}"
  post-card:
    backgroundColor: "{colors.light.surface}"
    textColor: "{colors.light.on-surface}"
    typography: "{typography.title-medium}"
    padding: "{spacing.x16}"
  post-card-read:
    backgroundColor: "{colors.light.surface}"
    textColor: "{colors.light.on-surface-read}"
    typography: "{typography.title-medium}"
  post-meta:
    backgroundColor: "{colors.light.surface}"
    textColor: "{colors.light.on-surface-variant}"
    typography: "{typography.label-medium}"
  row-selected:
    backgroundColor: "{colors.light.secondary-container}"
    textColor: "{colors.light.on-secondary-container}"
  vote-score-up:
    backgroundColor: "{colors.light.surface}"
    textColor: "{colors.light.upvote}"
    typography: "{typography.label-large}"
  vote-score-down:
    backgroundColor: "{colors.light.surface}"
    textColor: "{colors.light.downvote}"
    typography: "{typography.label-large}"
  swipe-upvote:
    backgroundColor: "{colors.light.upvote}"
    textColor: "{colors.light.on-upvote}"
  swipe-downvote:
    backgroundColor: "{colors.light.downvote}"
    textColor: "{colors.light.on-downvote}"
  swipe-save:
    backgroundColor: "{colors.light.save}"
    textColor: "{colors.light.on-save}"
  swipe-reply:
    backgroundColor: "{colors.light.reply}"
    textColor: "{colors.light.on-reply}"
  swipe-collapse:
    backgroundColor: "{colors.light.collapse}"
    textColor: "{colors.light.on-collapse}"
  comment:
    backgroundColor: "{colors.light.surface}"
    textColor: "{colors.light.on-surface}"
    typography: "{typography.body-medium}"
    padding: "{spacing.x12}"
  media-chip:
    backgroundColor: "{colors.light.inverse-surface}"
    textColor: "{colors.light.inverse-on-surface}"
    typography: "{typography.label-medium}"
    rounded: "{rounded.small}"
  error-state:
    backgroundColor: "{colors.light.surface}"
    textColor: "{colors.light.on-surface}"
    typography: "{typography.body-large}"
    padding: "{spacing.x32}"
---

# Orbit design system

This file is the human-readable spec. Values live in [`orbit.tokens.json`](orbit.tokens.json)
(W3C Design Tokens, 2025.10 format), and the build turns them into `OrbitTokens` in
`:core:designsystem`. The token block in the front matter above is generated, so edit the JSON and run
`./gradlew :core:designsystem:updateDesignMd`. Every compile re-checks both files: broken or circular
references, orphaned primitives, WCAG contrast pairs, colors whose hex and OKLCH values disagree, and
this file's references and sync all fail the build. Component states and ergonomics are audited in
[`AUDIT.md`](AUDIT.md).

The layout follows the [design.md](https://github.com/google-labs-code/design.md) format, so
`npx @google/design.md lint design/DESIGN.md` works too. It reports no errors; its "orphaned token"
warnings list the roles no component in the front matter uses, which is expected for a full Material
scheme.

## Overview

Orbit is a fast, tactile reader for Reddit. It copies Apollo's behaviors (gestures, media viewer,
threaded comments) and none of its look. The look is **Material 3 Expressive**.

The behaviors come from the project's Apollo checklist; this file decides how they look and feel. Where
the two meet (which actions are swipes, what a menu holds, where floating buttons sit) the checklist
wins.

Personality, in three words: **quick, tactile, content-first.**

- **Content is the hero.** Posts, images and comments carry the color. Chrome (bars, sheets, lists)
  stays on neutral surfaces so a busy feed reads calmly.
- **Expressive where you act, quiet where you read.** Votes, swipes, saves, refresh, the floating
  buttons and loading are where shape, spring motion, color and haptics show up. Reading surfaces don't
  animate for their own sake.
- **One hand, bottom first.** Frequent actions are swipes, floating buttons or the navigation bar, and
  menus open as bottom sheets. The top bar is for the title and a couple of triggers.
- **Respect the platform.** Material You dynamic color is one switch away on Android 12+ (Settings ›
  Wallpaper colors, off by default so the Orbit palette shows). Orbit's palette is also the desktop
  look, and Orbit's semantic colors (votes, actions, rails) stay constant either way so muscle memory
  holds.

Color balance follows 60/30/10: neutral surfaces about 60%, surface containers and media about 30%,
accents (primary, vote and action colors) about 10%.

## Colors

Primitives are tonal palettes defined in OKLCH, keyed by tone (CIELAB L\*, as in Material's HCT), with
an sRGB hex fallback the app uses. Each palette has one hue and a chroma ceiling; a tone is that hue at
the OKLCH lightness whose L\* equals the tone, with chroma reduced until it fits sRGB. The lint checks
that every hex matches its OKLCH components and that every key matches its color's L\*. App code never
touches primitives (`color.palette.*` is not exported); it uses roles.

| Palette | Hue | Used for |
| --- | --- | --- |
| violet | OKLCH 295 | primary, brand |
| apricot | 55 | secondary |
| lagoon | 185 | tertiary |
| neutral / neutralVariant | 295, low chroma | surfaces, text, outlines |
| error | 27 | errors, destructive actions |
| ember, periwinkle, clover, sky, bark | 42, 275, 150, 245, 60 | upvote, downvote, save, reply, collapse |
| rail1 to rail7 | 25 to 320 | comment depth rails (Spectrum comments theme) |
| ocean1 to ocean7 | 165 to 315 | comment depth rails (Ocean comments theme) |

Roles come in three schemes: `light`, `dark`, and `darkPureBlack` (OLED; only surfaces change, to true
black). Material roles use Material's standard tone mapping: for example `{color.scheme.light.primary}`
is violet 40 and `{color.scheme.dark.primary}` is violet 80.

Orbit adds semantic roles that Material doesn't have:

| Role | Light / dark tone | Rule |
| --- | --- | --- |
| `upvote`, `downvote`, `save`, `reply`, `collapse` | 45 / 80 | Tint for icons and the vote score, and the swipe fill. At least 4.5:1 on `surface`, 3:1 on `surfaceContainerHigh`. |
| `onUpvote` and friends | 100 / 20 | Icon on that fill. At least 4.5:1. |
| `rail1` to `rail7` | 55 / 70 | Comment depth rails (wrap after 7). At least 3:1 on `surface`. |
| `oceanRail1` to `oceanRail7` | 55 / 70 | The same, for the Ocean comments theme. |
| `onSurfaceRead` | 45 / 65 | Title of a post you have read. Dimmer than secondary text but still 4.5:1 on `surface`. Don't dim with alpha. |

States that Material roles already cover, so every screen uses the same one:

| Meaning | Role |
| --- | --- |
| Links, domains, subreddit names, the original poster's name, unread dot, video progress | `primary` |
| Secondary text and metadata | `onSurfaceVariant` |
| Selected row in a two-pane list | `secondaryContainer` with `onSecondaryContainer` |
| The comment a link or inbox reply points at | `primaryContainer` at 45% over `surface` |
| Comment that is new since your last visit | `tertiaryContainer` at 35% over `surface` |
| Errors, suspended or blocked accounts, destructive actions | `error` |
| Your message bubble, their message bubble | `primaryContainer`, `surfaceContainerHigh` |
| Labels over media in the feed (play badge, GIF, image count) | `inverseSurface` at 80% with `inverseOnSurface` |
| Swipe row before an action arms | `surfaceContainerHighest` with `onSurfaceVariant` |

Contrast rules checked by the build:

- Text roles (`on*`, `onSurfaceVariant`) reach 4.5:1 on their container and on every surface container.
- `primary` and `outline` reach 3:1 on every surface (non-text UI, WCAG 1.4.11).
- Vote and action colors reach 4.5:1 on `surface`, since the score is text.

Theme settings map onto the tokens: Light, Dark or System picks the scheme, Pure Black swaps `dark` for
`darkPureBlack` (under wallpaper colors it swaps in that scheme's background and surface roles), and
Wallpaper colors turns Material You on (`OrbitTheme(darkTheme, dynamicColor, pureBlack)`). Comments theme picks the set of seven rails (`OrbitTheme(commentsTheme = ...)`, `CommentsTheme` in `:core:model`): Spectrum (`rail*`) or Ocean (`oceanRail*`). Under dynamic color, Material
roles come from the wallpaper; Orbit's semantic roles stay fixed and still pass, because Material keeps
surfaces at the same tones.

In code: `MaterialTheme.colorScheme.*` for Material roles, `OrbitColors.*` for Orbit roles. Never write a
`Color(0x…)` literal in a feature. The one exception is the media viewer, whose scrim and overlays are
black and white on purpose because they sit on arbitrary photos.

## Typography

The Material 3 type scale, in sp, on the platform sans (Roboto on Android). Tokens:
`{typescale.titleMedium.size}` and so on; Compose reads them through `MaterialTheme.typography`.

| Use | Style |
| --- | --- |
| Post title in the feed | `titleMedium` in Large cards, `titleSmall` in Compact rows; semibold until read |
| Post title on the post page | `headlineSmall` |
| Comments | `bodyMedium` |
| Self-post body | `bodyLarge` |
| Metadata (subreddit, author, age) | `labelMedium` on `onSurfaceVariant` (`labelLarge` in the post header) |
| Vote score | `labelLarge` (`labelMedium` in dense rows), tinted by vote |
| Screen titles | Whatever the app bar sets; don't override it |

Use M3 Expressive's emphasized styles (`*Emphasized`) for a single focal element per screen, such as a
profile name or an empty-state headline, never for running text. Don't set font sizes inline. Text size
follows the system font scale; an in-app text size setting should scale the whole theme (font scale at
the theme root), not individual styles. Let rows grow rather than clip at 200%.

## Layout

An 8dp grid with a 4dp half step: `{space.x4}`, `{space.x8}`, `{space.x12}`, `{space.x16}`,
`{space.x24}`, `{space.x32}`, `{space.x48}`. `{space.x2}` is only for hairline nudges. The page gutter
is `{space.page}` (16dp), comments indent `{space.threadIndent}` per depth with a `{size.rail}` rail.

- Touch targets are at least `{size.touchTarget}` (48dp), even when the glyph is 18 or 24dp. Material
  components reserve that space for you. Compose also widens the tap area of a small `clickable`
  invisibly, which makes neighbors overlap, so r/ and u/ links use `OrbitTextLink`: `LinkReach.Slot`
  (its own 48dp slot) where links sit side by side with nothing tappable behind them, and the default
  `LinkReach.Inline` (text plus 4dp, no widening) inside a tappable row, so taps beside it reach the row.
- Adaptive: list-detail screens are an `OrbitListDetail`, where back closes the open detail first. Compact windows
  get a bottom navigation bar; medium and expanded get a rail and list-detail panes. Single-pane content
  caps at `{size.contentMaxWidth}`.
- Thumb zone: on a phone the bottom third is easy, the middle is fine, the top corners are a stretch.
  The frequent actions are swipes and the navigation bar. Floating buttons (Hide Read on feeds, the jump
  button on comments) sit at the bottom. A menu's trigger may live in the top bar, but its choices open
  in a bottom sheet.

## Elevation & Depth

Depth is tonal, not shadowed. Stack surfaces with `surfaceContainerLowest` to `surfaceContainerHighest`
and use `{elevation.level0}` to `{elevation.level5}` (0, 1, 3, 6, 8, 12dp) only where a component's
Material default asks for it (floating buttons, menus, sheets). Posts in the feed are flat on `surface`,
separated by a hairline divider (`surfaceContainerHighest` in the feed, `outlineVariant` where a
stronger line is needed). In `darkPureBlack`, containers step up from true black so sheets and menus
still separate.

## Shapes

Rounder than baseline, per M3 Expressive: `{shape.corner.extraSmall}` 8, `{shape.corner.small}` 12,
`{shape.corner.medium}` 16, `{shape.corner.large}` 24, `{shape.corner.extraLarge}` 32, and
`{shape.corner.full}` for pills. Media in the feed uses `large`; sheets and dialogs use `extraLarge`
top corners; chips and buttons are pills. Use shape change as feedback: pressed buttons and toggles
morph (M3E button shapes, `IconToggleButton` shapes) instead of only changing color.

## Motion

Use `MaterialTheme.motionScheme` (Orbit sets `MotionScheme.expressive()`): spatial specs for things that
move or resize, effects specs for color and opacity. Fast specs for small feedback (vote, toggle), default
for component changes, slow for screen-level transitions. Don't hand-roll `tween` durations.
In code, read them through `OrbitMotion` (`:core:designsystem`), and give lazy list rows
`animateListItem()` so removals and inserts move instead of jumping.

- Vote and save: the icon springs (slight overshoot) and the count animates; a haptic tick confirms.
- Swipe actions: the fill crossfades between short and long actions, the icon scales up when an action
  will fire, and a haptic tick marks each threshold.
- Loading: the M3E `LoadingIndicator` (morphing shape) for a screen, the wavy progress bar for inline
  progress. Never a bare spinner. A button waiting on its own action adds nothing: its label or icon dims and light
  sweeps across it (`loading = true`), so it still says what it's doing and keeps its size.
- Bars: app bars collapse with the scroll. With Hide Bars on Scroll, the top bar and the navigation bar
  slide away together and come back on the first upward scroll.
- Media viewer: drag to dismiss follows the finger 1:1 and the scrim fades with distance; release
  springs back or out.
- Video controls: the part that has played is a wave (`OrbitScrubBar`) that rolls while the video plays and goes flat
  when it pauses or a finger takes the playhead. During a scrub everything but the bar and the time above the finger
  fades out. The bar is `primaryFixedDim`, light in both themes, as it always sits on a darkened picture. Buttons over
  media are see-through circles with white icons (`OrbitGlassIconButton`). A double tap on a video's left or right
  third skips 10 seconds, with a tick and no badge: the playhead is what moves, and the bar shows for it. Only a pinch zooms.
  Three seconds after the last touch the controls fade out by themselves while a video plays (`ControlsTimeout`), a little
  softer than after a tap. They stay while it's paused or loading, while a finger is down, a menu is open or something is
  saving, and with a screen reader on.
- Albums: "2 / 5" (`PageCount`) sits at the top with the controls. With the controls hidden it still shows while a swipe
  turns the page and for a moment after.
  The viewer has no overflow menu: Save is its one action button and shows its own progress; sharing and the browser are
  in the media's hold menu.
- Folding and unfolding (and a window crossing the same width): what's open stays open, and the whole layout moves
  once (`FoldMotion`). Slide open is the default: the list and rail slide in from the left as the open post moves
  aside, and back. Settle in, Open like a book and None are in Settings › Appearance. Folding is a little quicker
  than unfolding, and turning back half way carries on from there. Nothing resizes on the way.
- Respect "Remove animations": springs settle instantly when animator scale is 0.

## Voice & Content Strategy

Short, plain, and specific. Sentence case everywhere. Errors say what happened and what to do: "Couldn't
load r/android. Check your connection and try again." Empty states say what would appear and how to get
it there. Buttons are verbs ("Try again", "Sign in", "Post"). Confirmations are one or two words in a
snackbar ("Saved", "Posted") with the next step as its action. No blame.

## Components

The front matter's `components` block lists the token pairings. Shared components live in
`:core:designsystem`:

- **SwipeActions**: four slots (short and long, each side). Fills use the action colors; icons use the
  matching `on*` color, picked automatically (`OrbitColors.contentColorFor`).
- **VoteControls**: `IconToggleButton`s (48dp targets) with the score between them, tinted by vote.
- **LoadingState / ErrorState / EmptyState**: the three non-content states every list screen needs.
- **Thread rails**: `OrbitColors.rail(depth)`, `{size.rail}` wide; the set follows Settings › Comments theme.
- **Choice groups** (`OrbitChoiceGroup`): one connected control, not separate pills. Segments meet, only
  the two outer ends are rounded (`{shape.corner.full}`), and every seam is one soft S running the full
  height of the control (`{size.squiggleAmplitude}` swing, `{size.squiggleStroke}` line). The soft S is
  for groups of up to four options; longer groups use straight separators and edges.
  The selected segment fills with `primary` up to squiggly edges. On a tap the fill stretches to the new
  segment (leading edge on the fast spatial spec, trailing edge on the default one) while the squiggles swell
  and ripple, then settle on the fast spatial spec.
- **Tabs** (`OrbitTabRow`, profile sections, inbox boxes): a scrolling row with a plain `primary` underline
  (`{size.tabIndicatorHeight}`, top corners rounded) under the selected label, and a section divider below.
  On a tap the underline stretches to the new label, both edges on the fast spatial spring with the trailing
  one a little softer, so they move nearly together. Labels go from `onSurfaceVariant` to `primary` as the
  underline covers them. No wiggle or squiggle: tabs are switched often.
- **App bars**: `LargeFlexibleTopAppBar` that collapses on scroll, or a single-row `TopAppBar` that
  slides away when Hide Bars on Scroll is on. A feed's title is also its Jump Bar trigger. Keep to two
  actions; everything else goes in the screen's ••• sheet.
- **Action sheets**: every ••• menu, long-press menu and sort picker is a modal bottom sheet of icon
  rows, in the checklist's order. Follow-up choices (time range, delete confirmation, saved category)
  open as a second sheet, and toggle rows flip their label (Save, Unsave). On compact windows, don't
  use dropdown menus anchored to the top bar.
- **Floating buttons**: Hide Read on feeds (extended) and the jump button on comments (position is the
  user's choice, bottom end by default). They sit above the navigation bar and never cover the last row.
- **Navigation**: `NavigationSuiteScaffold` with five destinations (Posts, Inbox, Profile, Search,
  Settings): a bottom bar on phones, a rail on larger windows.
- **Snackbars** for confirmations and undo (hide, save, unsubscribe). "Saved" offers the category
  picker; "Posted" opens the post.
- **Pull to refresh** with the expressive indicator.

Every interactive component defines enabled, pressed, focused, disabled and loading states (via
Material's defaults unless noted), and every content screen defines loading, empty, error and content.

## Do's and Don'ts

- Do read colors from `MaterialTheme.colorScheme` and `OrbitColors`; don't write color literals in
  features.
- Do show a read post with `OrbitColors.OnSurfaceRead`; don't lower a text color's alpha to dim it.
- Do use `Dimens` (backed by `OrbitTokens`) for spacing and sizes; don't invent off-grid values.
- Do keep tap targets at 48dp or more; don't shrink an `IconButton` below its default.
- Do open menus as bottom sheets with icon rows; don't add a third action to a top bar.
- Do use motion scheme springs; don't hard-code durations.
- Do give every list screen loading, empty and error states; don't leave a blank screen.
- Don't copy Apollo's icons, colors or layouts; copy its behaviors.
