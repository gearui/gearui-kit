# Changelog

## [Unreleased]

- Breaking change for 2.0. Rename `GearImage` to `Image`, `GearLazyColumn` to
  `LazyColumn`, `GearLazyRow` to `LazyRow`, and `GearWindow` to `Window`.
  Rename `GearRuntime` and `LocalGearRuntime` to `WindowRuntime` and
  `LocalWindowRuntime`. Packages and parameters stay the same. Update imports,
  recompile consumers and alias native imports when both implementations are
  needed. See [the migration guide](docs/COMPONENT_NAMES_2.0.md).

- 2.0 branch updates KuiklyUI to 2.34.0 across Android, Web, iOS and OHOS.
  The Kotlin compiler and artifact suffixes remain unchanged.

Main is `1.1.0-beta1` (not published; consumed from source). The latest release on Maven
Central is 1.0.0.

- **1.1 feature freeze** — Runtime scope frozen at `da2909b`. See the
  [automated checks](docs/QUALITY_STATUS.zh-Hans.md#freeze-11). Signed device
  testing, physical performance runs and screen reader verification remain open.

- **Android** — the sample host now reuses nine-slice bitmaps for static
  default surface shadows. Other hosts can [opt in](./README.md#optional-android-shadow-cache).
  [Eight emulator runs](./docs/RELEASE_1.1_R4_SHADOW.json) showed lower application
  frame P95 with a small change in light shadow pixels. Display intervals varied.
  [PrivChat Settings](./docs/RELEASE_1.1_R4_PRIVCHAT.json) also showed lower
  application P95 after five minutes of emulator scrolling. Three of four
  isolated pairs regressed, so PrivChat limits reuse to debuggable hosts.
  Physical device performance and GPU memory remain unverified.
- **Card and surface rendering** — reuse the parent clip on unscaled cards,
  skip invisible border canvases and compute outer shadow bands once.
  [Android emulator traces](./docs/RELEASE_1.1_R4_DRAW.json) traced the repeated
  convex path work to shadows. Scroll P95 varied across runs.
- **List** now observes scroll position for overlay dismissal only while a
  scroll-dismissible overlay is active. [Android system traces](./docs/RELEASE_1.1_R4_SCROLL.json)
  show no consistent scrolling latency improvement on the emulator.
- **Android** — the Kit AAR now ships a [Baseline Profile](./gearui-kit/src/androidMain/baseline-prof.txt)
  for common row, text and Kuikly layout paths. With matching dex metadata,
  median Activity startup fell from 430.5 to 362.5 ms on the test emulator.
  [Fixed-gesture frame measurements](./docs/RELEASE_1.1_R4_ANDROID.json) showed
  no consistent P95 improvement. Physical device verification remains open.
- **Home and list performance** — reuse vector geometry within each App, skip
  idle scale animations on full-width rows and share one press timer between
  each cell and its separators. No public API changes.
- **1.1 validation** — compared sample `ddc92f7` with `v1.0.0` on the same
  [simulators](./docs/RELEASE_1.1_R4.json). Both platforms exceeded the startup
  target in that run. A [follow-up](./docs/RELEASE_1.1_R4_FOLLOWUP.json)
  launched iOS outside XCTest and recorded 629 ms before and 628 ms after
  the changes. Android startup and scrolling exceeded budget in that run.
  Automated checks cover editor isolation and restoration. Device performance,
  TalkBack and VoiceOver focus remain open. See the [acceptance record](./docs/QUALITY_STATUS.zh-Hans.md).
- **OpenHarmony** — added an isolated [SDK 26 sample build](./sample/ohosApp/README.md#openharmony-cli-build)
  and checks for the packaged Kotlin library, native dependencies, assets and
  ArkTS bytecode. The debug HAP is unsigned and has no device runtime evidence.
- **Editing** — prevent keystrokes from changing the page's Input or Textarea
  while a modal that dismisses the keyboard is open. Cancelling a swipe exit
  preserves the draft and allows editing to resume.
- **Android build** — pin D8/R8 9.6.3 in the main build to handle Kotlin 2.4
  metadata in the sample APK. App consumers control their own dex toolchain.
- **Web** — restored Compose JS 1.7.3 atomic reads under Kotlin 2.4.21.
  Web consumers must apply the [link workaround](./sample/jsApp/README.md#kotlin-2421-and-compose-js-173)
  in their executable module. Browser CI now exercises the editor, nested
  dialogs, keyboard focus and anchored overlays on the running sample.
- **Navigation and overlays** — a committed swipe now asks `onPopRequest(EdgeSwipe)`
  once. Resolve `Pending` with `confirmPendingPop()` or `cancelPendingPop()`. Rejected
  navigation keeps overlays open. Back hides the keyboard first, then handles one
  overlay at a time. Entry coroutines inherit the host dispatcher and are cancelled
  on removal. Reset and host detachment settle interrupted transitions without
  retaining a history of removed entries. See [1.1 verification](docs/RELEASE_1.1_TODO.zh-Hans.md).
- **Sheets follow iOS 26** (`BottomSheet` in all three forms, `Picker` / `DatePicker` /
  `TimePicker`, `Cascader`, `CalendarPopup`, the grid `ActionSheet`; APIs unchanged): one shared
  sheet — a rounded panel floating above the bottom edge, inset 8 from the sides, rising on the
  iOS sheet curve. The title bar is iOS's: the title centred, the description under it, a round
  × close button at its end (`showCancel` / `cancelText` now drive it; the full-width Cancel at
  the bottom is gone); pickers keep Cancel / title / OK, in the accent colour, OK bold.
  `BottomSheet` options are an inset-grouped list (52-tall rows on a card, hairlines, destructive
  in red). Drag to dismiss: on the grabber and title bar, and anywhere on a sheet whose content
  does not scroll; past a third of the height or on a fling it closes, otherwise it springs back;
  dragging up stretches against resistance; the scrim lightens with the drag.
  `CalendarPopup` now presents through the overlay system — it animates, and closes on Back.
  The list `ActionSheet` takes the same motion and stays undraggable (iOS action sheets are);
  its labels use the readable accent (`primarySoftForeground`).
- **Fix: opening an `AgentTrace` whose step held a `CodeBlock` crashed** (IllegalStateException):
  the step rail measured its row with IntrinsicSize, which lazy layouts (the code block's
  sideways scroll) refuse. The rail now measures the content and sizes the connector to it;
  steps also sit closer together.
- **Fix (iOS): the runtime safe area followed Kuikly's only on a page-size change.** Kuikly
  keeps `safeAreaInsets` in its own reactive property, not Compose state; on iOS the first
  frame reports 0 and the real insets arrive with the same page size, so the kit kept
  `bottom = 0` and a status-bar fallback for `top` for the life of the page. Bottom bars,
  sheets and action sheets sat on the home indicator. The runtime now observes the property.
  Expect iOS bottom chrome to move above the home indicator, and top chrome to the real
  inset (62pt on Dynamic Island phones, not 54).
- **`ActionSheet` list style follows iOS** (`UIAlertController` `.actionSheet`): actions in a
  rounded card inset 8 from the edges, 57-tall rows divided by hairlines, labels in the accent
  colour (destructive in red, disabled muted), the description as a small centred heading in
  the card, and Cancel on its own card in bold. It rises from the bottom and closes on Back or
  a tap outside; no grabber or drag. Rows are centred by default (`ActionSheetAlign.CENTER`);
  `LEFT` lines labels up behind a shared icon column. A long list scrolls only beyond 65% of
  the screen. The grid style is unchanged. New control token `actionSheetCardRow` (57, iOS).

- **New: `Haptics.selectionChanged()`** (`com.gearui.system`): the platform's lightest
  "moved one step" tap, following the user's touch-feedback setting. iOS needs nothing; an
  Android host registers `Haptics.host = AndroidHapticFeedback(context)` and declares
  `android.permission.VIBRATE`. Without them it does nothing.
- **`IndexBar`** (behaviour, API unchanged): press and slide are one gesture, taken even if the
  list underneath saw the press first; the letter under the finger is marked with a filled
  circle and taps once per letter (`Haptics`); a bar with fewer than two letters is not
  shown. privchat-ui's own index bar is merged into this one.

- **`BottomNavBar`, iOS 26 behaviours** (a new overload; the 1.0 one is unchanged):
  `accessory` — content kept above the tabs (a mini player, an ongoing call) that moves with
  the bar; `trailingAction` (`BottomNavAction`) — a separate round button after the tabs, as
  iOS 26 places Search. New `rememberHideOnScroll(listState)` (also for a ScrollView's
  `ScrollState`) returns the bar's `visible`: hidden while the user reads on, back on the
  way up or at the top, ignoring movements under a threshold.

- **New: `ButtonGroup`, `SplitButton`, `FabMenu`** (M3 Expressive patterns, for phones):
  - `ButtonGroup`: related actions as one connected row — pill outside, nearly square where
    segments meet (both from the theme's shapes, so a square theme squares it); `block`
    shares the width. Icon-only segments need a `contentDescription`.
  - `SplitButton`: a main action with its alternatives behind a chevron, which opens them in
    an action sheet; destructive choices in red.
  - `FabMenu`: a floating button that opens its actions above itself over a dimmed page; the
    close button lands where the floating button was. Back, a tap outside, or a choice
    closes it; screen readers and the Web keyboard stay inside while it is open.
  Each segment and menu entry is a real `Button` (`Button`'s body is now shared internally;
  its API is unchanged).

- **New: AI content blocks** — pieces that go inside any message, independent of the chat
  UI around them:
  - `CodeBlock`: language label, line numbers, copy (the host writes the clipboard),
    unwrapped lines that scroll sideways, diff colouring, cut after
    `CodeBlockDefaults.CollapsedLines` lines with "Show all".
  - `Reasoning`: open with a spinner while the model thinks (text may stream in), closes
    into "Thought for 12s" when done.
  - `ToolCallCard`: a tool call's name and status; opened, its input and output as code
    blocks, or its error (a failed call opens by itself).
  - `AgentTrace`: an agent run's steps on a rail with their status; only the running step
    animates; a finished run closes into one line.
  - `SuggestionChips`: quick replies and suggested questions as pills, one scrolling line
    or wrapped.
  New public types: `ActivityStatus`, `AgentStep`, `Suggestion`, `CodeBlockDefaults`.
- **New copy domains** `I18n.activity` and `I18n.actions` (statuses, copy/copied,
  expand/collapse, more options…) in en-US / zh-Hans / zh-Hant, overridable with
  `ExtendedStringsProvider`. `Strings` is unchanged.
- `Collapse` is built on the kit's shared disclosure (the same header, motion and body as
  the new blocks); it looks and behaves as before. `Code` and `Snippet` take the shared
  monospace style.

- **New: `Questionnaire`** — questions asked one at a time, answered by choosing, typing, or
  both: an agent's clarifying question before it acts, a setup wizard, a short survey.
  Choices are cards with an optional description and badge ("Recommended"), as radios or,
  with `multiple`, checkboxes; an item can add an "Other" text field (`QuestionnaireInput`),
  which replaces the choice of a single-choice item. Several items get progress, Previous,
  Skip for optional items, Next and Submit; `appliesWhen` leaves out items that do not
  apply to earlier answers; a missing required answer is reported under the item.
  `advanceOnChoice` answers a single-choice item with the tap itself, for quick decisions in
  a conversation. State is a hoistable `QuestionnaireState` (restore answers, move between
  items). Works inside a `BottomSheet`, where screen readers and the Web keyboard stay in
  the sheet. Additive: no existing API changes.

- Fix: a `Tag` in a sheet, dialog or any container with a bounded height grew to that height,
  and so did the row holding it. 1.0.0 made the tag's height a minimum (so large font scales
  no longer clip it) while its content still filled the available height.

- KuiklyUI 2.33.1 (from 2.30.0), and the project's own Kotlin 2.4.21 (from 2.1.21). The two are
  deliberately not aligned: Kuikly publishes no `-2.4.21` artifacts, so the coordinates keep the
  upstream suffix (`com.tencent.kuikly-open:*:2.33.1-2.1.21`) and the newer compiler consumes
  them. Apps move their Kuikly artifacts and the `OpenKuiklyIOSRender` tag to 2.33.1 with it.
  HarmonyOS stays on the parallel build (Kotlin 2.0.21-KBA-010), and `@kuikly-open/render` stops
  at 2.32.0 on ohpm, so the ohos render package cannot follow this bump. The PrivChat Local Debug
  APK builds with Kotlin 2.4.21 and KSP 2.3.15, the Web artifacts resolve, and the iOS accessibility
  patch gate passes against upstream `f6e33cae`. Full iOS, Web and HAP builds are pending verification.

## [1.0.0] - 2026-10-29

The first stable release. The public API (`apiCheck` baseline), token schema and the
behaviour contract (`docs/BEHAVIOR_CONTRACT.md`) are frozen: from here a breaking change
needs a major version.

Released by decision without the planned `1.0.0-rc1` and 14-day production observation.
Known limitations — gate items still open, to be closed in 1.0.x:

- Screen readers were verified at the accessibility-tree level on Android and iOS (dialogs
  shut out the page behind them, focus moves in and back); listening with TalkBack and
  VoiceOver by a person is still to do.
- Performance is measured on a flagship Android phone only; iOS and low-end Android are
  still to be measured.
- Composite scenarios (field + list + overlay + keyboard + back gesture, background and
  rotation) and full state coverage are still to be walked through.
- On Android, WeType leaves a committed Chinese candidate shown in a formatted ID field until
  the next keystroke; the reported value is correct. KuiklyUI does not report the end of the
  composition.
- On the Web, disabled controls can still be reached with Tab (KuiklyUI does not pass the
  disabled state), and a switch has no switch role.

- Placeholders stay on one line and end in an ellipsis when the field is too narrow:
  `SearchBar`, `Input` (single-line), `BasicTextField`, and the `DatePicker`/`TimePicker`
  triggers. On a narrow Web page, focusing the search field brought in Cancel, and its
  placeholder wrapped onto a second line cut off by the field.

- KuiklyUI 2.30.0 (from 2.28.0) across runtime, renderers, KSP, iOS Pods and the OpenHarmony
  render package. Apps must move their own Kuikly artifacts and `OpenKuiklyIOSRender` tag to
  2.30.0 with it. iOS deployment target of the renderer is unchanged (12; GearUI requires 15).

- `Tag` grows with its text. Its fixed height clipped the label at Android's largest font
  scale; its height is now a minimum, so it looks the same at the default size.

- `SearchBar` is 44 tall, its field still drawn 36 inside, as `SearchBarButton` already was.
  The row was 36, and KuiklyUI never lets a node take touches outside its parent, so the
  Cancel button's hit region was held to 36 instead of 44. Pages using `SearchBar` gain 8 dp.

- **Behaviour: an overlay's `onDismiss` is no longer called when the caller closes it.**
  Confirming a `ConfirmDialog` also reported a cancel: the caller set `visible = false`,
  closing the overlay called `onDismiss`, which defaults to `onCancel`. Every overlay
  component (Dialog, ConfirmDialog, AlertDialog, BottomSheet, ActionSheet, Drawer, Popup,
  ImageViewer) now reports `onDismiss` only for closes the runtime made — Back, an outside
  tap, scroll, timeout, a route change. New `OverlayController.close(id)` closes without
  reporting, for custom overlays. See `docs/BEHAVIOR_CONTRACT.md`.

- A formatted `Input` (phone, bank card, ID) replaces a selection when you type over it.
  Selecting with Shift+arrow collapsed the selection to a caret at its left end, so the
  next key was inserted there instead, and a full number lost its last digits.

- **Support matrix** (README, website): Android minSdk 21 verified on a device; iOS 15.0
  verified on the simulator; Chromium browsers (keyboard/focus and Safari not accepted);
  HarmonyOS build-level. Limited support: no right-to-left layout, iOS Dynamic Type not
  followed, blur off by default. Touch targets are 44 on every platform, deliberately
  below Android's 48 dp.

- Overlays and capsule buttons follow the theme's shape axis. Dialogs, menus, toasts and
  popovers used a fixed 24 radius, sheets a fixed 32, and `ButtonShape.ROUND`/`FILLED` a
  fixed capsule, so a square-corner theme left them rounded. They now read
  `Theme.shapes.xl`, the new `Theme.shapes.sheet` (32 top corners by default) and
  `Theme.shapes.full`. A custom square preset should set `sheet` too.
  `OverlayDefaults.sheetShape` is now `@Composable`; `OverlayDefaults.sheetCornerRadius`
  is removed (use `ControlGeometry.radiusSheet`).

- **Breaking (source): 1.0 API review renames** — see `docs/API_REVIEW_1.0.md`.
  `Input(labelPosition = "top"/"left")` → `Input(layout = FormLayout.VERTICAL/HORIZONTAL)`;
  `Input(isPassword)` → `password`; `Tabs(isScrollable)` → `scrollable`;
  `Steps(onChange)` → `onCurrentChange`; `SwipeCell(onChange)` → `onOpenChange`;
  `Swiper(onIndexChanged)` → `onIndexChange`; `CalendarPopup(onClose)` and
  `ImageViewer(onClose)` → `onDismiss`. Rename the argument at each call site; nothing
  behaves differently.

- A centred overlay — a dialog — stays above the keyboard. A dialog with a field kept its
  place on screen when the field was focused, and its actions sat under the keyboard; it
  now centres in the space the keyboard leaves. Checked on the iOS simulator and an Android
  phone.
- On Android, BACK with the keyboard up only hides the keyboard, as elsewhere on Android.
  It used to pop the page or close the dialog and leave the keyboard over a screen with no
  field. The next BACK leaves as before.
- The minimum iOS version is 15.0. Xcode 27 no longer builds for 14.0.

- `ScrollView` keeps a focused field above the keyboard. It is documented for form pages
  but was built on a bare `LazyColumn`, so a field low on the page stayed under the
  keyboard when focused (seen on the iOS simulator), a drag did not close an open `Select`
  menu, and scrolling did not hide the keyboard. It is now built on `GearLazyColumn`,
  which does all three; nothing in its parameters changes.

- A scroll that starts on a text field no longer focuses it. `Input` focused the field
  whenever the finger lifted, moved or not, and `Textarea` and `SearchBar` relied on a
  tap detector that, over KuiklyUI's native scrolling, still took a scroll for a tap
  (seven times in ten on iOS): the field moves with the finger, so the press never
  leaves it. All three now focus only on a tap — no scroll took the press and it stayed
  within the touch slop. Dragging from `Input`'s clear button no longer clears the field.
  Checked on an iOS simulator and an Android phone: no focus in any swipe started on a
  field, and every tap still focuses.

- `Modifier.rowClickable` makes a row of an app's own layout — a chat in a conversation
  list, an order in an order list — tappable with the press a `Cell` row has: the fill
  covers the row edge to edge, shows once the finger rests (a quick tap still flashes),
  and runs through a `CellGroup`'s separators. Pass the row's own colour as `background`
  instead of setting a second background, which would hide the press. `Cell` now uses it.

- `Navigator` animates a push. A pushed page came in with a cut while it left with a
  slide, so the way in and the way back — the edge swipe — did not match. A page now
  arrives the way it leaves: a `SlidePush` page slides in from the right over the
  previous page, which drifts left under a dimming scrim (350 ms, the pop stays 220 ms);
  `FadeIn` and `ModalSheet` pages fade in. The new page is composed off-screen in its
  first frame, so it does not flash, and starts to move about 66 ms later, once its
  native views are built: started at once, a heavy page (a chat) lost the first frames
  of its slide to building them and then jumped. Measured from the moving view's
  on-screen position on an iPhone 13, eight of nine chat pushes reached the screen at
  every frame and the ninth repeated one. An iOS host needs
  `CADisableMinimumFrameDurationOnPhone` in its `Info.plist` for this, or any GearUI
  animation, to run at 120 Hz on a ProMotion iPhone; without it the system holds them
  to 60 Hz. A push, pop, replace, popTo or swipe that comes while
  a page is still arriving settles that page first instead of being refused, so a deep
  link pushing two pages or a back tapped at once is not lost. Without an animation scope
  (tests, a controller used outside composition) a push stays immediate.

- A formatted `Input` (`InputFormat.ChinaMobile`, `BankCard`, `IdCard`) no longer drops
  characters typed faster than a hand types them — a barcode or card reader acting as a
  keyboard. The grouped text the field writes back crosses KuiklyUI's asynchronous
  bridge, and when it landed after the next key it replaced the field's newer text, so
  that key was lost (about one entry in ten for an eleven-digit burst on Android). Keys
  under 80 ms apart are now taken as the field reports them and grouped once they stop;
  the raw value still updates on every key, and typing at a human pace groups at once,
  as before. Measured on the Android device: 40 of 40 bursts exact (9 of 10 before);
  the iOS simulator 10 of 10; typing, deletion across a separator and paste unchanged.

## [1.0.0-beta8] - 2026-10-05

Published to Maven Central. Not source-compatible with 1.0.0-beta7: icons are typed
`IconSource` values instead of string names (first entry below, with its migration).
Verified on an Android phone, the iOS simulator and Chromium: every sample page loads,
scrolls and resizes cleanly in both themes (180 of 180) and fits a 320-wide screen
(88 of 88); Apple's accessibility audit covers all 180 page-themes with no contrast
failure and the same 38 small hit regions as beta7 (IndexBar letters). **Not verified by a person before release:**
TalkBack and VoiceOver, Chinese IME composition, and a performance figure on a physical
iPhone. **Not covered by this beta:** right-to-left layout and HarmonyOS at runtime.

- **Icons are drawn vectors, typed, with fill forms (breaking).** `Icons` now carries
  every Phosphor icon (1512, regular and fill) as generated path data that GearUI draws
  on a canvas: sharp at any size, and an icon an app does not reference is left out by
  the compiler (iOS and Web always, Android with R8). `Icon(icon: IconSource, size,
  tint = theme foreground, fill = false)` replaces `Icon(name: String)`; icon parameters
  across components take `IconSource`. Other sets implement the same `IconSource`, as
  `VectorIcon` or `ImageIcon`. The PNG icon assets, `Icons.all`, `Icons.png`,
  `scripts/gen_icons.py` and `scripts/icon-set.py` are removed. Migration:
  `import com.gearui.components.icon.*`; `Icons.x_circle` → `Icons.xCircle`;
  `Icon(name = Icons.x)` → `Icon(Icons.x)`; `Icons.star_fill` → `Icons.star.filled` (or
  `Icon(Icons.star, fill = true)`); an app's own PNG → an `ImageIcon` in an object of the
  app's; delete the app build's task that copied gearui-kit's `assets/icons` for iOS.
  `SwipeCell` and `Timeline` draw their action and item icons (they printed the name).

- `SearchBar(autoFocus = true)` raises the keyboard on iOS. It requested focus a fixed
  80 ms after entering the page, when the native text view did not exist yet: the field
  drew focused while no keyboard appeared. It now focuses once the field is laid out,
  as `Input` does; the focus itself starts input on both platforms.

- `SearchBar` is 36 tall (`searchBarHeight`, the UIKit search field), not the 48 of a
  form field: heading a list or a page, the 48 bar outweighed the rows below it.
  `SearchBarWithAction`'s action is a text button beside it, as the platform's are.
  `SearchBarButton` draws the same 36 pill inside a 44 hit region and is read once, by
  its placeholder.

- `NavBar` action icons sit 20 apart, as in iOS bars, instead of 32: an action slot is
  44 wide (the HIG hit region; `navBarActionSlot`, was 56) and the bar keeps 6 between its
  edge and the outermost slot (`navBarEdgeInset`, `NavBarDefaults.edgeInset`), so the
  outer icons and the back key stay 16 from the edge. Widths built from
  `NavBarDefaults.actionSlotWidth` follow; a hand-written 56 in a caller does not.

- `SearchBarButton`: a search field that only opens search — the look of `SearchBar`
  (pill, glyph, placeholder) as a button named by its placeholder, for the entry at the
  head of a list whose search lives on its own page. No keyboard or text; the press
  shows after the list-row delay, so a scroll that starts on it does not flash it.

- An editable `Stepper`'s − and + no longer take taps on the edge of the value field: their
  44 hit regions reached past the drawn buttons into it, so a tap meant to focus the field
  could change the value. With `editable = true` a region stops at its button's inner edge
  (still 44 high); a read-only stepper is unchanged.

- `Swiper`'s inner fraction indicator ("2/6") sits on a dark scrim with white text in
  both themes; in light it was white text on a half-transparent white pill and failed
  contrast over light slides.

- Android: text keeps its line spacing at a large system font size. KuiklyUI's
  renderer scaled the font size with the system setting but not the line height, so at
  2× the lines of wrapped text drew over each other; `Text` now hands the renderer a
  line height converted the way the font size is (Android 14's non-linear scaling
  included). Nothing changes at the default size or on the other platforms.

- `SegmentedControl` (and the primary `Tabs`) and `BottomNavBar` measure in a parent
  that sizes to its content (`Modifier.width(IntrinsicSize.Max)` and the like): the
  segments come out equal at the widest label's width, a tab's pill hugs its content.
  Before, the unbounded width reached `layout()` and the measurement threw.

- Icons: `smiley`, `code` and `lightning` (Phosphor, regular), 100 icons in all.

- `Slider` and `RangeSlider` (track and thumbs) use the same direction test as
  `SwipeCell`: an angled scroll that starts on a slider scrolls the page instead of moving
  the value. The overlay system no longer prints debug lines (one per list drag).

- `SwipeCell` takes a drag only when it is clearly sideways (more than 1.5× its vertical
  travel once past the touch slop); a diagonal scroll of the list no longer opens a row.
  A vertical scroll of a `GearLazyColumn`, started anywhere, closes the open row, as
  platform lists do.

- Narrow screens (320, the narrowest iOS width): `SegmentedControl` (and the primary
  `Tabs`) lays segments out as iOS does — equal while every label fits, otherwise by
  content with the rest shared out, the inline padding giving way before a label ends in
  "…"; a badge in a primary tab now counts toward its segment. `InputOTP` slots share the
  row and narrow together instead of the last ones being cut. `Link` labels end in "…"
  when squeezed. Sample rows of buttons, links and tags wrap.
- `scripts/acceptance/web_narrow.mjs`: every sample page at 320 wide, reporting content
  cut by its container, text wider than its box and boxes squeezed to nothing.

- On iOS the system keyboard (and alerts and menus) follows the app's theme: `App` sets
  the windows' interface style from `themeMode` — forced for Light and Dark, left to the
  system for System. On Android the keyboard is a separate app that follows only the
  system's dark setting; no API lets an app choose it (a per-app night mode was tried
  and does not reach it).
- Sample: iOS reports the system appearance (it always reported light), and the `theme`
  launch parameter accepts `system`.

## [1.0.0-beta7] - 2026-10-01

Published to Maven Central. Not source-compatible with 1.0.0-beta6: components and
parameters are removed or changed (see "Migration from 1.0.0-beta6"). Verified on an
Android phone, the iOS simulator and Chromium; the evidence is
[docs/BETA7_ACCEPTANCE.md](docs/BETA7_ACCEPTANCE.md). **Not verified by a person before
release:** TalkBack and VoiceOver (reading order, focus return), Chinese IME composition,
paste and selection in formatted fields, and a performance figure on a physical iPhone
(simulator figures only). **Not covered by this beta:** right-to-left layout,
HarmonyOS at runtime, phones from other vendors, and the largest text sizes.

### Highlights

- Rows (Cell, CellGroup, List, ListBox, menus, ActionSheet) show the press only after
  the finger rests for `rowPressDelay` (100 ms, new feedback token), as platform lists
  do: the touch that starts a scroll no longer flashes the row under it. A quick tap
  still flashes the row.
- **Fields on surfaces (behaviour):** `FieldVariant.SECONDARY` is now the field colour
  with a hairline border instead of a gray fill, and every disabled field takes the gray
  fill with no border. A gray enabled field read as disabled. `SearchBar` keeps its gray
  pill. A compact `AutoResizeTextarea` (a chat composer) keeps the hairline too, so it does
  not vanish into the bar it sits in.
- **Swipe-back and sideways controls:** a drag that starts on a slider, colour plane,
  swipe cell, carousel, table or horizontal list no longer pops the page. A control
  claims the drag only when a right swipe moves it: a scroller that can scroll back, a
  swipe cell with left actions or one that is open. New public
  `Modifier.ownsHorizontalDrag(active)` marks an app's own sideways control.
  **Source break:** `Modifier.swipeBack(deferToPage = …)` now receives the touch
  position, `(Offset) -> Boolean`.
- `Slider` drags from anywhere on its track, and its gesture handlers use the latest
  value and callbacks (dragging `ColorSlider`'s hue no longer reset saturation and
  brightness to their first values).
- `ListBox` is drawn as the platform's grouped list (one card per group, inset
  separators, a trailing check, no tinted row) and no longer scrolls inside itself.
- `Stepper` keeps a compact value readout instead of stretching to the width it is given.
- **Removed `SubMenu`:** a sheet of nested actions overlapped `ActionSheet` (actions)
  and `Cascader` (drilling into a hierarchy). Use a flat `ActionSheet`.
- Added stable-value `PickerOption` wheel entry points; cancellable, revision-keyed
  Cascader loading with explicit empty and failure states; inclusive Gregorian
  date/time bounds, precision, filters and time steps. The index-based
  `Picker.Single` / `Picker.Multi` remain; the untyped `Picker.Linked(data: Map)` is
  removed in favour of `Picker.Linked(options: List<PickerOption>)`.
- Date and time wheels are computed column by column as they are shown (a few hundred
  checks for the default 1900–2100 range, none while the sheet is closed), constraints
  compare by value so building them inline no longer resets a turning wheel, and stored
  values are read leniently ("2024-3-5", "09:30:00" under "HH:mm"). A coarse time slot
  is offered only when it starts within the bounds, so a picked time never precedes `min`.
- `Picker.Linked` confirms a branch shallower than `columnNum` (a region with no
  districts) at its leaf. Sibling options sharing a value keep the first instead of
  throwing during composition.
- Added typed asynchronous form fields, validation generations and server errors;
  exact `DecimalValue`-based `NumberField` with matching formatter/parser and
  an optionally editable integer Stepper (`editable = false` by default). The existing
  `Double` overload remains source-compatible.
- Number fields ask for KuiklyUI's digit pad only when they take non-negative whole
  numbers; KuiklyUI has no decimal or signed pad, so fields taking "." or "-" use the
  text keyboard. Number fields commit on leaving the field, not on the unfocused state
  reported when they first appear.
- A typed field's check joins one already running for the same value instead of
  replacing it, so a submit that coincides with a blur check no longer returns false
  silently; `rememberTypedFormFieldState` keeps what the user typed when its
  `initialValue` changes (a record that finished loading) and moves untouched fields.
- Added ListBox, Toolbar, Kbd, ColorPicker family, Meter, User and
  Code/Snippet, with sample entries. (YearPicker, DateField/TimeField and SubMenu were
  built for this release and removed before it: segmented keyboard date entry is a
  desktop pattern, a year is `DatePickerInput` with `DatePickerPrecision.YEAR`, and a
  nested action sheet overlapped `ActionSheet` and `Cascader`.)
- `InputFormat` now defers formatting while the native IME reports active
  composition; formatted input no longer uses the rendered length as a native
  paste limit. `Avatar` load/failure fallbacks and `AvatarGroup` overlap were
  corrected.
- **Custom language packs:** `DateTimeStrings.secondSuffix` is a trailing
  defaulted field. Source callers using named/default arguments can recompile;
  precompiled packs must be rebuilt against the new binary API.
- `Navigator` keeps the entry beneath the top composed and hidden, so a swipe back or
  a back press reveals it at once. It was built when the gesture was recognised,
  which stalled the main thread for about 450 ms on an Android device while the page
  ignored the finger; the next frame now follows recognition in about 12 ms. A
  parked page is hidden from screen readers and cannot receive taps.
- The architecture docs now require the single-page `Navigator` model for apps and
  say what it costs.
- Acceptance fixes:
  - `CloseButton` (and so NumberField's steps and Upload's remove), the calendar's
    month buttons and SearchBar's search icon take touches over 44dp while keeping
    their size: KuiklyUI does not widen small targets as Compose does, so a 32dp close
    button took taps only inside its 32dp.
  - `LinkedText` / `AgreementCheckbox`: VoiceOver read every character as its own
    element; the semantics now sit on a wrapper KuiklyUI honours, and a link is one
    piece, so its button covers the whole phrase.
  - `Card` aligns content to the top start; narrow content used to float in the middle
    of the card, which read as a triple inset.
  - `Kbd` and `Code`: the text sat in the top-left corner of its cap; padding on a
    KuiklyUI text node does not move the glyphs.
  - `Upload`: a file tile without a thumbnail states its status in place of the
    paperclip instead of under a scrim that hid the file name, above all in dark.
  - `Timeline`: the connector runs from dot to dot whatever the item's height.
  - `Watermark`: tiles run past the edge and are cut there instead of wrapping the
    text of the last column mid-word.
  - `Tag`: the close button is a named button with a larger target.
  - `ComboBox` stays open on Android: showing its panel cleared focus (overlays dismiss
    the keyboard by default), the field's blur closed the panel, and the dropdown never
    stayed up. The panel no longer dismisses the keyboard.
  - `Select`, `MultiSelect` and `ComboBox` panels follow their trigger while open — a
    resized window, a scroll, the keyboard coming up — instead of closing (Select) or
    keeping the width and place they opened at (ComboBox on the Web). Tapping the
    trigger again reaches the trigger: Select toggles, a focused ComboBox stays focused.
- Colour contrast (WCAG 1.4.3) in the built-in palettes, light and dark. `primary` and
  `destructive` are deepened so a white label on them reads at 4.6:1 (the blue from
  lightness 0.62 to 0.56); secondary text (`mutedForeground`, light) at 4.6:1 on page,
  card and field; each colour's text form (`primarySoftForeground`, `destructive…`,
  `success…`, `warning…`) at 5:1 on every ground and on its soft fill. The focus ring
  keeps the reference blue. Coloured text in components now uses the text form instead
  of the fill colour — links, text and outline buttons, outline and soft tags, selected
  calendar days and cascader rows, step titles, field errors, status icons, danger menu
  rows, picker and snackbar actions — so yellow, green and the blue no longer render as
  2–3.7:1 text. `withBrandAccent` derives the brand's text form and focus ring until they
  read (5:1 and 3:1), whatever the brand colour. `PaletteContrastTest` holds all of it.
  The iOS accessibility audit went from 467 contrast findings to disabled controls only.
