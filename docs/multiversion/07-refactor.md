# Maintainability refactor: audit inventory and task plan

> **Historical.** This planning record predates the current layout (`core/`, `common/`, `versions/<mc>/`). Paths such as `mc/<capability>`, `mc_dirs` and `devtools_dirs` are kept as written at the time. For the current layout see [README.md](README.md) and [DECISIONS.md](DECISIONS.md).

Status: plan only. Nothing here has been built or changed by this document. Audit baseline `d44dad4e` (read-only audit); findings were read against `1c6b0517`.
Paths: `C` = `core/src/main/java/cc/fascinated/fascinatedutils`; `mc/x` = `mc/x/src/main/java/cc/fascinated/fascinatedutils`; `V/x` = `versions/<v>/src/main/java/cc/fascinated/fascinatedutils`.
"Gate" below means the commands in section 2. IDs (`D1`, `S1`, `P3`...) are the rows of section 3.

## 1. Baseline

- All 5 targets (`26.3`, `26.4.1`, `26.2`, `26.1.2`, `1.21.11`): `build`, `verifyMixins`, `verifyArtifact` pass.
- Tests: 66 (core plus per-version tests).
- Duplication: `jscpd --min-tokens 70 --min-lines 8`, java, over `core/src` and the mc versions: 851 files, 71,584 lines, 378 clones, 23.99% duplicated lines.
- Copies (counts differ by method; re-measure in T3 with md5 over `git ls-files '*.java'`): 85 redundant files incl. devtools (A5, A8); 76 Java files, about 6.1k lines (A7); 57 non-mixin + 19 mixin copies, about 6.1k lines (A3).

## 2. Gates and decisions

Gate (every task, all five targets, in order):
`sh ./gradlew -Pmc=$v :core:test :versions:$v:build :versions:$v:verifyMixins :versions:$v:verifyArtifact` for `v` in `26.3 26.4.1 26.2 26.1.2 1.21.11`.
Also: `scripts/smoke.sh --target <v>` and `scripts/boot-release.sh --target <v>` at the end of each group.
Manifest: `alumite.perf.manifest=<file>` dump (T1a) must be byte-identical before and after (the diff is empty).
Shots: `scripts/ui-shots.sh --target <v> --out <dir>` then `scripts/shots-compare.sh <golden> <after>`. Goldens live outside the repo and are never committed.
Manual 5-minute checklist (T7, input/GUI changes): settings toggle, slider, search, keybind capture, colour picker, HUD editor drag/resize, waypoint create/delete, chat search, Esc from each screen.

Decisions (binding for this refactor):
- Plain source dirs, no preprocessor (D4). No Stonecutter.
- Layout `mc/<subsystem>/<variant>`, variant named by the first MC version with that shape (e.g. `mc/screen/1.21.11`, `mc/screen/26.2`, `mc/input/glfw`, `mc/input/sdl`). Java packages do not change in the rename.
- A Gradle check fails when the same relative path with equal bytes appears in two source roots of one target.
- Shared client bootstrap in `mc/common` with a small per-version `VersionHooks` (reload registration, world render event, capabilities).
- MC-free logic moves to `core`. `core` gains no game types.
- 1.21.11 stays. No DI framework. No unifying of the HTTP stacks. No generic widget/panel abstraction.
- Persisted formats stay byte compatible (same keys, order, separators, file names). Bug fixes are not part of this refactor (section 4).

Choices made while writing this plan (reversible, listed for redirect):
- Persistence primitive named `PersistedFile` (A9 design), not `JsonStore` (A1), and placed in `common/io` with `GsonSerializable` and `AtomicFiles`. A10 shows `common` may not depend on `systems`, so `config/io` is wrong.
- `Platform` and `GameViews` records are kept (D10, A1 "do not change"). T4 moves their construction into shared code only (A8 wanted them dropped).
- `scripts/dependency-cycle.py` is kept and used as the layering meter in T8 (A5 F9 asked to keep it only if used).
- Conflicts with existing binding decisions: D1, D3, D17, D21 describe `mc/<capability>` and must be rewritten in T10. D22 (`UiScale.INSTANCE`) and D24 keep static holders until injection lands; T8 follows D24.

## 3. Findings

Priority: P1 = do first / high value; P2 = planned; P3 = small or cleanup. Risk: Low / Med.

