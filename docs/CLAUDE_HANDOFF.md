# Yoru Client — handoff notes for Claude

## Current working branch
- Repository: `Yoruzshi/yoru-client`
- Branch: `yoru-geass-preview`
- Pull request: https://github.com/Yoruzshi/yoru-client/pull/3
- Latest change: `54e51276fa9dde0a9f556dc39ad4e40d50f6c008`
- CI for that commit: GitHub Actions run 47529502837 completed successfully.

## Implemented in this branch
The background picker now has a character-position preference:
- `MainMenu.java`: adds a `Character side` mode with `Left` and `Right`.
- `YoruTitleScreen.java`: positions the skin widget at 28% or 72% of screen width according to that setting; the background picker draws Left/Right controls; clicking a side updates the setting, repositions the skin immediately, and saves the config.

## How to continue
1. Check out this branch and inspect the latest diff before editing.
2. Preserve the existing Yoru title-screen composition and existing menu controls. Do not replace it with a generic mockup.
3. Keep the character-side selector inside the background picker, as requested. Make it responsive on narrow window sizes (the current thumbnails plus controls may overflow on small widths).
4. Keep the selection persistent through the existing Config.save() mechanism.
5. Run the project's existing CI/build and client smoke tests after changes. Do not claim in-game verification unless the game actually boots and is inspected.

## Important product requirements still pending
- No Mojang intro/splash/branding anywhere in startup, joining, or resource-pack loading; verify technically rather than assuming the title-screen replacement covers every stage.
- Narrator must not appear in menus/settings.
- Singleplayer and multiplayer menu screens should have a consistent Yoru look.
- Preserve the existing ClickGUI and support configurable themes without recoloring HUD or resource textures.
- Implement the built-in Yoru resource-pack manager without a Baulo dependency.
- Complete requested Visuals, cosmetics, HUD, options, Not Enough Animations integration, and at least ten animated 3D Kill Effects.
- Do not mark the client complete until these requirements are implemented and verified.

## User-facing delivery preference
When the user explicitly approves the finished build, provide only the final ready-to-import `.mrpack`, not intermediate archives or patch files.


## Technical audit notes (2026-12-05)
- `MinecraftMixin.yoru$forceNarratorOff` forces the narrator option to OFF on each client tick and saves it.
- `TitleScreenMixin` also forces narrator OFF before screen changes.
- This does **not** prove the Narrator entry is hidden from Accessibility Options. A UI-level removal/filter still needs implementation and verification.
- `TitleScreenMixin` replaces vanilla `TitleScreen` with `YoruTitleScreen` when the Yoru Main Menu module is enabled. This only covers the title screen; it does **not** prove the earliest Mojang/Fabric loading splash or other loading overlays are removed.
- Do not claim Mojang branding is fully removed until startup, world join, and resource-pack reload paths have each been checked in a real client smoke test/screenshot.


## Responsive background picker update
- The Left/Right character placement controls are kept inside the background picker, now on a second row beneath the background thumbnails. This avoids extending the picker beyond the right edge on narrower window sizes.
- Click hitboxes use the same row coordinates as the rendered controls. Selection remains saved through `Config.save()`.


## Narrator UI removal implementation
- Added `OptionsSubScreenMixin`, scoped to `AccessibilityOptionsScreen` only.
- After the accessibility options list is built, it hides and disables both the Narrator mode control and the Narrator Hotkey control.
- Other accessibility options remain untouched. The existing client tick safeguard still forces narrator mode OFF.
- CI must verify this mixin against the exact Minecraft 26.3 mappings before treating it as complete.


