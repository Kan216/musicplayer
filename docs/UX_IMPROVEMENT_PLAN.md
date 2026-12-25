# Sonora — UI/UX Improvement Plan

**Date:** 2026-12-21 · **Scope:** Android app (Jetpack Compose), all tabs + overlays
**Method:** a structured design critique (first impression, usability, hierarchy, consistency) combined with a
WCAG 2.1 AA accessibility audit. It's based on the Compose source and the theme tokens; I computed contrast
ratios from the actual colour values. It isn't based on screenshots of the app or on screen-reader testing on a
device. Phase 0 of the roadmap covers that verification.

---

## 1. Overall impression

Sonora already looks premium: a consistent dark palette, two well-paired typefaces, artwork-tinted gradients, and
an adaptive layout that switches between a navigation rail and a bottom bar. The visual base is strong.

**The biggest opportunity is structure and inclusiveness:**

- Navigation doesn't behave the way Android users expect.
- Some interactions give no feedback.
- The app has almost no accessibility semantics. Screen-reader users would struggle to use it.

### What works well

- **Coherent token system:** `Color.kt`, `Type.kt` and `Shapes` are centralised, and almost no colours are
  hard-coded in screens.
- **Strong text contrast:** primary text is 15+:1, secondary text 6.0–7.8:1, and emerald on the background 12:1.
  These pass AA comfortably.
- **Adaptive layout:** a NavigationRail at ≥840dp, a content width cap at 880dp, and edge-to-edge insets handled
  through `safeDrawing`.
- **Clear player:** the mini player has a live progress line and artwork-accent tinting. Now Playing has the
  expected controls, plus queue and lyrics modes.
- **Buttons alongside gestures:** the artwork swipe for next/previous also has visible buttons, which is good for
  accessibility.
- **Testability:** `testTag`s are used consistently, so UI tests are cheap to add.
- **Downloads tab (new):** the clearest flow in the app. It has a single primary action, live status, and
  recovery actions.

---

## 2. Findings

Severity: 🔴 Critical (blocks a task or a group of users) · 🟡 Moderate (friction or confusion) · 🟢 Minor (polish)

### 2.1 Usability

| # | Finding | Severity | Recommendation |
|---|---------|----------|----------------|
| U1 | Pressing **Back on a non-Home tab exits the app**. `SonoraApp` has no `BackHandler` for tabs. Android convention is to return to the start tab first. | 🔴 | Add `BackHandler(enabled = currentTab != HOME)` that switches to Home. |
| U2 | **Scroll position is lost when switching tabs.** Each tab's `LazyColumn` leaves composition, so the user lands back at the top every time. | 🟡 | Hoist one `rememberSaveable(saver = LazyListState.Saver)` per tab, or migrate to Navigation Compose with `saveState`/`restoreState`. |
| U3 | **Playing a saved YouTube link silently switches mode.** Music is paused and a full-screen browser opens. Users expect "play" to play. | 🟡 | Show a clear "Opens in YouTube" affordance on the row (icon plus label). Offer **Download for offline** as the main action on YouTube rows. |
| U4 | **Lyrics are labelled "SYNCED · TAP TO SEEK"**, but the active line is estimated from playback percentage (`progressFraction * lines.size`). That isn't real sync, so the label promises something the feature doesn't do. | 🟡 | Rename to "Lyrics". Support real `.lrc` timestamps when they're available and only show "Synced" then. |
| U5 | **The artwork swipe gives no visual feedback.** Nothing moves during the drag, and the 120px threshold is invisible. Users won't discover the gesture or trust it. | 🟡 | Translate and fade the artwork with the drag, snap back below the threshold, and add a light haptic tick on commit. |
| U6 | **The mini player only responds to taps.** Swiping up to expand and swiping sideways to skip are standard music-app patterns, and they're missing. | 🟢 | Add vertical-drag-to-expand and horizontal swipe to skip, keeping the buttons. |
| U7 | **Settings are only reachable from the Home header gear.** They can't be found from Library or Downloads. | 🟢 | Add a settings entry to the Library header as well, or a profile/avatar menu shared by all tabs. |
| U8 | **No first-run guidance.** The YouTube download, Share → Sonora and import features can't be discovered until users stumble on them. | 🟡 | Add a dismissible 3-card intro on Home ("Import your files", "Download from YouTube", "Share links to Sonora"). |
| U9 | **Local search filters on every keystroke and shows nothing while waiting.** This is fine now, but it will get slow with large libraries. | 🟢 | Debounce by about 150 ms in the ViewModel and move filtering to Room `LIKE` queries. |
| U10 | **The Library has 7 filter chips in a horizontal row.** "YouTube" and "Local" are source filters mixed in with content types. | 🟢 | Split into two groups: a type group (Playlists, Liked, Albums, Artists) and a source group (All, On device, YouTube). |