| ID | Finding (files) | Why it matters | Fix | Tradeoff | Risk | Pri | Task |
|---|---|---|---|---|---|---|---|
| D1 | Dead classes and methods: `ResourceProbe` + `MinecraftResourceProbe` (never constructed); `Setting.isAtDefault`, `Builder.value`, `Builder.tooltip(String)`, `AdventureText.plain`, `MinecraftAsset.parse` (x5), `VanillaTextRenderer.width(Component)` (x3), ~35 more in A6 | No caller in any compiled version | Delete, then compile all 5 | None | Gson DTO, mixin and enum members were excluded by the scan | Low | P2 | T2 |
| D2 | Events posted, never subscribed: `AlumiteAuthenticatedEvent` (`AlumiteAuthManager:70,74,81`); `PacketSendEvent` + injection (`ConnectionMixin:32`) | Allocates per sent packet; off-thread post | Delete event, posts, injection | None | Low (mixin config) | P2 | T2 |
| D3 | Fields written, never read: `TurboEntities.settings:87`, `TurboParticles.settings:32`, `HudHostModule.textService:53`, `FrameSample.timestamp`, `VersionRange.expression`, `EquipmentView.Row.inventoryTotal` | Misleading state | Delete | None | Low | P3 | T2 |
| D4 | Interface methods never called: `Translator.language`, `ClientView.serverAddress`, `ChatLog.refresh`, `Screens.setTextInputActive`; test-only code: `EnumSetting.Builder.enumType`, `WaypointRepository.list` | Dead surface in ports | Delete; move test use to fixtures | None | Low | P3 | T2 |
| D5 | Unused lang keys: `global_hud_apply_all`, unreachable `capability.*.unavailable`, 1.21.11 `block_model_cache` | Translation drift | Delete after manifest proves no lookup | None | Low | P3 | T2 |
| S1 | Identical Java copies across targets: `ClientAccess`, `HudAccess`, `GuiScreens` (1.21.11); `GlyphAtlas`, `MinecraftAsset`, `MinecraftTextureSink`, `MinecraftUiTextureLoader` (1.21.11, 26.1.2, 26.2); `AlumiteRuntime`, `DevtoolsEntrypoint` (x5); `TextCaches`, `TextVariant`, `MinecraftTextService` (x3); `renderer/geometry/**` (1.21.11); `InventoryMouseGestures` (26.2, 26.4.1, 1 line) | Every fix is applied 3-5 times | Move to a dir listed in `mc_dirs`; delete copies | More small dirs until S2/V1 | Low (compiler, verifyMixins) | P1 | T3 |
| S2 | Identical mixin copies: `versions/26.2/.../screenextract/*` (= `mc/screen-extract`); 26.1.2 copies of `blaze3d-level` and `blaze3d-render` mixins; 1.21.11 `PauseScreenMixin`, `EntityRenderer(Dispatcher)Mixin`, `ParticleEngineAccess`, `GuiItemRenderStateAlpha`, `BlockModelRenderStateCopy` | Mixin copies drift silently | Add dirs to `mc_dirs`; split `GuiRendererDrawProfilerMixin` and `HeldItemRendererMixin` out of `blaze3d-render` first | More dirs | Low-Med | P1 | T3 |
| S3 | Resource copies: `fabric.mod.json` x5 (identical, BOM); `vibrancy.json` (three identical "unlocated" copies); `vibrancy_unlocated.fsh` (1.21.11 vs `mc/unlocated-shaders`, one comment); mixin JSON copies (26.2 screen-extract, vibrancy; 26.1.2/26.2 frame-extract) | Five-way edits for config | One template (T9 fabric.mod.json); one shared post-effect dir (T3) | None | Low (verifyArtifact) | P1 | T3, T9 |
| S4 | Devtools copies: `PerfVersionCalls` (identical on 26.x), `ContainerPreviewPerfTest` (x3; 26.4.1 differs by 2 lines), `PerfRenderedPlayer`, `HudRenderPerfTest` | Dev-only drift | Share identical ones (T3); 1.21.11 forks in G4 | None | Low | P2 | T3, T9 |
| B1 | Bootstrap x5: `AlumiteClient` (258 lines x5), `AlumiteRuntime` 14-field bag, `GameViews` (`V/x/AlumiteClient:183-246`) | Adding a service edits 5 files; silent divergence | One `AlumiteBootstrap` in `mc/common` + `VersionHooks`; entrypoint ~10 lines | One indirection at startup | Med (init order; Settings/HudManager cycle near `:196`) | P1 | T4 |
| V1 | Pipeline constant forks large classes: `Renderer2D:362-400` (`GUI_TEXTURED` vs `GuiPipeline.TEXTURED`, ~380 lines), `MeshRenderer` (`GUI`, `GUI_TEXTURED`), four `*RenderState` (return `RenderPipeline`/`GuiPipeline`) | Copies differ by one call | Per-version `VanillaGuiPipelines.flat()/textured()`; keep render-state shells per version | Static call, inlined | Low | P1 | T5 (seam), T6 (share) |
| V2 | Keybinds: `KeybindsWrapper` x2 and GLFW/1.21.11 `MinecraftInput` differ only by `KeyMappingHelper` vs `KeyBindingHelper` | Duplicate input glue | Per-version `KeyMappings.register/boundKey`; `input-glfw` serves 3 versions | None | Low | P2 | T5 |
| V3 | `ContainerPreviewRenderer` x4 (`items().map(create)`, `itemCopies()`, iterable); `ScrollMove`, `QuickMove`, `AutoSwapTool` (`ContainerInput` vs `ClickType`) | Per-version copies of logic | `BundleItems.copies(contents)`; `SlotClicker.pickup/swap/quickMove` | None | Low | P2 | T5 |
| V4 | `HudFrameProfiler` x3 (292 lines); `AlumiteDebugScreenEntry` x3 | Copies | Per-version `DebugEntries.register/isShown` | None | Low | P2 | T5 |
| V5 | Version drift: PerfProbe only in some copies (1.21.11 `ClientLevelMixin`, `Weather`, `HudMixin`); 26.4.1 `minecraft.gui.screen()` vs `GuiScreens.currentScreen()`; `gameRenderer.mainCamera()` vs `ClientAccess.mainCamera()` | Behaviour per version | Use the shared accessor everywhere | None | Low | P3 | T5 |
| L1 | Flat dirs mix subsystem and variant names (`screen-gui`/`screen-minecraft`, `hud-gui`/`hud-class`, `input-glfw`/`-sdl`, `blaze3d-*`); `draw-extractor` (12 files), `screen-extract`, `texture-dynamic` are grab bags | Adding a version copies whole bundles | `mc/<subsystem>/<variant>`; `mc_dirs` uses `name:variant` | Deeper paths; large rename diff | Low (moves) | P1 | T6 |
| L2 | Mixin naming: `LevelRendererMixin`, `ClientPlayerEntityMixin`, `PlayerEntityMixin`; dir != package (`blaze3d-render` -> `mixin.renderpearl`); two dirs share `mixin/levelpartialtick` | Hard to find targets | Rename dirs; rename classes only where target name differs | Fingerprint keys change (FQCN) | Low-Med | P2 | T6 |
| L3 | Orphan mixins invisible: `verifyMixins` ignores sources in no config; removing a config entry only lowers the count (71/71 -> 70/70 passes) | Silent loss of hooks | Orphan check + expected-count file | None | Low | P1 | T1 |
| L4 | No duplicate-file check (see S1) | Copies return | Gradle check: report first (T1), fail after T3 | None | Low | P1 | T1, T3 |
| L5 | Wildcard injectors: `ItemFrameBackCullingMixin` (`submit*`), `MapRendererBackCullingMixin` (`render*`) | New overload matches silently | Full descriptors per target | None | Low | P2 | T6 |
| C1 | Behaviour inside mixins: `ClientLevelMixin` culled-tick policy (~110 LOC x4) -> `CulledEntityTicker`; `GameRendererMixin` overlay pass (x4) -> `OverlayPass`; `ChatComponentMixin` -> `ChatIngest`; `ChatScreenMixin` (x4) -> `ChatSearchBox`; `MouseHandlerMixin` -> `PointerRouter`/`LookScaler`; `CameraMixin` freelook (x2) -> `FreelookModule` | Logic cannot be unit-tested | Mixins keep `@Shadow` and `ci.cancel`; handlers return decisions | Med (injection order) | Med | P2 | T7 |
| C2 | Pure logic copied x3-5: `WaypointLabelHudElement:110-180` (projection, look cone, distance); `WaypointEventRegistrar:65-90` (beam plan); `MinecraftChatDecorator:40-85` (mentions); `ChatSearch` normalise; wawla formatting | Only testable via game build | Core `WaypointLabelProjector`, `BeamPlan`, mention ranges; mc reads state, emits draw calls | Few value records per frame | Low-Med | P1 | T7 |
| C3 | `InventoryMouseGestures` x4 (178 lines) + `ScrollMove`: drag/scroll state machine | Copies | Core behind `SlotView` | None | Med (input) | P2 | T7 |
| C4 | `HudFrameProfiler` statistics and report formatting; `HudElementRegistrar` vanilla-element gate table | Logic in version code | Core; per-version id mapping | None | Low | P3 | T7 |
| C5 | HUD element shells: `WaypointLabelHudElement` x3 (body ~120 lines); `HudModuleWidgetsElement` x3 | Body copies per signature | Shared `draw(canvas, deltaSeconds)`; per-signature shell | None | Low | P2 | T7 |
| C6 | GUI glue repeated: search `TextInputNode` setup x5; colour-picker open/save x2; screenshot delete popup x2 (`ScreenshotScreen:152`, `ScreenshotViewerScreen:167`); toggle + markUsed + saveModule x3; settings `ScrollColumn` tail | Copies in screens | `SearchInput`, colour-picker action, `ScreenshotDeletePopup`, module save helper | None | Low (keep node ids, sizes) | P2 | T7 |
| C7 | Right-aligned HUD rows: `ArmorHudPanel:61`, `StatusEffectsHudPanel:120`, `WawlaHudPanel:137` mirror by hand | Copies | `HudComposeContext.rightAligned()` + mirrored-row helper | Armor allows null text; keep it | Low (pixel compare) | P3 | T7 |
| C8 | `SettingSectionsBuilder` lists setting types twice (`:84` and `:195`); FPS/CPU redeclare amber/red colours | New type can pass one and render nothing | One Optional-returning method; shared HUD colour holder | None | Low | P3 | T7 |
| C9 | ESC handled two ways: popups have `onDismiss`, screens also re-enumerate popups in `onEscape` (`ModSettingsScreen:160`, `WaypointsScreen:82`, viewer) | Two edits per popup | Verify `PopupNode` receives ESC via `UiHost`; drop screen branches | Input behaviour | Med | P2 | T7 (after tests) |
| P1 | Persistence policy x4 with different failure rules: `ConfigManager:40-95`, `ProfileRepository:148-330`, `WaypointRepository` load/save, `ChatHistory:130-175`, `AlumiteTokenStore` | Four failure behaviours, one bug class | One `PersistedFile(path)` in `common/io`: read -> Missing/Text/Unreadable; write; quarantine. Stores keep their own codec | Med (user data) | Med | P1 | T8 |
| P2 | Load/save lifecycle owned twice: `ModConfig:45-52` and `HudManager:283-294` both save on stop; `HudManager:283` reloads profile on ClientStarted | Double load resets modules | `ModConfig` owns load/save; delete HudManager handlers after proving panel layout unchanged | Med-Low | Med-Low | P2 | T8 |
| P3 | `ModuleRegistry` is registry + composition root + config bootstrap (`:94-160`); `ModConfig.instance` null until end of init (`~152-156`); `ProfileRepository` -> `ModuleRegistry.INSTANCE` (`:42,86,96`) cycle | Init-order hazard; 5-class SCC | `ModuleCatalog` builds the list; `ProfileRepository` takes a supplier; drop unused `uiScale` param | 26 call sites | Med | P2 | T8 |
| P4 | Static service locators: `AlumiteRuntime.INSTANCE` (~191 refs), `ModuleRegistry.INSTANCE` (~177), `FascinatedEventBus.INSTANCE`, `KeybindsWrapper.INSTANCE`, `ChatSearch.INSTANCE`; `ChatHistory:108` looks up its owner; `ScreenshotManager` all static (`:20-95`) | Hidden coupling | Constructor args; one static entry for mixins (`Alumite.get()`) | Longer constructors | Low-Med | P2 | T8 |
| P5 | Production code depends on debug: `ModConfig:47`, `AtomicFiles:28,47` (PerfMode skips saves); `PerfProbe` in `UiHost:19`, `HudManager:47`, `AbstractCullTask:46,152` | Layering | `PerfProbe`+`PerfAllocation` -> `common/perf`; persistence-disabled flag set by harness | None | Low-Med | P2 | T8 |
| P6 | `common` is not a leaf: `Setting.java:23` -> `GsonSerializable`; `AbstractCullTask:148` -> `FrustumAccess`; `RainbowColors:17,30` -> event bus | Base layer depends up | Move interface to `common/serialization`; `FrustumAccess` to `mixininterface`; colours to `systems/color` | None | Low | P2 | T8 |
| P7 | Cycle `HudManager` <-> `gui.screens`: `HudManager:66,102-103` builds `HudEditorScreen` | 7-class SCC | Opener in `gui/screens/impl/hudeditor`, injected | None | Low | P2 | T8 |
| P8 | Platform feeds modules: `MinecraftFlightSpeed:37` (ModuleRegistry, MovementModule); `MinecraftTpsSampler`; `MinecraftPlayerInfoListener` | platform > systems | Move consumer logic to `systems` | None | Low | P3 | T8 |
| P9 | `HudPanel` (477 lines) mixes compose cache, translation, layout state and anchor geometry (`:318-475`) | Anchor math untested | Pure `HudAnchorGeometry` (position, offsets, nearest anchor, bottom alignment) | Saved layouts depend on exact math | Med | P2 | T7 (tests first) |
| P10 | `McUtilsModule` (`:38-235`): HUD, HTTP protocol, queue, scheduling in one class | Untestable | Extract `McUtilsClient`; keep scheduling unchanged (see B20) | None | Low | P3 | T8 |
| P11 | Test gaps in core: HudPanel anchors, `HudPanelMerger`, `HudEditorSnap`, `TextInputHandler` (549 lines), `ScrollColumnNode` clamp, `ChatHistory` failure paths, `AlumiteAuthManager`; config/profile/waypoint/chat fixtures live in `versions/26.3/src/test` | Refactors would be blind | Add tests; move core-class tests to `core/src/test` | None | None | P1 | T1 |
| G1 | Loom `1.19.7` repeated x5 in `versions/*/build.gradle` and `build-logic/build.gradle:15`; `fabric.mod.json` x5 | Five-way edits | Plugin version once (settings/catalog); one `fabric.mod.json` template in `mc/common` (`alumite.mc.gradle:143-177` already expands it) | None | Low (verifyArtifact) | P2 | T9 |
| G2 | build-logic duplication: `targets.json` parsed 3x (`settings.gradle:20`, `alumite.mc.gradle:22`, `alumite.artifact.gradle:7`); `mc_dirs` split 2x; `isObfuscated` 2x; identical `processResources` (`mc:152-177`); three `runClient` blocks (`mc:204,225,269`); `mc.gradle` 422 lines | Drift between copies | One target helper; `tasks.withType(ProcessResources)`; one runClient block; split `mc.gradle` into deps / devtools / release-check scripts | mergeLang hook order | Low-Med | P2 | T9 |
| G3 | `core/build.gradle` hardcodes versions (snakeyaml 2.7, occlusionculling, adventure 4.25/4.26.1/5.2.0); repo block mirrored in `mc.gradle:48-66`; bundled versions repeated in THIRD-PARTY-NOTICES | No catalog | `gradle/libs.versions.toml`, same versions; repos in settings | Repo mode may clash with Loom (keep repos if so) | Med (dependency verification) | P2 | T9 |
| G4 | Devtools 1.21.11 forks: `PerfCommand` (30 lines), `PerfSparkProfiler` (4), `PerfTestRegistry` (42); `devtools_shared_excludes` 700-char list (`versions/1.21.11/gradle.properties`) | Every shared test must be considered there | Per-version test list via `PerfVersionCalls`; 26.x-only tests in a 26.x dir; drop excludes | None | Low-Med (dev only) | P2 | T9 |
| G5 | Scripts repeat the harness: `smoke.sh:17-79` vs `boot-release.sh:23-93`; `perf-compare`/`perf-history` worktree + launch | Copies | `scripts/lib/common.sh` (target check, usage, marker scan) | Churn on working tooling | Low | P3 | T9 |
| G6 | CI: `build.yml` and `create-release.yml` duplicate target read, Java setup, gradle command; `scripts/tests/test_release_manifest.py` runs nowhere | Untested release manifest | Run it in `build.yml`; leave publish blocks alone | None | Low | P2 | T9 |
| G7 | Gate gaps: `smoke.sh` does not require "mixin audit passed" or crash markers; `ui-shots.sh` exit status checks only `PERF_DONE`; 1.21.11 `en_us.json` is a copy that can drift | Green gates, broken runs | Tighten scripts; drift check for lang | None | Low | P1 | T1 |
| G8 | Stale dead config: `.github/dependabot.yml:9` `maven` at `/` (no pom); `.vscode/launch.json:18-29` (Data Generation; Minecraft Server for a client-only mod); `tasks.json` unqualified `runClient`; `skills-lock.json` names a missing skill | No-ops | Fix or delete | GitHub bumps change for gradle/actions | Low | P3 | T9 |
| G9 | Stale docs: `.claude/skills/perf-suite/SKILL.md:8,17-30`; `perf-compare.sh:14`; `docs/multiversion` 01-05, `p3-t16-move-list.md`, `research/` (~6k lines) contradict the tree; `AGENTS.md:1` title | Misleads agents | Rewrite (T10); delete old plans only after owner OK | Rationale lost from working tree | Low | P2 | T10 |

