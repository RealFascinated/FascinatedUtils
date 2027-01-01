# Multi-version migration: binding decisions

These override anything that differs in `research/`. The research reports are evidence; `research/09-conflicts.md` records the alternatives.

## Layout and build

- D1. `core/` is a Minecraft-free Gradle project (`--release 21`). `common/src/main` and `common/src/devtools` are source roots, not Gradle projects: `common/src/main` compiles identically into every version, and `common/src/devtools` is the devtools source set. `versions/<mc>/` are thin Loom projects with path `:versions:<mc>`. No `shared`, `api` or `platform` module.
- D2. Version projects: `1.21.11`, `26.1.2`, `26.2`, `26.3`, `26.4.1`. Jar ranges: 1.21.11; `>=26.1 <=26.1.2`; 26.2; 26.3; `>=26.4 <=26.4.1`. A lower patch is listed only after it boots.
- D3. Code that is identical across targets lives in `common/`. Code that differs lives in `versions/<mc>/` as a per-version class behind a contract from `core` or `common`. No version-range folders, no inheritance or override chains; duplicate classes or resources fail the build.
- D4. No Stonecutter or preprocessor.
- D5. `core` classes are merged into each `jar` (no jar-in-jar, shadow or source merge). `core` and `common/src/main` stay Java 21 compatible.
- D6. Base package stays `cc.fascinated.fascinatedutils`; mod id stays `alumite`. A rename is a separate task.
- D7. Per-version dependency versions live in `versions/<mc>/gradle.properties`. `versions/targets.json` holds only project id, tested Minecraft list and Java level, and drives settings, `depends`, CI and the release manifest.
- D8. Use Adventure Platform 7.1.1 on 26.2. Bump 26.3 Fabric API and Iris to the current matrix versions before the perf baseline.
- D9. Host an API-only Iris jar in `https://maven.fascinated.cc/releases` (verified 2026-12-31: public read works, only the `cc` group exists, publishing untested). Do not rehost Sodium or the full Iris jar. Fallback: Modrinth Maven. `libs/` is removed.
- D21. Group classes into subpackages by concern whenever creating or moving packages, including in `core/` and `versions/`. A class may stay in its parent package if its concern would occupy a subpackage alone or with very few related classes. Do not create one-file subpackages.
- D22. `UiScale` is an instance over `WindowMetrics` and the HUD scale setting, built by the entrypoint. Until T11 injects it through `Platform`, it is also published as `UiScale.INSTANCE` (same holder pattern as `UiOverlays`) for mixins and static-context callers. `core` gains no game types.
- D23. Screen navigation goes through `Screens` (`GuiScreens` on 26.3), which wraps each `UiScreen` in a `HostScreen` and sets it on vanilla `Minecraft`. The HUD editor and screenshot gallery do not retain the previous screen, so Esc from them resumes gameplay as today. Other mod screens retain it. Perf scenes and tests open mod screens with `GuiScreens.hostStandalone`, which has no return destination. Vanilla server-list and pause screens stay native mixins on 26.3. With no world loaded, Esc from a mod screen returns to the title screen, because vanilla re-shows the title once the last screen closes.
- D24. `MinecraftInput`, `MinecraftTextInput`, `GuiScreens`, `ScreenContext` and `UiScale` are created once in the `Client` entrypoint and passed by constructor to settings, actions, HUD, modules and perf registries. HUD canvas sizing stays static (`HudLayoutCanvas`). The HUD split is done: `HudManager.renderHud(GuiCanvas, width, height, deltaSeconds)` draws only and returns its nanos, while `HudModuleWidgetsElement` (registration) owns the visibility gating, canvas rebind, profiler hooks and real-time delta.

## Contracts

- D10. Contracts live in `core` under `...fascinatedutils.platform.{gui,input,client,environment,capability}`. See [01-architecture.md](01-architecture.md#e1-how-the-three-kinds-of-code-talk) for the type assignments. The entrypoint in `versions/<mc>` builds a `Platform` record and passes it by constructor injection. Shared code never constructs a same-named per-version class.
- D11. Draw contracts follow report 03 (`TextureRef`/`SpriteRef` + `GuiAssets`, `TextLine` + `TextService`, duck `ItemIcon`, `pushScissor`, `beginStratum`). One `TextLine` with `width()` and `plain()`. Clip, alpha and transform stacks stay in `AlumiteGuiRenderer`. No per-draw lookup or wrapper.
- D12. Screens: `UiScreen`, `Screens`, `HostScreen`. Input: report 03 types (`Key`, `PointerButton`, `InputBinding`, `BindingHandle`), stable names, physical and shortcut key, explicit text-input start/stop.
- D13. `Translator` and `WindowMetrics` are the union of the report 01 and 03 methods. `Clipboard` uses `read`/`write`.
- D14. `core` compiles against `adventure-api` 4.25.0 and its tests also run on 4.26 and 5.2. Native text conversion stays in the version projects.
- D15. `PlatformCapabilities` (report 08 §4) is part of `Platform`. All 39 modules are instantiated and all keybinds registered on every target; only the effect is gated. Stored settings are kept. No stubs, no `require = 0`.
- D16. Module ids are an enum `ModuleId` next to `Module`, one constant per module holding today's persisted key. No per-version module subclasses.
- D17. Mixin configs are named by capability (`alumite.<capability>.mixins.json`), live in `common/` or in the one version that needs them, and use a templated `compatibilityLevel`. Version-named layers only when truly single-version. Replace mixins with Fabric events on 26.3, with a behaviour check, before porting.

## Release and verification

- D18. Release naming follows report 07 §6 (the only scheme old clients and the backend accept). Releases are all-or-nothing, with a manual `allow_partial`.
- D19. Gradle tasks: `verifyMixins` (static) and `verifyArtifact`; a runtime mixin audit in the client smoke test. JUnit exists before the module split.
- D20. The perf harness is excluded from release jars. Smoke and coverage run on every target, the full perf gate on 26.3 or the newest. Client tests run locally, not on a CI GPU runner.

## Order

Phase ids, used by every plan document. Task ids are `P<n>-T<nn>`.

- P0: fixes outside the migration, separate commits: updater backend serving an incompatible jar (urgent, `RealFascinated/Alumite-API`), culled-entity tick drift, three unsaved sub-settings, SDL text input and shortcuts (reproduce first), `LICENSE.txt` not copied.
- P1: safety net: dependency bump, perf and screenshot baselines, config fixtures, JUnit, explicit module ids.
- P2: build skeleton: build logic, `versions/26.3`, near-empty `core`, verify tasks, Maven dependencies, CI.
- P3: seams in place inside `versions/26.3`: break the 267-class cycle, contracts, input types, draw contracts, data preservation, Fabric events.
- P4: move classes into `core` and `common/`, and version-only classes into `versions/<mc>`.
- P5: 26.4.1. P6: 26.2. P7: 26.1.2. P8: 1.21.11.
- P9: release matrix, manifest and updater client. It must be complete before more than one jar is published, and may run in parallel from P2.

## Owner may change (defaults above)

Keeping 1.21.11 (largest cost), port order, perf harness exclusion (D20), release policy (D18), package rename (D6).

## Facts

492 Java files (485 plus 7 Orbit), 298 with direct game references, 69 mixins, 39 modules, 18 HUD panel ids.