### 2.2 Visual hierarchy

- **What draws the eye first:** the greeting on Home (`displaySmall`, 32sp) on an artwork-tinted gradient.
  That's good for mood, but the gradient stays the same colour all day. Making it change with the time of day
  or with the current track would make it feel alive.
- **Reading flow:** Home goes Quick Access → Continue → Recent → Popular → Recommended. Five similar carousels in a
  row make the page monotonous. Use one hero "Continue listening" card and limit the page to about 3 rails.
- **Emphasis problems:**
  - The tiny "SONORA" wordmark (11sp, emerald) competes with the greeting for the brand colour. Drop it, or
    make it neutral.
  - In Now Playing, the header's tappable album title has no visual cue that it can be tapped. Add a chevron, or
    use the primary colour on press.
  - `labelSmall` (10sp) carries meaningful information in 32 places, including quality badges and download
    status. That text is too small to be secondary information that matters.

### 2.3 Consistency

| Element | Issue | Recommendation |
|---------|-------|----------------|
| Corner radii | Screens use ad-hoc 6/8/10/12/14/16/20/24/28dp radii instead of `MaterialTheme.shapes`. | Map each one to a token: small 10, medium 14, large 20, extraLarge 28. Lint for raw `RoundedCornerShape(` in screens. |
| Borders | `Color.White.copy(alpha = 0.06/0.08/0.10/0.12f)` is repeated about 30 times. | Add `SonoraTokens.borderSubtle` and `borderStrong` (or use `outlineVariant`). |
| Spacing | Screen gutters mix 8, 12, 16 and 20dp. Section gaps are 16, 18, 20 or 24. | Define a spacing scale (4/8/12/16/20/24/32), a gutter of 20, and a section gap of 24. |
| Coral (`tertiary`) | Used for destructive actions, error text, YouTube badges, liked hearts and the "bundled" storage segment. That's too many meanings for one colour. | Keep coral for **like** and **YouTube**. Add an `error` role (a distinct red) for destructive actions and failures. |
| Empty states | Each screen builds its own (`LibraryEmptyHint`, the Downloads empty state, the Explore no-results text). | Use one `EmptyState(icon, title, body, action)` component. |
| Section headers | Most screens use `SectionHeader`, but Downloads and Explore use raw `Text(titleLarge)` rows with their own actions. | Use `SectionHeader(actionLabel=…)` everywhere. |
| Strings | Most UI copy is hard-coded in Kotlin instead of `strings.xml`. | Move it to resources; this is a prerequisite for translation. |

### 2.4 Accessibility (WCAG 2.1 AA)

**Summary:** 14 issues · 🔴 3 critical · 🟡 7 major · 🟢 4 minor

#### Colour contrast (computed from theme tokens)

| Element | Foreground | Background | Ratio | Required | Pass? |
|---------|-----------|------------|-------|----------|-------|
| Primary text | `#F5F7FA` | `#0A0B0E` | 18+:1 | 4.5:1 | ✅ |
| Secondary text | `#9AA3B5` | `#0A0B0E` | 7.76:1 | 4.5:1 | ✅ |
| Secondary text on cards | `#9AA3B5` | `#212530` | 6.04:1 | 4.5:1 | ✅ |
| Emerald accent text | `#2CE5A7` | `#0A0B0E` | 12.06:1 | 4.5:1 | ✅ |
| Label on primary button | `#041C13` | `#2CE5A7` | 10.90:1 | 4.5:1 | ✅ |
| Coral text on its container | `#F26B8A` | `#351720` | 5.60:1 | 4.5:1 | ✅ |
| Muted text token (currently unused) | `#687082` | `#181B23` | 3.47:1 | 4.5:1 | ❌ Don't use it for body text |
| Disabled icon (40% secondary) | blended | `#0E1015` | 2.17:1 | n/a (disabled) | ⚠️ Fine for disabled, but the browser's **Save** and **Download** buttons look disabled until a video loads, with no explanation |
| Text-field outline, unfocused (8% white) | blended | `#181B23` | 1.25:1 | 3:1 (1.4.11) | ❌ |
| Card / mini player border (8–12% white) | blended | bg | 1.25–1.34:1 | n/a if decorative | ⚠️ |

#### Findings

