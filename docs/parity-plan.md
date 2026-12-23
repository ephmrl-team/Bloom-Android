# Parity plan: Android → iOS feature set

Goal: bring `Bloom-Android` to feature parity with `Bloom-iOS` (iOS 26 app + `bloom-core` logic), using native
Material 3 Expressive, custom icons ported from the iOS asset catalog and the vendored MaterialGlass engine adapted
to API 33 and reworked for performance. No Firebase for now. This document is the plan; no app code is written yet.

## Baseline

| Area | iOS (`Bloom-iOS` + `bloom-core`) | Android today (`Bloom-Android`) |
| --- | --- | --- |
| UI | SwiftUI + Liquid Glass, iOS 26 | Compose + Material3 2026.02.01 (purple dynamic scheme), no glass |
| SDK | `BloomCore` wraps full `BloomRoot` API | `BloomClient` wraps a subset of an **old** `BloomRoot.aar` |
| Auth | Onboarding carousel, recovery phrase, Face ID unlock/quiz, legal consent | Welcome carousel, 12-word input, register/login/restore |
| Chats | Search, pagination, pinned/muted, swipe/context actions, optimistic send, drafts, unsent, link previews, threads, reply, copy/reply/forward menu, export, forward, scroll-to-bottom | Basic list + chat, reply, threads, typing, statuses; no drafts, previews, actions, forward, export, glass |
| Media | Attachments (photo/video/camera), WebP avatars + ThumbHash, cloud storage hub, media quota/files/delete | None |
| Settings | Profile header/QR, appearance (mode + accents + clear glass), keys/fingerprint, biometric-gated phrase, notifications, language, storage hub, server status, about/legal/log export, logout/delete account | Profile, phrase (no biometric gate), keys, appearance (mode only), basic storage, about, logout |
| Platform | APNs push, server/network monitors, debug overlay, tests, CI, verify scripts | No push, no tests, no CI, no docs |

Confirmed SDK facts: `bloom-root/client` (Go 1.26.5) already exports everything the app needs — messages/threads/seen/
send-with-attachments, delete message/chat + `MessagesDeletedListener`, drafts, unsent, media upload/download/quota/
list/delete + thumbhash, link previews + listener, avatars upload/delete, users (search/get/edit/block/unblock/report/
deleteAccount/getByUsername), presence/typing, pin/mute, push token register/unregister, exchange, memory/log.
The committed `app/libs/BloomRoot.aar` exposes only the old subset of the SDK and must be rebuilt.

## Target architecture

```
app/src/main/java/pw/ephmrl/bloom/
  core/            BloomLog, formatters, text parser, grouping, thumbhash, export, fingerprint rules
  sdk/             BloomClient (full wrapper over BloomRoot), BloomApi interface, BloomListeners, BloomJson, models, BloomStorage
  data/            repositories/state holders: SessionStore, ChatsStore, MessagesStore, ProfileStore, MediaStore, SettingsStore, ServerStatusStore
  ui/
    navigation/    Router, Route, ModalRoute, RootScreen
    theme/         BloomTheme (tokens above), expressive color/shape/motion, type, GlassTokens, AppearanceStore
    components/    Avatar, BloomTopBar, ProgressiveBlur, Skeletons, Dialogs, SettingsCard/Row/..., icons helpers
    auth/          Welcome, SignIn, Mnemonic (entry, reveal, quiz), Legal
    main/          MainScreen, bottom bar (glass), tabs
    chatlist/      chat list, search, rows, swipe/context actions, prefetch
    chat/          ChatScreen, MessagesStore, list, bubbles, composer, drafts, link previews, attachments, forward, export, context menu
    newmessage/    user search + pending chats
    profile/       profile, edit profile, avatar picker/crop, block/report
    settings/      SettingsScreen + routes: profile, QR, appearance, keys, recovery phrase, notifications, language, storage hub (cloud/local), server status, about/legal
    saved/         placeholder (same as iOS)
    debug/         memory overlay, server monitor
materialglass/     :materialglass library module (engine + components, API 33, reworked per docs/glass.md)
app/src/test/      JVM unit tests
app/src/androidTest/ Compose UI tests + Macrobenchmark later
```

Key decisions:
- Keep one `:app` module plus `:materialglass`; no multi-module refactor of the app itself.
- Expand `sdk/BloomClient` to wrap every `bloom-root/client` export (JSON variants, byte arrays, listeners) and put
  a Kotlin `BloomApi` interface in front of it so state holders/tests use fakes; mock mode via intent extras in Debug.
- Rebuild `BloomRoot.aar` with `scripts/build-sdk.sh` (gomobile, `-androidapi 33`, stripped with `-ldflags="-s -w"`,
  plus the `modernc.org/libc` Android x86_64 seccomp patch).