- `Textarea` has an accessible name on iOS. Kuikly draws a multi-line field's native
  placeholder in a separate text view, so the kit's placeholder-based name never
  reached the input and VoiceOver read an unnamed text view; the name is now also the
  input's own accessibility label there (Android keeps its placeholder name).
- A tap on an overlay's scrim, or on a blank part of a page, no longer reaches a text
  field underneath. KuiklyUI's fields are native views and took the touch directly —
  the sample's hidden Home search field (kept alive under the pushed page) caught taps
  on a bottom sheet's scrim and raised the keyboard. Navigator's front page and overlay
  scrims now consume native touches their content leaves.
- An open `ComboBox` panel is updated in place as the query changes instead of closing
  and reopening, so a tap on an option cannot land on a panel being rebuilt.
- Screen-reader focus returns to the control that opened a dialog, sheet, menu or
  dropdown when it closes (VoiceOver/TalkBack, through KuiklyUI's
  `accessibilityFocus()`); toasts and banners neither take nor return it.
- The Web sample no longer loads `libpag` from cdn.jsdelivr.net (GearUI renders no PAG
  animation); pages load with no third-party request.
- A focused text field in a `GearLazyColumn` stays above the software keyboard, as on
  iOS: the list pads its end by the keyboard's overlap and scrolls the field into view,
  also on a page too short to scroll before. Only fields inside that list count, so a
  page that moves its own content for the keyboard (a chat composer) is not padded
  twice; `avoidKeyboard = false` turns it off. On iOS GearUI now observes the keyboard
  itself; on Android the host reports it through `RuntimeInsetsBridge`, as before.
