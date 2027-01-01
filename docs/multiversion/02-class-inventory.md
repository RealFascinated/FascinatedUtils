# Class migration inventory

> **Historical.** This planning record predates the current layout (`core/`, `common/`, `versions/<mc>/`). Paths such as `mc/<capability>`, `mc_dirs` and `devtools_dirs` are kept as written at the time. For the current layout see [README.md](README.md) and [DECISIONS.md](DECISIONS.md).

Spec 19D. Generated from [research/01](research/01-dependency-inventory.md) section 9 and the source tree, in the layout of [DECISIONS.md](DECISIONS.md), which wins on any difference. All 492 `.java` files under `src/` appear exactly once. Package paths are relative to `cc.fascinated.fascinatedutils` (`orbit` is `meteordevelopment.orbit`).

## How to read it

- **Destination** names the source root (`core`, `mc/<capability>`, `versions/<mc>`, or a split such as `core + ...`). Within each root, keep the base package (D6) and group classes into subpackages by concern (D21). Follow the capability and subsystem layout for mixins (D17).
- **Phase**: the phases that touch the file. P2 first moves every file unchanged into `versions/26.3`; P4 moves it to its destination. P5-P8 add the variants listed under *Per-version implementation*.
- **Depends on** (all in P3, step codes from research/01 section 5): `math` = `Mth`/`ARGB` swap and `_` rename (research/01 calls it "P0"; it is **not** phase P0), C1 build info/paths/loggers, C2 translator/asset ids/text, C3 input, C4 game-state views, C5 canvas/screens, C6 culling/texture seams, `all` = every contract. `invert X` = the class references platform class `X`, which needs a contract or registration first. `S1`, `S3`, `S4`, `G1` are the steps of the same names there.
- **Current responsibility** is the class Javadoc; "(from name)" means the class has none.
- Contract names follow D10-D15, which replace several names in research/01. [Architecture § E.1](01-architecture.md#e1-how-the-three-kinds-of-code-talk) maps contracts and their tests to `platform.gui`, `platform.input`, `platform.client`, `platform.environment`, and `platform.capability`. Use the same subpackages for deferred contracts before and after their P4 move.
- `mc/common` classes are assumed portable until a target compiles them. A class that fails moves to a capability directory (D3).

## Source directories

| Directory | Compiled by | Holds |
|---|---|---|
| `core` | all five | Minecraft-free project, `--release 21` |
| `mc/common` | all five | host screen, geometry, shared integration and mixins |
| `mc/devtools` | all five | perf harness; never in a release jar (D20) |
| `mc/gui-render-state` | 26.1.2, 26.2, 26.3, 26.4.1 | `GuiGraphicsExtractor` and `client.renderer.state.gui` hooks |
| `mc/render-submit` | 26.1.2, 26.2, 26.3, 26.4.1 | particle, block display, item frame, sign, lightmap, camera hooks |
| `mc/chat-source` | 26.1.2, 26.2, 26.3, 26.4.1 | chat add-message with `GuiMessageSource` |
| `mc/world-clock` | 26.1.2, 26.2, 26.3, 26.4.1 | client clock manager |
| `mc/draw-extractor` | 26.1.2, 26.2, 26.3 | `GuiCanvas` over `GuiGraphicsExtractor`, vanilla text, Fabric HUD elements, debug HUD |
| `mc/level-context` | 26.1.2, 26.2, 26.3 | `LevelRenderContext` submissions (block outline, waypoint beams) |
| `mc/screen-extract` | 26.1.2, 26.2, 26.3 | screen extraction with mouse arguments, container and tab hooks |
| `mc/frame-extract` | 26.2, 26.3, 26.4.1 | `GameRenderer` frame passes |
| `mc/level-extractor` | 26.2, 26.3, 26.4.1 | `LevelExtractor`, block model/entity extraction, weather, light coords, block outline colour |
| `mc/hud-class` | 26.2, 26.3, 26.4.1 | hooks on the `Hud` class |
| `mc/screen-gui` | 26.2, 26.3, 26.4.1 | `Screens` implementation using `minecraft.gui.setScreen` |
| `mc/input-sdl` | 26.3, 26.4.1 | SDL key/button translation and text input |
| `mc/renderpearl` | 26.3, 26.4.1 | RenderPearl types: blur uniform, texture setup, hand renderer |
| `mc/level-partial-tick` | 26.3, 26.4.1 | entity culling with partial ticks, breaking particles, nested clock instance |
| `mc/debug-entry-register` | 1.21.11, 26.1.2, 26.2, 26.3 | `DebugScreenEntries.register` invoker |
| `mc/map-render` | 1.21.11, 26.1.2, 26.2, 26.3 | `MapRenderer.render` hook |
| `versions/26.3` | 26.3 | single-version code and the entrypoint |
| `mc/screen-minecraft` | 1.21.11, 26.1.2 | `Screens` implementation using `Minecraft.setScreen` |
| `mc/input-glfw` | 1.21.11, 26.1.2, 26.2 | GLFW key/button translation |

## Totals

| Destination | Files |
|---|---:|
| `core` | 258 |
| `mc/devtools` | 77 |
| `mc/common` | 68 |
| `core + mc (split)` | 29 |
| `mc/draw-extractor` | 9 |
| `mc/level-extractor` | 8 |
| `mc/gui-render-state` | 7 |
| `mc/render-submit` | 7 |
| `mc/level-partial-tick` | 6 |
| `versions/26.3` | 4 |
| `mc/screen-extract` | 4 |
| `deleted` | 4 |
| `mc/renderpearl` | 3 |
| `mc/chat-source` | 2 |
| `mc/hud-class` | 2 |
| `mc/frame-extract` | 1 |
| `mc/debug-entry-register` | 1 |
| `mc/world-clock` | 1 |
| `mc/map-render` | 1 |
| **total** | **492** |

## Inventory

### (root)

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AlumiteMod | Alumite Mod (from name) | deleted (P3) | `MOD_ID` moves to core `BuildInfo`; `main` entrypoint removed | none (stays Minecraft-side) | `BuildInfo` | shared | P3/math | P3, P4 |
| Constants | Constants (from name) | core + mc/common | Executors/Gson stay; version and `DEBUG_MODE` from FabricLoader become injected `BuildInfo` | FabricLoader, ModContainer, Version, ModMetadata | `BuildInfo`/`ModInstall` | shared | P3/C1; P3 invert AlumiteMod | P3, P4 |

### api

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Alumite | Alumite (from name) | core | Drop `Minecraft` access; receive `SessionService` | Minecraft | `SessionService` | none | P3/C1 | P3, P4 |
| AlumiteAuthManager | Alumite Auth Manager (from name) | core + mc/common | Token/refresh flow to core; `Minecraft.getUser()` + join-server proof behind `SessionService` | Minecraft, User | `SessionService` | shared | P3/C1 | P3, P4 |
| AlumiteTokenStore | Alumite Token Store (from name) | core | `Client.LOG`, `ModConfig.getDirectory` replaced by logger and injected `Path` | none (transitive only) | - | none | P3/C1 | P3, P4 |
| AlumiteApiException | Alumite Api Exception (from name) | core | move unchanged | none | - | none | - | P4 |
| Errors | Errors (from name) | core | move unchanged | none | - | none | - | P4 |

### api.auth.json

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ChallengeResponseDTO | Challenge Response DTO (from name) | core | move unchanged | none | - | none | - | P4 |
| RefreshRequestDTO | Refresh Request DTO (from name) | core | move unchanged | none | - | none | - | P4 |
| RefreshResponseDTO | Refresh Response DTO (from name) | core | move unchanged | none | - | none | - | P4 |
| VerifyRequestDTO | Verify Request DTO (from name) | core | move unchanged | none | - | none | - | P4 |
| VerifyResponseDTO | Verify Response DTO (from name) | core | move unchanged | none | - | none | - | P4 |

### api.user.json

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| PublicUserDTO | Public User DTO (from name) | core | move unchanged | none | - | none | - | P4 |
| UserDTO | User DTO (from name) | core | move unchanged | none | - | none | - | P4 |

### api.internal

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AlumiteHttpClient | Alumite Http Client (from name) | core | `Mth.clamp` to `Math.clamp`; `GsonHelper` to plain Gson | GsonHelper, Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |

### client

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Client | Client (from name) | core + mc/common + versions/26.3 | Core `AlumiteRuntime` (bootstrap order, subscriptions, turbo state); mc entrypoint registers Fabric events and builds `Platform`; entrypoint in `versions/<mc>` builds `Platform` (D10) | CommandDispatcher, ClientModInitializer, ClientCommandRegistrationCallback, ClientLifecycleEvents, ClientTickEvents, ItemTooltipCallback, LevelRenderContext, LevelRenderEvents +12 | `AssetId`, `ItemIcon`, `AlumiteRuntime`, `Platform` | own copy in each `versions/<mc>` (P5 26.4.1, P6 26.2, P7 26.1.2, P8 1.21.11) | P3/all; P3 invert ModUiTextures, AlumiteMod, KeybindsWrapper, FascinatedWorldRenderTypes +4 | P3, P4 |
| DataGenerator | Data Generator (from name) | deleted (P3) | remove with the datagen entrypoint and `fabricApi.configureDataGeneration` | none (stays Minecraft-side) | - | own copy in each `versions/<mc>` (P5 26.4.1, P6 26.2, P7 26.1.2, P8 1.21.11) | - | P4 |
| ModBranding | Mod Branding (from name) | core | Return Adventure `Component` | Component, MutableComponent | Adventure `Component`/`TextLine` | none | P3/C2 | P3, P4 |
| ModUiTextures | Mod Ui Textures (from name) | mc/common | NativeImage/DynamicTexture/ResourceManager | none (stays Minecraft-side) | - | shared; boundary unverified: compile at P5-P8, split if it fails | - | P4 |

### client.keybind

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| KeybindsWrapper | Keybinds Wrapper (from name) | mc/common | Implements `Keybinds`; becomes the `Keybinds` service | none (stays Minecraft-side) | - | shared | P3/C3 | P3, P4 |

### common

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AlumiteEnvironment | Alumite Environment (from name) | core | Reads `BuildInfo` instead of `Constants` | none (transitive only) | `BuildInfo` | none | P3/C1 | P3, P4 |

### common.collection

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| LRUCache | Bounded least-recently-used cache for a single thread. | core | move unchanged | none | - | none | - | P4 |
| SynchronizedLRUCache | `LRUCache` whose operations are synchronized, for caches shared between threads. | core | move unchanged | none | - | none | - | P4 |

### common.color

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Colors | Colors (from name) | core | `ARGB`/`Mth` to core `Argb` helper (bit-exact copies, see research/01 section 8) | ARGB, Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |
| PingColors | Ping Colors (from name) | core | `ARGB`/`Mth` to core `Argb` helper (bit-exact copies, see research/01 section 8) | ARGB, Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |
| SettingColor | Setting Color (from name) | core | `ARGB`/`Mth` to core `Argb` helper (bit-exact copies, see research/01 section 8) | ARGB, Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |
| RainbowColors | Global rainbow color that cycles through the hue spectrum once per second. | core | move unchanged | none (transitive only) | - | none | - | P4 |
| TpsColors | Tps Colors (from name) | core | move unchanged | none (transitive only) | - | none | - | P4 |

### common.culling

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AbstractCullTask | Background worker that culls a published snapshot against the latest camera and frustum handed over by the... | core + mc/common | Thread, pacing, buffers, occlusion test on doubles to core; camera/frustum/pause read through `FrameInput` + `FrustumView` | Camera, Minecraft, ClientLevel, LocalPlayer, Frustum, AABB, Vec3 | game-state views, `FrameInput`, `FrustumView` | shared | P3/C6; P3 invert OcclusionProvider, FrustumAccess | P3, P4 |
| CullThreadLifecycle | Mirrors a turbo setting and starts or stops its daemon cull thread when the setting changes or the client... | core | `Minecraft.level` to `BooleanSupplier inWorld` | Minecraft, ClientLevel | game-state views | none | P3/C1 | P3, P4 |
| OcclusionProvider | Occlusion Provider (from name) | mc/common | Block reads; implements library `DataProvider` directly (already the right seam) | none (stays Minecraft-side) | - | shared | - | P4 |
| BiomeColors | Biome Colors (from name) | core | `Identifier` to `AssetId` | Identifier | `AssetId` | none | P3/C2 | P3, P4 |
| CullCounters | Mutable counters for a single cull category, plus an immutable snapshot of the previous tick. | core | move unchanged | none | - | none | - | P4 |
| CullDistances | Distances that decide how far the turbo systems cull. | core | move unchanged | none | - | none | - | P4 |
| CullSnapshotBuffers | Hand-off of a list snapshot from the main thread to the cull thread that reuses two backing lists instead... | core | move unchanged | none | - | none | - | P4 |
| Cullable | Interface injected into Entity, BlockEntity and Particle to track culling state. | core | move unchanged | none | - | none | - | P4 |

### common.item

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ItemStackSizeCalculator | Item Stack Size Calculator (from name) | mc/common | Codec and packet buffer; exposed via `ItemTooltipModule` line hook | none (stays Minecraft-side) | - | shared; boundary unverified: compile at P5-P8, split if it fails | - | P4 |

### common.setting

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Setting | Setting (from name) | core | `I18n`/`Language` to `Translator` | I18n, Language | `Translator` | none | P3/C2 | P3, P4 |
| SettingCategory | Setting Category (from name) | core | `I18n`/`Language` to `Translator` | I18n | `Translator` | none | P3/C2 | P3, P4 |
| SettingCategoryGrouper | Derives UI category sections from keys returned by each `Setting` instance's `getCategoryDisplayKey()`... | core | move unchanged | none (transitive only) | - | none | - | P4 |

### common.setting.impl

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| BooleanSetting | Boolean Setting (from name) | core | move unchanged | none (transitive only) | - | none | - | P4 |
| ColorSetting | Color Setting (from name) | core | move unchanged | none (transitive only) | - | none | - | P4 |
| EnumSetting | Enum Setting (from name) | core | move unchanged | none (transitive only) | - | none | - | P4 |
| SliderSetting | Slider Setting (from name) | core | `Mth.clamp` to `Math.clamp` | Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |
| KeybindSetting | Keybind Setting (from name) | core | Holds a `BindingHandle`; options persistence stays vanilla (config already skips keybinds) | InputConstants, KeyMapping, Minecraft, Options, Component | Adventure `Component`/`TextLine`, `Key`/`PointerButton`/`InputBinding`, `Keybinds`/`BindingHandle` | none | P3/C3 | P3, P4 |

### common.timing

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| FrameCounter | Frame Counter (from name) | core | move unchanged | none | - | none | - | P4 |
| ValueSmoother | Exponential moving average smoother. | core | move unchanged | none | - | none | - | P4 |

### common.util

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ByteUtils | Byte Utils (from name) | core | move unchanged | none | - | none | - | P4 |
| EnumUtils | Enum Utils (from name) | core | move unchanged | none | - | none | - | P4 |
| NumberUtils | Number Utils (from name) | core | move unchanged | none | - | none | - | P4 |
| StringUtils | String Utils (from name) | core | move unchanged | none | - | none | - | P4 |
| ClientUtils | Client Utils (from name) | mc/common | `MacosUtil` | none (stays Minecraft-side) | - | shared | - | P4 |
| PlayerUtils | Player Utils (from name) | core + mc/common | Flight-speed policy to `MovementModule` (primitives); key state, SDL/GLFW mouse read, chat/command send to `PlayerActions` | InputConstants, KeyMappingHelper, KeyMapping, Minecraft, Options, ClientPacketListener, LocalPlayer, Abilities +1 | `Key`/`PointerButton`/`InputBinding`, `Keybinds`/`BindingHandle`, game-state views, `PlayerActions` | shared | P3/C3; P3/C4 | P3, P4 |

### debug

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AlumiteDebugScreenEntry | Alumite Debug Screen Entry (from name) | mc/draw-extractor | Vanilla debug screen / GuiRenderState internals | none (stays Minecraft-side) | - | `mc/draw-extractor`; other flavour: P5 26.4.1, P8 1.21.11 | - | P4 |
| HudFrameProfiler | Measures what the HUD really costs, beyond the time spent building it. | mc/draw-extractor | Vanilla debug screen / GuiRenderState internals | none (stays Minecraft-side) | - | `mc/draw-extractor`; other flavour: P5 26.4.1, P8 1.21.11 | - | P4 |

### debug.perf

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| PerfIds | The id strings shared by the world runner's result names and the coverage summary. | mc/devtools | Perf runtime used by core and mixins; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1 | P3, P4 |
| PerfMode | Reads the JVM properties that put the client into a scripted perf run. | core | Perf runtime used by core and mixins | none | - | none | P3/C1 | P3, P4 |
| PerfOut | Writes the harness's stdout protocol. | mc/devtools | Perf runtime used by core and mixins; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1 | P3, P4 |
| PerfProperties | The JVM system property names that drive the perf harness. | mc/devtools | Perf runtime used by core and mixins; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1 | P3, P4 |
| PerfSuite | Code entry point for the performance suite, used by the chat command, the launch-time auto-run and any... | mc/devtools | Registry/run logic vs game bootstrap | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1 | P3, P4 |

### debug.perf.command

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| PerfCommand | Chat commands for the performance suite. | mc/devtools | Brigadier + Fabric client commands | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.core

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| NanoSamples | Growable, thread-safe buffer of duration samples in nanoseconds. | core | JDK-only measurement; `PerfProbe` must be in core because core code opens sections | none | - | none | P3/math | P3, P4 |
| PerfAllocation | Reads how many bytes the current thread has allocated, when the JVM supports it. | core | JDK-only measurement; `PerfProbe` must be in core because core code opens sections | none | - | none | P3/math | P3, P4 |
| PerfAllocationProfiler | Records the heap allocations made during one scene's measure window with JFR's... | mc/devtools | JDK-only measurement; `PerfProbe` must be in core because core code opens sections; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/math | P3, P4 |
| PerfGcSnapshot | Total garbage collection count and time across every collector at one moment, so a test or scene can... | mc/devtools | JDK-only measurement; `PerfProbe` must be in core because core code opens sections; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/math | P3, P4 |
| PerfJvmSnapshot | JIT compilation time at one moment, so a scene can report how much compilation happened while it was... | mc/devtools | JDK-only measurement; `PerfProbe` must be in core because core code opens sections; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/math | P3, P4 |
| PerfProbe | Times named sections of the running game (frames, ticks, HUD widgets) during a live session. | core | JDK-only measurement; `PerfProbe` must be in core because core code opens sections | none (transitive only) | - | none | P3/math | P3, P4 |
| PerfRunner | Executes `PerfTest`s. | mc/devtools | `Mth`/`Screen` types removed; game-free, but kept out of `core` so release jars exclude it | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1; P3/C5 | P3, P4 |
| PerfStartup | Timings of the client's startup: how long the mod's client initializer took, and how long after the JVM... | core | `Mth`/`Screen` types removed | none | - | none | P3/C1; P3/C5 | P3, P4 |
| PerfTest | A single benchmark. | mc/devtools | `Mth`/`Screen` types removed; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1; P3/C5 | P3, P4 |
| PerfTestRegistry | Holds every registered `PerfTest`. | mc/devtools | `Mth`/`Screen` types removed; game-free, but kept out of `core` so release jars exclude it | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1; P3/C5 | P3, P4 |
| PerfSparkProfiler | Runs Spark's client profiler over one scene's measure window, then moves the profile Spark saved into the... | mc/devtools | spark client command dispatch | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.coverage

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| PerfCoverage | Proves what the perf suite measures. | mc/devtools | Introspects FabricLoader mods, keybinds, screens | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.report

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| PerfAggregate | Merges several reports of the same scenario (separate game launches) into one. | mc/devtools | Loggers/paths injected; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1 | P3, P4 |
| PerfComparison | Compares two `PerfReport`s test by test, deciding per test whether a change is larger than the noise. | mc/devtools | Loggers/paths injected; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1 | P3, P4 |
| PerfReportStore | Persists `PerfReport`s as JSON under the mod config directory (`perf/.json`), or under the directory named... | mc/devtools | Loggers/paths injected; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1 | P3, P4 |
| PerfResult | Timing summary for one test or live section. | mc/devtools | Loggers/paths injected; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1 | P3, P4 |
| PerfReport | A labelled set of results that can be saved and later compared against another report. | mc/devtools | `SharedConstants` version string from `BuildInfo`; game-free, but kept out of `core` so release jars exclude it | none (stays Minecraft-side) | `BuildInfo` | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/C1 | P3, P4 |

### debug.perf.run

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| PerfAutoRun | Runs the suite headlessly for scripts and agents, driven by JVM system properties. | mc/devtools | World creation, options, screenshots | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| PerfClientOptions | Puts the client in a state where frame times reflect the work done, not a limiter: VSync off, no frame... | mc/devtools | World creation, options, screenshots | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| PerfScreenshots | Saves one PNG of the game framebuffer per scene so the UI can be reviewed without a person at the keyboard. | mc/devtools | World creation, options, screenshots | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| PerfWorldScenario | Generic in-world runner. | mc/devtools | World creation, options, screenshots | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.scene

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| PerfScenario | How a world run is set up: which world, which scenes and how long each is measured. | mc/devtools | Scenes drive vanilla screens/keys/commands | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| PerfScene | One measured in-world situation. | mc/devtools | Scenes drive vanilla screens/keys/commands | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| PerfSceneContext | Helpers a `PerfScene` uses to drive the client. | mc/devtools | Scenes drive vanilla screens/keys/commands | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| PerfSceneRegistry | Holds every `PerfScene` and every named `PerfScenario` preset. | mc/devtools | Scenes drive vanilla screens/keys/commands | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.scene.impl

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| BigScoreboardPerfScene | A sidebar objective with fifteen entries, each in its own team with a long coloured prefix and suffix,... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| CameraPerfScene | Zoom and freelook held while real mouse movement, scrolling and right clicks go through the vanilla mouse... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| ChatFloodPerfScene | Five styled chat lines every tick, so chat message handling and styling run continuously. | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| EntitiesPerfScene | A grid of sheep and armor stands plus signs, chests and item frames in front of the camera, so entity and... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| FlythroughPerfScene | The player flies straight along x at a constant speed through fresh terrain, so chunks load and entities... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| HeavyLoadPerfScene | A server-sized crowd: 2000 mixed peaceful mobs in view, rain, and very large flame and cloud bursts every... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| HudOverlaysPerfScene | Every vanilla overlay the mod restyles at once: sidebar scoreboard, boss bar, status effects, armor,... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| IdlePerfScene | The fixed camera over terrain with every module enabled and the HUD drawn. | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| InteractPerfScene | The player looks at a block (outline and WAWLA), interacts with a sheep every few ticks (reach) and has a... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| InventoryPerfScene | The survival inventory open over the world with items in it: scroll and click events go to the screen, the... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| KeybindsPerfScene | Taps each of the mod's callback keybinds in turn (HUD editor, screenshots, waypoints), letting the opened... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| PacketFloodPerfScene | A busy multiplayer server in one scene: block updates, scoreboard changes, chat, action bar, sounds,... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| ParticlesPerfScene | Repeated flame and cloud bursts plus a block that is placed and destroyed, so particle creation,... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| ScreenPerfScene | Keeps one screen open over the world for the whole measurement. | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| SoundsPerfScene | Sounds played at the player several times a second, so the sound engine hooks (filter and music) run per... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| TurboOffPerfScene | Runs another scene with every Turbo feature switched off, so the same workload can be compared with Turbo... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| TurboWorldPerfScene | One Turbo workload per scene: rain, a field of displays in front of the camera, or named sheep in front of... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| WaterPerfScene | The camera inside a block of water, so the water fog path runs instead of the atmospheric one. | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| WorstCasePerfScene | Everything heavy at once: rain, 50 named sheep and 50 block displays in view, flame bursts every 4 ticks,... | mc/devtools | Keep scenario ids identical across versions so reports compare | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.tests.calibration

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| CalibrationPerfTest | Fixed CPU workload unrelated to the mod. | mc/devtools | -; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.tests.config

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ConfigLoadProfilePerfTest | The profile load path (read the file, parse the JSON, deserialise it into a `Profile`) for a profile... | mc/devtools | Follow config DI; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/S3 | P3, P4 |
| ConfigWriteChangedProfilePerfTest | The real profile save path as in `ConfigWriteProfilePerfTest`, but every call first flips one setting, so... | mc/devtools | Follow config DI; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/S3 | P3, P4 |
| ConfigWriteProfilePerfTest | The real profile save path (capture every module's settings with its version field, serialise, write a... | mc/devtools | Follow config DI; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/S3 | P3, P4 |

### debug.perf.tests.module

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ModuleLookupPerfTest | Ten ModuleRegistry lookups shaped like the per-frame mixin hooks: getModule followed by an enabled check,... | mc/devtools | Follow registry DI; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/S3 | P3, P4 |
| ModuleTogglePerfTest | Flips a module off and on again, so the enabled-state event reaches ModuleRegistry's listener twice. | mc/devtools | Follow registry DI; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/S3 | P3, P4 |

### debug.perf.tests.waypoint

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| WaypointLookupPerfTest | The current-world waypoint lookup that the beam renderer and the label HUD element each run once per frame. | mc/devtools | Follow waypoint split; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/S3 | P3, P4 |

### debug.perf.tests.event

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ClientTickDispatchPerfTest | The mod's real end-of-client-tick work in the idle world: keybind callbacks, then the `ClientTickEvent` to... | mc/devtools | Construct vanilla event payloads | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| EventDispatchPerfTest | One received packet and one chat line through the event bus, as ConnectionMixin and ChatComponentMixin... | mc/devtools | Construct vanilla event payloads | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.tests.chat

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ChatDuplicateStackPerfTest | A repeated system message arriving over a full chat of 100 messages, through the real addMessage path so... | mc/devtools | Vanilla chat | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| ChatSearchPerfTest | ChatSearch.apply with a new query followed by the chat's refresh of its visible lines, alternating between... | mc/devtools | Vanilla chat | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.tests.entity

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| BlockModelCachePerfTest | BlockModelCache.resolve for block display states in the entities scene. | mc/devtools | World/entities | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| CullCorrectnessPerfTest | Checks the turbo cull result against line of sight. | mc/devtools | World/entities | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| EntityCullPassPerfTest | One full entity and block entity cull pass over the entities scene's real world snapshot, on a private... | mc/devtools | World/entities | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| EntitySnapshotPublishPerfTest | The main-thread entity and block entity snapshot publish that TurboEntities runs every few client ticks,... | mc/devtools | World/entities | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.tests.hooks

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| BlockOutlineRenderPerfTest | The block color part of BlockOutlineMixin's render hook: the enabled and block color gates, the resolved... | mc/devtools | Exercise mixin targets | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| ScoreboardSidebarPerfTest | The per-frame check that HudMixin runs before the vanilla sidebar is drawn: whether the scoreboard module... | mc/devtools | Exercise mixin targets | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| SoundFilterPlayPerfTest | The sound filter check that SoundEngineMixin runs for every sound the game plays: the module's enabled... | mc/devtools | Exercise mixin targets | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| StatusEffectsRenderPerfTest | The per-frame check that HudMixin runs before the vanilla effect HUD is drawn: whether the status effects... | mc/devtools | Exercise mixin targets | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| TitleRenderPerfTest | The scale decision that HudMixin runs for the title and the subtitle: the module lookup and enabled gate,... | mc/devtools | Exercise mixin targets | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.tests.hud

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| HudPanelMergerPerfTest | HudPanelMerger.update over the HUD panels visible in the HUD overlays scene, with seamless panels on as... | mc/devtools | Pure layout; game-free, but kept out of `core` so release jars exclude it | none | - | shared; per-version copies only where a target fails to compile (newest first, D20) | P3/S3 | P3, P4 |
| HudPanelPerfTest | One HUD panel's compose, layout and draw, exactly as `HudManager` runs it each frame (a one-panel HUD... | mc/devtools | Real GuiGraphics | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| HudRenderPerfTest | The mod's whole HUD element as the game calls it each frame (every visible panel plus toasts), extracted... | mc/devtools | Real GuiGraphics | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.tests.particle

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ParticleCullPassPerfTest | One particle snapshot publish plus one cull pass over the particles scene's live particles, on a private... | mc/devtools | Particle engine | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| ParticleFilterPerfTest | Runs the real particle filter check that executes for every particle the game creates. | mc/devtools | Particle engine | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.tests.text

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ItemTooltipPerfTest | ItemStack.getTooltipLines for the enchanted sword the inventory scene gives, with the item tooltip... | mc/devtools | Real items/font | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| MiniMessageCacheChurnPerfTest | Renderer2D.parseMiniMessage on a realistic mix: a hot set of strings that fits the cache, with one... | mc/devtools | Real items/font | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| MiniMessageParsePerfTest | Renderer2D.parseMiniMessage on text it has not seen, cycling through more distinct strings than its cache... | mc/devtools | Real items/font | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### debug.perf.tests.ui

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ScreenFramePerfTest | One frame of the open mod screen (compose when due, layout, pointer hover and render), extracted into an... | mc/devtools | Real screen render | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| ScreenOpenPerfTest | Cost of opening one mod screen: constructing it, initialising it at the window's GUI scale and rendering... | mc/devtools | Real screen render | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |
| TextWidthCacheChurnPerfTest | AlumiteGuiRenderer.measureTextWidth on a realistic mix: a hot set of labels that fits the width cache,... | mc/devtools | Real screen render | none (stays Minecraft-side) | - | shared; per-version copies only where a target fails to compile (newest first, D20) | - | P4 |

### event

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| FascinatedEventBus | Fascinated Event Bus (from name) | core | `registerLambdaFactory` prefix must cover every module package | none (transitive only) | - | none | P3/S1 | P3, P4 |
| CancellableFascinatedEvent | Cancellable Fascinated Event (from name) | core | move unchanged | none | - | none | - | P4 |

### event.impl

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ClientTickEvent | Client Tick Event (from name) | core | Drop `Minecraft` payload | Minecraft | - | none | P3/C1 | P3, P4 |
| PlayerDeathEvent | Player Death Event (from name) | core | Payload `BlockPosition` + `AssetId dimension`, not `LocalPlayer` | LocalPlayer | game-state views | none | P3/C4 | P3, P4 |

### event.impl.chat

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ChatMessageEvent | Chat Message Event (from name) | core | `Component contents`, core `ChatSource` enum | GuiMessageSource, Component | Adventure `Component`/`TextLine` | none | P3/C2 | P3, P4 |

### event.impl.lifecycle

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AlumiteAuthenticatedEvent | Alumite Authenticated Event (from name) | core | move unchanged | none | - | none | - | P4 |
| ClientStartedEvent | Client Started Event (from name) | core | Empty events | Minecraft | - | none | - | P3, P4 |
| ClientStoppingEvent | Client Stopping Event (from name) | core | Empty events | Minecraft | - | none | - | P3, P4 |

### event.impl.mouse

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| MouseClickEvent | Mouse Click Event (from name) | core | `PointerButton button, KeyAction action` | MouseButtonInfo | - | none | P3/C3 | P3, P4 |
| MouseScrollEvent | Mouse Scroll Event (from name) | core | move unchanged | none | - | none | - | P4 |

### event.impl.packet

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| PacketReceiveEvent | Fired on the Netty I/O thread when a packet is received from the server, before it is dispatched to the... | mc/common | Vanilla `Packet`; only `McUtilsModule`-style platform code subscribes | none (stays Minecraft-side) | - | shared | P3/S4 | P3, P4 |
| PacketSendEvent | Fired on the main thread before a packet is sent to the server. | mc/common | Vanilla `Packet`; only `McUtilsModule`-style platform code subscribes | none (stays Minecraft-side) | - | shared | P3/S4 | P3, P4 |

### event.impl.render

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ClientFovEvent | Client Fov Event (from name) | core | Drop unused-in-core `Camera`; floats only | Camera | - | none | - | P3, P4 |
| FirstPersonHeldItemRenderEvent | First Person Held Item Render Event (from name) | core | move unchanged | none | - | none | - | P4 |

### gui.anim

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AnimHandle | Anim Handle (from name) | core | `Mth.lerp` to core `MathUtil.lerp` | Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |
| FadeInAnim | A simple fade-in/out animation backed by an `AnimHandle`. | core | move unchanged | none (transitive only) | - | none | - | P4 |

### gui.components

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| BackButton | Ghost icon button that goes back to the previous screen or page. | core | `Identifier` to `AssetId`, `I18n` to `Translator` | I18n, Identifier | `AssetId`, `Translator` | none | P3/C2; P3 invert ModUiTextures | P3, P4 |
| CloseButton | Ghost icon button that closes the surrounding screen. | core | `Identifier` to `AssetId`, `I18n` to `Translator` | I18n, Identifier | `AssetId`, `Translator` | none | P3/C2; P3 invert ModUiTextures | P3, P4 |
| ColorPickerController | Opens and closes the shared color picker popup for a screen. | core | Follows GUI batch | none (transitive only) | - | none | P3/G1 | P3, P4 |
| InputHost | Fixed-width, control-height slot that hosts a text input inside a row. | core | Follows GUI batch | none (transitive only) | - | none | P3/G1 | P3, P4 |
| PanelCard | Window-level card used as the body of a screen: panel fill, subtle border and a title header with trailing... | core | Follows GUI batch | none (transitive only) | - | none | P3/G1 | P3, P4 |
| ScrollHost | Full-width slot of a fixed height that hosts a scrolling column. | core | Follows GUI batch | none (transitive only) | - | none | P3/G1 | P3, P4 |
| SurfaceCard | Inset card used for list rows and tiles: card surface fill with a subtle border. | core | Follows GUI batch | none (transitive only) | - | none | P3/G1 | P3, P4 |

### gui.core

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| PixelSize | Pixel Size (from name) | core | Signatures mention `AlumiteGuiRenderer`; moves with it | none | - | none | P3/G1 | P3, P4 |
| TextLineLayout | Soft-wraps plain text to a pixel width. | core | Signatures mention `AlumiteGuiRenderer`; moves with it | none | - | none | P3/G1 | P3, P4 |
| UiBounds | Ui Bounds (from name) | core | Signatures mention `AlumiteGuiRenderer`; moves with it | none | - | none | P3/G1 | P3, P4 |
| UiComposeContext | Per-host data that nodes can reach once the compose phase has produced a tree. | core | Signatures mention `AlumiteGuiRenderer`; moves with it | none | - | none | P3/G1 | P3, P4 |
| UiComposer | Ui Composer (from name) | core | Signatures mention `AlumiteGuiRenderer`; moves with it | none (transitive only) | - | none | P3/G1 | P3, P4 |
| UiHost | Ui Host (from name) | core | Signatures mention `AlumiteGuiRenderer`; moves with it | none (transitive only) | - | none | P3/G1 | P3, P4 |
| UiNode | Ui Node (from name) | core | Signatures mention `AlumiteGuiRenderer`; moves with it | none (transitive only) | - | none | P3/G1 | P3, P4 |
| UiReconciler | Matches the nodes of a freshly composed tree to the nodes of the previous tree so per-node state survives... | core | Signatures mention `AlumiteGuiRenderer`; moves with it | none (transitive only) | - | none | P3/G1 | P3, P4 |
| UiTooltips | Tooltip layer owned by one `UiHost`. | core | Signatures mention `AlumiteGuiRenderer`; moves with it | none (transitive only) | - | none | P3/G1 | P3, P4 |
| UiScale | Ui Scale (from name) | core | Instance fed by `WindowMetrics` | Window, Minecraft, MouseHandler, Mth | `Math`/core `Argb`, `WindowMetrics` | none | P3/C5 | P3, P4 |

### gui.core.input

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| UiEvent | Ui Event (from name) | core | move unchanged | none | - | none | P3/G1 | P3, P4 |
| UiFocusManager | Ui Focus Manager (from name) | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| UiInputRouter | Routes `UiEvent`s to nodes: hover tracking, press/release/click, scrolling, keys and characters. | core | `Key` enum + modifier booleans replace `InputConstants` numbers | InputConstants | `Key`/`PointerButton`/`InputBinding` | none | P3/C3 | P3, P4 |
| UiKeys | Ui Keys (from name) | core | `Key` enum + modifier booleans replace `InputConstants` numbers | InputConstants | `Key`/`PointerButton`/`InputBinding` | none | P3/C3 | P3, P4 |

### gui.core.overlay

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| UiOverlay | Hosts a node tree that is drawn outside any screen, on top of the game or of an open screen. | core + mc/common | Layout/dispatch in core; native draw entry and mouse-grab in mc | Window, Minecraft, MouseHandler, GuiGraphicsExtractor | `GuiCanvas`, `WindowMetrics` | shared | P3/C5 | P3, P4 |
| UiOverlays | Ordered registry of `UiOverlay`s. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |

### gui.core.state

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| UiScrollState | Scroll position remembered for one persisted scroll container so it survives recomposition. | core | move unchanged | none | - | none | - | P4 |
| UiState | Ui State (from name) | core | move unchanged | none | - | none | - | P4 |
| UiStateStore | Ui State Store (from name) | core | move unchanged | none | - | none | - | P4 |

### gui.layout

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Axis | One of the two layout dimensions. | core | move unchanged | none | - | none | P3/G1 | P3, P4 |
| AxisConstraints | Start, end and size constraints along one axis. | core | move unchanged | none | - | none | P3/G1 | P3, P4 |
| BoxLayoutSpec | The per-axis constraints of one node. | core | move unchanged | none | - | none | P3/G1 | P3, P4 |
| MeasuredSize | The size a node wants for a given set of constraints, as returned by the measure pass. | core | move unchanged | none | - | none | P3/G1 | P3, P4 |
| PositionedNode | A node with a fluent box: size, edge offsets, alignment and an optional row or column flow over its children. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| SpacerNode | Spacer Node (from name) | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| StackNode | Stack Node (from name) | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |

### gui.node.base

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ToggleNode | Base for on/off controls: owns the checked state, the change callback, the hover animation and the checked... | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| InteractiveNode | Base for focusable controls that can be disabled and activated with the pointer or the activation keys. | core | `PointerButton` enum | InputConstants | `Key`/`PointerButton`/`InputBinding` | none | P3/C3 | P3, P4 |

### gui.node.control

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ButtonNode | Button Node (from name) | core | `ARGB` to `Argb`; `Identifier` to `AssetId`; `CheckboxNode` `Ease` copied | Identifier, ARGB | `AssetId`, `Math`/core `Argb` | none | P3/C2 | P3, P4 |
| CheckboxNode | A checkbox with an optional label, for choices that are confirmed later. | core | `ARGB` to `Argb`; `Identifier` to `AssetId`; `CheckboxNode` `Ease` copied | Identifier, ARGB, Ease | `AssetId`, `Math`/core `Argb` | none | P3/C2; P3 invert ModUiTextures | P3, P4 |
| SwitchNode | An on/off switch for settings that take effect immediately. | core | `ARGB` to `Argb`; `Identifier` to `AssetId`; `CheckboxNode` `Ease` copied | ARGB | `Math`/core `Argb` | none | P3/C2 | P3, P4 |
| ClickOverlayNode | Click Overlay Node (from name) | core | `Key`/`PointerButton`, `Math.clamp` | InputConstants | `Key`/`PointerButton`/`InputBinding` | none | P3/C3 | P3, P4 |
| SliderNode | Slider Node (from name) | core | `Key`/`PointerButton`, `Math.clamp` | InputConstants, ARGB, Mth | `Key`/`PointerButton`/`InputBinding`, `Math`/core `Argb` | none | P3/C3 | P3, P4 |
| KeybindNode | A button that rebinds a key mapping. | core | Captures opaque `InputBinding` from `Keybinds` | InputConstants, KeyEvent | `Key`/`PointerButton`/`InputBinding` | none | P3/C3 | P3, P4 |

### gui.node.display

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AlphaNode | Container that renders its subtree with an alpha multiplier. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| CardNode | Card Node (from name) | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| PanelBoxNode | A filled box with an optional ring border, rounded corners, per-corner squaring and an editor outline. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| PanelNode | A square-cornered panel with the theme's panel fill and border. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| ParagraphNode | Left-aligned text that soft-wraps to the node's width and can be limited to a number of lines, ending the... | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| RectNode | Rect Node (from name) | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| TooltipNode | A raised, bordered bubble sized to a single line of text. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| LoadingSpinnerNode | Loading Spinner Node (from name) | core | `Math.clamp` | Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |
| ProgressBarNode | A horizontal progress bar: a track filled from the left up to a fraction of the node's width. | core | `Math.clamp` | Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |
| TextNode | Text Node (from name) | core | `Math.clamp` | Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |
| SpriteNode | Draws a GUI atlas sprite stretched over the node's box, tinted with a fixed or theme-resolved color. | core | `AssetId`; `lerpDiscrete` copied | Identifier | `AssetId` | none | P3/C2 | P3, P4 |
| SpriteProgressBarNode | A progress bar made of GUI atlas sprites, like the vanilla boss bar: track sprites are stretched over the... | core | `AssetId`; `lerpDiscrete` copied | Identifier, Mth | `AssetId`, `Math`/core `Argb` | none | P3/C2 | P3, P4 |
| TextureNode | Texture Node (from name) | core | `AssetId`; `lerpDiscrete` copied | Identifier | `AssetId` | none | P3/C2 | P3, P4 |
| RichTextNode | One line of rich text: either MiniMessage markup or a vanilla `Component`. | core | Accept `TextLine` or Adventure `Component` | Component | Adventure `Component`/`TextLine` | none | P3/C2 | P3, P4 |
| ItemStackNode | A GUI item icon with the vanilla count and durability overlays. | core | Takes `ItemIcon`; preview/icon stack building moves to mc `ItemIcons` | Minecraft, Font, LocalPlayer, DefaultedRegistry, Holder, DataComponentMap, DataComponentPatch, DataComponentType +8 | `AssetId`, `TextService`/`TextLine`, `ItemIcon`, game-state views | none | P3/C4 | P3, P4 |

### gui.node.input

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| TextInputHandler | Editing state and behaviour of a single-line text field: buffer, caret, selection, undo history and the... | core | `Key`, `Clipboard`, `Math.clamp`, OS flag; P0: SDL text input/shortcuts (reproduce first) | InputConstants, KeyboardHandler, Minecraft, Mth | `Key`/`PointerButton`/`InputBinding`, `Math`/core `Argb` | none | P3/C3; P3/C5 | P0, P3, P4 |
| TextInputNode | Text Input Node (from name) | core | `Key`, `Clipboard`, `Math.clamp`, OS flag; P0: SDL text input/shortcuts (reproduce first) | InputConstants, Mth, Util | `Key`/`PointerButton`/`InputBinding`, `Math`/core `Argb` | none | P3/C3; P3/C5 | P0, P3, P4 |
| TextParser | Converts between raw input text and a typed value `V`. | core | move unchanged | none | - | none | - | P4 |

### gui.node.layout

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ColumnNode | Stacks its children top to bottom with a fixed gap; children place themselves across the column with their... | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| DividerNode | Divider Node (from name) | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| GridNode | Lays visible children out in equal cells. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| OverlayNode | Layers its children in one box. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| PadNode | Insets its children from its own edges. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| RowNode | Stacks its children left to right with a fixed gap; children place themselves across the row with their... | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| SplitRowNode | A row with one node pushed to the left edge and an optional second node pushed to the right edge. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| WidestNode | A box that is as large as the largest of a set of candidate nodes, so a slot keeps the same size whichever... | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| ScrollColumnNode | Scroll Column Node (from name) | core | `Key`, `Math.clamp` | InputConstants, Mth | `Key`/`PointerButton`/`InputBinding`, `Math`/core `Argb` | none | P3/C3 | P3, P4 |

### gui.node.popup

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ConfirmPopupNode | Asks the user to confirm or cancel an action, with a title and an optional wrapped description. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| TextPromptPopupNode | Asks the user for a single line of text, with an optional validation message under the input. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| PopupNode | A modal panel centred over a dimmed backdrop. | core | `Key`, `Translator`, `Argb.hsvToRgb` | InputConstants | `Key`/`PointerButton`/`InputBinding` | none | P3/C2; P3/C3 | P3, P4 |
| DialogPopupNode | A popup with a centred title, a column of content and a cancel and confirm button row. | core | `Key`, `Translator`, `Argb.hsvToRgb` | I18n, Mth | `Translator`, `Math`/core `Argb` | none | P3/C2; P3/C3 | P3, P4 |
| ColorPickerPopupNode | A popup for editing a `SettingColor` with a saturation and value area, a hue bar, a hex field and a... | core | `Key`, `Translator`, `Argb.hsvToRgb` | InputConstants, I18n, ARGB, Mth | `Translator`, `Key`/`PointerButton`/`InputBinding`, `Math`/core `Argb` | none | P3/C2; P3/C3 | P3, P4 |

### gui.render

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AlumiteGuiRenderer | The GUI frame: owns the state that scopes drawing (the pose stack through the draw context, nested clips... | core | Keeps clip/alpha/transform stacks; calls `GuiCanvas` instead of `GuiGraphicsExtractor`/`Renderer2D` | Window, Minecraft, GuiGraphicsExtractor, Component, Identifier, FormattedCharSequence, Mth, LivingEntity +1 | `AssetId`, Adventure `Component`/`TextLine`, `GuiCanvas`, `TextService`/`TextLine`, `ItemIcon`, `Math`/core `Argb`, `WindowMetrics` | none | P3/C5 | P3, P4 |
| ClipRegion | A rectangular clip in whole logical pixels. | core | move unchanged | none | - | none | - | P4 |
| RectCornerRoundMask | Rect Corner Round Mask (from name) | core | move unchanged | none | - | none | - | P4 |

### gui.screens

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| RootScreen | Root Screen (from name) | core + mc/common | Core `UiScreen`; mc `HostScreen extends Screen` | InputConstants, Minecraft, Gui, GuiGraphicsExtractor, Screen, CharacterEvent, KeyEvent, MouseButtonEvent +1 | Adventure `Component`/`TextLine`, `Key`/`PointerButton`/`InputBinding`, `UiScreen`/`Screens`, `GuiCanvas`, `HostScreen` | shared | P3/C5; P3 invert WidgetScreen | P3, P4 |
| WidgetScreen | Widget screen: primary paint is `#renderCustom`, invoked by the game renderer mixin after the vanilla GUI... | mc/common | Absorbed into `HostScreen`; merged into `HostScreen`; file deleted | none (stays Minecraft-side) | `HostScreen` | shared | P3/C5 | P3, P4 |

### gui.screens.impl

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ActionsOverlay | Button panel drawn over the pause menu that opens the HUD editor and the screenshot browser. | core + mc/common | Buttons in core; pause-menu parent, server list and disconnect in mc | Minecraft, Gui, GuiGraphicsExtractor, Screen, MouseButtonEvent, I18n, Identifier | `AssetId`, `Translator`, `UiScreen`/`Screens`, `GuiCanvas` | shared | P3/C5; P3 invert ModUiTextures | P3, P4 |

### gui.screens.impl.hudeditor

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| HudEditorBackdropNode | Full-screen node behind the HUD panels; pressing empty space clears the selection. | core | `PointerButton`/`Key` | InputConstants | `Key`/`PointerButton`/`InputBinding` | none | P3/C3 | P3, P4 |
| HudScaleHandleNode | Corner handle on the selected HUD panel; dragging it rescales the panel. | core | `PointerButton`/`Key` | InputConstants | `Key`/`PointerButton`/`InputBinding` | none | P3/C3 | P3, P4 |
| HudEditorPointerSession | Selection, drag, scale and snap-guide state for the HUD editor. | core | `PointerButton`/`Key` | InputConstants, Mth | `Key`/`PointerButton`/`InputBinding`, `Math`/core `Argb` | none | P3/C3 | P3, P4 |
| HudEditorChrome | Geometry and constants shared by the HUD editor nodes: action bar placement, scale handle placement and... | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| HudEditorCrosshairNode | Faint dashed center crosshair so the screen center is visible while dragging a panel. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| HudEditorPanelNode | Editor node for one HUD panel: wraps the same `HudPanelNode` the game draws, lets the pointer drag it, and... | core | `Screens`, `Translator`, `AssetId` | InputConstants, Minecraft, Gui, Screen, I18n, Identifier | `AssetId`, `Translator`, `Key`/`PointerButton`/`InputBinding`, `UiScreen`/`Screens` | none | P3/C5; P3 invert ModUiTextures | P3, P4 |
| HudEditorScreen | Full-screen HUD layout editor built from nodes: one `HudEditorPanelNode` per visible panel plus the... | core | `extends UiScreen`; delta time passed in; version label from `BuildInfo` | InputConstants, SharedConstants, WorldVersion, DeltaTracker, Minecraft, Gui, GuiGraphicsExtractor, Screen +6 | `AssetId`, `Translator`, Adventure `Component`/`TextLine`, `Key`/`PointerButton`/`InputBinding`, `UiScreen`/`Screens`, `GuiCanvas`, `Math`/core `Argb`, `BuildInfo` | none | P3/C5; P3 invert ModUiTextures | P3, P4 |

### gui.screens.impl.screenshot

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ScreenshotScreen | Screenshot Screen (from name) | core | `extends UiScreen`; `Blaze3D` clock to `System.nanoTime`; open-folder via `Desktop` service | Blaze3D, Minecraft, Gui, Screen, I18n, Component, MutableComponent, Identifier | `AssetId`, `Translator`, Adventure `Component`/`TextLine`, `UiScreen`/`Screens` | none | P3/C5; P3 invert ModUiTextures | P3, P4 |
| ScreenshotViewerScreen | Screenshot Viewer Screen (from name) | core | `extends UiScreen`; `Blaze3D` clock to `System.nanoTime`; open-folder via `Desktop` service | InputConstants, Screen, KeyEvent, I18n, Component, MutableComponent, Identifier | `AssetId`, `Translator`, Adventure `Component`/`TextLine`, `Key`/`PointerButton`/`InputBinding`, `UiScreen`/`Screens` | none | P3/C5; P3 invert ModUiTextures | P3, P4 |

### gui.screens.impl.settings

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ModSettingsScreen | Mod settings shell: a sidebar of tabs around a module grid with per-module detail pages, a profile manager... | core | `extends UiScreen` | InputConstants, Minecraft, Gui, Screen, KeyEvent, I18n, Component, Identifier | `AssetId`, `Translator`, Adventure `Component`/`TextLine`, `Key`/`PointerButton`/`InputBinding`, `UiScreen`/`Screens` | none | P3/C5; P3 invert ModUiTextures | P3, P4 |
| GlobalSettingsTab | The global settings page: every registered setting outside of modules. | core | `Translator`, Adventure text, `AssetId` | I18n | `Translator` | none | P3/C2 | P3, P4 |
| ModuleDetailTab | The detail page of one module: its enable switch, a settings search and the module's setting rows. | core | `Translator`, Adventure text, `AssetId` | I18n, Component, MutableComponent, Identifier | `AssetId`, `Translator`, Adventure `Component`/`TextLine` | none | P3/C2; P3 invert ModUiTextures | P3, P4 |
| ModuleGridTab | The module grid page: searchable, filterable and sortable tiles that switch modules on and off or open... | core | `Translator`, Adventure text, `AssetId` | I18n, Component, MutableComponent, Identifier | `AssetId`, `Translator`, Adventure `Component`/`TextLine` | none | P3/C2 | P3, P4 |
| ModuleSort | Module Sort (from name) | core | `Translator`, Adventure text, `AssetId` | I18n | `Translator` | none | P3/C2 | P3, P4 |
| ProfilesTab | The profile manager page: lists profiles and owns the create, rename and delete popups. | core | `Translator`, Adventure text, `AssetId` | I18n, Component, MutableComponent, Identifier | `AssetId`, `Translator`, Adventure `Component`/`TextLine` | none | P3/C2; P3 invert ModUiTextures | P3, P4 |
| SettingSectionsBuilder | Builds the scrollable list of setting rows (top-level settings followed by category sections) used by the... | core | `Translator`, Adventure text, `AssetId` | I18n | `Translator` | none | P3/C2 | P3, P4 |
| SettingsTabContext | What the tabs of the settings shell share: state, geometry, the screen refresh hook and the color picker. | core | `Translator`, Adventure text, `AssetId` | Component | Adventure `Component`/`TextLine` | none | P3/C2 | P3, P4 |
| SettingsLayout | Window and content geometry of the settings shell for the current screen size. | core | `Math.clamp` | Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |
| SettingsState | Typed access to the settings shell's UI state, so every tab reads and writes the same keys. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| SettingsTab | One page of the settings shell: its header controls, its content and any popups it owns. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |

### gui.screens.impl.waypoint

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| CreateEditWaypointScreen | Form for creating a waypoint at the player's position or editing an existing one. | core | `extends UiScreen`; position/dimension from `PlayerView` | Minecraft, Gui, Screen, LocalPlayer, I18n, Component, MutableComponent, Identifier +3 | `AssetId`, `Translator`, Adventure `Component`/`TextLine`, `UiScreen`/`Screens`, `Math`/core `Argb`, game-state views, `PlayerView` | none | P3/C4; P3/C5; P3 invert ModUiTextures | P3, P4 |
| WaypointsScreen | Lists the waypoints of the current world and dimension with search, sorting and per-waypoint actions. | core | `extends UiScreen`; position/dimension from `PlayerView` | Minecraft, Gui, Screen, LocalPlayer, I18n, Component, MutableComponent, Identifier +2 | `AssetId`, `Translator`, Adventure `Component`/`TextLine`, `UiScreen`/`Screens`, game-state views, `PlayerView` | none | P3/C4; P3/C5; P3 invert ModUiTextures | P3, P4 |

### gui.theme

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| UiColor | Ui Color (from name) | core | move unchanged | none | - | none | - | P4 |
| UiMetrics | Shared spacing, sizing and rounding tokens in logical UI pixels, so every screen uses the same rhythm. | core | move unchanged | none | - | none | - | P4 |
| UiTheme | Semantic color tokens for the Alumite UI, with the dark Alumite palette. | core | `Math.clamp` | Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |

### gui.toast

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Toast | An immutable notification shown in the corner of the screen by `ToastManager`. | core | Adventure `Component` | Component, MutableComponent | Adventure `Component`/`TextLine` | none | P3/C2 | P3, P4 |
| ToastManager | Queues and animates `Toast`s stacked in the top-right corner. | core | Draws through `GuiCanvas` | GuiGraphicsExtractor | `GuiCanvas` | none | P3/C5 | P3, P4 |
| ToastNode | The card of one `Toast`: a rounded surface with a type icon, a bold title and a wrapped message. | core | `AssetId` | Identifier | `AssetId` | none | P3/C2; P3 invert ModUiTextures | P3, P4 |

### mixininterface

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| BlockModelRenderStateCopy | Block Model Render State Copy (from name) | mc/level-extractor | Stay beside their mixins. `GuiItemRenderStateAlpha` has no game import and could move but should not | none (stays Minecraft-side) | - | `mc/level-extractor`; other flavour: P7 26.1.2, P8 1.21.11 | - | P4 |
| ChatComponentAccess | Accessor for private `net.minecraft.client.gui.components.ChatComponent` internals. | mc/chat-source | Stay beside their mixins. `GuiItemRenderStateAlpha` has no game import and could move but should not | none (stays Minecraft-side) | - | `mc/chat-source`; other flavour: P8 1.21.11 | - | P4 |
| GuiItemRenderStateAlpha | Gui Item Render State Alpha (from name) | mc/gui-render-state | Stay beside their mixins. `GuiItemRenderStateAlpha` has no game import and could move but should not | none (stays Minecraft-side) | - | `mc/gui-render-state`; other flavour: P8 1.21.11 | - | P4 |
| MultiPlayerGameModeAccess | Exposes the block position the game mode is currently breaking, for WAWLA's break progress. | mc/common | Stay beside their mixins. `GuiItemRenderStateAlpha` has no game import and could move but should not | none (stays Minecraft-side) | - | shared | - | P4 |
| ParticleEngineAccess | Exposes the particle engine's live render groups so cull passes can snapshot every particle. | mc/render-submit | Stay beside their mixins. `GuiItemRenderStateAlpha` has no game import and could move but should not | none (stays Minecraft-side) | - | `mc/render-submit`; other flavour: P8 1.21.11 | - | P4 |

### renderer

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Renderer2D | GUI draw primitives. | core + mc/draw-extractor | mc `GuiCanvasImpl`; MiniMessage parse/width cache policy may stay in core keyed on `TextLine` | RenderPipeline, MinecraftClientAudiences, DeltaTracker, Minecraft, Font, GuiGraphicsExtractor, TextureSetup, LocalPlayer +14 | `AssetId`, Adventure `Component`/`TextLine`, `GuiCanvas`, `TextService`/`TextLine`, `ItemIcon`, `Math`/core `Argb`, `GuiAssets`/`TextureSink`, game-state views | `mc/draw-extractor`; other flavour: P5 26.4.1, P8 1.21.11 | P3/C5; P3 invert MeshRenderer, TextCaches, TextVariant, VanillaTextRenderer | P3, P4 |
| MeshRenderer | Submits GUI geometry straight into the active `GuiRenderState`, one element per call, with the pose and... | mc/common + versions/26.3 | RenderPipeline/GuiElementRenderState; vertex maths shared (`mc/common`); element submission with the version shells | none (stays Minecraft-side) | - | own copy in each `versions/<mc>` (P5 26.4.1, P6 26.2, P7 26.1.2, P8 1.21.11) | - | P4 |

### renderer.pipeline

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| FascinatedUiPipelines | Pipelines and vertex formats for the mod's custom GUI shapes. | versions/26.3 | Pipeline builders | none (stays Minecraft-side) | - | own copy in each `versions/<mc>` (P5 26.4.1, P6 26.2, P7 26.1.2, P8 1.21.11) | - | P4 |

### renderer.state

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| DottedOutlineRenderState | A dotted rectangle outline as one GUI element that emits every dot quad, instead of one element per dot. | mc/common + versions/26.3 | Implement `GuiElementRenderState`; geometry base class shared; `GuiElementRenderState` shell per version | none (stays Minecraft-side) | - | own copy in each `versions/<mc>` (P5 26.4.1, P6 26.2, P7 26.1.2, P8 1.21.11) | - | P4 |
| FrameRenderState | A square-cornered rectangular border drawn as up to four non-overlapping quads in one element, so... | mc/common + versions/26.3 | Implement `GuiElementRenderState`; geometry base class shared; `GuiElementRenderState` shell per version | none (stays Minecraft-side) | - | own copy in each `versions/<mc>` (P5 26.4.1, P6 26.2, P7 26.1.2, P8 1.21.11) | - | P4 |
| GlyphRunRenderState | A run of text glyph quads sharing one atlas texture and color, submitted as a single element so layering... | mc/common + versions/26.3 | Implement `GuiElementRenderState`; geometry base class shared; `GuiElementRenderState` shell per version | none (stays Minecraft-side) | - | own copy in each `versions/<mc>` (P5 26.4.1, P6 26.2, P7 26.1.2, P8 1.21.11) | - | P4 |
| RoundedRectRenderState | A rounded rectangle, filled or as an outer ring, whose shape parameters are written into the vertex data... | mc/common + versions/26.3 | Implement `GuiElementRenderState`; geometry base class shared; `GuiElementRenderState` shell per version | none (stays Minecraft-side) | - | own copy in each `versions/<mc>` (P5 26.4.1, P6 26.2, P7 26.1.2, P8 1.21.11) | - | P4 |
| GuiBounds | Screen-space bounds for custom GUI render states, as consumed by vanilla's layering in `GuiRenderState`. | mc/common | Returns `ScreenRectangle`; transform math could be core but not worth it; verify `ScreenRectangle` on 1.21.11 (R03) | none (stays Minecraft-side) | - | shared | - | P4 |

### renderer.text

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| GlyphAtlas | A TrueType font baked once with stb_truetype (2x2 oversampled) into a linearly filtered coverage atlas and... | mc/common | STB packing/metrics may be shared; texture upload is mc. Keep whole in mc unless 1.21.11 LWJGL differs; whole class stays in `mc` (report 03) | none (stays Minecraft-side) | - | shared | - | P3, P4 |
| TextCaches | Bounded caches for text measuring and conversion, used on the render thread only. | mc/draw-extractor | `Font`/`FormattedCharSequence` | none (stays Minecraft-side) | - | `mc/draw-extractor`; other flavour: P5 26.4.1, P8 1.21.11 | - | P4 |
| TextVariant | The four ways a literal UI string can be styled: vanilla font or the mod's GUI font, regular or bold. | mc/draw-extractor | `Font`/`FormattedCharSequence` | none (stays Minecraft-side) | - | `mc/draw-extractor`; other flavour: P5 26.4.1, P8 1.21.11 | - | P4 |
| VanillaTextRenderer | Measures and draws GUI text with the vanilla `Font`. | mc/draw-extractor | `Font`/`FormattedCharSequence` | none (stays Minecraft-side) | - | `mc/draw-extractor`; other flavour: P5 26.4.1, P8 1.21.11 | - | P4 |

### renderer.world

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| FascinatedWorldRenderTypes | Fascinated World Render Types (from name) | versions/26.3 | Render types, Iris registration, vertex emission | none (stays Minecraft-side) | - | own copy in each `versions/<mc>` (P5 26.4.1, P6 26.2, P7 26.1.2, P8 1.21.11) | - | P4 |
| WorldBoxFaces | World Box Faces (from name) | mc/common | Render types, Iris registration, vertex emission; writes `VertexConsumer` directly (report 03) | none (stays Minecraft-side) | - | shared | - | P4 |

### systems.chat

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ChatHistory | Chat History (from name) | core + mc/common | File policy in core; component codec and replay into `ChatComponent` in mc via `ChatLog` | Codec, DataResult, DynamicOps, JsonOps, ChatFormatting, Minecraft, Gui, Hud +5 | Adventure `Component`/`TextLine`, `ChatLog` | shared; boundary unverified: compile at P5-P8, split if it fails | P3/C2; P3 invert ChatComponentAccess | P3, P4 |
| ChatSearch | Chat Search (from name) | mc/common | Filters vanilla `GuiMessage`; matcher is small | none (stays Minecraft-side) | - | shared | - | P4 |

### systems.config

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ConfigManager | Config Manager (from name) | core | Logger | none (transitive only) | - | none | P3/C1 | P3, P4 |
| ModConfig | Mod Config (from name) | core | Instance built from injected config `Path` | FabricLoader | `BuildInfo`/`ModInstall` | none | P3/C1; P3 invert AlumiteMod | P3, P4 |
| ConfigVersion | Config Version (from name) | core | move unchanged | none | - | none | - | P4 |

### systems.config.impl.config

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ConfigRepository | Config Repository (from name) | core | Inject `Settings`, Gson | none (transitive only) | - | none | P3/S3 | P3, P4 |
| FascinatedConfig | Fascinated Config (from name) | core | move unchanged | none | - | none | - | P4 |

### systems.config.impl.profiles

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Profile | Profile (from name) | core | move unchanged | none | - | none | - | P4 |
| ProfileRepository | Profile Repository (from name) | core | Inject registry and logger | none (transitive only) | - | none | P3/S3 | P3, P4 |

### systems.config.io

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AtomicFiles | Atomic Files (from name) | core | move unchanged | none | - | none | - | P4 |
| GsonSerializable | Gson Serializable (from name) | core | move unchanged | none | - | none | - | P4 |
| SettingsJsonCodec | Settings Json Codec (from name) | core | Logger | none (transitive only) | - | none | P3/C1 | P3, P4 |
| YMLConfigFile | YML Config File (from name) | core | Logger | none (transitive only) | - | none | P3/C1 | P3, P4 |

### systems.hud

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| HudDefaults | Hud Defaults (from name) | core | move unchanged | none | - | none | - | P4 |
| HudHostModule | Hud Host Module (from name) | core | move unchanged | none (transitive only) | - | none | P3/S3 | P3, P4 |
| ModuleHudState | Module Hud State (from name) | core | move unchanged | none (transitive only) | - | none | P3/S3 | P3, P4 |
| HudElementRegistrar | Registers the mod's HUD elements with Fabric's HUD element registry. | mc/draw-extractor | Fabric HUD registry | none (stays Minecraft-side) | - | `mc/draw-extractor`; other flavour: P5 26.4.1, P8 1.21.11 | - | P4 |
| HudModuleWidgetsElement | Hud Module Widgets Element (from name) | mc/draw-extractor | Calls `HudManager.render(canvas, w, h, dt)`; `gui.screen()` does not exist on 26.1.2; ask through a platform contract | none (stays Minecraft-side) | - | `mc/draw-extractor`; other flavour: P5 26.4.1, P8 1.21.11 | P3/C5 | P3, P4 |
| HudManager | Hud Manager (from name) | core | Takes `GuiCanvas`; debug-overlay and current-screen checks via `ClientView` | Minecraft, Gui, GuiGraphicsExtractor, DebugScreenEntryList, Screen, GuiRenderState | `UiScreen`/`Screens`, `GuiCanvas`, `ClientView` | none | P3/C5; P3 invert HudFrameProfiler | P3, P4 |
| HudWidgetAppearanceBuilders | Hud Widget Appearance Builders (from name) | core | `Translator` | I18n, Language | `Translator` | none | P3/C2 | P3, P4 |

### systems.hud.anchor

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| HUDWidgetAnchor | HUD Widget Anchor (from name) | core | move unchanged | none | - | none | - | P4 |
| HudAnchorContentAlignment | Derives how HUD panel content should align from the widget's `HUDWidgetAnchor`. | core | move unchanged | none | - | none | - | P4 |
| HudAnchorLayout | Layout constants shared by HUD panels. | core | move unchanged | none | - | none | - | P4 |

### systems.hud.editor

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| HudEditorSnap | Hud Editor Snap (from name) | core | `Math.clamp` | Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |

### systems.hud.layout

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| HudLayoutCanvas | Hud Layout Canvas (from name) | core | Follows `UiScale` | none (transitive only) | - | none | P3/C5 | P3, P4 |
| HudPanelMerger | Hud Panel Merger (from name) | core | Inject `Settings` | none (transitive only) | - | none | P3/S3 | P3, P4 |

### systems.hud.node

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| HudLayerNode | Holds every panel of one HUD frame, in draw order. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |
| HudPanelNode | The chrome around one HUD panel's content, shared by the in-game HUD and the HUD editor. | core | move unchanged | none (transitive only) | - | none | P3/G1 | P3, P4 |

### systems.hud.panel

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| HudComposeContext | What a `HudPanel` sees while it composes its content for one frame: the frame inputs, the host's text... | core | `HudInputSignature.add(Object)` receives only core values afterwards | none (transitive only) | - | none | P3/G1 | P3, P4 |
| HudInputSignature | A running 64-bit fingerprint of everything a `HudPanel` reads while composing. | core | `HudInputSignature.add(Object)` receives only core values afterwards | none | - | none | P3/G1 | P3, P4 |
| MiniMessageHudPanel | Mini Message Hud Panel (from name) | core | `HudInputSignature.add(Object)` receives only core values afterwards | none (transitive only) | - | none | P3/G1 | P3, P4 |
| HudPanel | A rectangle of HUD content owned by a `HudHostModule`. | core | `Translator.generation()` replaces language polling; profiler via `PerfProbe` | Minecraft, I18n, LanguageManager, Mth, Profiler, ProfilerFiller | `Translator`, `Math`/core `Argb` | none | P3/C2 | P3, P4 |

### systems.modules

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Feature | Feature (from name) | core | `Restriction` uses Adventure text and `ClientView.isSingleplayer()` | none | `ClientView` | none | P3/C2; P3/C4 | P3, P4 |
| ModuleRestriction | A condition that keeps a module switched off while it holds, together with the reason shown to the player. | core | `Restriction` uses Adventure text and `ClientView.isSingleplayer()` | Minecraft, ClientLevel, Component, MutableComponent | Adventure `Component`/`TextLine`, game-state views, `ClientView` | none | P3/C2; P3/C4 | P3, P4 |
| Module | Module (from name) | core | `Translator` | I18n, Language | `Translator` | none | P3/C2 | P3, P4 |
| ModuleCategory | Module Category (from name) | core | `Translator` | I18n | `Translator` | none | P3/C2 | P3, P4 |
| ModuleIcons | Resolves the white glyph sprite for each module so the module menu has crisp, tintable icons at any size. | core | `AssetId` + `ResourceProbe.exists` | Minecraft, Identifier | `AssetId` | none | P3/C2; P3 invert ModUiTextures, AlumiteMod | P3, P4 |
| ModuleRegistry | Module Registry (from name) | core | Receives module list; version module appends platform-only modules | none (transitive only) | - | none | P3/S3 | P3, P4 |

### systems.modules.impl

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| armor.ArmorModule | Armor Module (from name) | core | move unchanged; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| armor.hud.ArmorHudPanel | Armor Hud Panel (from name) | core | Reads `EquipmentView` | Minecraft, LocalPlayer, DataComponentType, DataComponents, EquipmentSlot, Inventory, Player, Item +2 | `ItemIcon`, game-state views | none | P3/C4 | P3, P4 |
| blockoutline.BlockOutlineModule | Block Outline Module (from name) | core + mc/level-context | Settings in core; `BlockOutlineSubmitter` in mc; `BlockOutlineSubmitter` uses the level render context; P0: save the unsaved sub-settings; P1: explicit module id | PoseStack, VertexConsumer, LevelRenderContext, SubmitNodeCollector, RenderType, BlockOutlineRenderState, CameraRenderState, LevelRenderState +4 | `BlockOutlineSubmitter` | `mc/level-context`; other flavour: P5 26.4.1, P8 1.21.11 | P3/S4; P3 invert FascinatedWorldRenderTypes, WorldBoxFaces | P0, P1, P3, P4 |
| blur.BlurModule | Blur Module (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| bossbar.BossbarModule | Bossbar Module (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| fogcustomizer.FogCustomizerModule | Fog Customizer Module (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| fps.FpsWidget | Fps Widget (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| fps.hud.FpsHudPanel | Fps Hud Panel (from name) | core | No game types; moves once base classes do | none (transitive only) | - | none | P3/S3 | P3, P4 |
| fullbright.FullbrightModule | Fullbright Module (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| hurtcam.HurtcamModule | Hurtcam Module (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| memory.MemoryWidget | Memory Widget (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| memory.hud.MemoryHudPanel | Memory Hud Panel (from name) | core | No game types; moves once base classes do | none (transitive only) | - | none | P3/S3 | P3, P4 |
| scoreboard.ScoreboardModule | Scoreboard Module (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| statuseffects.StatusEffectsModule | Status Effects Module (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| systemcpu.SystemCpuUsageWidget | System Cpu Usage Widget (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| titles.TitlesModule | Titles Module (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| timechanger.TimeChangerModule | Time Changer Module (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| inventorytweaks.InventoryTweaksModule | Inventory Tweaks Module (from name) | core | No game types; moves once base classes do; P1: explicit module id | none (transitive only) | - | none | P3/S3; P3 invert AutoSwapTool, QuickMove, ScrollMove | P1, P3, P4 |
| bossbar.hud.BossbarHudPanel | Bossbar Hud Panel (from name) | core | Reads `BossBarView` | Minecraft, Font, Gui, Hud, BossHealthOverlay, LerpingBossEvent, Component, MutableComponent +2 | `AssetId`, Adventure `Component`/`TextLine`, `TextService`/`TextLine` | none | P3/C4; P3 invert BossHealthOverlayEventsAccessor | P3, P4 |
| chat.ChatModule | Chat Module (from name) | core + mc/common | Settings and text policy in core (Adventure); component restyling in mc `ChatDecorator`; P1: explicit module id | ChatFormatting, Minecraft, User, GuiMessage, Component, FormattedText, MutableComponent, Style +1 | Adventure `Component`/`TextLine`, `SessionService`, `ChatDecorator` | shared | P3/C2; P3 invert ChatComponentAccess | P1, P3, P4 |
| clock.ClockWidget | Clock Widget (from name) | core | `Translator`; P1: explicit module id | I18n | `Translator` | none | P3/C2 | P1, P3, P4 |
| clock.hud.ClockHudPanel | Clock Hud Panel (from name) | core | Inject `Settings` | none (transitive only) | - | none | P3/S3 | P3, P4 |
| containerpreview.ClientContainerPreviewTooltip | Client Container Preview Tooltip (from name) | mc/draw-extractor | Vanilla tooltip component | none (stays Minecraft-side) | - | `mc/draw-extractor`; other flavour: P5 26.4.1, P8 1.21.11 | - | P4 |
| containerpreview.ContainerPreviewModule | Container Preview Module (from name) | core + mc/common | Settings in core; item/component reads in mc; P1: explicit module id | Minecraft, Font, GuiGraphicsExtractor, ClientTooltipComponent, ClientTooltipPositioner, DefaultTooltipPositioner, LocalPlayer, NonNullList +12 | `AssetId`, Adventure `Component`/`TextLine`, `GuiCanvas`, `TextService`/`TextLine`, `ItemIcon`, game-state views | shared | P3/S4; P3 invert GuiGraphicsExtractorTooltipInvoker, ClientContainerPreviewTooltip | P1, P3, P4 |
| coordinates.CoordinatesWidget | Coordinates Widget (from name) | core | move unchanged; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| coordinates.hud.CoordinatesHudPanel | Coordinates Hud Panel (from name) | core | Reads `PlayerView` (position, facing, biome id) | Minecraft, LocalPlayer, I18n, BlockPos, Holder, Component, MutableComponent, Identifier +1 | `AssetId`, `Translator`, Adventure `Component`/`TextLine`, game-state views, `PlayerView` | none | P3/C4 | P3, P4 |
| cps.CpsWidget | Cps Widget (from name) | core | move unchanged; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| cps.hud.CpsHudPanel | Cps Hud Panel (from name) | core | move unchanged | none (transitive only) | - | none | P3/S3 | P3, P4 |
| cps.MouseClickRateTracker | Mouse Click Rate Tracker (from name) | core | Consumes core `MouseClickEvent`; `ClientView.hasScreen()` | InputConstants, Minecraft, Gui, Screen, MouseButtonInfo | `Key`/`PointerButton`/`InputBinding`, `UiScreen`/`Screens`, `ClientView` | none | P3/C3 | P3, P4 |
| days.DaysCounterWidget | Days Counter Widget (from name) | core | move unchanged; P1: explicit module id | none (transitive only) | - | none | P3/S3 | P1, P3, P4 |
| days.hud.DaysHudPanel | Days Hud Panel (from name) | core | `PlayerView.worldDay()` | Minecraft, ClientLevel | game-state views, `PlayerView` | none | P3/C4 | P3, P4 |
| freelook.FreelookModule | Freelook Module (from name) | core + mc/common | Yaw/pitch state in core; `CameraControl` for perspective and keybind; P1: explicit module id | InputConstants, CameraType, KeyMapping, Minecraft, Options, Mth | `Key`/`PointerButton`/`InputBinding`, `Keybinds`/`BindingHandle`, `Math`/core `Argb`, `CameraControl` | shared | P3/C3; P3/C4; P3 invert KeybindsWrapper | P1, P3, P4 |
| hypixel.HypixelModule | Hypixel Module (from name) | core | `ClientView.serverAddress()`; P1: explicit module id | Minecraft, ClientPacketListener, LocalPlayer | game-state views, `ClientView` | none | P3/C4 | P1, P3, P4 |
| hypixel.feature.AutoGG | Auto GG (from name) | core | `MainThread` executor + `PlayerActions.sendCommand` | Minecraft | `PlayerActions` | none | P3/C4 | P3, P4 |
| inventorytweaks.AutoSwapTool | Auto Swap Tool (from name) | mc/common | Container clicks; all vanilla menu types | none (stays Minecraft-side) | - | shared | - | P4 |
| inventorytweaks.QuickMove | Quick Move (from name) | mc/common | Container clicks; all vanilla menu types | none (stays Minecraft-side) | - | shared | - | P4 |
| inventorytweaks.ScrollMove | Scroll Move (from name) | mc/common | Container clicks; all vanilla menu types | none (stays Minecraft-side) | - | shared | - | P4 |
| inventorytweaks.SlotClickAction | Slot Click Action (from name) | mc/common | Container clicks; all vanilla menu types | none (stays Minecraft-side) | - | shared | - | P4 |
| itemtooltip.ItemTooltipModule | Item Tooltip Module (from name) | core + mc/common | Size formatting returns Adventure lines; mc tooltip callback converts; P1: explicit module id | I18n, Component, MutableComponent, Style, ItemStack | `Translator`, Adventure `Component`/`TextLine`, `ItemIcon` | shared | P3/C2; P3 invert ItemStackSizeCalculator | P1, P3, P4 |
| mcutils.McUtilsModule | Mc Utils Module (from name) | core + mc/common | Lookup/schedule in core; player-info packet decoding in mc; P1: explicit module id | GameProfile, Minecraft, Packet, ClientboundPlayerInfoUpdatePacket | - | shared | P3/S4; P3 invert PacketReceiveEvent | P1, P3, P4 |
| mcutils.hud.McUtilsHudPanel | Mc Utils Hud Panel (from name) | core | move unchanged | none (transitive only) | - | none | P3/S3 | P3, P4 |
| movement.MovementModule | Movement Module (from name) | core + mc/common | Toggle settings bind `GameOptions`; HUD state from `PlayerView`; P1: explicit module id | Minecraft, OptionInstance, Options, ClientLevel, LocalPlayer, Abilities | game-state views, `PlayerView` | shared | P3/C4 | P1, P3, P4 |
| movement.hud.MovementHudPanel | Movement Hud Panel (from name) | core | move unchanged | none (transitive only) | - | none | P3/S3 | P3, P4 |
| music.MusicModule | Music Module (from name) | core + mc/common | Retain state machine in core; `SoundControl` implementation in mc; P1: explicit module id | Minecraft, ClientLevel, SoundManager, Identifier, SoundSource | `AssetId`, game-state views, `SoundControl` | shared | P3/C4; P3 invert LegacyMusicFeature | P1, P3, P4 |
| music.feature.LegacyMusicFeature | Legacy Music Feature (from name) | mc/common | Sound events/instances | none (stays Minecraft-side) | - | shared; boundary unverified: compile at P5-P8, split if it fails | - | P4 |
| particlefilter.ParticleFilterModule | Particle Filter Module (from name) | core + mc/common | Core keeps a set of `AssetId`; mc supplies the registry list and `ParticleType` lookup (cache by identity, no per-particle allocation); P1: explicit module id | I18n, Registry, ParticleOptions, ParticleType, BuiltInRegistries, Identifier | `AssetId`, `Translator` | shared | P3/C2 | P1, P3, P4 |
| ping.PingWidget | Ping Widget (from name) | core | `ClientView.pingMillis()`; P1: explicit module id | Minecraft, ClientPacketListener, PlayerInfo, LocalPlayer | game-state views, `ClientView` | none | P3/C4 | P1, P3, P4 |
| ping.hud.PingHudPanel | Ping Hud Panel (from name) | core | move unchanged | none (transitive only) | - | none | P3/S3 | P3, P4 |
| reach.ReachWidget | Reach Widget (from name) | core | Mixin passes distance as double; P1: explicit module id | Minecraft, ClientLevel | game-state views | none | P3/C4 | P1, P3, P4 |
| reach.hud.ReachHudPanel | Reach Hud Panel (from name) | core | move unchanged | none (transitive only) | - | none | P3/S3 | P3, P4 |
| scoreboard.hud.ScoreboardHudPanel | Scoreboard Hud Panel (from name) | core | Reads `SidebarView` | Minecraft, Font, ClientLevel, Component, FormattedText, MutableComponent, NumberFormat, StyledFormat +6 | Adventure `Component`/`TextLine`, `TextService`/`TextLine`, game-state views | none | P3/C4; P3 invert GuiScoreDisplayOrderAccessor | P3, P4 |
| soundfilter.SoundFilterModule | Sound Filter Module (from name) | core + mc/common | Same pattern as particle filter; P1: explicit module id | I18n, Registry, BuiltInRegistries, Identifier | `AssetId`, `Translator` | shared | P3/C2 | P1, P3, P4 |
| speed.SpeedWidget | Speed Widget (from name) | core | Sample `PlayerView` position; P1: explicit module id | Minecraft, ClientLevel, LocalPlayer, Vec3 | game-state views, `PlayerView` | none | P3/C4 | P1, P3, P4 |
| speed.hud.SpeedHudPanel | Speed Hud Panel (from name) | core | move unchanged | none (transitive only) | - | none | P3/S3 | P3, P4 |
| statuseffects.hud.StatusEffectsHudPanel | Status Effects Hud Panel (from name) | core | Reads `StatusEffectView` | Minecraft, Hud, LocalPlayer, Holder, Component, MutableComponent, Identifier, StringUtil +2 | `AssetId`, Adventure `Component`/`TextLine`, game-state views | none | P3/C4 | P3, P4 |
| systemcpu.hud.SystemCpuUsageHudPanel | System Cpu Usage Hud Panel (from name) | core | `Argb` | ARGB, Mth | `Math`/core `Argb` | none | P3/math | P3, P4 |
| tab.TabModule | Tab Module (from name) | core | Adventure text; P1: explicit module id | Component, MutableComponent, Style, TextColor | Adventure `Component`/`TextLine` | none | P3/C2 | P1, P3, P4 |
| tps.TpsWidget | Tps Widget (from name) | core + mc/common | Smoothing in core; tick-time source (integrated server / packet time) in mc; P1: explicit module id | Minecraft, ClientLevel, IntegratedServer, MinecraftServer | game-state views | shared | P3/C4 | P1, P3, P4 |
| tps.hud.TpsHudPanel | Tps Hud Panel (from name) | core | move unchanged | none (transitive only) | - | none | P3/S3 | P3, P4 |
| vibrancy.VibrancyModule | Vibrancy Module (from name) | core + mc/common | Core asks `ShaderPackStatus.isActive()`; Iris impl in mc; PostChain reload in mc; P1: explicit module id | FabricLoader, IrisApi, Minecraft, Component, MutableComponent, Identifier | `AssetId`, Adventure `Component`/`TextLine`, `BuildInfo`/`ModInstall`, `ShaderPackStatus` | shared; boundary unverified: compile at P5-P8, split if it fails | P3/C6 | P1, P3, P4 |
| wawla.WawlaWidget | Wawla Widget (from name) | core + mc/common | Core keeps settings; mc `TargetProbe` produces `TargetInfo`; P1: explicit module id | FabricLoader, ModContainer, ModMetadata, Minecraft, ClientLevel, MultiPlayerGameMode, LocalPlayer, BlockPos +37 | `AssetId`, Adventure `Component`/`TextLine`, `ItemIcon`, `BuildInfo`/`ModInstall`, `Math`/core `Argb`, game-state views, `TargetProbe` | shared | P3/C4; P3 invert MultiPlayerGameModeAccess, WawlaBlockExtension, WawlaEntityExtension, BeehiveExtension +12 | P1, P3, P4 |
| wawla.hud.WawlaHudPanel | Wawla Hud Panel (from name) | core | Renders `TargetInfo` | Mth, ItemStack | `ItemIcon`, `Math`/core `Argb` | none | P3/C4 | P3, P4 |
| wawla.WawlaBlockExtension | Wawla Block Extension (from name) | mc/common | Operate on `BlockState`/`Entity` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.WawlaEntityExtension | Wawla Entity Extension (from name) | mc/common | Operate on `BlockState`/`Entity` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.BeehiveExtension | Beehive Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.ComparatorExtension | Comparator Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.ComposterExtension | Composter Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.CropGrowthExtension | Crop Growth Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.DaylightDetectorExtension | Daylight Detector Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.FarmlandExtension | Farmland Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.HealthExtension | Health Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.NetherWartExtension | Nether Wart Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.RedstoneWireExtension | Redstone Wire Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.RepeaterExtension | Repeater Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.SculkSensorExtension | Sculk Sensor Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.SweetBerryExtension | Sweet Berry Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| wawla.extensions.TargetExtension | Target Extension (from name) | mc/common | Block/entity state; lines become `InfoLine(key,args)` | none (stays Minecraft-side) | - | shared | - | P4 |
| waypoint.WaypointsModule | Waypoints Module (from name) | core + mc/common | Settings in core; keybind via `Keybinds`; P0: save the unsaved sub-settings; P1: explicit module id | InputConstants, KeyMapping, Minecraft, Gui, Screen, ClientLevel, LocalPlayer, Identifier +1 | `AssetId`, `Key`/`PointerButton`/`InputBinding`, `Keybinds`/`BindingHandle`, `UiScreen`/`Screens`, game-state views | shared | P3/C3; P3/C5; P3 invert KeybindsWrapper | P0, P1, P3, P4 |
| waypoint.WaypointLabelHudElement | Waypoint Label Hud Element (from name) | mc/draw-extractor | Projection and draw; distance/label formatting may call core | none (stays Minecraft-side) | - | `mc/draw-extractor`; other flavour: P5 26.4.1, P8 1.21.11 | - | P4 |
| worldsize.WorldSizeModule | World Size Module (from name) | core | Saves directory injected as `Path`; P1: explicit module id | Minecraft, LevelStorageSource | - | none | P3/C1 | P1, P3, P4 |
| zoom.ZoomModule | Zoom Module (from name) | core + mc/common | Zoom factor/smoothing in core; keybind and scroll input via contracts; P1: explicit module id | InputConstants, Window, KeyMapping, Minecraft, Gui, Screen, Mth | `Key`/`PointerButton`/`InputBinding`, `Keybinds`/`BindingHandle`, `UiScreen`/`Screens`, `Math`/core `Argb`, `WindowMetrics` | shared | P3/C3; P3 invert KeybindsWrapper | P1, P3, P4 |

### systems.screenshot

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Screenshot | Screenshot (from name) | core | Adventure text | Component, MutableComponent | Adventure `Component`/`TextLine` | none | P3/C2 | P3, P4 |
| ScreenshotManager | Screenshot Manager (from name) | core | Game directory injected | Minecraft | - | none | P3/C1 | P3, P4 |

### systems.settings

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Settings | Settings (from name) | core | Constructed with `Keybinds`, `Screens`, OS flag | InputConstants, KeyMapping, Minecraft, Gui, Screen, I18n, Util | `Translator`, `Key`/`PointerButton`/`InputBinding`, `Keybinds`/`BindingHandle`, `UiScreen`/`Screens` | none | P3/C3; P3/C5; P3 invert KeybindsWrapper | P3, P4 |
| TimeFormat | The global clock notation used wherever Alumite shows a time of day. | core | `Translator` | I18n | `Translator` | none | P3/C2 | P3, P4 |

### systems.texture

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| TextureManager | Texture Manager (from name) | core + mc/common | Cache, decode, eviction in core over `TextureSink`; NativeImage upload/release on main thread in mc | NativeImage, Minecraft, AbstractTexture, DynamicTexture, TextureManager, Identifier | `AssetId`, `GuiAssets`/`TextureSink` | shared | P3/C6; P3 invert AlumiteMod | P3, P4 |

### systems.turboentities

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| EntitiesCullTask | Entities Cull Task (from name) | mc/level-partial-tick | Extends core `AbstractCullTask`; all entity logic | none (stays Minecraft-side) | - | `mc/level-partial-tick`; other flavour: P6 26.2, P7 26.1.2, P8 1.21.11 | P3/C6 | P3, P4 |
| TurboEntities | Turbo Entities (from name) | core + mc/common | Enable/lifecycle in core; entity-type rules in mc | Minecraft, Frustum, Display, Entity, EntityType, EntityTypes | - | shared | P3/C6; P3 invert BlockModelCache, EntitiesCullTask | P3, P4 |
| BlockModelCache | Keeps the resolved model of block displays between frames. | mc/level-extractor | none | none (stays Minecraft-side) | - | `mc/level-extractor`; other flavour: P7 26.1.2, P8 1.21.11 | - | P4 |
| EntityRendererAccess | Entity Renderer Access (from name) | mc/level-partial-tick | none | none (stays Minecraft-side) | - | `mc/level-partial-tick`; other flavour: P6 26.2, P7 26.1.2, P8 1.21.11 | - | P4 |

### systems.turboparticles

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| AsyncParticleTicker | Runs the particle engine tick on a background thread so it overlaps the rest of the client tick. | core | `Client.LOG`; verify it carries no game types | none (transitive only) | - | none | P3/C1 | P3, P4 |
| CulledParticleIterator | Skips particles the cull worker has hidden, so the render loop never frustum-tests or extracts them. | mc/common | Particle types | none (stays Minecraft-side) | - | shared; boundary unverified: compile at P5-P8, split if it fails | P3/C6 | P3, P4 |
| ParticleCullTask | Particle Cull Task (from name) | mc/common | Particle types | none (stays Minecraft-side) | - | shared; boundary unverified: compile at P5-P8, split if it fails | P3/C6 | P3, P4 |
| TurboParticles | Turbo Particles: background frustum + occlusion culling for billboard particles. | core | Inject `Settings`; holds `ParticleCullTask` through core supertype | none (transitive only) | - | none | P3/C6; P3 invert ParticleCullTask | P3, P4 |

### systems.turboweather

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| TurboWeather | Turbo Weather (from name) | core | `beginFrame(WorldToken level, long gameTime, boolean enabled)`; column table unchanged | Level | - | none | P3/C6 | P3, P4 |

### systems.waypoint

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Waypoint | Waypoint (from name) | core | Distance takes `PlayerView` | Minecraft, LocalPlayer | game-state views, `PlayerView` | none | P3/C4 | P3, P4 |
| WaypointRepository | Waypoint Repository (from name) | core + mc/common | Storage in core; world key from `WorldIdentity` | Minecraft, ClientLevel, ClientPacketListener, ServerData, IntegratedServer, Connection, LevelResource, WorldData | game-state views, `WorldIdentity` | shared | P3/C4 | P3, P4 |
| WaypointType | Waypoint Type (from name) | core | move unchanged | none | - | none | - | P4 |

### updater

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| Updater | Updater (from name) | core + mc/common | HTTP/stage/apply in core; installed jar path, game dir, version from `ModInstall`. Release asset choice must include MC version; P9: manifest-aware asset choice | FabricLoader, ModContainer, Version, ModMetadata, ModOrigin, Util | `BuildInfo`/`ModInstall` | shared | P3/C1; P3 invert AlumiteMod | P3, P4, P9 |
| UpdateCheckResult | Update Check Result (from name) | core | move unchanged | none | - | none | - | P4 |

### orbit

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| ICancellable | I Cancellable (from name) | core | Vendored Orbit, JDK only | none | - | none | - | P4 |
| EventBus | Event Bus (from name) | core | Vendored Orbit, JDK only | none | - | none | - | P4 |
| EventPriority | Event Priority (from name) | core | Vendored Orbit, JDK only | none | - | none | - | P4 |
| EventHandler | Used to mark listeners. | core | Vendored Orbit, JDK only | none | - | none | - | P4 |
| NoLambdaFactoryException | No Lambda Factory Exception (from name) | core | Vendored Orbit, JDK only | none | - | none | - | P4 |
| IListener | I Listener (from name) | core | Vendored Orbit, JDK only | none | - | none | - | P4 |
| LambdaListener | Lambda Listener (from name) | core | Vendored Orbit, JDK only | none | - | none | - | P4 |

### mixin

Mixin rows are summarised here; compatibility and validation are in [03-mixin-matrix.md](03-mixin-matrix.md).

| Class | Current responsibility | Destination | Refactoring | Minecraft deps to remove | New abstractions | Per-version implementation | Depends on | Phase |
|---|---|---|---|---|---|---|---|---|
| GameRendererMixin | Hooks CameraRenderState, CommandEncoder, DeltaTracker, GameRenderState +19; calls BlurModule, BooleanSetting, FrameCounter, HurtcamModule, Module, ModuleRegistry, PerfProbe, ToastManager, UiOverlays, UiScale, VibrancyModule, WidgetScreen | mc/frame-extract | split blur/hurtcam/vibrancy and overlay pass; `PerfProbe` hooks to `mc/devtools` | none (stays Minecraft-side) | - | P7: 26.1.2 (`GuiRenderer.render(GpuBufferSlice)`); P8: 1.21.11 (no `extract`/`update`) | P3 hooks | P3, P4, P7, P8 |
| HudMixin | Hooks DeltaTracker, GuiGraphicsExtractor, Hud, Objective; calls ModuleRegistry, PerfProbe, ScoreboardModule, SliderSetting, StatusEffectsModule, TitlesModule | mc/hud-class | P3: sidebar/effects to `HudElementRegistry`; only title scaling stays (ordinals 0/1) | none (stays Minecraft-side) | - | P7: 26.1.2 (class `Gui`, shared later with 1.21.11); P8: 1.21.11 | P3 hooks | P3, P4, P7, P8 |
| PauseScreenMixin | Hooks Button, Component, GridLayout, Gui +7; calls ActionsOverlay, BooleanSetting, Settings | mc/screen-extract | overlay to `ScreenEvents.afterExtract`; replace `Button.onPress` reflection with `@ModifyArg`/accessor (breaks on 1.21.11 intermediary); P3: open the server list through `Screens` (†) | none (stays Minecraft-side) | - | P5: 26.4.1 (no `disconnectButton`); P8: 1.21.11 (`render`) | P3 hooks | P3, P4, P5, P8 |
| accessor.DebugScreenEntriesInvokerMixin | Hooks DebugScreenEntries, DebugScreenEntry, Identifier | mc/debug-entry-register | keep up to 26.3 | none (stays Minecraft-side) | - | P5: none; 26.4.1 registers into `BuiltInClientRegistries.DEBUG_SCREEN_ENTRY` at bootstrap, no mixin (timing unverified) | P3 hooks | P4, P5 |
| blockoutline.BlockOutlineMixin | Hooks LevelRenderer; calls BlockOutlineModule, BooleanSetting, ColorSetting, ModuleRegistry | mc/level-extractor | keep; ordinal 0 of 5 identical calls | none (stays Minecraft-side) | - | P7: 26.1.2 (`renderHitOutline`, shared later with 1.21.11); P8: 1.21.11 | P3 hooks | P4, P7, P8 |
| blur.GlobalSettingsUniformMixin | Hooks CommandEncoder, GlobalSettingsUniform, GpuBuffer, GpuBufferSlice +5; calls BlurModule, ModuleRegistry, SliderSetting | mc/renderpearl | prefer `@ModifyVariable` on menu blur over HEAD-cancel rewrite (unverified) | none (stays Minecraft-side) | - | P6: 26.2 (blaze3d buffer, `DeltaTracker` args; shared with 26.1.2 at P7); P8: 1.21.11 (`Camera` arg) | P3 hooks | P4, P6, P7, P8 |
| blur.OptionsMixin | Hooks Options; calls BlurModule, ModuleRegistry, SliderSetting | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| blur.ScreenMixin | Hooks GuiGraphicsExtractor, Screen; calls BlurModule, ModuleRegistry, SliderSetting | mc/gui-render-state | keep | none (stays Minecraft-side) | - | P8: 1.21.11 (`render*Background(GuiGraphics)`) | P3 hooks | P4, P8 |
| bossbar.BossHealthOverlayEventsAccessor | Hooks BossHealthOverlay, LerpingBossEvent | mc/common | keep; wrap behind the boss bar view | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| bossbar.BossHealthOverlayMixin | Hooks BossHealthOverlay, GuiGraphicsExtractor; calls BossbarModule, ModuleRegistry | deleted (P3) | replace with `HudElementRegistry.replaceElement(BOSS_BAR)` (1.21.11 needs no variant) | none (stays Minecraft-side) | - | none (Fabric event) | P3 hooks | P3 |
| camera.CameraMixin | Hooks Camera, Entity, Mth; calls ClientFovEvent, FascinatedEventBus, FreelookModule, Module, ModuleRegistry | mc/render-submit | keep; prefer `@ModifyExpressionValue` over `@Redirect`; drop `Camera` from `ClientFovEvent` | none (stays Minecraft-side) | - | P8: 1.21.11 (`Camera.setup`; FOV in `GameRenderer.getFov`) | P3 hooks | P3, P4, P8 |
| chat.ChatComponentMixin | Hooks ChatComponent, Component, GuiMessage, GuiMessageSource +3; calls ChatComponentAccess, ChatHistory, ChatMessageEvent, ChatModule, ChatSearch, FascinatedEventBus, ICancellable, ModuleRegistry, PerfProbe | mc/chat-source | keep; no event can replace a message for all callers | none (stays Minecraft-side) | - | P8: 1.21.11 (`addMessage` without `GuiMessageSource`) | P3 hooks | P3, P4, P8 |
| chat.ChatScreenMixin | Hooks ChatComponent, ChatFormatting, ChatScreen, Component +12; calls BooleanSetting, ChatModule, ChatSearch, ModuleRegistry | mc/screen-extract | visibility update to `ScreenEvents.beforeExtract` (equivalence unverified); P3: reach chat through `ChatLog`, not `gui.hud` (†) | none (stays Minecraft-side) | - | P5: 26.4.1 (no mouse/partialTick args); P8: 1.21.11 (`render(GuiGraphics)`) | P3 hooks | P3, P4, P5, P8 |
| clientlevel.ClientLevelMixin | Hooks AABB, AngerLevel, BlockPos, BlockState +14; calls Client, Cullable, EntitiesCullTask, ModuleRegistry, ParticleFilterModule, PerfProbe, TurboEntities | mc/level-partial-tick | P0: call `commonTick()` on culled ticks; P3: split particle cancel from tick throttle | none (stays Minecraft-side) | - | P6: 26.2 (singular `addBreakingBlockEffect`; shared with 26.1.2/1.21.11) | P3 hooks | P0, P3, P4, P6 |
| culling.FrustumAccess | Hooks Frustum | mc/common | keep; implements core `FrustumView` | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| fogcustomizer.AtmosphericFogModifierMixin | Hooks AtmosphericFogEnvironment, Camera, ClientLevel, DeltaTracker +3; calls FogCustomizerModule, ModuleRegistry, SliderSetting | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| fogcustomizer.WaterFogModifierMixin | Hooks Camera, ClientLevel, DeltaTracker, FogData +1; calls FogCustomizerModule, ModuleRegistry, SliderSetting | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| fullbright.LightmapRenderStateExtractorMixin | Hooks LightmapRenderState, LightmapRenderStateExtractor; calls FullbrightModule, ModuleRegistry, SliderSetting | mc/render-submit | keep | none (stays Minecraft-side) | - | P8: 1.21.11 (`LightTexture.updateLightTexture`) | P3 hooks | P4, P8 |
| gui.ContainerEventHandlerMixin | Hooks ContainerEventHandler, MouseButtonEvent, PauseScreen; calls ActionsOverlay | deleted (P3) | replace with `ScreenMouseEvents.allowMouseClick/Release` on `PauseScreen` | none (stays Minecraft-side) | - | none (Fabric event) | P3 hooks | P3 |
| gui.GuiItemRenderStateMixin | Hooks GuiItemRenderState; calls GuiItemRenderStateAlpha, Renderer2D | mc/gui-render-state | keep | none (stays Minecraft-side) | - | P8: 1.21.11 (package rename) | P3 hooks | P4, P8 |
| gui.GuiRenderStateMixin | Hooks BlitRenderState, GuiElementRenderState, GuiItemRenderState, GuiRenderState +2; calls HudFrameProfiler | mc/gui-render-state | keep; profiler only | none (stays Minecraft-side) | - | P8: 1.21.11 (package rename, re-check synthetic lambda) | P3 hooks | P4, P8 |
| gui.GuiRendererMixin | Hooks GuiElementRenderState, GuiItemAtlas, GuiItemRenderState, GuiRenderer +6; calls GuiItemRenderStateAlpha, HudFrameProfiler, PerfProbe | versions/26.3 | split: item-alpha `@ModifyArg` (needed) from `HudFrameProfiler` hooks (debug) | none (stays Minecraft-side) | - | P5: 26.4.1; P6: 26.2; P7: 26.1.2; P8: 1.21.11 (each differs) | P3 hooks | P3, P4, P5, P6, P7, P8 |
| gui.JoinMultiplayerScreenMixin | Hooks Gui, JoinMultiplayerScreen, LocalPlayer, Minecraft +1 | mc/common | keep; P3: close through `Screens` instead of `gui.setScreen` (†) | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| input.MouseHandlerMixin | Hooks InputConstants, Minecraft, MouseButtonInfo, MouseHandler +1; calls FascinatedEventBus, FreelookModule, ICancellable, Module, ModuleRegistry, MouseClickEvent, MouseScrollEvent, UiOverlays, ZoomModule | mc/common | keep; translate to `PointerButton` at the boundary, turn scaling in core | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| interaction.MultiPlayerGameModeMixin | Hooks BlockPos, Entity, EntityHitResult, InteractionHand +3; calls ModuleRegistry, MultiPlayerGameModeAccess, ReachWidget | mc/common | reach to `AttackEntityCallback`/`UseEntityCallback`; shadow to `@Accessor` (1.21.11 unverified) | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| inventorytweaks.AbstractContainerScreenMixin | Hooks AbstractContainerMenu, AbstractContainerScreen, ContainerInput, CreativeModeInventoryScreen +9; calls ContainerPreviewModule, InventoryTweaksModule, ModuleRegistry, QuickMove, ScrollMove, SlotClickAction | mc/screen-extract | mouse input to `ScreenMouseEvents`; hover/click through a duck | none (stays Minecraft-side) | - | P5: 26.4.1 (`SlotWidget` redesign); P8: 1.21.11 (`ClickType`, `renderTooltip`) | P3 hooks | P3, P4, P5, P8 |
| inventorytweaks.GuiGraphicsExtractorTooltipInvoker | Hooks ClientTooltipComponent, ClientTooltipPositioner, Font, GuiGraphicsExtractor +1 | mc/gui-render-state | keep behind a platform method | none (stays Minecraft-side) | - | P8: 1.21.11 (`GuiGraphics`) | P3 hooks | P3, P4, P8 |
| inventorytweaks.InventoryItemBreakMixin | Hooks Inventory, ItemStack, LocalPlayer, Player; calls AutoSwapTool, InventoryTweaksModule, ModuleRegistry | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| level.LevelMixin | Hooks Level, RandomSource | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| macosresolution.WindowMixin | Hooks Window; calls BooleanSetting, ClientUtils, Settings | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| minecraft.MinecraftMixin | Hooks ClientLevel, Holder, Minecraft, Music +2; calls LegacyMusicFeature, ModuleRegistry, MusicModule, PerfProbe | mc/common | split music hook from `PerfProbe` (to `mc/devtools`) | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| movement.ClientPlayerEntityMixin | Hooks Abilities, LocalPlayer, Player; calls PlayerUtils | mc/common | keep; `@ModifyExpressionValue` instead of `@Redirect` | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| movement.PlayerEntityMixin | Hooks Player; calls PlayerUtils | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| music.MusicManagerMixin | Hooks ClientLevel, Minecraft, MusicManager, SoundInstance +1; calls ModuleRegistry, MusicModule | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| network.ConnectionMixin | Hooks Connection, Packet; calls FascinatedEventBus, ICancellable, PacketReceiveEvent, PacketSendEvent, PerfProbe | mc/common | keep; move `PerfProbe` hook to a `mc/devtools` mixin | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| particleengine.ParticleEngineMixin | Hooks Camera, ClientLevel, Frustum, Particle +9; calls AsyncParticleTicker, Client, ModuleRegistry, ParticleCullTask, ParticleEngineAccess, ParticleFilterModule, TurboParticles | mc/render-submit | keep; logic already in the shared ticker | none (stays Minecraft-side) | - | P8: 1.21.11 (`ParticlesRenderState` package) | P3 hooks | P4, P8 |
| perf.MouseHandlerPerfInvoker | Hooks MouseHandler | mc/devtools | move to devtools mixin config (not in release jars) | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| render.GlyphRenderStateMixin | Hooks GlyphRenderState, TextRenderable, VertexConsumer | mc/gui-render-state | keep; replaces `buildVertices` | none (stays Minecraft-side) | - | P8: 1.21.11 (package rename) | P3 hooks | P3, P4, P8 |
| render.LivingEntityRendererMixin | Hooks LivingEntity, LivingEntityRenderer, LocalPlayer; calls BooleanSetting, Settings | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| render.ModelPartChildrenMixin | Hooks ModelPart, PoseStack, VertexConsumer | mc/common | keep; replaces `ModelPart.render` | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| render.ParticleLightCoordsMixin | Hooks BlockAndLightGetter, BlockPos, LightCoordsUtil, Minecraft +2 | mc/level-extractor | `@WrapOperation` instead of `@Redirect` | none (stays Minecraft-side) | - | P7: 26.1.2 (`LevelRenderer.getLightCoords`); P8: 1.21.11 (`getLightColor`) | P3 hooks | P3, P4, P7, P8 |
| render.TextureSetupMixin | Hooks FilterMode, GameRenderer, GpuSampler, GpuTextureView +4 | mc/renderpearl | keep; static cache | none (stays Minecraft-side) | - | P6: 26.2 (blaze3d imports, shared with 26.1.2/1.21.11) | P3 hooks | P4, P6 |
| render.VillagerProfessionLayerIdentifierMixin | Hooks Identifier, VillagerProfessionLayer | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| scoreboard.GuiScoreDisplayOrderAccessor | Hooks Hud, PlayerScoreEntry | mc/hud-class | keep | none (stays Minecraft-side) | - | P7: 26.1.2 (target `Gui`, shared with 1.21.11); P8: 1.21.11 | P3 hooks | P4, P7, P8 |
| screenshot.ScreenshotMixin | Hooks Component, ComponentContents, Minecraft, TranslatableContents; calls Screenshot, ScreenshotManager | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| soundengine.SoundEngineMixin | Hooks Identifier, SoundEngine, SoundInstance; calls BooleanSetting, LegacyMusicFeature, ModuleRegistry, MusicModule, PerfProbe, SoundFilterModule | mc/common | keep; `PerfProbe` hook to `mc/devtools` | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| tab.PlayerTabOverlayMixin | Hooks Component, Font, FormattedText, GuiGraphicsExtractor +3; calls EnumSetting, ModuleRegistry, SliderSetting, TabModule | mc/screen-extract | keep | none (stays Minecraft-side) | - | P5: 26.4.1 (constant moved to `extractContents`); P8: 1.21.11 (`render`, `renderPingIcon`) | P3 hooks | P4, P5, P8 |
| timechanger.ClientClockInstanceMixin | Hooks ClientClockManager; calls ModuleRegistry, SliderSetting, TimeChangerModule | mc/level-partial-tick | keep | none (stays Minecraft-side) | - | P6: 26.2 (nested `ClockInstance`, shared with 26.1.2); P8: none, no clock system | P3 hooks | P4, P6 |
| timechanger.ClientClockManagerMixin | Hooks ClientClockManager; calls ModuleRegistry, TimeChangerModule | mc/world-clock | keep | none (stays Minecraft-side) | - | P8: 1.21.11 (no clock system; `ClientLevel` time methods) | P3 hooks | P4, P8 |
| turboentities.BlockDisplayRendererMixin | Hooks BlockDisplayContext, BlockModelRenderState, BlockModelResolver, BlockState +1; calls BlockModelCache, Client, TurboEntities | mc/render-submit | keep | none (stays Minecraft-side) | - | P8: 1.21.11 (different block model API; variant or omit, unverified) | P3 hooks | P4, P8 |
| turboentities.BlockEntityRenderDispatcherMixin | Hooks BlockEntity, BlockEntityRenderDispatcher, BlockEntityRenderState, BlockEntityRenderer +2; calls Client, Cullable, TurboEntities | mc/level-extractor | keep | none (stays Minecraft-side) | - | P7: 26.1.2 (no boolean, shared later with 1.21.11); P8: 1.21.11 | P3 hooks | P4, P7, P8 |
| turboentities.BlockModelRenderStateMixin | Hooks BlockModelRenderState, BlockStateModelPart, RandomSource, RenderType +1; calls BlockModelRenderStateCopy | mc/level-extractor | copy must list every field | none (stays Minecraft-side) | - | P7: 26.1.2 (no `blockLightCoords`); P8: none, class absent | P3 hooks | P4, P7 |
| turboentities.CullableMixin | Hooks BlockEntity, Entity, Particle; calls Cullable | mc/common | keep; implements core `Cullable` | none (stays Minecraft-side) | - | none | P3 hooks | P3, P4 |
| turboentities.EntityRenderDispatcherMixin | Hooks Entity, EntityRenderDispatcher, Frustum; calls Client, Cullable, TurboEntities | mc/level-partial-tick | keep | none (stays Minecraft-side) | - | P6: 26.2 (no `partialTicks`, shared with 26.1.2/1.21.11) | P3 hooks | P4, P6 |
| turboentities.EntityRendererMixin | Hooks AABB, Entity, EntityRenderer; calls EntityRendererAccess | mc/level-partial-tick | keep | none (stays Minecraft-side) | - | P6: 26.2 (no `partialTicks`, shared with 26.1.2/1.21.11) | P3 hooks | P4, P6 |
| turboentities.ItemFrameBackCullingMixin | Hooks CameraRenderState, Direction, ItemFrameRenderState, ItemFrameRenderer +3; calls Client, CullCounters, TurboEntities | mc/render-submit | give the full descriptor, drop `submit*` wildcard | none (stays Minecraft-side) | - | P8: 1.21.11 (`CameraRenderState` package) | P3 hooks | P3, P4, P8 |
| turboentities.LevelRendererMixin | Hooks Camera, DeltaTracker, Entity, EntityRenderState +9; calls Client, Cullable, EntitiesCullTask, TurboEntities | mc/level-extractor | rename to `LevelExtractorMixin` | none (stays Minecraft-side) | - | P7: 26.1.2 (methods on `LevelRenderer`, shared later with 1.21.11); P8: 1.21.11 | P3 hooks | P3, P4, P7, P8 |
| turboentities.MapRendererBackCullingMixin | Hooks MapRenderState, MapRenderer, PoseStack, SubmitNodeCollector; calls Client, CullCounters, TurboEntities | mc/map-render | keep | none (stays Minecraft-side) | - | P5: 26.4.1 (`render` renamed `submit`) | P3 hooks | P4, P5 |
| turboentities.SignBackCullingMixin | Hooks AbstractSignRenderer, BlockPos, Camera, GameRenderer +7; calls Client, CullCounters, TurboEntities | mc/render-submit | keep | none (stays Minecraft-side) | - | P8: 1.21.11 (`submitSignText` signature) | P3 hooks | P4, P8 |
| turboparticles.ParticleGroupAccessor | Hooks Particle, ParticleGroup | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| turboparticles.QuadParticleGroupCullMixin | Hooks QuadParticleGroup, SingleQuadParticle; calls Client, CulledParticleIterator, TurboParticles | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| turboparticles.SingleQuadParticleMixin | Hooks Particle, SingleQuadParticle; calls Client, Cullable, TurboParticles | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| waypoints.ClientPacketListenerDeathMixin | Hooks ClientLevel, ClientPacketListener, ClientboundPlayerCombatKillPacket, Entity +2; calls FascinatedEventBus, PlayerDeathEvent | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| waypoints.LevelRendererMixin | Hooks CameraRenderState, ClientLevel, Identifier, LevelRenderState +9; calls BooleanSetting, FascinatedWorldRenderTypes, ModuleRegistry, PerfProbe, SettingColor, Waypoint, WaypointRepository, WaypointsModule, WorldBoxFaces | deleted (P3) | replace with `LevelRenderEvents.COLLECT_SUBMITS` in `mc/level-context`; P5: 26.4.1 (`LevelSubmitContext`), P8: 1.21.11 (`WorldRenderEvents` + buffer source) | none (stays Minecraft-side) | - | P5: 26.4.1 and P8: 1.21.11 event adapters | P3 hooks | P3, P5, P8 |
| weather.WeatherEffectRendererMixin | Hooks Biome, BlockAndLightGetter, BlockPos, ClientLevel +5; calls Client, PerfProbe, TurboWeather | mc/level-extractor | keep; `PerfProbe` hooks to `mc/devtools` | none (stays Minecraft-side) | - | P7: 26.1.2 (`extractRenderState(Level,int,..)`, shared later with 1.21.11); P8: 1.21.11 | P3 hooks | P3, P4, P7, P8 |
| worldsize.SelectWorldScreenMixin | Hooks SelectWorldScreen; calls ModuleRegistry, WorldSizeModule | deleted (P3) | replace with `ScreenEvents.AFTER_INIT` | none (stays Minecraft-side) | - | none (Fabric event) | P3 hooks | P3 |
| worldsize.WorldListEntryMixin | Hooks Component, ComponentUtils, LevelSummary, MutableComponent +3; calls ModuleRegistry, WorldSizeModule | mc/gui-render-state | keep | none (stays Minecraft-side) | - | P8: 1.21.11 (`renderContent`) | P3 hooks | P4, P8 |
| worldsize.WorldSelectionListMixin | Hooks WorldSelectionList; calls ModuleRegistry, WorldSizeModule | mc/common | keep | none (stays Minecraft-side) | - | none | P3 hooks | P4 |
| zoom.HeldItemRendererMixin | Hooks FirstPersonHandsAndItemsRenderState, FirstPersonHandsAndItemsRenderer, PlayerRenderState, PoseStack +1; calls FascinatedEventBus, FirstPersonHeldItemRenderEvent, ICancellable | mc/renderpearl | keep; shared event post | none (stays Minecraft-side) | - | P6: 26.2 (`ItemInHandRenderer`); P7: 26.1.2; P8: 1.21.11 (each method name differs) | P3 hooks | P4, P6, P7, P8 |
