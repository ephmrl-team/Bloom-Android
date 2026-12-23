# Animations, Material 3 Expressive and MaterialGlass

Read this before touching motion, transitions, the composer or anything that reacts to the keyboard.
Glass engine internals and the optimization rules live in [`glass.md`](glass.md).

## Motion rules

- Motion specs come from `MaterialTheme.motionScheme` (`defaultSpatialSpec()`, `fastSpatialSpec()`,
  `defaultEffectsSpec()`, `fastEffectsSpec()`). M3 Expressive components already use it — do not override their
  springs with hardcoded `tween` values. For custom motion use the actor/reactor split: one slow spatial spring for
  position/size, faster effects springs for color/alpha/shape.
- Prefer compositor-only properties: `graphicsLayer { alpha / translationX / translationY / scaleX / scaleY / rotationZ }`,
  `drawWithContent` and `drawBehind`. Avoid animating layout sizes (`Modifier.size`, `padding`, text width) — they
  force a layout pass every frame and make text jump or re-wrap. Measured exceptions: the composer's 1–5 line growth
  and IME-driven padding (`ChatFooter`/`KeyboardState`); don't add new layout animations without a measurement.
- One explicit animation per state change, scoped to its own value. Never start animations from composition
  (`remember { Animatable(...) }` launched in composition); start them from events or `LaunchedEffect(key)`.
- Read animated values in the draw/layout phase, not in composition: pass lambdas to `graphicsLayer`, `drawBehind`
  or custom `Layout` (`Modifier.offset { IntOffset(...) }`, not `Modifier.offset(x.dp)`), or use `derivedStateOf` and
  `snapshotFlow` so only the animating node is invalidated.
- Respect Reduce Motion: read the system animator duration scale (`Settings.Global.ANIMATOR_DURATION_SCALE == 0`, or
  `LocalMotionDurationScale` when provided). Drop travel/blur/shape morphs, keep opacity. Material components already
  honor the scale; custom `Animatable`/`animate*AsState` code must honor it explicitly.
- Keep the animated value small and local: put per-frame values (IME progress, audio level) in a tiny state holder
  that only the animating composable reads, so the rest of the screen is not recomposed.

## Material 3 Expressive

- Use the expressive component set before building custom UI: `ButtonGroup` (adaptive width squish via
  `Modifier.animateWidth(compressionLimit)`), `SplitButton`, `ToggleButton` family, expressive `TextField`/`OutlinedTextField`
  (`TextFieldDefaults.roundedShape`, `tonalColors()`), shape-morphing chips, `FloatingToolbar`/`HorizontalFloatingToolbar`,
  `LoadingIndicator`/`ContainedLoadingIndicator`, `WavyProgressIndicator`, expressive `ListItem`, `MaterialShapes`.
- Shapes are state: resting pills use `RoundedCornerShape(50%)`, FABs 56 dp / 16 dp corners, 80 dp / 20 dp, 96 dp / 28 dp;
  pressed state morphs to an even rounded rectangle (8/12/16/20/24 dp for 32/40/56/96/136 dp heights). Use
  `MaterialShapes` `RoundedPolygon` morphs (`toShape()`/`toPath()`) instead of cross-fading two shapes.
- No ripples on glass surfaces (`LocalRippleConfiguration = null` inside glass scopes); press feedback is the
  MaterialGlass press formula in [`glass.md`](glass.md).
- Icons are the custom vector drawables in `res/drawable/ic_*.xml`; never add `material-icons-extended` (the upstream
  MaterialGlass demo imports it and those imports must be replaced during the port).

## MaterialGlass

- Glass floats above content only: fixed/floating chrome (composer, FAB, bottom bar, floating toolbar, context menu),
  never scrolling list rows or cards. One color family per screen; container/accent roles from `BloomTheme`.
- One `GlassScope` per screen overlay that hosts glass; all glass elements on that layer share the scope so they can
  merge. Gooey merging (`TravelMergeRadius`) happens only while elements travel, never at rest.
- Glass appearance comes from `BloomTheme.glass` tokens (bevel, extrusion, strength, aberration, blur, tint); the
  "clear glass" setting reduces tint/blur through those tokens, not by branching in components.
- Never stack a glass surface on a glass surface. Toolbar chrome inside a `GlassScope` is either glass or plain content,
  not both.
- Upstream MaterialGlass requires API 34 and re-records a full-scope backdrop layer every draw. The vendored copy in
  `:materialglass` is adapted to API 33 and reworked per [`glass.md`](glass.md) — do not pull upstream code without
  re-applying those changes.

## Keyboard tracking

- `KeyboardState` (`ui/chat/composer/KeyboardState.kt`) owns IME geometry. It exposes a single `progress` in `0...1`
  and the IME height; views use its helpers (`imeBottom`, `paddingFor`, `dockedHeight`, `progressFor`) and never read
  `WindowInsets.ime` in more than one place per screen.
- Never animate the keyboard yourself and never combine `imePadding()` with a second manual IME offset. Edge-to-edge
  stays on (`enableEdgeToEdge()`); consume `WindowInsets.ime` once, in the chat screen inset.
- While the keyboard moves, the composer changes only its paddings and the glass position. Text keeps its width during
  the keyboard transition; growth between one and five lines happens on typing, not during the keyboard move, because
  animating text width/line limit there makes the message jump.
- `ChatComposerInset` isolates the per-frame IME value so only the inset recomposes, not `ChatScreen`.
- Dismiss the keyboard on list scroll through the chat list's nested-scroll connection (`imeNestedScroll()` or an
  explicit `NestedScrollConnection`), not by calling `clearFocus()` from arbitrary places.