- Hit regions of at least 44×44 on every control (Apple HIG, GearUI's spec), with the
  visual unchanged: small `Button` and `ToggleButton` (40), `Stepper` − and + (24–40),
  `SegmentedControl` segments (26), tappable and closable `Tag` and `TagGroup` chips
  (28), standalone `Link`/`LinkButton`, `ColorSwatchPicker` swatches (40),
  `CloseButton` and the icon buttons of NumberField, Upload and Calendar. The control's
  node is the hit region and draws the visual centred, so these controls occupy a
  little more room. Measured on the device by tapping outward from each edge.
- Overlays no longer widen the page on the Web: a screen-wide panel's shadow is clipped
  at the screen edge instead of adding a horizontal scroll.
- Overlay: `OverlayController.updateAnchor(id, anchorBounds, passThroughBounds)` moves an
  open overlay; `show(passThroughBounds = …)` leaves an area of the page (the trigger)
  to the page instead of treating a tap on it as a tap outside.
- No beta7 artifact has been uploaded and no version tag has been created.

### Migration from 1.0.0-beta6

- **Source-compatible, binary-incompatible.** New trailing parameters with defaults:
  `contentDescription` on `Button`, `Checkbox`, `RadioButton`, `Switch`,
  `PressableFeedback`, `InputOTP` and `NavBarItem`; `accessibilityLabel` on
  `BasicTextField`; `surface` on `Popup.Host`. Callers recompile unchanged; a library
  compiled against beta6 that calls these must be rebuilt.
- **Source-breaking for custom language packs.** `CommonStrings` gains `back`, `on`,
  `off` and `partiallySelected`; `FieldStrings` gains `clear`, `showPassword`,
  `hidePassword`, `selectAll`, `selectRowFormat` and `verificationCode`;
  `DateTimeStrings` gains `previousMonth` and `nextMonth`; `MediaStrings` gains
  `previousSlide` and `nextSlide`. A pack that constructs these classes in full must
  supply them. `Strings` also gains the `format` and `lunar` domains, and `CommonStrings`
  gains `loadMoreFailed` and `noMoreData`. Packs built from `*Patch` over a shipped pack
  need no change.
- **Removed, with their replacements.** One way to do each thing:
  - `CollapseItem`, `CollapseGroup`, `CollapseItemData` → `Collapse` with `CollapsePanel`s.
  - `DrawerWithHeader` → `Drawer`.
  - `Notification(visible = …)`, `NotificationData`, `NotificationHost`,
    `NotificationHostState`, `rememberNotificationHostState` → `rememberNotificationController()`.
  - `SearchBar(showCancel = true)` → `cancel = SearchBarCancel.Always` (or leave the
    default, `WhileEditing`).
  - `Select` / `MultiSelect` `panelMode` and `SelectPanelMode` → nothing: the panel always
    opens anchored to the trigger, below it or above when there is no room. The
    item-aligned mode was a desktop pattern.
  - `MotionTokens` → `Theme.motion`.
  - `Text(fontSize = …, fontWeight = …)` → `style = Theme.typography.x.copy(fontSize = …)`;
    `Text(secondary = true)` / `tertiary = true` → `color = Theme.colors.mutedForeground`;
    `Text(color = null)` → omit it (the default is `Theme.colors.foreground`).
  - `RuntimeFlags.unifiedSafeAreaPipeline` → nothing: the stabilised safe area is the only
    path, and the configuration-inset fallback is gone.
- **Behavioral, this release.** `Cascader` opens a bottom sheet with a tab per level and
  calls `onSelect` once, with the full path, when a leaf is chosen (it used to report
  every level); `dropdownHeight` is gone. `Calendar.firstDayOfWeek` defaults to the
  language's convention, so Simplified Chinese calendars now start on Monday.
- **One `Avatar`.** `com.gearui.primitives.Avatar` and `com.gearui.components.image.Avatar`
  are replaced by `com.gearui.components.avatar.Avatar(fallback, url, painter, size,
  shape, …)`; `AvatarGroup` moves to the same package and `AvatarGroupItem` takes
  `fallback` and `url`. `text` → `fallback`; `image` → `painter`, or better `url`;
  `radius` → `shape` (`CircleShape` by default); `icon` and `badgeVisible` are gone.
- **Behavioral.** `DatePickerInput` / `TimePickerInput` open a bottom sheet instead of
  a dialog. `SearchBar`'s Cancel is text, not a filled button. Remembered notification
  and snackbar controllers dismiss what they showed when their screen leaves.
  `Skeleton`'s default corner radius is `Radius.sm` (8) instead of 4.

### Added

- `Avatar` loads a `url` itself (KuiklyUI coil3), crops it to the shape, keeps the
  initials while it loads or when it fails and hides them once it shows, and draws the
  unread badge and a new `online` dot above the picture. Apps no longer stack their own
  image over it.

- Chinese-market features, following GearUI's own design rules:
  - `loadMoreItem` / `LoadMoreFooter`: the footer of a paged list, with the states of
    KuiklyUI's `FooterRefresh` (idle, loading, failed with tap-to-retry, no more). It
    asks for the next page only once the footer is really on screen.
  - `AgreementCheckbox`: the consent line under a sign-up button — unchecked by
    default, as the Personal Information Protection Law and app-store reviews require;
    each 《document》 opens on its own, the rest of the sentence toggles the box.
  - `LinkedText`: a sentence with tappable phrases, defined by the whole sentence and
    its phrases so translators keep their word order. Lines never start with "，" or
    end with "《".
  - `InputFormat` for `Input(format = …)`: `ChinaMobile` (3-4-4, drops a pasted +86),
    `BankCard` (groups of four) and `IdCard` (6-8-4, X check character, GB 11643
    checksum in `isComplete`). The value stays raw; the caret keeps its place.
  - `IndexBar`: the letter strip of a contact or city list, with the drag bubble.
  - Chinese lunar calendar: `Lunar` converts dates offline for 1900–2100 and gives solar
    terms, traditional festivals, stems, branches and zodiac. `Calendar(lunar = true)`
    shows the lunar day, festival or solar term under each date.
  - Language-pack conventions (`Strings.format`): `compactNumber` (1.2万, 3.5亿; 12.3K),
    `relativeTime` (刚刚, 5分钟前, 昨天 14:30, 9月28日) and `firstDayOfWeek`. Lunar names
    live in `Strings.lunar`.

- Accessibility names. `Button`, `Checkbox`, `RadioButton`, `Switch` and
  `PressableFeedback` take a `contentDescription`, for icon-only buttons and controls
  with no text of their own. A bare switch, checkbox or radio in a `Cell`'s leading or
  trailing slot, or in a `FormItem`, is named by the row title or field label without
  one. `NavBarItem` takes a `contentDescription`; the NavBar back button reads "Back".
- New strings: `common.back`, `on`, `off`, `partiallySelected`; `field.verificationCode`; `field.clear`, `showPassword`, `hidePassword`,
  `selectAll`, `selectRowFormat`; `dateTime.previousMonth` / `nextMonth`;
  `media.previousSlide` / `nextSlide`.

### Fixed

- Screen readers could not reach the contents of a dialog, sheet or popover: the
  overlay host used `clickable` containers to catch taps, and a clickable node is one
  accessibility element that hides its children on iOS. It uses tap gestures now.
- Stateful controls now speak their state, after the label and in the current
  language: switches "Wi-Fi, on" (Kuikly dropped the toggle state), checkboxes
  "selected" / "partially selected", and radios, tabs, segments, toggle buttons,
  selectable tags and Select options "selected" (Kuikly's own suffix was hardcoded
  Chinese and read first). Also `SwitchWithLabel`, `CheckboxWithLabel`,
  `RadioButtonWithLabel` and `SwitchGroup` rows.
- Text fields have a name: `Input`, `SearchBar` and `InputOTP` ("Verification code",
  or a new `contentDescription`) are read by their label, a `FormItem`'s label, or
  their placeholder. `Textarea` and
  `SearchBar` no longer wrap their field in a clickable, which hid it from screen
  readers behind an unnamed button; on iOS a `Textarea` is still unnamed (KuiklyUI).
- Unlabeled controls: Calendar month arrows, Swiper arrows, Table selection
  checkboxes ("Select all", "Select row 3"), Input and SearchBar clear buttons, the
  SearchBar search icon, and TagGroup remove buttons ("Remove Kotlin"). A disabled
  SearchBar no longer shows up as an unnamed button.

- The Android sample crashed with a `StackOverflowError` on the Form, Input, Textarea
  and Switch pages in debug builds: Kuikly's context thread has a 1 MB stack. The
  sample now gives it 8 MB through an `IKRThreadAdapter`; the README shows hosts how.

### Changed

- `DatePickerInput` and `TimePickerInput` open the same bottom-sheet wheels as `Picker`,
  with one selection band across all columns, instead of a dialog whose columns each
  drew their own. Days follow the Gregorian leap-year rule (2100 has 28 days in
  February), years run 1900–2100 instead of 2020–2030, an empty value starts on today,
  and Cancel discards what was scrolled.
- `SearchBar`'s Cancel is tinted text, as on iOS and in HeroUI Native, not a filled
  block; `SearchBarWithAction`'s button is a kit `Button` with its press feedback.
- Notifications and snackbars shown through `rememberNotificationController` /
  `rememberSnackbarController` are dismissed when the screen that owns the controller
  leaves, instead of staying over the next screen.
- `Popup.Host` takes `surface = false` for content that draws its own surface.
- `Skeleton` and `SkeletonImage` default to `Radius.sm`, the radius of the image they
  stand in for, instead of spacing values used as radii.

- The kit no longer depends on JetBrains `compose.foundation` or `compose.ui`. It never
  used them — every UI import is KuiklyUI's own — but on Android they pulled the whole
  androidx Compose UI and foundation stack into every consumer, and pinned its version
  against the consumer's own. Only `compose.runtime` remains. An app that uses androidx
  Compose directly declares it itself.

## [1.0.0-beta6] - 2026-09-28

Published to Maven Central. Not binary- or source-compatible with 1.0.0-beta5:
components and parameters are removed (see "Removed" and "Removed (API)", which
include the migrations). KuiklyUI 2.x resolves from Tencent's Maven mirror, not
Maven Central; the README's install section now lists it.

### Removed

- `Transfer`, `Tree`, `TreeSelect`, `Pagination`, `Anchor`, `NavigationMenu` and
  `RadioCardGroup`. Desktop and web patterns with no counterpart in HeroUI Native or iOS
  and no user in the products built on the kit. `FieldStrings.transferSourceTitle` /
  `transferTargetTitle` and the unused `treeIndent` / `tabsTriggerPaddingInline` tokens
  go with them.
- Breadcrumb, Sidebar, FAB, Message and DropdownMenu leave the component index. The
  first two only ever existed in the sample; the other three were Button, Snackbar and
  Select demos under another name. The index now lists 71 components, all real.

### Fixed

- A tappable row lost its own background. Kuikly gives a view one background colour, and
  the press-feedback modifier's transparent idle fill replaced it: the current page in
  Pagination was white text on white, a clickable Tag lost its fill, an interactive Cell,
  a clickable Notification or NoticeBar, BackTop, the Empty action and the Stepper
  buttons went transparent. `rowPressFeedback` now paints the row's `base` colour itself
  with the press fill composited over it.
- BACK during a `Tour` popped the page with the tour still running; it now leaves the
  tour, as Skip does.
- `ImageViewer` was a translucent box the caller had to place at the root, and BACK
  popped the page under it. It is now hosted by the overlay runtime on an opaque black
  backdrop, and BACK closes the viewer.
- Anchored panels (Tooltip, Popover, menus) near the screen edge were pushed flush
  against the glass; they keep `OverlayDefaults.screenEdgeMargin` (12) from it.
- Horizontal `Steps` gave its connector a third of every column and centred it on the
  labels, so four-character titles wrapped. Steps now take equal columns with the
  connector at the icon's centre line and the labels on the full width.
- An unselected Checkbox or Radio was outlined in the divider colour, about 1.3:1 on a
  card. It now uses the iOS system grey (`lightSelectionOutline` /
  `darkSelectionOutline`), which clears the 3:1 non-text contrast minimum.

- `CellGroup` kept each row's press state by position, so removing a row handed its
  state to the next one. Rows can now pass `key`, and state follows the item.
- `ImageGallery` reported index 0 for every repeated painter (all nulls while
  loading); it uses the item's position.
- `StepItem.icon` and `ImagePlaceholder(icon = …)` drew the icon *name* as text; both
  now draw the icon.
- `Result`: FORBIDDEN showed a crossed-out camera and QUESTION the info glyph; they now
  use a lock and a question mark.
- `EmptyState`'s default action was a hand-built box; it is a `Button`.
- `Avatar` and `GearImage` ran `onClick` with no press feedback; they scale on press.
  Avatar initials take their size from the type scale instead of fixed `sp`.
- `Radius` still carried the pre-beta5 4 / 6 / 8 / 12 while `Theme.shapes` had moved
  to 8 / 12 / 14 / 24. It is now read from the same generated geometry.

- `Table` crashed ("vertically scrollable component was measured with an infinity
  maximum height") inside a scrolling page without an explicit height. With an
  unbounded height it now lays its rows out in place; with a bounded one it scrolls.
- `Tour`'s card had a fixed width of 400, wider than a 360 phone; it now fills the
  width with the overlay margin, capped at the dialog width.
- `Picker` added a fixed 20 of fake bottom safe area; `BottomSheet.Host` now applies
  the real bottom inset, as the other sheets do.
- `ActionSheet` drew its badges by hand; they are the kit's `Badge`.
### Added

- `Form(layout = FormLayout.VERTICAL | HORIZONTAL)` drives every `FormItem`, and
  `FormItem` takes `error`, `description`, `required` and `enabled`: label above the
  control (the mobile default) or beside it, with the error under the control in both.
  `Form.scrollable`, `Form.formState`, `FormScope`, `FormField` and `FormItem.name`,
  none of which did anything, are removed; `help` is now `description`.
- `Tab(badge = …, dot = …)`: a count or red dot. Underline tabs raise it at the label's
  top-end without moving the label; capsule and card tabs, which clip their pill, put
  it beside the label.
- `SegmentedOption.icon` is an `Icons` name the control draws in the label's colour,
  so it follows the selection (it was a slot that could not know it was selected).
- `NoticeBar(shape = …)` and `Table(shape = …)` / `SimpleTable(shape = …)`, default
  `Theme.shapes.lg`; pass `RectangleShape` for a full-bleed bar.

### Changed

- The component layer carries no bare `dp` design values any more. Spacing reads
  `Spacing.*`; every size, width, stroke and indicator reads a `ControlGeometry` token
  whose source is recorded in `tokens/controls.tokens.json` (79 new tokens, all
  GearUI-basis with their reason). The spacing guard, a per-file debt freeze with 56
  entries, is now a hard gate with no baseline.
- Values that moved while being tokenised: `Popup` anchor offset 4 → 9 (the overlay
  offset every other anchored panel uses); `ContextMenu` minimum width 140 → 160 (the
  Popover menu's); Watermark offsets 20 → 16 (`Spacing.lg`); ImageViewer and Image
  corner radius 4 → 8 (`Radius.sm`).

### Removed (API)

- `TourStep.targetKey` and `Textarea(labelIcon = …)`: neither was ever read. A
  parameter that silently does nothing is worse than none.
- `Input(cardStyle = …)`, `Textarea(cardStyle = …)` and `Textarea(bordered = …)`. Every
  field-family component now takes `variant: FieldVariant` (default `PRIMARY`: field
  colour with the field shadow, for the page background; `SECONDARY`: `muted` fill, no
  shadow, for a card, sheet or header). Source migration:
  `Input(cardStyle = true)` → `Input(variant = FieldVariant.SECONDARY)`;
  `Textarea(cardStyle = true)` and `Textarea(bordered = false)` →
  `Textarea(variant = FieldVariant.SECONDARY)`. Behaviour: Textarea's `cardStyle`
  wrapper (label and field inside a padded grey box) is gone, and `bordered = false`
  no longer switches to the compact 16sp metrics; SECONDARY is the standard field with
  the filled look, and keeps the border, error outline and focus ring.
- `variant` is new on ComboBox, NumberField, Select, MultiSelect, Cascader,
  DatePickerInput, TimePickerInput, DateTimePickerInput, DateRangePickerInput,
  InputGroup and AutoResizeTextarea (the last defaults to `SECONDARY`, like SearchBar,
  which is what it drew before). `InputOTP.variant` moved to sit after `invalid`;
  positional callers past `invalid` must name their arguments.

## [1.0.0-beta5] - 2026-09-28

Published to Maven Central. Binary-compatible with 1.0.0-beta4: the public API dump is
unchanged. What an unchanged screen draws does change — see "Changed" — and the license
is now Apache-2.0. Verification record and open limits:
[quality status](docs/QUALITY_STATUS.md).

### License

- **GearUI Kit is now licensed under the Apache License 2.0** (was BSD 3-Clause).
  Releases up to and including 1.0.0-beta4 remain under BSD 3-Clause. Copyright
  Shanghai Boyu Information Technology Co., Ltd.; a `NOTICE` file carries the
  attribution. The POM's organisation and developer URLs point to netonstream.com.

### Added

- **Every control value records where it comes from.** Control tokens carry
  `$extensions."com.gearui.source"` — the HeroUI Native value, the measured iOS value,
  which one ships and why — and `scripts/component_spec.py --check` (in CI) rejects a
  value that drifts from its chosen side, a GearUI value without a reason, and a new
  token without provenance. Unsourced tokens sit in a baseline that may only shrink.
  `docs/COMPONENT_METRICS.md` is generated from the same data. 93 of 133 sourced; the
  40 left belong to components HeroUI does not have and each needs a design decision.

- **Performance page and scripts.** The sample's Performance page benchmarks a whole-app
  theme switch (with ~200 components on the page) and records frame intervals while a 1000-row `List` is
  flung; `scripts/perf/ios_perf.py` and `scripts/perf/android_perf.sh` drive it and add
  cold start and `dumpsys gfxinfo`.

### Changed

- **`List` no longer polls its scroll position.** It woke every 16 ms for as long as it
  was on screen, moving or not, to tell anchored overlays to close; it now observes the
  scroll state and runs only when the position changes.
- **Switch takes iOS 26's geometry**, measured on the simulator: 63×28 track, 37×24
  thumb, inset 2 (was HeroUI's 48×24 / 28×20).
- **List rows follow the iOS rhythm**: text starts 20 in and rows are 52 tall
  (was 16 on both axes, a 56 row). `listPadding` is split into `listPaddingInline`
  and `listPaddingBlock`; the separator inset follows the text.
- **Dialog title-to-description gap is 6**, HeroUI's own value (was 4).
- **The off switch reads against the page.** Its track takes iOS 26's colour, measured:
  (197,197,199) light, (90,90,94) dark. HeroUI's default fill sat 12 levels from the
  grouped background and the off switch disappeared on it.
- **Tag remove icon is 12**, HeroUI's value (was 14).
- **The switch thumb is white in every state**, as iOS draws it. It was the brand's
  primary foreground in both states, so a brand with a dark foreground drew a black
  thumb even when the switch was off.
- **An accessory no longer makes its row taller.** A `Cell` padded the whole row, so a
  switch's 44 touch target plus 28 of padding made every switch row 72 tall beside
  52-tall rows in the same card. Padding now belongs to the leading and text blocks;
  the accessory is centred and may overlap it, as on iOS. Text and avatar rows keep
  their height.
- **A `CellGroup` title lines up with the rows' content edge**, not with the separator.
  A group whose rows lead with an icon or avatar insets its separators past it, and
  the title used to move with them, out of line with every other group.
- **Performance: startup is measured to content, not to the first frame.** The sample
  marks process start → first frame of the home list in-app on Android and iOS; a
  `benchmark` build type (release code, not debuggable) is what `scripts/perf` measure.

## [1.0.0-beta4] - 2026-09-25

Published to Maven Central. Verification record and open limits:
[quality status](docs/QUALITY_STATUS.md).

### Behaviour changes to review when upgrading

Source-compatible, but they change what an unchanged screen draws:

- `Tabs` defaults to `TabsOutlineType.CAPSULE` (the segmented track). Pass
  `UNDERLINE` to keep the old look.
- Dialog actions are laid out by `DialogActionLayout`: a single action now fills the
  card and two ordinary actions split the row. Pass `actionLayout = TRAILING` for the
  old trailing row of small buttons.
- `ContextMenu` opens flush against its trigger (no 9dp gap).
- Floating surfaces paint the overlay role (`colors.popover`); in dark mode it now sits
  one step above `surface`. Overlays draw their hairline as a real 1dp border.
- `Input` keeps the caret at the end of existing text instead of before it.

### Binary-incompatible changes

Recompile against beta4; these signatures changed (see `gearui-kit/api`):
`DialogContent` (new `actionLayout`), `Material` (new `role`), `swipeBack`, `Rate`,
`RateWithDescription`, `Colors` (new roles), and the `CommonStrings` /
`DateTimeStrings` / `FieldStrings` string tables and their patches (new keys).


### Added

- `PressableFeedback`: HeroUI Native press feedback for any content. It uses the
  width-compensated 0.985 scale and a 10% `#3f3f46` / `#d4d4d8` highlight stacked
  above the content. Also `Modifier.pressScale` and `pressedSurfaceColor` for nodes
  that paint their own fill.
- `CloseButton`: a 32dp circular icon-only tertiary button with an 18dp muted icon.
  CalendarPopup, Snackbar, Notification and ImageViewer now use it.
- `Link` and `LinkButton`. Link is foreground medium text with a separator-colour
  underline and optional icons. LinkButton is a ghost button with no padding and
  no highlight.
- Field text primitives `FieldLabel` and `FieldDescription`, next to `FieldErrorText`,
  plus `FieldDefaults.labelGap`.

- `Alert`: an inline status message on a surface card, with five statuses, an
  action slot and an optional close button.
- `InputOTP`: one-time code entry. A single hidden native field owns the value,
  the keyboard and paste; the slots only display it, with an accent outline and
  a blinking caret on the active slot.
- `SwitchGroup`: a labelled set of settings, each with an optional description,
  toggled by tapping anywhere in the row.
- `TagGroup`: wrapping tags with single, multiple or no selection, three sizes,
  and optional removal.
- `ScrollShadow`: fades the edges of a scrolling area while content is hidden
  past them, vertical or horizontal.

- `ComboBox`: a text field with filtered suggestions, using Select's panel. Optional
  `autoFocus` opens the field and the suggestions with the screen.
- `NumberField`: a number that can be typed or stepped, with decimals, negatives,
  bounds and the field text stack.
- `ToggleButton` and `ToggleButtonGroup`: buttons that stay pressed, single or
  multiple selection.
- `ButtonGroup`: related actions joined into one pill, with `ButtonGroupDivider`.
- `AvatarGroup`: overlapping avatars with a "+N" counter.
- `pullRefreshItem` and `rememberPullRefreshState`: pull-to-refresh with a themed
  indicator and translated copy, over the platform list gesture.
- `CloseButton` takes an `icon`, so other icon-only controls share its shape.

- `InputGroup` with `InputGroupAddon` and `InputGroupDivider`: a field with attached
  blocks (a country code, a unit, a "send code" action) sharing one frame. An Input
  inside a group drops its own surface.
- `NoticeBar`: a running announcement strip with tones, an action slot and a close
  button. It scrolls only when the text does not fit, and never under reduced motion.
- `Upload`: attachment tiles with thumbnails, progress, retry and remove. It owns no
  platform access; picking and transfer stay with the host.
- `DateRangePickerInput`: a field trigger over the calendar's range selection, with
  placeholders per end, a clear button and an error line.
- Soft status colour roles (`primarySoft`, `successSoftForeground`, …) on `Colors`,
  generated in OKLab from the reference mix ratios. Alert, TagGroup and NoticeBar read
  them instead of mixing colours themselves, and `withBrandAccent` carries the soft pair.

- `Typographies.Platform` (the previous iOS scale, 17 body with emphasis at 600) and
  `Typographies.Web`, for apps that want them back.
- Accessibility pass: CloseButton, rating stars and upload tiles carry translated
  labels; tags, toggle buttons, segmented controls and tabs announce their state;
  decorative icons are silent. The contract is in the engineering spec.

### Changed

- **A pressed row fills its card edge to edge.** The row press scaled by 0.98, which on
  a full-width row left a sliver of card showing down both sides, so the press stopped
  short of the edges. Rows now fill; the corners come from the card's own clip, so the
  first and last rows round with it and the rows between stay square, as the platform's
  lists do. Discrete targets — menu and action sheet options, chips, tiles — keep the
  scale, which is what the reference scales.
- **Dialog actions follow the platform alert, not a screen's taste.** `DialogActionLayout`
  is resolved from the actions' roles and count by a tested pure function: one action
  fills the card (BLOCK), two ordinary ones split the row at equal width with Cancel
  leading (SPLIT), three or more, a destructive one, or a long label stack full-width
  with Cancel last (STACKED). The HeroUI form footer — small buttons on the trailing
  edge — remains as an explicit `actionLayout = TRAILING` for a dialog whose body is the
  point. Full-width actions share the 48 medium height; text sits 20 above the actions
  (was 32), the reference example's own spacing. `DialogContent` gains `actionLayout`.
- `TabPager`: the pages a `Tabs` bar selects between, swipeable side to side, with the
  selection shared so a tap scrolls and a swipe moves the bar. Give it the space it
  should have — `weight(1f)` in a Column — since a pager that claims the parent's whole
  height scrolls back into a viewport that runs off the screen.
- **Tabs default to the reference's `primary` variant**: a `segment`-coloured pill
  sliding on a `default`-coloured track, drawn by the same track as SegmentedControl.
  Ours defaulted to the underlined `secondary` variant and, under CAPSULE, filled the
  selected tab with the brand colour — between them, a plain `Tabs` read as a Material
  tab bar rather than an iOS segmented control.
- **A menu hangs off its trigger.** It carried the 9dp anchor gap that belongs to a
  tooltip or a popover pointing at something; under a NavBar action slot, which is
  `fillMaxHeight`, that gap is measured from the bar's bottom edge and left the menu
  reading as detached from the icon that opened it.
- **A floating surface paints the overlay role, not `surface`.** The reference draws the
  line by elevation — menu, popover, dialog, sheet and toast all paint `--color-overlay`
  — and half of ours had drifted onto `surface`, ContextMenu and BottomSheet among them.
  A `Material` now names its role and `MaterialSurface` resolves it, so the answer lives
  in one place instead of at each call site.
- **A menu is visible over a full-bleed `surface` page.** Dark lifts the overlay role a
  step above surface, the lever the reference's own worked theme uses; light strengthens
  the overlay shadow, since `surface` is already pure white and has no headroom left.
  Both measured on the simulator and recorded in `HEROUI_NATIVE_ALIGNMENT.md`.
- **A pressed row swallows the lines on both sides of it**, as the platform's lists do.
  A separator belongs to the pair of rows it sits between, so the container — CellGroup
  or List — hides it while either of them is pressed; left showing, it cut the highlight
  in two. Rows get their interaction source from the container through
  `LocalRowInteractionSource`, since a row cannot reach a line drawn outside its bounds.
- **The hairline matches the platform.** Measured against the system settings list on the
  same simulator: #E8E8E8 at 1dp in light, (44,44,46) in dark. Ours was #D8D8D8 at 0.5dp
  — thinner, and darker to compensate, which is what read as heavy.
- **Row separators use a lighter hairline.** `Colors.separatorSecondary` (reference
  `--color-separator-secondary`) lands near #D8D8D8 on white; rows were being ruled with
  the strong `separator` near #AAA, which is meant for the sheet grabber and for
  dividers between whole sections, and drew a grid over every card.
- **One row implementation.** There were two: `components.cell.Cell` behind CellGroup,
  and a second internal `Cell` behind `ListItem`, with its own geometry, its own press
  state and a separator drawn by each row — which is why the last row of a ListItem list
  carried a line under it and why rows pressed differently on different screens.
  `ListItem` is now a naming wrapper over `Cell`, and the duplicate is gone.
- `List` honours `ListTokens.divider`. The flag existed, `ListTokens.Settings` promised
  separators, and the DSL drew none. It now uses CellGroup's rule — before every row but
  the first — so a list and a group of the same rows are ruled the same way, and a
  section header starts a fresh run.
- **The sample builds every screen out of the kit.** It had been hand-rolling what the
  components already provide — a row, a segmented choice, an icon button — which is how
  the home list ended up with no press response. Raw tap modifiers are gone from the
  sample and `check_sample_uses_components.sh` keeps them out.
- **Every tap target answers the finger**, including the sample's own screens. The
  press-feedback guard covered the library only, so the demo home page — the first list
  anyone touches — kept a hand-built row with a bare clickable and a "›" character for a
  chevron. It is a Cell now, and the guard covers the sample. Cell was a bare `clickable`, and so were
  tags, stepper buttons, accordion headers, pagination pages, anchor links, transfer
  rows, cascader options, navigation menu items, tabs, the notice bar, notifications,
  the empty-state action, the picker's confirm and cancel, the image viewer's delete
  and the back-to-top button: the action ran with nothing on screen acknowledging the
  touch. Radio built an interaction source and never read it. All of them now use the
  shared feedback (`rowPressFeedback`, `pressScale`), and `check_press_feedback.sh`
  keeps it that way.
- `menuItemFeedback` is now `rowPressFeedback`: the same row press, no longer named
  after menus alone (internal).
- **The default type scale is now the reference scale** (12/16, 14/20, 16/24, 18/28,
  emphasis at 500), the same on every platform. It was per-platform — 17/15/20 on iOS,
  a denser scale on the web — so one screen was a different size on each and neither
  matched the reference. Text shifts by a step in consuming apps; `Typographies.Platform`
  restores the old metrics.
- Sheets: BottomSheet and ActionSheet space their options apart as the reference does
  for a sheet-presented menu, instead of stacking them flush, and the header sits on the
  same left edge as the option text.
- ActionSheet renders through BottomSheet's chrome rather than its own copy, so it now
  has the grabber, the entrance animation and drag-to-dismiss it was missing.
- BottomSheet and Dialog titles are text-lg as the reference specifies. Both used the
  body size, which left the heading the same size and weight as the text under it.
- Rate redrawn: both layers use the same star glyph, the active layer is clipped per
  star, and the track is muted rather than a heavy outline. A half star now lines up
  exactly with the star under it. Tapping the leading half of a star gives the half
  score (`allowHalf`), `allowClear` resets on a second tap, fractional scores snap to
  the nearest half or whole star, and stars take the press scale. `icon` / `emptyIcon`
  now take icon names rather than text glyphs.
- Input, Textarea and Form item labels render through `FieldLabel`. The required
  asterisk now follows the label, as in the reference.
- Field clear buttons tint with the reference press highlight instead of a
  foreground mix.
- Fixed: press scale for icon controls measured width in pixels, not dp, which
  made the shrink about three times too weak on 3x screens.
- Fixed: `Input(autoFocus = true)` did nothing inside a lazy list. The request ran
  during the first composition, before the field was attached, and never retried.

## [1.0.0-beta3] - 2026-09-20

Published to Maven Central. See [release readiness](docs/BETA3_RELEASE_READINESS.md)
for the verification record and the known limitations. Earlier implementation notes are preserved
in [the pre-beta3 archive](docs/_archive/pre-beta3/CHANGELOG.md).

### Design system and components

- Align the default design with the pinned open-source HeroUI Native reference,
  not Tamagui or paid HeroUI Pro presets. Brand accent and shape remain independent.
- Unify field hierarchy, focus/press feedback and disabled appearance. Input and
  Textarea labels default above the editor; explicit horizontal layout remains.
- Improve Select/tree selection presentation, navigation and sample composition;
  remove redundant example wrappers and misleading platform-specific labels.
- Introduce shared layered surface decoration, border styling and platform-aware
  font resolution. Rendering limitations remain documented; not every legacy
  component has migrated to the shared surface renderer.
- Preserve PRIMARY as Button's default theme; DEFAULT explicitly selects neutral.
- Match sample status-area backgrounds to their navigation bars. Keep the Android
  system navigation bar transparent, including after theme changes.

### Data and runtime

- Add DTCG 2025.10 Format/Resolver validation and deterministic Kotlin generation,
  including composite material tokens, color conversion and font fallback lists.
  See [adapter policy](tokens/README.md); data support is not universal pixel parity.
- Consolidate safe-area and overlay contracts and typed route navigation.
- Cover calendar, slider, grid, navigation and token/runtime behavior with regression
  tests. Calendar uses the local Gregorian date; slider steps are range-relative.

### Compatibility and packaging

- Removed ButtonType.GHOST: migrate to TEXT. Navigator uses NavRoute-typed entries
  instead of String routes and external payload maps; controller identity is owned
  by the framework. See [migration notes](docs/MIGRATION_1_0.md).
- Public theme/text/surface API additions require downstream recompilation; a
  refreshed API baseline does not establish binary compatibility with beta2.
- Kuikly 2.28.0 (from 2.27.0); align consuming renderers, KSP bindings, iOS Pods and
  the ohos package to the same version.
- CI now explicitly runs Android Kotlin tests/lint and browser Kotlin tests, in
  addition to existing generation, guardrail, build and API checks.

### Overlays aligned with HeroUI Native

- Dialog follows the reference dialog: start-aligned title and muted description,
  20 padding, radius 24, width capped at 384 with 20 from each edge, and real
  Buttons (stacked danger + neutral Cancel, or an end-aligned row). The iOS
  alert layout with hairline-split action cells is gone; `DialogAction` roles are
  unchanged.
- Menus (ContextMenu, PopoverMenu), ActionSheet and BottomSheet lists use the
  reference menu row: radius 16, animated press fill (default, or danger at 10%)
  with a 0.98 press scale over 150ms, no separators. ActionSheet is one sheet with
  Cancel as a neutral button inside it; BottomSheet headers are start-aligned.
- Every overlay surface drops its extra border and uses the overlay colour and
  shadow stack. Panels and dialogs are radius 24, sheets 32. Toast is an overlay
  surface with soft status label colours instead of a solid colour block.
- Scrim is the reference backdrop (black 20%, was 55%). Overlays enter over 200ms
  and leave over 150ms; dialogs scale from 0.96, anchored panels slide up to 12
  from their trigger and scale from 0.97. Menu/popover offset is 9.
- New `Colors.separator` role (reference `--separator`) for Divider and the sheet
  handle; it was drawn with the lighter border colour.
- All values come from new DTCG tokens (overlay geometry, menu geometry, overlay
  motion, backdrop, separator).
- Sample: `MainDemo` mounted two nested `App`s (the base `View` wrapper plus its
  own), so toasts and the imperative ActionSheet rendered on the light theme above
  the real one. The guard now rejects that shape.

### Controls aligned with HeroUI Native

- SegmentedControl follows the Tabs primary variant: a `default` pill track with
  a white `segment` pill that springs between options (stiffness 1200, damping
  120). It was a bordered white track with a gray selected cell.
- Tabs underline is one 2px accent indicator as wide as the selected tab and
  spring-animated, instead of a fixed 20dp stub; labels are medium weight.
- Text fields and field triggers (Input, Textarea, SearchBar, Select, DatePicker,
  Cascader, TreeSelect) drop the 1dp border for the reference field shadow;
  `cardStyle` remains the filled variant for use on surfaces.
- Checkbox, Radio and Switch labels and Cell titles use the base size at medium
  weight (were the large body size or semibold title).
- New `Colors.segment` role and DTCG tokens for tabs geometry and indicator spring.

### Fixes

- Input/Textarea enforce `maxLength` inside the native field; previously the
  platform editor kept rejected characters while the counter stopped at the limit.
- DecoratedSurface no longer throws under unbounded (intrinsic) constraints; on iOS
  this terminated the app when a ContextMenu opened.
- Sample Settings page handles BACK and edge swipe like other pages.
- iOS Kotlin tests link against the real Kuikly host (`scripts/ios_native_tests.sh`,
  `-PgearuiIosTestHostDir`); CI's iOS job runs them.
- SearchBar gains `variant: FieldVariant` and defaults to the filled SECONDARY
  field: with field borders gone, a white search bar vanished into white headers.
- Single-line `cardStyle` Inputs take the fixed field height; they measured their
  content row to zero and showed an empty pill (text, placeholder, prefix, suffix).
- DecoratedSurface (Card and other decorated surfaces) redraws its outline and
  shadow when resized, instead of keeping the first size's border.
- NavBar defaults to `surface`, matching the bottom navigation bar.
- Textarea keeps the caret after existing text when the field is rebuilt.
- Sample pages run their lists under the iOS home indicator instead of painting a
  solid strip over it.
- Input: revealing a password (`isPassword` true -> false) now unmasks on iOS.
- HeroUI alignment: Card draws no outline by default (surface shadow only; pass
  `borderColor` to keep one); CellGroup gets the surface shadow; Skeleton defaults
  to shimmer (1500ms) on the muted text colour at 30%; Avatar fallback text is
  12/14/16 at medium weight in the foreground colour; Loading sizes are 16/24/32.
- Input and SearchBar clear buttons get the Button press feedback (width-compensated
  scale and neutral highlight), as the reference's icon-only tertiary buttons.

### Documentation

- [SPEC](docs/SPEC.md) is the authoritative entry. Visual rules, runtime contracts,
  DTCG adapter policy, source provenance and acceptance evidence have distinct owners.
- Superseded rules are retained losslessly in a non-normative archive.

## [1.0.0-beta2]