| # | Issue | WCAG | Severity | Recommendation |
|---|-------|------|----------|----------------|
| A1 | **No semantics anywhere** (`grep semantics` finds 0 uses). A track row is a clickable row containing a separate like button and a more button. TalkBack reads it as fragments ("Song", "Artist", "Like track", "More options") with no grouping or state. | 4.1.2, 1.3.1 | 🔴 | Use `Modifier.semantics(mergeDescendants = true)` on rows. Expose like and more as `customActions`. Set `stateDescription` for liked, playing and downloaded. |
| A2 | **The Now Playing slider has no description or value text.** TalkBack announces a bare percentage. | 4.1.2 | 🔴 | Add `semantics { contentDescription = "Seek"; stateDescription = "1:23 of 3:45" }` and `setProgress` for accessibility actions. |
| A3 | **No headings.** Section titles aren't marked as headings, so screen-reader users can't jump between sections. | 1.3.1, 2.4.6 | 🔴 | Add `Modifier.semantics { heading() }` in `SectionHeader` and on screen titles. |
| A4 | **10sp text (`labelSmall`) carries information**: quality badges, download status, the engine status line. | 1.4.4 / readability | 🟡 | Make the smallest informative style 12sp. Reserve 10–11sp for purely decorative text. |
| A5 | **Inputs have 1.25:1 outlines** (Explore search, YouTube search, download link). | 1.4.11 | 🟡 | Raise unfocused outlines to at least `#5A6273` (≈3:1) or use a filled field with a 3:1 indicator line. |
| A6 | **Text doesn't scale well.** Fixed heights and `maxLines = 1` everywhere mean titles truncate badly at 200% font scale. The mini player and nav can clip. | 1.4.4 | 🟡 | Test at fontScale 2.0. Use `heightIn(min=)` instead of `height()`. Allow 2 lines for titles in lists at large scales. |
| A7 | **Icon-only toggles don't announce state**: shuffle, repeat, and the YouTube / YT Music mode pills. | 4.1.2 | 🟡 | Use `Modifier.toggleable` or `selectable` with `role = Role.Switch/Tab`, and set `stateDescription` (for example "Repeat one"). |
| A8 | **Several actions are gesture-only**: the artwork swipe (buttons exist, ✓), the clickable album title (no visible affordance), and download-queue rows (tap to play only when completed). | 2.5.1, 3.2.4 | 🟡 | Give each one a visible button or an `onClickLabel` ("Open album"). |
| A9 | **Decorative and meaningful images are mixed together.** There are 15 `contentDescription = null` uses (most are fine). Artwork in lists announces "Album artwork" on every row, which is redundant. | 1.1.1 | 🟡 | Set list artwork to `null` (the row label already identifies the track). Keep a description only on the Now Playing artwork. |
| A10 | **Some state is shown only by colour**: the current track is shown by emerald title colour, and the downloaded state by a badge colour. | 1.4.1 | 🟡 | Pair each with an icon (the equaliser icon already exists for playing ✓) and with `stateDescription`. |
| A11 | **Touch targets:** most targets use `IconButton` (48dp ✓). The browser back/forward buttons are now 40dp, and the mode pills are about 28dp tall. | 2.5.5 (AAA) / Material 48dp | 🟢 | Use `minimumInteractiveComponentSize()` on pills. Bring back/forward back to 48dp and drop a label if space is tight. |
| A12 | **Snackbars disappear in about 4s.** Important results such as "Download failed: …" can be missed. | 2.2.1 | 🟢 | Use `SnackbarDuration.Long` for errors, add a **Retry** action, and keep a persistent record (the download queue already does this ✓). |
| A13 | **Not all animations respect reduced motion.** Most Compose animations follow the system animator scale; check the custom slides and the shadow pulse. | 2.3.3 (AAA) | 🟢 | Verify with "Remove animations" turned on. |
| A14 | **No light or high-contrast option.** | — | 🟢 | Optional: a "Higher contrast" setting that raises borders and secondary text. |

#### Screen reader: expected vs current (from code)

| Element | Should announce | Currently (inferred) |
|---------|-----------------|----------------------|
| Track row | "Midnight Drive, Kael Voss, playing, liked. Actions available" | Separate focus stops: title, artist, badge, "Like track", "More options" |
| Seek slider | "Seek, 1:23 of 3:45, adjustable" | "Slider, 37 percent" |
| Repeat button | "Repeat, one, button" | "Cycle repeat mode" (no state) |
| Downloads tab with badge | "Downloads, 2 active downloads, tab, 4 of 4" | ✅ Label done in this PR; tab role and position come from `NavigationBarItem` |

---

## 3. Prioritised roadmap

Effort: **S** ≤ ½ day · **M** 1–2 days · **L** 3–5 days

### Phase 0 — Verify (S) ◐ Partly automated

- ✅ `ScreenshotTest` (Robolectric native graphics) renders Home, first-run Home, Explore, Library, Downloads
  and Now Playing at font scale 1.0 and 2.0 on every CI run. The PNGs and an accessibility report are uploaded
  as the `SONORA-ui-screenshots` artifact. A manual run (`log_screenshots: true`) also prints JPEG previews
  to the job log.