- Bump baseline to minSdk 33, compileSdk/targetSdk 37.1, Compose BOM 2026.12.00, Kotlin 2.3.x, Material3 1.5.0, Coil
  3.5.0, MaterialKolor 5.0.1, Media3 1.11.1 (approved in `reference.md`); migrate MaterialGlass from its `:app` demo
  into `:materialglass` and drop `material-icons-extended`.
- Port the iOS SVG icons to `res/drawable/ic_*.xml`; keep the iOS icon names mapped in one `BloomIcons` object.
- Strings: move to `values/strings.xml` + `values-ru/strings.xml`, keyed like the iOS catalog; add all parity strings.

## Phases

### Phase 0 - Foundations (done)

Status: completed. All strings and SVG icons from the iOS catalog are ported, `BloomRoot.aar` is rebuilt for API 33
with the full export set, `BloomClient`/`BloomApi`/`MockBloomApi` cover every SDK area, `:materialglass` is vendored
at API 33, theme tokens/accent store/glass tokens/router/shared components/test infrastructure are in place, and the
existing screens build, run on `Bloom_API_33` and launch in mock mode.

1. Rebuild `BloomRoot.aar` from `../bloom-root` with gomobile; verify it loads on API 33 and exposes the full export set.
2. Expand `BloomClient` + `BloomListeners` + models for: delete chat/message + deleted listener, drafts, unsent, media
   upload/download/quota/list/delete/thumbhash, link previews + listener, avatar upload/delete, block/unblock/blocked/
   report/delete account, userByUsername, pin/mute, syncMessageDeletions, push token register/unregister (already there).
   Add `BloomApi` interface + `MockBloomApi` (empty/error/large scenarios) and mock launch extras.
3. Bump Gradle/Compose/Kotlin/Material3/Coil/MaterialKolor/Media3 versions and minSdk 33; add `:materialglass` module
   with upstream engine/components (icons replaced) and API 33 adaptation; keep the app building.
4. Add `BloomLog`, strict JSON helpers, `BloomStorage` hardening (kept key on logout, biometric-ready), network security
   config, theme tokens + expressive theme + accent store + `GlassTokens`, custom icon drawables, string catalogs.
5. Add `Router`/`Route`/`ModalRoute`, `RootScreen`, shared components (Avatar, BloomTopBar, ProgressiveBlur, skeletons,
   Settings cards), test infra (`BloomApi` fake, coroutines-test), `verify`/security/size scripts already in repo.

Definition of done: app builds and runs on `Bloom_API_33` with the existing screens ported to tokens/router; mock mode
works; `Scripts/verify.ps1` passes; all new SDK wrappers unit-tested with JSON fixtures.

### Phase 1 — Chat parity (4–5 agent-days)

1. Chat list: search, pagination/loading, pinned/muted indicators and ordering, swipe actions, native dropdown menu
   Pin/Unpin + Mute/Unmute, delete chat (match iOS paused state), receipts, skeletons, avatar ThumbHash placeholders
   and prefetch, floating glass header (progressive blur), chat-list title token.
2. Chat: optimistic send with client IDs, reply, threads screen, sticky day pills, typing indicator, link previews
   (debounced update/cancel, image previews via Coil), drafts autosave, unsent restore/resend/delete, copy/reply/
   forward/delete-resend actions in the custom glass context menu (delete/reactions parked like iOS), message status
   icons, scroll-to-bottom glass button, IME/keyboard tracking and composer per `animations.md`, 1–5 line growth.
3. Forward screen (chat list sheet, reuse active store when open), export chat screen (text export/share), chat profile
   screen with block/unblock/report.
4. New message: user search, pending chat creation, keyboard/list behavior.
5. Profile: avatar upload (photo picker → crop/scale → WebP/JPEG + thumbhash) and delete, edit display name/username/
   description with validation rules (`UsernameRules`), emoji fingerprint verify, block/unblock/report, logout/delete
   account actions with confirmations.

Definition of done: side-by-side parity with iOS chat list/chat/profile/new-message flows on the emulator; unit tests
for `MessagesStore` (optimistic send, drafts, unsent, deletion, threads, seen); screenshots inspected.

### Phase 2 — Settings and platform parity (3–4 agent-days)

1. Settings header (gooey avatar, floating name, QR exchange sheet using existing exchange SDK), profile screen reuse.
2. Security: encryption keys + emoji fingerprint + verify, recovery phrase with `BiometricPrompt` gate, `FLAG_SECURE`
   + background cover, sensitive clipboard flag.
3. Appearance: System/Light/Dark + accent color picker (5+ accents with preview card) + clear glass toggle; dynamic
   color optional; animate color roles on theme/seed change.