## 4. Tasks

Order follows the brief. Dependencies are explicit. Every task ends with the Gate unless it says otherwise. Workers do not commit; commit boundaries are one task-step per commit.

- **T1 Safety net** (no behaviour change). Deps: none.
  a. Manifest dump via `alumite.perf.manifest=<file>` in `PerfAutoRun`: sorted JSON of modules, settings (key, type, default, range), HUD panel ids, keybind names, commands, subscriber classes, capability flags, applied mixin entries, unresolved lang keys. Check: five dumps on HEAD, identical across two runs.
  b. Golden shots on HEAD, twice per target (noise). Check: second run PASSes `shots-compare`.
  c. Characterization tests pinning current behaviour, bugs included (flipped in their fix commits): `AtomicFiles`, `JsonOverlay`, `ConfigManager` bytes, profile/waypoint/chat golden bytes, `AlumiteTokenStore`. `AlumiteAuthManager` needs a seam; add only the seam. Check: `:core:test` and version tests on all five.
  d. Move core-class tests from `versions/26.3/src/test` to `core/src/test` where no game types are needed. P11 tests for anchors, merger, snap, `TextInputHandler`, scroll clamp. Check: Gate.
  e. `GlobalSettingsUniform` size/offset test and vertex-bytes test on all targets (A7 #4). Check: Gate.
  f. `verifyMixins`: orphan check and expected-count file (L3). Check: passes on HEAD; fails when a fixture source is unlisted.
  g. Duplicate-file check (L4), report-only. Check: prints the current copy list.
  h. Gate hardening (G7): `smoke.sh` requires "mixin audit passed" and no crash markers; `ui-shots.sh` fails on FAILED; CI runs `test_release_manifest.py` (in T9 if the workflow edit is awkward). Check: scripts pass on 26.3.

- **T2 Dead code** (D1-D5). Deps: T1a, T1c. Check: Gate; manifest diff empty; `git diff --stat` shows deletions only, plus the lang keys.
  Delete the event/injection pair (D2) in one commit (verifyMixins). Do not delete `alumite.waypoints.delete_popup.title`; it may be a missing setTitle (B10).

- **T3 Share identical files** (S1-S4, L4 enforced). Deps: T2, T1g. One commit per group: (1) `mc/common` and existing dirs in `mc_dirs`; (2) mixin dirs (S2), deleting a version's config file when a capability dir takes over (name collisions); (3) resources and devtools (S3, S4). Check: Gate; the duplicate check now fails on any remaining copy; `verifyArtifact`; manifest diff.

- **T4 Bootstrap** (B1). Deps: T3. `AlumiteBootstrap` in `mc/common` with `VersionHooks`; each `AlumiteClient` shrinks to the entrypoint. Keep init order (AlumiteRuntime before subscriptions; Settings/HudManager cycle). Check: Gate; `smoke.sh` on each target; manifest diff empty (registration order included).

- **T5 Per-version seams** (V1 seam, V2, V3, V4, V5). Deps: T4. One commit each. Check: Gate; manifest diff; shots for V1 and V4 (render paths).

- **T6 Layout rename** (L1, L2, L5). Deps: T5. Move to `mc/<subsystem>/<variant>`; `mc_dirs` uses `name:variant`; update configs, `verifyMixins` and `mixin-fingerprints.txt` (keys are FQCN; a renamed hooked mixin needs edits in up to five files). Then share `Renderer2D`/`MeshRenderer` across 26.1.2-26.4.1 using V1 and the split dirs (`text`, `geometry`, `texture-dynamic` minus `LinearTextureSetup`, `ui-mesh-blaze3d`). L5 full descriptors in the same commit series. Check: Gate; orphan and duplicate checks; shots against golden on all five; `smoke.sh` on each.

- **T7 Core extraction and GUI glue** (C1-C9, P9). Deps: T1d, T6. Order: C2, C5, P9, C6, C7, C8, C3, C9, C1. Each feature: core tests first, then shrink mc. Check: `:core:test`; Gate; shots on all five for UI commits; manual checklist for C3 and C9. C1 is one feature per commit (ClientLevelMixin, then GameRendererMixin, then ChatComponentMixin, ChatScreenMixin, Mouse, Camera).

- **T8 Layering, static state, persistence primitive** (P1-P8, P10, V-cycle). Deps: T1a, T1c, T7. Order: P6, P5, P7, V5 residue, P8 (pure moves); P1 (`PersistedFile`, pure move, behaviour and bugs kept); P2 (only after manifest proves unchanged panel layout); P4; P3; P10. Check: `scripts/dependency-cycle.py` count before and after is recorded and must fall; Gate; manifest diff; golden byte tests unchanged.

- **T9 Build-logic, devtools, resources, CI** (G1-G6, G8, S3 template). Deps: T3, T6. Check: Gate on all five; jar entry list before and after (`unzip -l`) identical except the template change; dependency verification passes with no metadata diff; CI YAML changes can only be checked by reading (no CI run here).

- **T10 Docs** (G9). Deps: T6, T8. Rewrite D1, D3, D17, D21 in `DECISIONS.md` for the new layout; update `03-mixin-matrix.md`; add a short current architecture and "add a version" checklist; fix `perf-suite/SKILL.md` and `perf-compare.sh` header; `AGENTS.md` title. Deleting the old plans (`01-05`, `p3-t16`, `research/`) waits for owner OK (section 7). Check: `rg 'versions/26.3/src/main'` finds nothing stale; links resolve.

- **T11 Independent review**. Deps: all. A fresh reviewer (read-only, sonnet) takes this plan and the diff range, marks each row done or deferred, and reports unverified claims. Fix small leftovers; report the rest.

## 5. Suspected bugs (recorded, NOT fixed here)

Status as of 2027-01-01: B1-B13, B15, B18-B20 fixed; B14 partial; B16 open with toggle-sprint on only; B17 not reproduced.

Each gets its own commit after the refactor step it needs. Source of each claim is in brackets.

- B1 [fixed] Chat history is wiped: one invalid UTF-8 byte or IO error in `readAllLines` (`ChatHistory:153,169`) logs only; the next save writes this session's lines. Confirmed by reading (A9 #1, A1 B2).
- B2 [fixed] Auth: any refresh failure nulls the refresh token; startup failure then clears the stored file; refresh retried after a lost response may hit `refresh_token_reused` (`AlumiteAuthManager:73-118`; A9 #2, A1 B1/B5).
- B3 [fixed] `config.json` IOException: backup copy can fail, defaults still written; unknown keys lost (`ConfigManager:71-88`; A9 F3).
- B4 [fixed] Unloadable Default profile is replaced by a new empty Default (`ModConfig:29-31`, `ProfileRepository:148`; A9 F4, A1 B3).
- B5 [fixed] Throwing setting values are overwritten by defaults at next save; one bad `lastUsed` or HUD value aborts the module (`ColorSetting:53`, `ProfileRepository:68`, `ModuleHudState:56`; A9 F5).
- B6 [fixed] One `.corrupt` slot per file; fixed `<name>.tmp`, no fsync; token file mode set after move (`AtomicFiles:67-87`, `AlumiteTokenStore:56`; A9 F6-F7).
- B7 [fixed] Updater batch script written as UTF-8, read by cmd.exe as OEM code page (`Updater:443-465`; A1 B4).
- B8 [fixed] Profile case-only rename blocked by the profile itself (`ProfileRepository:197`; A2 B1).
- B9 [fixed] `ScreenshotViewerScreen.dispatch` consumes arrows before the popup (`:211`; A2 B2).
- B10 [fixed] Hard-coded English in UI (CoordinatesWidget, MemoryWidget.Format, SystemCpuUsageHudPanel, TPS lines); `delete_popup.title` may be missing a setTitle (A2 B3, A6).
- B11 [fixed] 1.21.11 waypoint labels use the hand FOV (`GameRendererFovMixin:27-32`; `WaypointLabelHudElement:76`). Fix: ignore `!changingFov()` (A4 B1, high confidence, not run).
- B12 [fixed] 1.21.11 blur has no `box_blur.fsh`, so a fractional radius shakes (A7 bug 1). Output changes; land as its own fix.
- B13 [fixed] Vibrancy replaces spectator post-effects on 1.21.11 and 26.2 (`VibrancyGameRendererMixin:34-51`; A7 bug 2).
- B14 [partial] 1.21.11 has no frame instrumentation, so perf runs there report empty frame/HUD data (A7 bug 3).
- B15 [fixed] 1.21.11 + Iris: `debugFilledBox()` has no `assignPipeline` (`FascinatedWorldRenderTypes`; A3 bug 1).
- B16 [open, toggle-sprint on only] GLFW: with toggle-sprint on, a scancode-only sprint binding is never held (`MinecraftInput`; A3 bug 2). With toggle-sprint off the flight boost reads `keySprint.isDown()`, which vanilla sets for scancode keys too, so it is fixed there.
- B17 [not reproduced] 26.4.1 HUD dereferences `frameDeltaTracker` before `update()` (A3 bug 3, unlikely).
- B18 [fixed] Release: `create-release.yml` runs no `:core:test`, and `workflow_dispatch` has no main-branch guard (A5 B1, B3).
- B19 [fixed] 26.1.2 `fingerprinted_hooks` omits `GlobalSettingsUniformMixin` (A5 B2; check 26.2 too).
- B20 [fixed] `McUtilsModule` schedules work from its constructor on the shared pool; reads `enabled` off-thread (`McUtilsModule:62-75`; A10 #7). Move start to ClientStarted in its own commit. `WindowMixin:23` unguarded `INSTANCE` is unverified.

## 6. Intentionally retained / not doing

Each finding that has no task above maps to one of these.

- N1 Preprocessor, Stonecutter, inheritance (D4). Dropping 1.21.11 (owner's call; kept).
- N2 DI framework; unifying HTTP stacks (A1 #7); Updater split (A1 #8: self-update risk, low value; deferred).
- N3 Generic widget or panel abstraction; the 18 `XWidget` + `XHudPanel` pairs (A1).
- N4 Platform contract moves: `UiScreen`/`ScreenContext` out of `platform.gui.screen` (A10 #4) conflicts with D10. Deferred until D10 changes.
- N5 Profiler probes out of release jars (A4 #5, A7 #5). Owner decision: in-game profiling of release builds would be lost. Deferred.
- N6 `@Redirect` -> `@ModifyExpressionValue`/`@WrapOperation` (A4 #6). Behaviour-sensitive; deferred.
- N7 Naming churn: HUD `*Widget` vs `*Module`; getter styles (A2 #8). Rename-only, no gain now.
- N8 `ActionsOverlay` host loop (A2 #7): optional, title screen only, medium risk.
- N9 1.21.11 `Renderer2D` copy accepted (A7 #2): legacy target, ~25 calls to abstract.
- N10 One-class packages (120 of 277, A10): fix only for files this plan moves.
- N11 Event bus singleton (A1 #9); `ModSettingsScreen.lastTabKey`, `WARNED_UNSUPPORTED`, AutoGG cache (A2, A6).
- N12 Performance caches kept: `HudPanel` composed cache and `hudText`, `MiniMessageHudPanel` line cache, `HudManager` node reuse, `UiOverlay` same-content check, per-panel memos. No new leaf caches (`no-caching-in-leaf-components`).
- N13 Shader approach for UBO and vertex layout unchanged (A7 #4); only tests added.
- N14 `Capability` scaffolding (`ENTITY_TICK_SKIP` etc.) and `Settings.locked`: tested by `CullThreadLifecycleTest`; kept (A6).
- N15 `verification-metadata.xml`: generated; regenerate only when dependencies move.
- N16 Publish blocks in `create-release.yml` (~200 lines): never run; not moved (A5 F8).
- N17 Release contract: `targets.json` as CI matrix source; jar names `alumite-<target>-<sha>.jar`; jar rules; never-replace-jars logic.
- N18 Must not change: `ModuleId` keys, setting ids, translation prefixes, persisted JSON shapes, `hud.widget.*` perf names, node ids, `persistScroll` keys, Updater trust checks, `JsonOverlay` unknown-key preservation, `rejectedValue`, newer-version skip, fail-fast on newer config version.
- N19 `HTTP` user-agent and request-builder share: only if T10 finds it trivial. Not planned.
- N20 Minor and skipped: `TextureManager.invalidateLocal` re-registers (A10); `AtomicFiles` fixed `.tmp` for a single writer (A10).

## 7. Open questions for the owner (plan proceeds without them)

- Delete `docs/multiversion/01-05`, `p3-t16-move-list.md`, `research/` in T10? Default: keep until owner says yes; `DECISIONS.md` and the new architecture doc stay.
- Profiler probes out of release jars (N5)? Default: no.
- Confirm 1.21.11 stays (brief says yes; A3 and A8 flag it as the largest single reduction).
