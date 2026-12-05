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