4. Notifications row (placeholder/disabled until push is decided — no Firebase), language row (en/ru via per-app
   locale `AppCompatDelegate.setApplicationLocales`), storage hub: cloud storage (media quota, uploaded files list,
   delete file) + local cache categories (clear caches) + hero/progress cards, server status screen (latency bars,
   history, probe from `ServerStatusMonitor` logic ported to Kotlin), About/legal/contact/log export/version, debug
   memory overlay.

Definition of done: every Settings row from iOS exists or is explicitly parked with a disabled state and reason;
storage and keys screens verified on emulator; security audit and unit tests pass.

### Phase 3 — Media (2–3 agent-days)

1. Attachment picker: Android Photo Picker (photo/video, multiple), camera capture via `FileProvider` (CAMERA
   permission requested only when camera capture is enabled — ask maintainer first), previews, upload progress.
2. Media pipeline: upload via SDK JSON APIs, send with attachments, download to cache with progress, thumbhash
   placeholders (decode port + Coil), image/video rendering (Coil, Media3), full-screen viewer, quota display.
3. Voice notes: keep parked/disabled button like iOS; do not implement recording yet.

Definition of done: send/receive photo and video in a chat, offline cache, storage hub reflects uploaded files and
deletes them; media unit tests for mime/kind/size validation.

### Phase 4 — MaterialGlass rework and expressive polish (3–4 agent-days, can overlap Phase 1–2)

1. Port engine into `:materialglass` (API 33), replace icons, integrate `GlassScope` per screen, glass composer,
   floating bottom bar, glass FAB, context menu, floating toolbar, split buttons where they fit.
2. Implement the rework in `docs/glass.md` (single capture per invalidating frame, one shader pass per frame, cheaper
   SDF, resolution tiers, zero allocations, lifecycle pause) with before/after `perf_check` numbers.
3. Material 3 Expressive pass: motion scheme springs, shape morphs, `ButtonGroup`/`SplitButton`/`ToggleButton` in
   settings and dialogs, expressive text fields, `LoadingIndicator`, `MaterialShapes`; custom icon set everywhere.
4. Accessibility: content descriptions, 48 dp targets, font scaling, RTL, reduce motion, TalkBack pass; predictive back.

Definition of done: glass screens hold the frame budget on `Bloom_API_33`; no material-icons-extended dependency;
motion matches the 12 principles; visual check screenshots for every main screen.

### Phase 5 — Hardening, tests, CI, release (2–3 agent-days)

1. JVM unit tests for core logic (≥ 80% new non-UI logic), Compose UI tests for critical flows with mock mode,
   security tests, Macrobenchmark/JankStats harness and Baseline Profiles, R8 + resource shrinking, release signing
   config (keystore not committed).
2. CI workflow green; README updated (features, requirements, build, checks, device workflow, limitations, security
   notes, license); docs kept in sync with code.
3. Final parity audit against the iOS feature list; record remaining gaps explicitly.

## Estimate

Agent-days are focused working days where the agent writes and verifies the code; review/testing by the maintainer is
additional.

| Phase | Estimate |
| --- | --- |
| 0 Foundations (SDK rebuild, wrappers, toolchain, theme, icons, tests) | 2–3 |
| 1 Chat parity (list, chat, composer, drafts, previews, forward, export, profile) | 4–5 |
| 2 Settings and platform parity | 3–4 |
| 3 Media | 2–3 |
| 4 MaterialGlass rework + expressive polish | 3–4 |
| 5 Hardening, tests, CI, release | 2–3 |
| **Total** | **16–22 agent-days** |

Calendar estimate: ~3–4 weeks at 5 working days per week if review feedback is quick; the optimistic floor is ~2.5
weeks (iOS itself took 2 weeks with an agent, Android starts from a smaller but non-empty base and adds the glass
rework). Risks that can push it: gomobile/AAR rebuild issues on Windows, API 33 emulator acceleration/GPU variance,
SDK JSON shape mismatches needing Go-side fixes, media/camera permission decisions, and glass shader tuning on the
emulator.

## Risks and open questions

- Emulator acceleration needs WHPX/AEHD enabled (admin); without it the emulator is unusable for visual/perf checks.
- Push notifications: iOS uses APNs; Android has no FCM by decision — notifications row stays parked until a transport
  is chosen.
- Reactions, message deletion, chat deletion and voice notes are paused/parked on iOS; mirror that state unless the
  maintainer says to enable them (SDK already supports deletion).
- Avatar CDN base URL (`https://avatars.thebloom.pw`) and any iOS Info.plist values must be confirmed for Android.
- Camera capture requires CAMERA permission and a maintainer decision; Photo Picker needs none.
- MaterialGlass is MIT; vendored copy must keep its license notice; app stays GPLv3.
