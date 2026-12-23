# MaterialGlass: vendored engine and optimization rules

Read this before touching `:materialglass`, any glass component or any screen that hosts glass.
Upstream: `https://github.com/Rahkeen/MaterialGlass` (MIT, "exploration not a library", API 34+, Compose BOM 2026.12.00).
Vendored copy lives in `materialglass/` as a library module `:materialglass` with package
`pw.ephmrl.bloom.glass` (engine in `glass/`, components in `components/`, tokens in `theme/`).

## Port constraints

- API 33 minimum: `RuntimeShader`, `RenderEffect.createRuntimeShaderEffect`, `createBlurEffect` and `createChainEffect`
  exist on Android 13, so the engine runs there. `compileSdk`/`targetSdk` follow `docs/reference.md`; `RenderNode.setBackdropRenderEffect`
  (SDK 37.2+) is a future slot, not a requirement.
- No `material-icons-extended`: upstream components import it; replace every icon with a custom `ic_*` vector drawable.
- The engine never imports app code (`ui/`, `sdk/`, `core/`). App code imports the engine only through its public
  surface: `GlassScope`, `Modifier.glass(...)`, `GlassAppearance`, `GlassCorners`, `GlassGroup`, `GlassShrink`,
  components (`GlassFloatingToolbar`, `GlassFabMenu`, `GlassSplitButton`, `GlassButtonGroup`, `GlassIconButton`,
  `GlassMediaControls`, `GlassRadialMenu`).
- `:materialglass` keeps its own theme seeds/type only for the playground; the app passes its own `BloomTheme` colors
  and `GlassAppearance` tokens. Upstream `playground/` and `scenes/` are not ported (keep as sample only if needed).

## Design rules (from upstream docs/appearance.md and motion.md)

- One color family per screen (primary by default): container/on-container at rest, accent/on-accent active; container
  color is the glass tint at ~75% alpha. Don't mix families on one screen. One seed (Tonal Spot or dynamic wallpaper);
  animate every color role on theme/seed change.
- Glass floats above content only, never on scrolling content. Sizes: toolbar bar 64 dp tall with 8 dp padding, FABs
  56/80/96 dp (corners 16/20/28), menu items 56 dp pills, media controls 96 dp tall (side 64, play 128). Gaps: 8 dp
  between neighbours, 4 dp stacked. Pills at rest (`radius = height/2`); pressed morphs to an even rounded rect.
- Glass defaults: bevel 20 dp, extrusion 6 dp, strength 100, aberration 32, blur 2 dp (1 dp over video); scale bevel
  with piece height. Dot-grid/photo backdrops in the playground for judging glass.
- Motion (12 principles): one surface many shapes (smooth union; hidden pieces tucked behind the main shape, come out of
  one anchor); gooey only in motion (`TravelMergeRadius <= 60 dp * 4t(1-t)`, crisp at rest); actor/reactor springs
  (actor slow spatial, reactors stiffness 60 / damping 0.45, total size constant along layout axis, neighbours give
  way); one expansion driver remapped (content fades first 20%, shrink delay 35%, widen delay 60%, travel bell);
  bouncy out / calm in (visibility threshold 0.0001, 40 ms stagger nearest-first out, farthest-first in, reverse
  mid-flight preserves velocity); one press formula (no ripples, pressed corner 8/12/16/20/24 dp at 32/40/56/96/136 dp
  heights, scale 1.12x, neighbours squish/push, grow from anchor, whole shape presses); every tap full bump (release
  waits until press ~75% in); sweep presses across siblings with haptic ticks and sticky hit-testing; overshoot is part
  of the effect (clamp press >= 0, don't clamp reactors, clamp expansion travel axis); animate in layout/draw not
  composition (read `Animatable` in measure/layout/draw, pass lambdas, round edges not sizes); color in motion
  (container→accent on effects spring, icon crossfade on fast effects spring).

## Performance rework (required before shipping glass screens)

Upstream captures a whole-scope backdrop `GraphicsLayer` every draw, records an extra layer per batch, evaluates 4 SDFs
per pixel for normals, and recreates `RuntimeShader`/`RenderEffect` per batch. The vendored engine must:

1. **Capture once per invalidating frame.** Record the scope content into one offscreen layer only when content or
   layout actually changes (dirty flag from snapshot/placement invalidation). Do not re-record it every draw, and do not
   allocate a second `GraphicsLayer` per batch: composite all glass batches from the single captured layer.
2. **One shader pass per frame.** Cache `RuntimeShader` and `RenderEffect` instances (by appearance key) and apply one
   chain per scope, not per batch. Prefer a single AGSL pass that samples the captured backdrop with its own bounded
   blur taps instead of a `RenderEffect` blur chain per batch; fall back to one `createChainEffect` when taps are not
   cheaper on a given GPU.
3. **Cheaper SDF/refraction.** Compute normals from the smooth-union distance with analytic or 2-tap derivatives
   instead of 4 full SDF evaluations; early-out pixels outside the glass bounding box (or scissor to glass bounds);
   cap `MAX_GLASS_SHAPES` to what a screen actually uses; skip chromatic aberration when the backdrop is static/flat.
4. **Resolution and tiers.** Render the glass layer at reduced resolution (e.g. 0.5x) and upscale — blur hides it —
   with a quality tier (high/medium/low) chosen from device GPU/RAM and a user "clear glass" toggle that lowers blur
   and tint. Low tier may fall back to a simple translucent blur.
5. **Zero per-frame allocations** in draw/measure: reuse float arrays, matrices, paths and shader uniform buffers; no
   string formatting, no `Path` allocation per frame.
6. **Lifecycle and invalidation hygiene.** Pause shader work when the window is not visible or the app is backgrounded;
   don't redraw glass when only unrelated state changes; respect animator duration scale 0 / reduce motion by snapping
   animations and skipping travel merge.
7. **Measurement.** Every change ships before/after numbers from `Scripts/perf_check.ps1` (Janky frames, p95 frame time,
   missed vsyncs, first-frame shader compile hitch) on the API 33 emulator, plus a Macrobenchmark/JankStats test when
   the perf harness lands. A change that cannot show an improvement is reverted.