## Startup / loading branding audit
- The current title-screen mixin only swaps the vanilla `TitleScreen` after Minecraft calls the screen setter. It does not target the early startup splash/loading overlay.
- No Yoru mixin or resource override targeting the early splash/loading renderer was found in the current source tree.
- Therefore the user's requirement "no Mojang intro anywhere" remains OPEN. Do not mark it done based only on the title-screen replacement.
- Next implementation step for Claude: inspect the exact Minecraft 26.3 mapped classes and lifecycle for the initial loading overlay and resource reload overlay, then replace their visible branding with Yoru artwork or suppress the branding while retaining progress/error feedback. Verify cold launch, joining a world/server, and resource-pack reload with screenshots.
- Keep the original loading/progress and failure states functional; never hide a crash or resource reload failure behind a decorative screen.


### Minecraft 26.3 loading-overlay target identified
- The mapped 26.3 class is `net.minecraft.client.gui.screens.LoadingOverlay` (extends `Overlay`).
- Its render entrypoint is `extractRenderState(GuiGraphicsExtractor, int, int, float)`; it owns `MOJANG_STUDIOS_LOGO_LOCATION`, `BRAND_BACKGROUND`, and the progress-bar renderer.
- This overlay is used for resource reloads; the initial startup resource load also goes through the client loading lifecycle. Treat this as the primary class to investigate for both startup and F3+T/pack reload branding.
- Recommended safe implementation: replace only the logo/background rendering inside `extractRenderState` with Yoru visuals while preserving the original progress calculation, fade timing, `tick()`, completion callback, and exception/recovery behavior. Avoid cancelling the overlay or bypassing its reload lifecycle.
- Verify whether any pre-window/pre-overlay splash is separate in this exact 26.3 build; do not assume this one mixin covers every frame before the title screen.

## Approved universal Geass loading experience (2026-12-05)
The user approved one shared Yoru loading presentation inspired by the specific Code Geass eye/Geass awakening reference. This is a product requirement, not yet an implemented feature.

### Required coverage
- Cold launch / startup: replace visible Mojang branding wherever the client can control it; the cinematic opening should resolve directly into the existing Yoru main menu without a second scene.
- Joining multiplayer servers and singleplayer worlds: use the same eye animation and visual identity while retaining real connection/world progress.
- Applying, switching, or reloading resource packs (including F3+T): use the same presentation while retaining the actual resource reload lifecycle, progress, completion, and error handling.
- Other client reloads that genuinely block interaction may reuse the same presentation; do not show it for trivial instant settings changes.

### Visual and behavior rules
- Reuse one shared renderer/animation and one approved eye asset/reference; do not invent a substitute logo or use a generic moon/Yoru mark.
- Keep the same eye reveal, dark cinematic treatment, energy/glow and Yoru identity in each context. Adapt only the status label (e.g. Starting, Connecting, Loading world, Applying textures) and the real progress value when that lifecycle exposes one.
- Never fake progress, freeze the client, cancel the underlying load, swallow errors, or leave a permanent overlay after completion.
- Narrator/audio announcements must remain disabled; do not let loading completion call a narrator announcement.
- The repository contains a hand-traced crimson Geass crest silhouette used by YoruTitleScreen (see NOTICE-GEASS.txt), but that is not the full anime eye/awakening shot or an animation sequence. Do not present the crest as the requested eye close-up or invent replacement artwork. Integrate the user-approved eye asset/frames when supplied/available.

### Minecraft 26.3 implementation audit
- LoadingOverlay is the resource reload/loading overlay and owns the reload lifecycle, fade, completion callback, and error/recovery behavior. Replace only its visible branding/render layer while preserving those mechanisms.
- LevelLoadingScreen is a separate Screen used for level/world loading. Its extractRenderState draws the terrain/chunk status and progress; tick smooths server progress and closes when the level is ready. It must be covered separately or routed through the same shared presentation without cancelling its tick/close lifecycle.
- LevelLoadingScreen.onClose() calls minecraft.getNarrator().saySystemNow(READY_TO_PLAY_TEXT). Verify that narrator is truly suppressed here, not merely hidden from the options UI.
- LevelLoadingScreen.extractRenderState() also calls triggerImmediateNarration(true) on a 2-second cadence, and updateNarratedWidget() emits the loading percentage. Hiding the narrator option and forcing NarratorStatus.OFF are not enough proof by themselves: verify the narrator implementation respects OFF for both paths, and if not, suppress only these loading-screen announcements without disabling unrelated accessibility features.
- LevelLoadingScreen.extractBackground varies by reason (Nether portal, End portal, other). The user requested a common Geass loading presentation for joining/loading; preserve the actual transition semantics and avoid breaking portal behavior.
- The early startup splash may be a distinct pre-window/pre-overlay path. Verify cold launch from process start; a LoadingOverlay mixin alone is not proof that every Mojang frame is gone.