- ✅ The same test fails if any clickable element has no accessible label, and it lists touch targets under 48dp.
  The latest run found 0 unlabeled controls and 0 small on-screen targets.
- ☐ Still to do on a device: a TalkBack walkthrough of the four core tasks, "Remove animations", and Accessibility Scanner.

### Phase 1 — Critical fixes and quick wins (1 sprint) ✅ Implemented

> All Phase 1 items are implemented. `AccessibilitySemanticsTest` (Robolectric) checks the track-row,
> heading and spoken-duration semantics in CI. A device TalkBack pass (Phase 0) is still recommended.

| Item | Findings | Effort | Done when |
|------|----------|--------|-----------|
| Tab back behaviour: Back goes to Home, then exits | U1 | S | UI test: on Library, Back lands on Home |
| Headings in `SectionHeader` and screen titles | A3 | S | TalkBack headings navigation lists every section |
| Merged, actionable track rows (`TrackRowItem`) | A1, A9, A10 | M | Each row is one focus stop with like, more and add-to-queue custom actions |
| Seek slider and toggle semantics | A2, A7 | S | The slider announces elapsed/total time; shuffle and repeat announce their state |
| Minimum informative text 12sp; input outlines ≥ 3:1 | A4, A5 | S | Contrast table updated, all ✅ |
| Rename "SYNCED" lyrics to "Lyrics" | U4 | S | No false claim of sync |
| Error snackbars long, with Retry | A12 | S | A failed download shows a Retry action |

### Phase 2 — Core UX (1–2 sprints) ✅ Implemented

> Per-tab scroll is kept with a saved `LazyListState` per tab; re-tapping a tab scrolls to the top.
> YouTube rows show "Opens in YouTube" and a Download button, with progress and a TalkBack action.
> Swipe gestures follow the finger, give a haptic on skip, and always have a button alternative.

| Item | Findings | Effort |
|------|----------|--------|
| Keep scroll and tab state (Navigation Compose with type-safe routes, or saved `LazyListState` per tab) | U2 | M |
| YouTube rows: "Opens in YouTube" label, with Download as the main action | U3 | S |
| Artwork drag feedback and haptics; mini player swipe to expand or skip | U5, U6 | M |
| First-run intro cards (dismissible, saved in DataStore) | U8 | S |
| Simplify Home: one hero "Continue" card and 3 rails | Hierarchy | M |
| Library filters split into type and source | U10 | S |
| Large-font layout pass (`heightIn`, 2-line titles) | A6 | M |

### Phase 3 — Design-system hardening and polish ✅ Implemented (copy migration partial)

> `SonoraSpacing`/`SonoraShape` live in `ui/theme/Tokens.kt`, and a CI step rejects raw
> `RoundedCornerShape(<n>.dp)` outside the theme. Failures and destructive actions use the new `error` role.
> Higher contrast is a Settings switch. `LrcParser` handles timestamps and `[offset]`, and the badge reads
> "Synced" only for real LRC. Screen titles, the intro, settings and empty states are in `strings.xml`.
> Older in-screen copy still needs migrating.


| Item | Effort |
|------|--------|
| `SonoraTokens`: spacing scale, border colours, `error` role; replace raw radii, alphas and paddings | M |
| Shared `EmptyState` and `SectionHeader(action)` everywhere | S |
| Move UI copy to `strings.xml` (enables translation) | M |
| Real `.lrc` synced lyrics (when files exist) | M |
| Optional higher-contrast mode; dynamic Home gradient (time of day or current track) | M |
| Screenshot tests (Roborazzi) and Compose a11y checks in CI (`enableAccessibilityChecks()`) | M |

### Premium visual pass ✅ Implemented

- The bundled fonts were single Regular files, so no "Bold" ever rendered. They are replaced with Plus Jakarta Sans
  400–800 (OFL). Large titles are ExtraBold with tight tracking.
- Now Playing is led by the artwork: a blurred, enlarged cover backdrop (Android 12+; an accent gradient on older
  versions), artwork that springs back when paused, and white monochrome controls.
- Floating frosted mini player; the nav bar marks the selected tab by colour only; fewer competing accent colours.

---

## 4. How we'll measure success

- **Accessibility:** zero 🔴 findings, and Accessibility Scanner shows no errors on core screens. The four core
  tasks can be completed with TalkBack alone.
- **Task speed:** "paste a link to playing it offline" takes 2 taps after the download finishes (play from the
  queue row ✓). "Find a song to play it" stays under 3 taps.
- **Robustness:** layouts don't clip at fontScale 2.0 on a 360dp phone, and screenshot tests are green in CI.
- **Consistency:** no raw `RoundedCornerShape(`, `Color.White.copy(` or hard-coded strings in `ui/screens`
  (enforced by a simple CI grep or a lint rule).
