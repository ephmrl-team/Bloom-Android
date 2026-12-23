# Navigation and chrome

Read this before adding a screen, a route, a toolbar or a header/footer that floats over scrolling content.

## Routes

- App-level navigation goes through `Router` (`ui/navigation/Router.kt`): `push(_:)`, `pop()`, `replace(_:)`,
  `presentModal(_:)`, `dismissModal()`. It owns the back stack for the Chats tab and `modal: ModalRoute?`; modal
  screens are hosted in the single modal host in `BloomApp`. Screens are identified by sealed `Route`/`ModalRoute`.
- Add a screen by extending `Route` (push) or `ModalRoute` (modal) and handling it in the single `when` in
  `BloomApp`/`RootScreen`. The Settings tab owns its own nested stack and `SettingsRoute`
  (`ui/settings/SettingsRoute.kt`); keep its destinations there. Never add another cross-screen navigation mechanism.
- Self-contained flows may own local state: `AuthFlow` has its own back stack, the mnemonic quiz is a local bottom
  sheet, legal documents are local sheets, and export/forward/legal screens host their own top bar. Do not use local
  state for a new screen-level modal that belongs in `Router`.
- Selecting a chat while a modal is open uses `selectChat(id:)`: it stashes a `pendingRoute` and dismisses the modal,
  then pushes the pending route after dismissal (`pushPendingRouteIfNeeded()`). Do not push and dismiss in the same
  frame — the push is dropped.
- `Router` is a single `@Stable` holder created at the activity root and provided through a `CompositionLocal` or
  passed explicitly; screens never own a back stack. Back is handled with `BackHandler`/`PredictiveBackHandler` and
  the system back gesture (`android:enableOnBackInvokedCallback="true"` stays on).

## Tabs and stacks

- `MainScreen` uses a Material 3 navigation bar / MaterialGlass floating bar for the three tabs: Saved, Chats, Settings.
  The Chats tab renders the router's Chats stack; Settings owns a separate stack with `SettingsRoute`. Keep one
  native-feeling bar — no per-screen custom bars, no custom transitions between tabs.
- The tab bar is icons-only (custom drawables) with accessibility labels from `strings.xml`; it is not restyled per
  screen. The Saved tab stays a placeholder until parity work says otherwise.

## Toolbars

- Use Material 3 `TopAppBar`/expressive header patterns with `WindowInsets` handled by the screen scaffold; edge-to-edge
  stays on. Only the chat list title is 18 sp bold rounded with a leading 23 dp custom icon and a 6 dp gap
  (`BloomTheme.chatListTitle`). Every other toolbar title is 17 sp semibold rounded (`BloomTheme.toolbarTitle`).
- Toolbar buttons carry a `contentDescription`; icons are custom vector drawables (`ic_*`). Never draw or generate an
  icon; ask before adding a new one.
- Do not add a solid background to the toolbar yourself. When content scrolls under a floating header/footer, use the
  glass/progressive-blur chrome rules below and keep the content padded by the measured chrome height.

## Buttons

- A button is at least 48×48 dp (Material accessibility minimum); icon-only toolbar buttons are 48×48 dp with a 24 dp
  icon (28 dp for primary toolbar actions). Buttons that a screen sizes explicitly (primary action buttons: full width,
  52 dp tall) follow the Settings tokens in `docs/reference.md`.
- Primary actions use Material 3 Expressive `Button`/`SplitButton`/`ButtonGroup`; no custom ripple shapes on glass.

## Context menus

- Chat bubbles use the custom glass menu built on the MaterialGlass engine (`ui/chat/menu/ChatContextMenu*`): an
  overlay in the screen's `GlassScope` lifts the bubble, dims the backdrop, suspends the keyboard and restores focus
  when the bubble returns. It is not a native `DropdownMenu`.
- Menu actions live in `ChatMenuActions` (`copy`, optional `reply`, optional `forward`, optional `delete`). Match the
  iOS paused state: delete and reactions are parked until the maintainer enables them; keep the action model ready.
- Do not replace the bubble menu with a native `DropdownMenu`/`AlertDialog`; the only native dropdown menus are on
  chat list rows for Pin/Unpin and Mute/Unmute.
- Menu icons follow one rule: `onSurface` for normal actions, `error` red for destructive ones. Glass menu items are
  56 dp pills with an 8 dp gap; see `docs/glass.md` for sizes and press behavior.

## Floating chrome

- Floating headers and footers (chat list header, chat top bar, composer, new-message search, mnemonic screens,
  settings header) draw over scrolling content with either MaterialGlass or the Compose progressive-blur helper
  (`ui/components/ProgressiveBlur.kt`, requires the Compose version pinned in `docs/reference.md`). Never replace it
  with an opaque fill. Glass surfaces never sit on scrolling content — only on the floating layer above it.
- Bottom chrome (composer) belongs in the screen's bottom inset (`Scaffold`/`Box` with `WindowInsets.navigationBars`
  and IME handling from `docs/animations.md`); the list keeps `reverseLayout`/bottom anchoring so new messages pin to
  the bottom and scrolling to the bottom uses the floating glass button.
- Modal sheets use `ModalBottomSheet` with the sheet background token; a sheet with a floating toolbar uses the sheet
  background color for its blur, never the screen background.