### Required verification before calling it complete
1. Cold launch from a fresh game process: no Mojang splash/logo; Geass/Yoru presentation leads into the current title scene.
2. Join a multiplayer server and create/open a singleplayer world: same presentation, real progress, no narrator.
3. Apply a resource pack, switch packs, and run F3+T: same presentation, real reload progress, completion and error recovery.
4. Test Nether/End portal transitions and confirm they are not accidentally stuck behind a blocking overlay.
5. Capture screenshots/video for each path and inspect them; CI compilation alone is not visual verification.
6. Do not ship an intermediate .mrpack; user wants only the final approved package.

## Existing intro code review (2026-12-05)
- `YoruTitleScreen.loadingFade()` currently draws a brief dark overlay, a hand-drawn Geass crest, and the word YORU. It is time-based (1.3 seconds for the normal mode, 2.4 seconds for Sakura bloom) and calls `finishIntro()` when the timer expires. It is only a title-screen flourish, not a real loading screen.
- `YoruTitleScreen.geassEclipse()` draws a stylized crest in a celestial scene. `geassMark()` explicitly documents that the shape is a horned-U crest, not an eye/iris. Do not reuse this as if it were the anime eye shot the user approved.
- The Library contains an older nine-panel GIF/storyboard called 'Carga nocturna de Yoru Client.gif'. It is a Yoru-themed purple/pink loading concept with a stylized crest, moon, sakura and progress bar; it is not the specific Code Geass anime eye close-up requested in the latest approval. Do not silently substitute it as the approved anime source.
- No verified standalone Code Geass eye-close-up animation asset is present in the repository asset tree. Until the exact user-approved eye reference/frames are available, keep the universal Geass loading implementation marked pending; do not fabricate a substitute.
- Do not let `loadingFade()` time completion stand in for resource/world loading. Startup/menu cinematic and operational loading overlay must share visual language but use independent lifecycle control: the loading UI exits only when the underlying Minecraft task reports completion/failure.

## Current implementation gap: intro versus actual loading
- Existing `YoruTitleScreen` menu renders its own backgrounds and widgets; the title transition is currently a short overlay and can be skipped on click. This does not cover connecting to a server, opening a world, or resource reloads.
- The universal screen needs a shared presentation layer with context/status text and real progress input, adapted to `LoadingOverlay` and `LevelLoadingScreen` without replacing their lifecycle/tick/close/error behavior.
- Before adding mixins, inspect the exact 26.3 mapped render call sites and confirm whether the brand/logo can be replaced at a narrow render invocation. Never cancel the full render method merely to remove Mojang artwork.

## Release safety gate (2026-12-05)
- The GitHub Actions workflow must never publish an official GitHub Release automatically on a push or pull request.
- Official release publication is now gated behind a manual `workflow_dispatch` run with the boolean input `publish_release` explicitly set to `true`. Default is `false`.
- CI may still build and package artifacts for validation, but do not publish or hand a final `.mrpack` to the user until the user explicitly approves the final build.

## Loading-path and smoke-test audit (2026-12-05)
- The latest smoke-test run before this audit (commit `1d3df337ea84a7501783e74a0ed5a011400d55a0`) completed successfully: Gradle build, client smoke test, and mrpack creation all passed. Release publication was skipped. This validates the current baseline only; it does not mean the universal Yoru loading UI has been implemented.
- The 26.3 mapped API dump confirms `Gui` owns the initial-screen pipeline (`buildInitialScreens`, `addInitialScreens`, `setScreen`) and a separate `SplashManager`. `TitleScreenMixin` only intercepts `Gui.setScreen` once a screen is being set; it cannot by itself replace content rendered before the initial screen pipeline reaches that point.
- The mapped `Minecraft` API dump exposes `setScreenAndShow` and the world-load path, while the actual world-load screen is `LevelLoadingScreen`. Keep the title-screen replacement, resource reload overlay, and level-load screen as distinct integration points; do not assume one mixin covers all three.
- Expanded `.github/api-classes.txt` so the next CI run records signatures for `LoadingOverlay`, `LevelLoadingScreen`, `Narrator`, `NarratorStatus`, `SplashManager`, and `Overlay`. Use those exact mapped signatures before writing injections.
- The successful smoke-test log still reports an attempted narrator initialization error and an invalid third-party archive (`Akame_pack_1.0.7.zip`: invalid CEN header). Investigate narrator suppression at the call sites and validate/filter malformed imported packs separately; neither issue should be hidden by marking the smoke test as clean.
- Do not mark the approved anime-eye intro or universal loading integration complete until the exact eye source asset is supplied/located and the real startup, joining, world-load, and resource-reload paths are each tested.

## Follow-up implementation work
- Corrected SkeletonChams geometry back to the cosmetic renderer's block-space units. The earlier 16x conversion made the overlay fill the camera; the new code keeps tube and joint dimensions local to each player-model part. The next branch smoke run must inspect `14_skeleton_blue` before calling it visually fixed.
- Added a native ZIP import action to the built-in PvP Packs manager. Imported archives are CRC-read, must contain a valid root `pack.mcmeta`, are copied into the instance resourcepacks folder without changing the original file, and have missing modern format bounds repaired in the imported copy.
- Added CI coverage screenshots for all ten Kill Effects: Soul Reaper, Blood Burst, Sakura Bloom, Glacial Shatter, Spectre Spiral, Flame Pillar, Shockwave, Void Collapse, Celestial Sigil, and Dragon Burst.
- Updated the mrpack builder to validate and repair resource-pack metadata before bundling. Corrupt ZIPs or archives without a root `pack.mcmeta` are skipped rather than shipped; Modrinth resource packs are bundled as sanitized overrides.
- Universal Geass loading remains blocked on the exact eye/animation source. The current hand-traced horned-U crest is not the approved anime eye and must not be presented as a substitute. Ask the user to re-upload the exact eye clip/image if it is not available in the repository. Keep startup, LoadingOverlay, and LevelLoadingScreen as separate lifecycle integrations; preserve real progress, fade, completion, and errors.

## Geass loading integration
- Replaced the hand-traced Geass crest with the sourced Geass symbol asset in `assets/geass/Geass.svg`. The attribution and CC BY-SA 3.0 terms are in `NOTICE-GEASS.txt`.
- Gradle task `generateGeassTextures` extracts the embedded raster, removes its black background, and generates a transparent red symbol and soft red glow. Both are bundled in the client JAR.
- `YoruTitleScreen` now uses the sourced texture instead of the hand-drawn polygon.
- `LoadingOverlayMixin` removes the Mojang Studios logo, forces a dark Yoru background, and draws the same pulsing red Geass symbol while preserving the vanilla reload progress, fade, completion, and errors.
- `LevelLoadingScreenMixin` uses the shared Yoru background and symbol for world/server loading, preserves the real progress bar and status text, and blocks the world-ready narrator announcement.
- GameTest forces a resource reload and captures `19_geass_resource_reload` to inspect the overlay.
- The original user video `1000446428.mp4` is not present in the repository. The intro follows the approved no-hands/red-symbol/direct-menu description; if exact frame-by-frame timing is required, ask the user to re-upload that clip.
