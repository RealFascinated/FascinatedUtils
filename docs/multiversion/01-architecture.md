# 01 — Architecture

> **Historical.** This planning record predates the current layout (`core/`, `common/`, `versions/<mc>/`). Paths such as `mc/<capability>`, `mc_dirs` and `devtools_dirs` are kept as written at the time. For the current layout see [README.md](README.md) and [DECISIONS.md](DECISIONS.md).

Covers spec sections 19A (decision), 19B (structure), 19C (compatibility matrix), 19E (contracts), 19G (Gradle) and the questions in section 7. [`DECISIONS.md`](DECISIONS.md) (D1–D20) is binding. Evidence is in [`research/`](research/) (R01–R09). Placement of each class is in [`02-class-inventory.md`](02-class-inventory.md), of each mixin in [`03-mixin-matrix.md`](03-mixin-matrix.md), and the phase order in [`04-tasks.md`](04-tasks.md); they are not repeated here.

Evidence labels:

| Label | Meaning |
|---|---|
| **[V]** | Verified against jars, metadata or source by a research report |
| **[P]** | Proven in the disposable Gradle prototype (R05). The prototype had no real Alumite code and ran no client |
| **[U]** | Not proven. The implementing agent must verify it |
| (none) | Design decision or proposal |

Paths are relative to the repository root. `…` stands for `src/main/java/cc/fascinated/fascinatedutils`.

---

## A. Architecture decision

### A.1 The decision

1. **`core/`**: one Gradle project with no Minecraft on its classpath, compiled at `--release 21`. It holds features, settings, GUI and HUD, policies, and the platform contracts.
2. **`mc/<capability>/`**: source directories (not Gradle projects) holding Minecraft-dependent code and mixins. A version project compiles the directories it lists. They exist only where versions really differ, plus `mc/common`.
3. **`versions/<mc>/`**: thin Loom projects. Each lists its directories, holds what is unique to that version, and builds the `Platform` record in its entrypoint.
4. No preprocessor. No `shared`, `api` or `platform` module. No inheritance chain between versions; a duplicate class or resource fails the build.

The rule that makes it work: **core decides whether and when; Minecraft code decides how to hook and read the game.**

Prior art followed:

| Taken | From |
|---|---|
| Minecraft-free core talking to the game through interfaces and its own value types | [MoulConfig `IMinecraft`](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/common/src/main/java/io/github/notenoughupdates/moulconfig/common/IMinecraft.java#L135-L148), [WorldEdit `Platform`](https://github.com/EngineHub/WorldEdit/blob/ba2b907b118f51e55ef34b333e5f1ee4427e015d/worldedit-core/src/main/java/com/sk89q/worldedit/extension/platform/Platform.java) |
| Core classes merged into the platform jar with duplicates failing | [Sodium convention plugin](https://github.com/CaffeineMC/sodium/blob/aa9d23a023b9d501198eae4eca17d676ad8d8e94/buildSrc/src/main/kotlin/multiloader-platform.gradle.kts) |
| Remap and no-remap build scripts in one build | [OneConfig `fabric.obf`](https://github.com/Polyfrost/OneConfig/blob/b51cb588d245aebe348afda1ae86e95b82d77073/minecraft/fabric.obf.gradle.kts), [Gnetum](https://github.com/decce6/Gnetum/blob/c6eb32a783f1200d3dd183cb964bf93768b34f32/build.loom.gradle.kts) |
| Mixin audit test per target | [OneConfig](https://github.com/Polyfrost/OneConfig/blob/b51cb588d245aebe348afda1ae86e95b82d77073/minecraft/src/test/kotlin/org/polyfrost/oneconfig/test/mixin/MixinAuditTest.kt) |
| One narrow draw/input layer under a version-free GUI | [UniversalCraft under Elementa](https://github.com/EssentialGG/Elementa/blob/54bef9fc59648c44529ddd49d82d3216f2f437d6/build.gradle.kts#L40-L56) |

### A.2 Trade-offs accepted

- A renamed package or moved injection point costs one file per range. The 26.3 RenderPearl moves are such a case ([ReplayMod's 26.3→26.2 mapping](https://github.com/ReplayMod/ReplayMod/blob/13ca34329be20fd3f3d2b2ccb4512c7d3f028871/versions/mapping-fabric-26.3-26.2.txt)).
- A large one-time extraction: 298 of 492 files reference game types directly, 123 more transitively, and 267 form one dependency cycle that must be broken inside the current module first (R01 §3, P3).

### A.3 Performance rules for the seams

| Decision | Cost | Verification |
|---|---|---|
| Interface calls under `AlumiteGuiRenderer` | One implementation per JVM, so monomorphic | `scripts/perf-compare.sh`; no allocation increase per frame |
| Handles (`TextureRef`, `SpriteRef`, `TextLine`, duck `ItemIcon`) | No per-draw lookup or wrapper | Allocation profile of HUD with textures and items |
| Vertex writers as shared base classes | Inherited method; no added dispatch | Byte-for-byte vertex test with a recording `VertexConsumer` |
| Culling, particle and weather ports | No per-entity or per-particle objects | Turbo perf scenes and allocation sections |
| Batching | Unchanged behaviour | Draw and element counts per scene equal to the baseline |

Baselines are recorded per target before the refactor (P1); numbers are never compared across Minecraft versions.

---

## B. Module structure

### B.1 Directory tree (end state)

Directories appear in the phase that first needs them. P4 creates every directory that 26.3 compiles (the 26.3 column of B.2) and moves code to the destinations in `02-class-inventory.md`. `mc/input-glfw` and `mc/screen-minecraft` are created in P6 and P7. The capability split below is the one in `02-class-inventory.md` and `03-mixin-matrix.md`; it is **[U]** until each target compiles.

```text
Alumite/
├── settings.gradle
├── build.gradle                      (empty apart from the wrapper config)
├── gradle.properties                 loader, core library versions, build flags
├── gradle/
│   ├── wrapper/                      with distributionSha256Sum
│   └── verification-metadata.xml
├── build-logic/                      included build
│   ├── settings.gradle
│   ├── build.gradle
│   └── src/main/groovy/
│       ├── alumite.core.gradle
│       ├── alumite.mc-common.gradle
│       ├── alumite.mc.gradle         26.x (no remap)
│       ├── alumite.mc-remap.gradle   1.21.11
│       ├── MergeLang.groovy
│       ├── VerifyMixins.groovy
│       └── VerifyArtifact.groovy
├── core/                             Gradle project :core
│   ├── build.gradle
│   └── src/
│       ├── main/java/cc/fascinated/fascinatedutils/
│       │   ├── platform/             contracts (section E)
│       │   │   ├── gui/  input/  client/  environment/  capability/
│       │   ├── api/  common/  event/  gui/  systems/  updater/
│       │   └── renderer/             Renderer2D logic, geometry maths
│       ├── main/java/meteordevelopment/   vendored Orbit
│       └── test/java/                JUnit
├── mc/                               NOT Gradle projects
│   ├── common/src/main/{java,resources}/       fabric.mod.json, lang, textures
│   ├── devtools/src/main/{java,resources}/     in-game perf tests, scenes (not shipped)
│   ├── gui-render-state/  render-submit/  chat-source/  world-clock/
│   ├── draw-extractor/  level-context/  screen-extract/
│   ├── frame-extract/  level-extractor/  hud-class/
│   ├── screen-minecraft/  screen-gui/
│   ├── input-glfw/  input-sdl/
│   ├── renderpearl/  level-partial-tick/
│   └── debug-entry-register/  map-render/
├── versions/
│   ├── targets.json
│   ├── 1.21.11/   build.gradle  gradle.properties  src/  run/
│   ├── 26.1.2/    …
│   ├── 26.2/      …
│   ├── 26.3/      …
│   └── 26.4.1/    …
├── scripts/                          perf and UI scripts, take a target argument
└── .github/workflows/
```

Each `mc/<capability>` uses the layout `src/main/java/cc/fascinated/fascinatedutils/{minecraft,mixin}/<capability without hyphens>/` and, if it has mixins, `src/main/resources/alumite.<capability>.mixins.json` (D17). Mixins used by exactly one version live in `versions/<mc>/src` with `alumite.v<version with underscores>.mixins.json` and package `mixin/v<version with underscores>` (for example `alumite.v26_3.mixins.json`). Existing mixin subpackages are kept below the directory's package (`mixin/common/network/ConnectionMixin`).

Group classes by concern beneath these package roots in `core/`, `mc/`, and `versions/` (D21). A small concern can stay in its parent package. Tests use the same package layout as the code they cover.

### B.2 What each version compiles

`mc/common` and `mc/devtools` are compiled by all five. `input-glfw` is created when the first GLFW target arrives (P6) and `screen-minecraft` with 26.1.2 (P7).

| Directory | 1.21.11 | 26.1.2 | 26.2 | 26.3 | 26.4.1 | Holds |
|---|:-:|:-:|:-:|:-:|:-:|---|
| `common` | ✓ | ✓ | ✓ | ✓ | ✓ | `HostScreen`, `McBootstrap`, game-state views, `TextureSink`, glyph atlas, vertex-geometry bases, world box, mixins that apply on all 8 releases |
| `devtools` | ✓ | ✓ | ✓ | ✓ | ✓ | Performance harness. Never in a release jar |
| `gui-render-state` | | ✓ | ✓ | ✓ | ✓ | `GuiGraphicsExtractor` and `client.renderer.state.gui` hooks (screen, glyph and GUI item render state, tooltip invoker, world list entry) |
| `render-submit` | | ✓ | ✓ | ✓ | ✓ | Particle, block display, item frame, sign, lightmap and camera hooks |
| `chat-source` | | ✓ | ✓ | ✓ | ✓ | Chat add-message with `GuiMessageSource` |
| `world-clock` | | ✓ | ✓ | ✓ | ✓ | Client clock manager |
| `draw-extractor` | | ✓ | ✓ | ✓ | | `GuiCanvas` over `GuiGraphicsExtractor`, vanilla text, Fabric HUD elements, debug HUD |
| `level-context` | | ✓ | ✓ | ✓ | | `LevelRenderContext` submissions (block outline, waypoint beams) |
| `screen-extract` | | ✓ | ✓ | ✓ | | Screen extraction, chat, pause, container and tab-list hooks |
| `frame-extract` | | | ✓ | ✓ | ✓ | `GameRenderer` frame passes |
| `level-extractor` | | | ✓ | ✓ | ✓ | `LevelExtractor`, block model and entity extraction, weather, light coords, block outline colour |
| `hud-class` | | | ✓ | ✓ | ✓ | Hooks on the `Hud` class |
| `screen-minecraft` | ✓ | ✓ | | | | `Screens` via `Minecraft.setScreen` |
| `screen-gui` | | | ✓ | ✓ | ✓ | `Screens` via `Minecraft.gui.setScreen` |
| `input-glfw` | ✓ | ✓ | ✓ | | | Key and button translation, GLFW |
| `input-sdl` | | | | ✓ | ✓ | Key and button translation, SDL, text-input start/stop |
| `renderpearl` | | | | ✓ | ✓ | Blur uniform, texture setup, hand renderer |
| `level-partial-tick` | | | | ✓ | ✓ | Entity culling with partial ticks, breaking particles, clock instance |
| `debug-entry-register` | ✓ | ✓ | ✓ | ✓ | | Debug screen entry registration (26.4 uses a registry) |
| `map-render` | ✓ | ✓ | ✓ | ✓ | | Map back-face culling (26.4 renamed `render` to `submit`) |
| `versions/<mc>/src` | GuiGraphics backend, render shells, pipelines, shaders, obfuscated-era mixin variants | own render shells and pipelines, variants for pre-26.2 level hooks | own render shells and pipelines | own shells, pipelines, GUI renderer mixin, entrypoint | GuiPipeline backend, screen and container mixins, HUD timing | |

A directory used by only one version is not a directory; it is that version's `src`.

### B.3 Dependency graph

```text
                  build-logic (plugins only)
                        │
   ┌───────────┬────────┼────────┬───────────┐
versions/   versions/ versions/ versions/  versions/
 1.21.11     26.1.2     26.2      26.3      26.4.1
   │  compiles: mc/common + listed mc/<capability> + own src
   └───────────┴────────┼────────┴───────────┘
                        ▼
                      :core        (no Minecraft, no Fabric, no Loom)
```

Nothing depends on a version project, so versions cannot form cycles. `core` cannot depend on a version because it has no such dependency declared.

### B.4 Permitted and forbidden dependencies

| From | May use | Must not use | Enforced by |
|---|---|---|---|
| `core` main | JDK 21, Gson, Guava, SLF4J, JSpecify, Lombok, JOML, SnakeYAML, occlusionculling, `adventure-api` + MiniMessage, Orbit | `net.minecraft`, `net.fabricmc`, `com.mojang`, Mixin, MixinExtras, Iris, `adventure-platform`, `org.lwjgl` | Classpath **[P]** |
| `mc/common` | core, Minecraft and Fabric names that exist on all five, Java 21 | 26.x-only APIs, Java 22+ | 1.21.11 compile **[P]** |
| `mc/<capability>` | core, `mc/common`, interfaces it declares itself, sibling capability classes under the rule in the plan correction below | Classes from a sibling directory that no other listing target also compiles, or a version's `src` | Review, plus the compile of each listing version |
| `versions/<mc>/src` | everything it compiles | Another version's `src` | Gradle (not on the classpath) |
| main code | — | anything in a devtools source set | Source set classpath |

A capability directory that needs something version-specific declares an interface and receives the implementation in its constructor. It never names a class that each version is expected to supply.

> **Plan correction (P4-T04, binding until the layout is revisited):** `mc/common` and `mc/<capability>` may reference a class in another `mc/` directory only when every target that compiles the referring directory also compiles a directory providing that class under the same name. Each target's compile enforces this, so a reference that breaks on one target fails that target's build. Inheritance and override chains across directories stay forbidden (D3), and duplicate classes and lang keys still fail the build. `versions/<mc>/src` and devtools rules are unchanged.
>
> Current cross-directory edges, found by import analysis on 26.3 (devtools edges omitted, since devtools may use any directory):
> - `common` → `draw-extractor`: `Renderer2D`, `MinecraftTextService`, `TextCaches`
> - `common` → `gui-render-state`: `MeshRenderer`, `GlyphRunRenderState`
> - `common` → `hud-class`: `GuiScoreDisplayOrderAccessor`
> - `common` → `input-sdl`: `MinecraftInput`
> - `common` → `level-context`: `FascinatedWorldRenderTypes`
> - `common` → `screen-extract`: `AbstractContainerScreenAccess`, `InventoryMouseGestures`
> - `capability` → `common` (permitted by B.4): many, e.g. `draw-extractor`, `level-partial-tick`, `screen-extract`
> - Sibling capability edges: `draw-extractor` → `gui-render-state`, `debug-entry-register`; `gui-render-state` → `draw-extractor`; `screen-extract` → `gui-render-state`, `input-sdl`; `screen-gui` → `draw-extractor`, `input-sdl`; `frame-extract` → `draw-extractor`, `screen-gui`
>
> Every `common` → capability edge above is valid only while the provider directory is listed by every target that lists `common`. With 26.3 as the only target this holds; when a second target lands, each such class must either move to `mc/common` (if it is version-neutral) or get an interface in `common` with the implementation injected.

### B.5 Ownership

| Area | Owner |
|---|---|
| Feature behaviour, settings, translation keys, config shape | `core` (keys and lang files: `mc/common/src/main/resources`) |
| Contract signatures (`platform/{gui,input,client,environment,capability}/`) | `core`; changing one is a cross-version change |
| `fabric.mod.json`, `en_us.json`, textures, sprites | `mc/common` resources |
| Shaders | per version (formats differ, R03 §4) **[U]** which can be shared |
| Mixins | the directory or version that compiles them |
| Build logic | `build-logic/` only; version `build.gradle` files stay one line plus real exceptions |

A string needed by one version only still goes in the common lang file: an unused key is harmless, a split lang file is not.

### B.6 Packaging

- `core` main classes are unzipped into each version `jar` (D5) **[P]**. On 1.21.11 `remapJar` picks them up **[P]**.
- Third-party libraries (Adventure platform, SnakeYAML, webp-imageio, occlusionculling) stay jar-in-jar via Loom `include`, as today.
- Rejected: jar-in-jar for core (becomes a second mod), shadow (different wiring per Loom flavour), source inclusion (boundary no longer enforced by the build of the jar).
- The perf harness is not in release jars (D20); `verifyArtifact` asserts it.
- Artifact: `alumite-<target>-<shortsha>.jar`, mod version `<target>-<shortsha>` (D18, R07 §6).

### B.7 Spec section 7 questions

| Question | Answer |
|---|---|
| Which directories are Gradle projects? | `core`, each `versions/<mc>`; `build-logic` is an included build. `:versions` is an empty intermediate project |
| Which are source sets? | `mc/*/src/main` (added to a version's `main`, devtools to its `devtools`); `core/src/test` |
| Which compile independently? | `core` only. Each version compiles independently of other versions |
| Which depend on Minecraft / Fabric? | Versions (and so all of `mc/`). `core` depends on neither |
| Permitted dependency direction? | `versions → core`; inside a compile `versions/src → mc/<capability> → mc/common → core` |
| How are cycles prevented? | No edge into a version; `core` has none back. Inside `core`, cycles are a code problem fixed in P3 and checked by a package-dependency test **[U]** (tool to be chosen; a `jdeps` script is enough) |
| How is the platform selected and initialised? | At build time. Each jar contains exactly one entrypoint which constructs the implementations (E.2) |
| How do shared classes reach final jars? | Merged from the `bundled` configuration **[P]** |
| How are version resources combined? | All listed `resources` directories are added to `main`; lang files are merged by `MergeLang`; the `mixins` array is generated from the mixin JSONs present **[P for merge, U for generation]** |
| How are duplicates prevented? | `DuplicatesStrategy.FAIL` on resources and jar, duplicate translation key fails, `javac` rejects two classes with one name **[P]** |
| How does remapping work for 1.21.11? | `fabric-loom-remap` with official Mojang mappings; shared sources use Mojang names; `remapJar` emits intermediary **[P]** |
| How are conventions shared? | Convention plugins in `build-logic` **[P]** |
| How does IntelliJ handle it? | **[U]** A shared source root is usually attributed to one module. Develop with `mc=<version>` so only one version is included. Verify in P2 before moving code |
| How are conflicting classpaths and duplicate roots avoided? | Each version has its own classpath; with `-Pmc` only one version imports `mc/*` |
| How is the active version selected? | `-Pmc=26.3`, or `mc=26.3` in `~/.gradle/gradle.properties` **[P for -P]** |
| Build one version | `./gradlew -Pmc=26.3 build` or `./gradlew :versions:26.3:build` **[P]** |
| Build all | `./gradlew build` with `mc` unset **[P]** |
| Run directories | `versions/<mc>/run/` (ignored by git): own worlds, `options.txt`, config, mods, perf baselines **[P]** for server, **[U]** for client |
| Caching, incremental, parallel | Configuration and build cache on **[P]**. Editing `core` recompiles `core` and repackages every included version; editing `mc/common` recompiles every included version. Parallel showed no difference on the tiny prototype **[P]**; real effect **[U]**. Use `-Pmc` while iterating |

---

## C. Compatibility matrix

### C.1 Releases, build and dependencies

| | 1.21.11 | 26.1 | 26.1.1 | 26.1.2 | 26.2 | 26.3 | 26.4 | 26.4.1 |
|---|---|---|---|---|---|---|---|---|
| Released [V] | 2025-12-09 | 2026-03-24 | 2026-04-01 | 2026-04-09 | 2026-06-16 | 2026-09-15 | 2026-12-08 | 2026-12-17 |
| Version project / jar | 1.21.11 | 26.1.2 | 26.1.2 | 26.1.2 | 26.2 | 26.3 | 26.4.1 | 26.4.1 |
| Java [V] | 21 | 25 | 25 | 25 | 25 | 25 | 25 | 25 |
| Obfuscated [V] | yes | no | no | no | no | no | no | no |
| Loom plugin [P except 26.1, 26.1.1, 26.4] | `-remap` | plain | plain | plain | plain | plain | plain | plain |
| Protocol / data version [V] | 774 / 4671 | 775 / 4786 | 775 / 4788 | 775 / 4790 | 776 / 4903 | 777 / 5023 | 778 / 5136 | 779 / 5141 |
| Resource / data pack [V] | 75.0 / 94.1 | 84.0 / 101.1 | 84.0 / 101.1 | 84.0 / 101.1 | 88.0 / 107.1 | 97.1 / 121.0 | 104.0 / 129.0 | 104.0 / 129.0 |
| Fabric Loader [V] | 0.20.1 | 0.20.1 | 0.20.1 | 0.20.1 | 0.20.1 | 0.20.1 | 0.20.1 | 0.20.1 |
| Fabric API [V] | 0.141.7+1.21.11 | 0.155.5+26.1.2 | same jar | same jar | 0.161.2+26.2 | 0.170.0+26.3 | 0.170.1+26.4.1 | 0.170.1+26.4.1 |
| Adventure platform [V] | 6.8.0 | 6.9.0 | 6.9.0 | 6.9.0 | 7.1.1 (D8) | 7.2.0 | 7.3.0 | 7.3.0 |
| adventure-api at runtime [V] | 4.25.0 | 4.26.1 | 4.26.1 | 4.26.1 | 5.2.0 | 5.2.0 | 5.2.0 | 5.2.0 |
| Iris [V] | 1.10.8 | 1.10.9 | 1.10.9 | 1.11.4 | 1.11.4 | 1.12.3 | **[U]** | 1.12.5 |
| Sodium paired with Iris [V] | 0.8.x | 0.8.9 | 0.8.9 | 0.9.x | 0.9.x | ≥0.9.3 | ≥0.9.3 | ≥0.9.3 |
| Lombok / SnakeYAML / webp / occlusionculling [V] | 1.18.48 / 2.7 / 0.1.6 / 0.0.8 | same | same | same | same | same | same | same |

Build tooling for all: Gradle 9.8.0, Loom 1.19.7, JDK 25 runs Gradle **[V]**; `--release 21` for `core` and 1.21.11.

The 26.1.2 jar compiles the Iris API from 1.10.9 (the oldest in its range) and must be smoke-tested with both 1.10.9 and 1.11.4.

### C.2 Subsystems

| Subsystem | 1.21.11 | 26.1 / .1 / .2 | 26.2 | 26.3 | 26.4 / .1 |
|---|---|---|---|---|---|
| Screen open [V] | `Minecraft.setScreen` | `Minecraft.setScreen` | `gui.setScreen` | `gui.setScreen` | `gui.setScreen` |
| Input codes [V] | GLFW | GLFW | GLFW | SDL | SDL |
| Draw context [V] | `GuiGraphics` | `GuiGraphicsExtractor` | same | same | `blit*(GuiPipeline…)` |
| Screen draw signature [V] | `render(GuiGraphics…)` | `extractRenderState` with mouse and delta | same | same | without mouse and delta |
| GPU API [V] | blaze3d | blaze3d | blaze3d, expanded | renderpearl split | renderpearl |
| Pipeline builder [V] | `withBlend`… | colour target state, sampler, vertex format | bind group layouts, vertex bindings | renderpearl | `GuiPipeline.of`; `RenderPipelines` moved |
| `GuiRenderer` internals [V] | old | old | `StagedVertexBuffer` | same | `GuiPipeline`, `tryEnableScissor` |
| HUD class [V] | `Gui` | `Gui` | `Hud` | `Hud` | `Hud` |
| Fabric HUD element [V] | `render(GuiGraphics, DeltaTracker)` | `extractRenderState(g, delta)` | same | same | `extractRenderState(g)` + `update(DeltaTracker)` |
| World render hook [V] | `WorldRenderEvents` | `LevelRenderContext` | same | same | `LevelSubmitContext` |
| Entity extraction host [V] | `LevelRenderer` | `LevelRenderer` | `LevelExtractor` | `LevelExtractor` | `LevelExtractor` |
| Culling signatures with partial ticks [V] | no | no | no | yes | yes |
| Block model cache capability [V] | unavailable | available (no `blockLightCoords`) | available | available | available |
| Iris integration **[U]** | needs API jar | needs API jar | needs API jar | works today | needs API jar |
| Fabric API names [V] | `KeyBindingHelper`, `ClientCommandManager` | `KeyMappingHelper`, `ClientCommands` | same | same | same |
| Failing current mixin entries, of 69 [V] | 39 | 21 | 8 | 0 | 8 |

### C.3 Jar sharing

- 26.1 vs 26.1.2: 9 classes changed, only `Checkbox` gained members, no mixin targets changed **[V]**. 26.1.1: 3 classes, no signatures.
- 26.4 vs 26.4.1: 56 classes changed plus 1 new, 16 with signature changes; `Camera` and `Minecraft` are touched mixin targets **[V]**. The per-mixin check gives identical results **[V]**.
- A lower patch is added to `targets.json` only after its jar boots on it (D2). Because the project compiles against the **highest** patch, `verifyMixins` must also run against each listed lower patch **[U]**.
- No jar spans two minor versions.

Everything "structurally applies" at most; no client on any version other than 26.3 has been launched **[U]**.

---

## E. Platform contracts

### E.1 How the three kinds of code talk

```text
mixin (mc)  ──calls──▶  core policy methods        arguments: primitives and core types
core        ──calls──▶  platform interfaces        implemented in mc/ or versions/
entrypoint  ──builds──▶ Platform record ──▶ AlumiteRuntime(platform)
```

- No interface is needed for mc → core. Minecraft code may call core directly.
- A contract exists only where core must ask the game for something. Do not add one for a concept core does not use.
- Never pass `Object` to hide a game type. Never add a runtime Minecraft version check in core.

Core owns the contracts (D10). Package paths below are relative to `cc.fascinated.fascinatedutils`.

| Package | Core types |
|---|---|
| `platform.gui` | `AssetId`, `TextureRef`, `SpriteRef`, `TextureSink`, `DecodedImage`, `ItemIcon`, `TextLine`, `TextService`, `GuiCanvas`, `GuiAssets`, `WindowMetrics` |
| `platform.input` | `InputBinding`, `Key`, `Keybinds`, `BindingHandle`, `Modifiers`, `PointerButton`, `Clipboard` |
| `platform.client` | `ClientView`, `PlayerView`, `PlayerActions`, `SessionService`, `CameraControl`, `ChatDecorator`, `SoundControl`, `WorldIdentity`, `MainThread` |
| `platform.environment` | `BuildInfo`, `ModInstall`, `Desktop`, `Translator`, `ResourceProbe` |
| `platform.capability` | `Capability`, `PlatformCapabilities`, `ShaderPackStatus` |

Declare deferred screen contracts in `platform.gui` and deferred game-state views in `platform.client` under `versions/26.3`. Retain those packages when the contracts and their tests move to core in P4. The signatures below are proposals **[U]**.

### E.2 Wiring

```java
/**
 * Everything core needs from the running game, built once by the version entrypoint.
 */
public record Platform(
		BuildInfo build,
		ModInstall install,
		PlatformCapabilities capabilities,
		Translator translator,
		WindowMetrics window,
		Screens screens,
		Keybinds keybinds,
		Clipboard clipboard,
		TextService text,
		GuiAssets assets,
		TextureSink textures,
		ClientView client,
		PlayerView player,
		PlayerActions actions,
		SessionService session,
		SoundControl sounds,
		MainThread mainThread,
		WorldIdentity world,
		CameraControl camera,
		ShaderPackStatus shaders,
		ChatDecorator chatDecorator,
		ResourceProbe resources,
		Desktop desktop) {
}
```

The record is a composition root. `AlumiteRuntime` unpacks it; each class receives only the interfaces it uses. Feature views with one consumer (`SidebarView`, `BossBarView`, …) are passed to `ModuleRegistry.initialize` in a second small record, `GameViews`, so `Platform` does not grow per feature.

```java
// versions/26.3/src/…/minecraft/AlumiteClient.java: same class name in every version, constructed only by Fabric Loader
public class AlumiteClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Minecraft minecraftClient = Minecraft.getInstance();
		new McBootstrap(minecraftClient, new VersionParts(
				new GuiScreens(minecraftClient),              // mc/screen-gui
				new SdlKeyCodes(),                            // mc/input-sdl
				new ExtractorCanvasSource(new ShapeStates263()), // mc/draw-extractor + own shells
				new LevelHooks263(),
				Capabilities.all())).start();
	}
}
```

`McBootstrap` (in `mc/common`) holds the wiring that is identical everywhere, so an entrypoint stays around 30 lines. `VersionParts` is a record of `mc/common` or core interfaces.

**Static access from mixins.** Mixins cannot receive constructor arguments. They are the only code allowed to read a static entry point: `ModuleRegistry.INSTANCE` (as today; empty, so everything reads "off", before initialisation), `AlumiteRuntime.instance()` for the turbo systems that are `Client.TURBO_*` statics now, and `FascinatedEventBus.INSTANCE`. Core classes get these injected. P3 adds a test that fails if `core` calls `AlumiteRuntime.instance()`.

### E.3 Contract catalogue

| Contract | Responsibility | Implemented in | Shareable | Lifecycle and cost | Migrating users |
|---|---|---|---|---|---|
| `BuildInfo`, `ModInstall` | Mod version, running Minecraft version, paths, jar location | `mc/common` | all | Immutable | `Constants`, `Updater`, `PerfReport`, `HudEditorScreen` |
| `PlatformCapabilities` | Which optimisations exist here | per version | — | Immutable | settings UI, turbo systems, perf |
| `Translator` | Translate keys, report language | `mc/common` | all | `generation()` bumps on resource reload | `Setting`, `Module`, `HudPanel`, screens |
| `WindowMetrics` | Sizes, scale, pointer | `mc/common` | likely all **[U]** | Stateless reads, no allocation | `UiScale`, overlays |
| `Clipboard` | Read and write text | `mc/common` | likely all **[U]** | Stateless | `TextInputHandler` |
| `WorldIdentity` | World or server key for waypoint storage | `mc/common` | all | Stateless | `WaypointRepository` |
| `CameraControl` | Perspective and freelook keybind | `mc/common` | all | Stateless | `FreelookModule` |
| `ShaderPackStatus` | `boolean isActive()`, from Iris | `mc/common` | all | Stateless | `VibrancyModule` |
| `ChatDecorator` | Restyles chat components | `mc/common` | all | Stateless | `ChatModule` |
| `ResourceProbe` | `boolean exists(AssetId)` | `mc/common` | all | Stateless | `ModuleIcons` |
| `Desktop` | Opens a folder | `mc/common` | all | Stateless | screenshot screens |
| `Screens` | Open, close, text input | `mc/screen-minecraft`, `mc/screen-gui` | by group | Owns the `HostScreen`; disposes `UiHost` on removal | all screens, `Settings`, `ActionsOverlay` |
| `Keybinds` | Register and read binds | `mc/common` + `input-*` translation | by group | Handles live for the game; all binds on all targets (D15) | `Settings`, `ZoomModule`, `FreelookModule`, `WaypointsModule`, `KeybindNode` |
| `GuiCanvas` | Native 2D submission | `mc/draw-extractor`, 1.21.11, 26.4.1 | by group | One per frame source, rebound per frame | `AlumiteGuiRenderer`, `ToastManager`, `HudManager` |
| `TextService` | Measure and cache lines | `mc/draw-extractor`; own copy in 1.21.11 and 26.4.1 **[U]** | by group | Render thread; `clearCaches` on reload | `Renderer2D`, `TextCaches`, nodes |
| `GuiAssets` | Resolve asset ids to handles | backend | by group | Handles cached until reload | `ModUiTextures` users, `TextureNode`, `SpriteNode` |
| `TextureSink` | Upload and release downloaded images | `mc/common` | probably all **[U]** | Core cache owns eviction; upload on main thread | `TextureManager`, screenshot screens |
| `ClientView`, `PlayerView` | World, server, player scalars | `mc/common` | mostly all | Stateless | HUD widgets, `ModuleRestriction` |
| `SidebarView`, `BossBarView`, `StatusEffectView`, `EquipmentView`, `TargetProbe` | One feature's game data | `mc/common`, with variants | mostly | Read only when the HUD signature changes | matching HUD panels |
| `PlayerActions` | Send chat and commands | `mc/common` | all | Stateless | `HypixelModule`, AutoGG |
| `ChatLog` | Refresh or trim chat | `mc/common` or group | mostly | Holds the only cast to the duck | `ChatModule` |
| `SessionService` | Account id and access token | `mc/common` | all | Token never logged or cached beyond the handshake | `AlumiteAuthManager` |
| `SoundControl`, `MainThread` | Stop sounds; hop to client thread | `mc/common` | all | Stateless | `MusicModule`, async callbacks |

Turbo culling needs no new world wrapper: the occlusion library's `DataProvider` stays the world seam and `FrustumView` is implemented by a mixin on `Frustum` (R01 §6.7).

### E.4 Signatures

Draw and text (D11, R03 §5):

```java
public record AssetId(String namespace, String path) {}
public interface TextureRef {}
public interface SpriteRef {}

public interface TextLine {
	int width();
	String plain();
}

/** ItemStack implements this through a duck mixin, so no wrapper exists per stack. */
public interface ItemIcon {
	boolean isEmptyIcon();
}

public interface GuiCanvas {
	void beginStratum();
	void pushTransform(float translateX, float translateY, float scaleX, float scaleY);
	void pushIdentityScale(float scaleX, float scaleY);
	void popTransform();
	void pushScissor(int left, int top, int right, int bottom);
	void popScissor();
	void fillRect(float x, float y, float width, float height, int colorTop, int colorBottom);
	void border(float x, float y, float width, float height, float thickness, int color);
	void dottedOutline(float width, float height, float dotSize, float step, int color);
	void roundedRect(float x, float y, float width, float height, float radius, int colorTop, int colorBottom, int cornerMask, float ringStroke);
	void texture(TextureRef texture, float x, float y, float width, float height, int tint);
	void roundedTexture(TextureRef texture, float x, float y, float width, float height, float radius, int tint, float u0, float v0, float u1, float v1);
	void sprite(SpriteRef sprite, float x, float y, float width, float height, int tint);
	void spriteRegion(SpriteRef sprite, int textureWidth, int textureHeight, int sourceX, int sourceY, float x, float y, float width, float height);
	void text(TextLine line, float x, float lineTop, int color, boolean shadow);
	void text(String text, float x, float lineTop, int color, boolean shadow, boolean bold, boolean guiFont);
	void item(ItemIcon icon, int x, int y, float alpha);
}

public interface TextService {
	TextLine miniMessage(String source);
	TextLine component(net.kyori.adventure.text.Component component);
	int width(String text, boolean bold, boolean guiFont);
	int lineHeight();
	void clearCaches();
}

public interface GuiAssets {
	TextureRef texture(AssetId id);
	SpriteRef sprite(AssetId id);
}
```

The logical clip, alpha and transform **stacks stay in `AlumiteGuiRenderer`**; the canvas push/pop methods only drive the native pose and scissor. Only the backend casts a handle to its own type.

Screens (D12):

```java
public abstract class UiScreen {
	public abstract String titleKey();
	protected abstract UiNode composeContent();
	public void render(AlumiteGuiRenderer renderer, float deltaSeconds) { /* host layout and render */ }
	public boolean dispatch(UiEvent event) { /* host.dispatch */ }
	public boolean usesHudCanvas() { return false; }
	public boolean pausesGame() { return false; }
	public void onEscape(Screens screens) { screens.close(this); }
	public void onClose() {}
}

public interface Screens {
	void open(UiScreen screen);
	/** Returns to whatever was open before this screen, including a vanilla screen. */
	void close(UiScreen screen);
	boolean isOpen(Class<? extends UiScreen> type);
	void setTextInputActive(Object owner, boolean active);
}
```

`HostScreen extends Screen` (`mc/common`) holds the `UiScreen` and the previous native screen, and translates `MouseButtonEvent`, `KeyEvent` and `CharacterEvent` into `UiEvent`s through the injected key translator. Painting stays in the `GameRenderer` mixin pass, as today. Core never holds a `Screen`. If a `Screen` override turns out to differ per version, `HostScreen` becomes abstract there **[U]**.

Input (D12, R03 §6):

```java
public enum Key { UNKNOWN, ESCAPE, ENTER, NUMPAD_ENTER, SPACE, TAB, BACKSPACE, DELETE, LEFT, RIGHT, UP, DOWN, HOME, END, PAGE_UP, PAGE_DOWN, A, C, F, V, X, Y, Z }
public enum PointerButton { LEFT, RIGHT, MIDDLE, OTHER }
/** Minecraft's stable input name, for example "key.keyboard.right.shift". Never a numeric code. */
public record InputBinding(String name) {}

public interface Keybinds {
	BindingHandle register(String translationKey, String defaultName);
	BindingHandle register(String translationKey, String defaultName, Runnable callback);
}

public interface BindingHandle {
	boolean isDown();
	String label();
	boolean isDefault();
	void bind(InputBinding binding);
	void reset();
}

record KeyPress(Key key, Key shortcut, int modifiers, InputBinding binding) implements UiEvent {}
record PointerPress(float pointerX, float pointerY, PointerButton button, InputBinding binding) implements UiEvent {}
record PointerRelease(float pointerX, float pointerY, PointerButton button, InputBinding binding) implements UiEvent {}
```

`key` is the physical key, `shortcut` is layout-aware. `modifiers` is an int of core-defined bits.

Small contracts (D13):

```java
public interface Translator {
	String translate(String key, Object... arguments);
	boolean has(String key);
	String language();
	int generation();
}

public interface WindowMetrics {
	int framebufferWidth();
	int framebufferHeight();
	int guiScale();
	int guiScaledWidth();
	int guiScaledHeight();
	double pointerX();
	double pointerY();
	boolean pointerGrabbed();
}

public interface Clipboard {
	String read();
	void write(String text);
}
```

Game state:

```java
public interface ClientView {
	boolean inWorld();
	boolean isSingleplayer();
	boolean isPaused();
	String serverAddress();
	int pingMillis();
}

public interface PlayerView {
	boolean present();
	double x();
	double y();
	double z();
	float yaw();
	boolean isSprinting();
	boolean isFlying();
	AssetId dimension();
	long worldDay();
}

public interface SidebarView {
	/** Mixes everything that affects the sidebar into the signature without allocating. */
	void hashInto(HudInputSignature signature);
	/** Called only when the signature changed. */
	Sidebar read(boolean hideScores);
}

public record Sidebar(TextLine title, List<SidebarRow> rows) {}
public record SidebarRow(TextLine name, @Nullable TextLine score) {}
```

Capabilities (D15, R08 §4):

```java
public enum Capability {
	ENTITY_CULLING, ENTITY_TICK_SKIP, BLOCK_MODEL_CACHE, ASYNC_PARTICLE_TICK, PARTICLE_CULLING, WEATHER_CACHE, BACK_FACE_CULLING, IRIS_INTEGRATION
}

public interface PlatformCapabilities {
	/** Translation key explaining why a capability is missing, or empty when supported. */
	Optional<String> unavailableReason(Capability capability);

	default boolean supports(Capability capability) {
		return unavailableReason(capability).isEmpty();
	}
}
```

Effective state is `setting && supports(capability)`. The setting value is stored either way. The hook's mixin is simply absent; never `require = 0`.

### E.5 Before and after

**Screen changes** (`gui/screens/RootScreen.java`, `systems/settings/Settings.java`).

```java
// before
protected void onEscapePressed() {
	Minecraft.getInstance().gui.setScreen(parentScreen);
}
() -> Minecraft.getInstance().gui.setScreen(new ScreenshotScreen())

// after (core)
public void onEscape(Screens screens) {
	screens.close(this);
}
() -> screens.open(new ScreenshotScreen(screenshots))

// mc/screen-gui
public void open(UiScreen screen) {
	minecraftClient.gui.setScreen(new HostScreen(screen, minecraftClient.gui.screen(), keyTranslator));
}
// mc/screen-minecraft
public void open(UiScreen screen) {
	minecraftClient.setScreen(new HostScreen(screen, minecraftClient.screen, keyTranslator));
}
```

The `Screen` type is gone from core, not just the call: the parent is remembered by the host.

**Input** (`RootScreen.keyPressed`).

```java
// before
if (event.key() == InputConstants.KEY_ESCAPE) { onEscapePressed(); return true; }

// after (core, inside UiScreen.dispatch)
if (event instanceof UiEvent.KeyPress press && press.key() == Key.ESCAPE) { onEscape(screens); return true; }
```

**Mixin reading a feature** (`mixin/bossbar/BossHealthOverlayMixin.java`). D17 replaces it with a Fabric event on 26.3:

```java
// before: mixin on BossHealthOverlay.extractRenderState
if (ModuleRegistry.INSTANCE.isEnabled(BossbarModule.class)) { ci.cancel(); }

// after (mc/draw-extractor)
HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, vanilla -> (graphics, deltaTracker) -> {
	if (!modules.isEnabled(BossbarModule.class)) {
		vanilla.extractRenderState(graphics, deltaTracker);
	}
});
```

1.21.11 and 26.4.1 have different element signatures and register their own in `versions/<mc>/src`.

**Mixin passing data** (`mixin/camera/CameraMixin.java`).

```java
// before: the event carries the game Camera
ClientFovEvent event = new ClientFovEvent(camera, partialTicks, true, vanillaFov);
// after: primitives only
ClientFovEvent event = new ClientFovEvent(partialTicks, true, vanillaFov);
```

The same class also calls `Mth.clamp`, which 26.4.1 no longer has, so it becomes `Math.clamp`.

**HUD data** (`ScoreboardHudPanel`).

```java
// before
ClientLevel level = Minecraft.getInstance().level;
Objective objective = level == null ? null : level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
entries.sort(GuiScoreDisplayOrderAccessor.scoreDisplayOrder());

// after (core)
@Override
protected void hashInputs(HudInputSignature signature) {
	sidebar.hashInto(signature);
}
```

The iteration and the accessor move into `MinecraftSidebarView`.

**World rendering** (`BlockOutlineModule`). The settings stay in core; `onBeforeBlockOutline(LevelRenderContext, …)` moves to a `BlockOutlineSubmitter` in mc that reads `module.getShowBlockColor()` and `module.getBlockColor().getResolvedArgb()`. Feature code never sees `LevelRenderContext` or `LevelSubmitContext`.

**Module identity** (`Module`, D16). `new ZoomModule(…)` passes `"zoom"` (today's derived id) to the base constructor. Modules are never subclassed per version, so `getModule(ZoomModule.class)` keeps working.

### E.6 Duck interfaces and mixin rules

- A mixin reads vanilla state, calls core with primitives or core types, and applies the result. Feature decisions live in core.
- **Core-safe ducks** (no game types, e.g. `Cullable`, `ItemIcon`) live in core; core may use them directly on the object with no wrapper.
- **Platform ducks** (`ChatComponentAccess`, `ParticleEngineAccess`, `MultiPlayerGameModeAccess`, render-state ducks) live in `mc/`; core sees a narrow port (`ChatLog`) and the implementation holds the only cast.
- Accessor mixins are used only by mc code. Core code that calls one today (`ScoreboardHudPanel`, `BossbarHudPanel`, `AbstractCullTask`, `ContainerPreviewModule`) moves that access behind a view.
- Loom interface injection could remove some casts; **[U]** on both Loom flavours, so the design does not depend on it.

---

## G. Gradle and build configuration

Adapted from the prototype files in R05. What is **[P]**: the two Loom plugins in one build, core merge, shared source directories, lang merge, duplicate failures, templated mixin configs, per-version properties, `-Pmc`, server boot on all five. What is new here and **[U]** is marked in each file.

### `settings.gradle`

```groovy
pluginManagement {
	includeBuild 'build-logic'
	repositories {
		maven { url = 'https://maven.fabricmc.net/' }
		mavenCentral()
		gradlePluginPortal()
	}
}
dependencyResolutionManagement {
	repositoriesMode = RepositoriesMode.PREFER_PROJECT
	repositories { mavenCentral() }
}
rootProject.name = 'alumite'
include 'core'

// [U] driven by targets.json (the prototype listed directories)
def targets = new groovy.json.JsonSlurper().parseText(
		providers.fileContents(layout.rootDirectory.file('versions/targets.json')).asText.get())
def only = providers.gradleProperty('mc').orNull
targets.findAll { only == null || it.project == only }.each { include "versions:${it.project}" }
```

### `versions/targets.json`

```json
[
	{ "project": "1.21.11", "minecraft": ["1.21.11"], "java": 21 },
	{ "project": "26.1.2", "minecraft": ["26.1.2"], "java": 25 },
	{ "project": "26.2", "minecraft": ["26.2"], "java": 25 },
	{ "project": "26.3", "minecraft": ["26.3"], "java": 25 },
	{ "project": "26.4.1", "minecraft": ["26.4.1"], "java": 25 }
]
```

`26.1`, `26.1.1` and `26.4` are appended after they boot, giving D2's ranges. The list is written into `depends.minecraft` as exact alternatives, so an untested patch is refused.

### `gradle.properties`

```properties
org.gradle.jvmargs=-Xmx3G
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
build_id=dev
loader_version=0.20.1
lombok_version=1.18.48
adventure_api_version=4.25.0
snakeyaml_version=2.7
webp_version=0.1.6
occlusion_version=0.0.8-SNAPSHOT
# [U] take these from the 1.21.11 version manifest so core never compiles against something newer
gson_version=
guava_version=
slf4j_version=
joml_version=
jspecify_version=
junit_version=
```

The configuration cache is currently `false` in the repository; turning it on is proven only in the prototype.

### `build-logic/settings.gradle` and `build.gradle`

```groovy
rootProject.name = 'build-logic'
```

```groovy
plugins { id 'groovy-gradle-plugin' }
repositories {
	maven { url = 'https://maven.fabricmc.net/' }
	mavenCentral()
	gradlePluginPortal()
}
dependencies {
	// one artifact provides net.fabricmc.fabric-loom and net.fabricmc.fabric-loom-remap [P]
	implementation 'net.fabricmc:fabric-loom:1.19.7'
}
```

### `alumite.core.gradle`

```groovy
plugins { id 'java-library' }

repositories {
	mavenCentral()
	// until the artifact is rehosted
	maven { url = 'https://repo.codemc.io/repository/maven-snapshots/' }
}

sourceSets {
	devtools { // [U]
		compileClasspath += main.output + main.compileClasspath
	}
}

dependencies {
	// Minecraft or the version jar provides all of these at runtime
	compileOnly "com.google.code.gson:gson:${property('gson_version')}"
	compileOnly "com.google.guava:guava:${property('guava_version')}"
	compileOnly "org.slf4j:slf4j-api:${property('slf4j_version')}"
	compileOnly "org.joml:joml:${property('joml_version')}"
	compileOnly "org.jspecify:jspecify:${property('jspecify_version')}"
	compileOnly "org.yaml:snakeyaml:${property('snakeyaml_version')}"
	compileOnly "com.logisticscraft:occlusionculling:${property('occlusion_version')}"
	compileOnly "net.kyori:adventure-api:${property('adventure_api_version')}"
	compileOnly "net.kyori:adventure-text-minimessage:${property('adventure_api_version')}"
	compileOnly "org.projectlombok:lombok:${property('lombok_version')}"
	annotationProcessor "org.projectlombok:lombok:${property('lombok_version')}"

	testImplementation platform("org.junit:junit-bom:${property('junit_version')}")
	testImplementation 'org.junit.jupiter:junit-jupiter'
	testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}
configurations.testImplementation.extendsFrom configurations.compileOnly

tasks.withType(JavaCompile).configureEach {
	options.encoding = 'UTF-8'
	options.release = 21 // [P]
}
tasks.withType(Test).configureEach { useJUnitPlatform() }

// D14: the same tests on the newer adventure lines [U]
['4.26.1', '5.2.0'].each { adventureVersion ->
	def classpathForVersion = configurations.create("adventure${adventureVersion}TestRuntime") {
		extendsFrom configurations.testRuntimeClasspath
		canBeConsumed = false
		resolutionStrategy.eachDependency {
			if (requested.group == 'net.kyori' && requested.name.startsWith('adventure-')) {
				useVersion adventureVersion
			}
		}
	}
	def adventureTest = tasks.register("testAdventure${adventureVersion}", Test) {
		testClassesDirs = sourceSets.test.output.classesDirs
		classpath = sourceSets.test.output + sourceSets.main.output + classpathForVersion
	}
	tasks.named('check') { dependsOn adventureTest }
}

```

`core/build.gradle` is `plugins { id 'alumite.core' }`. The vendored Orbit sources move to `core/src/main/java/meteordevelopment`.

### `alumite.mc-common.gradle`

```groovy
import groovy.json.JsonOutput
import groovy.json.JsonSlurper

// Applied after a Loom plugin by alumite.mc / alumite.mc-remap.
plugins { id 'java' }

def minecraftVersion = project.name
def root = isolated.rootProject.projectDirectory
def target = new JsonSlurper()
		.parseText(providers.fileContents(root.file('versions/targets.json')).asText.get())
		.find { it.project == minecraftVersion }
def javaRelease = target.java as int
def loaderVersion = property('loader_version').toString()
def sourceDirectories = ['common'] + (findProperty('mc_dirs') ?: '').toString().split(',').findAll { it }

version = "${minecraftVersion}-${property('build_id')}"
base.archivesName = 'alumite'

repositories {
	exclusiveContent {
		forRepository { maven { url = 'https://maven.fascinated.cc/releases' } }
		filter { includeGroup 'cc.fascinated.thirdparty' }
	}
	mavenCentral()
	maven { url = 'https://repo.codemc.io/repository/maven-snapshots/' }
}

configurations {
	bundled { transitive = false }          // merged into the jar
	implementation.extendsFrom bundled
}

sourceSets {
	devtools { // [U]
		compileClasspath += main.output + main.compileClasspath
		runtimeClasspath += main.output + main.runtimeClasspath
		java.srcDir root.dir('mc/devtools/src/main/java')
		resources.srcDir root.dir('mc/devtools/src/main/resources')
	}
}

sourceDirectories.each { directory ->
	def sourceRoot = root.dir("mc/${directory}/src/main")
	if (!sourceRoot.asFile.directory) {
		throw new GradleException("Unknown source directory mc/${directory}")
	}
	sourceSets.main.java.srcDir sourceRoot.dir('java')
	sourceSets.main.resources.srcDir sourceRoot.dir('resources')
}
sourceSets.main.resources.exclude '**/lang/**' // merged by mergeLang

dependencies {
	bundled project(':core')
	compileOnly "org.projectlombok:lombok:${property('lombok_version')}"
	annotationProcessor "org.projectlombok:lombok:${property('lombok_version')}"
	devtoolsCompileOnly "org.projectlombok:lombok:${property('lombok_version')}"
	devtoolsAnnotationProcessor "org.projectlombok:lombok:${property('lombok_version')}"
}

def languageRoots = sourceDirectories.collect { root.dir("mc/${it}/src/main/resources") } +
		[layout.projectDirectory.dir('src/main/resources')]
def mergeLang = tasks.register('mergeLang', MergeLang) { // [P]
	languageRoots.each { directory ->
		sources.from(directory.asFileTree.matching { include 'assets/*/lang/*.json' })
		roots.from(directory)
	}
	output = layout.buildDirectory.dir('generated/lang')
}
sourceSets.main.output.dir(layout.buildDirectory.dir('generated/lang'), builtBy: mergeLang)

// every alumite.*.mixins.json that this version compiles [U]
def mixinConfigs = languageRoots.collectMany { directory ->
	(directory.asFile.listFiles() ?: [] as File[]).findAll { it.name ==~ /alumite\..+\.mixins\.json/ }*.name
}.sort()

tasks.named('processResources') {
	def expansion = [
			version          : project.version.toString(),
			minecraft_depends: JsonOutput.toJson(target.minecraft),
			mixin_configs    : JsonOutput.toJson(mixinConfigs),
			loader_version   : loaderVersion,
			fabric_version   : property('fabric_version').toString(),
			java             : javaRelease]
	inputs.properties(expansion)
	duplicatesStrategy = DuplicatesStrategy.FAIL
	filesMatching(['fabric.mod.json', '*.mixins.json']) { expand expansion }
}

tasks.withType(JavaCompile).configureEach {
	options.encoding = 'UTF-8'
	options.release = javaRelease
}

tasks.withType(AbstractArchiveTask).configureEach {
	preserveFileTimestamps = false
	reproducibleFileOrder = true
}

tasks.named('jar') { // [P]
	duplicatesStrategy = DuplicatesStrategy.FAIL
	def bundledFiles = configurations.bundled
	inputs.files(bundledFiles)
	def archives = services.get(ArchiveOperations)
	from({ bundledFiles.collect { archives.zipTree(it) } }) { exclude 'META-INF/MANIFEST.MF' }
	from(root.file('LICENSE.txt'))
}

loom { // [U]: client runs and the extra mod were not exercised
	mods {
		alumite { sourceSet sourceSets.main }
		'alumite-devtools' { sourceSet sourceSets.devtools }
	}
	runs {
		client {
			runDir = 'run'
			source sourceSets.devtools
		}
	}
}
// forward alumite.perf.* system properties to runClient, as the current build.gradle does

def verifyMixins = tasks.register('verifyMixins', VerifyMixins) { // [U]
	mixinClasses.from(sourceSets.main.java.classesDirectory)
	gameClasspath.from(sourceSets.main.compileClasspath)
}
def verifyArtifact = tasks.register('verifyArtifact', VerifyArtifact) { // [U]
	artifact = tasks.named(plugins.hasPlugin('net.fabricmc.fabric-loom-remap') ? 'remapJar' : 'jar')
			.flatMap { it.archiveFile }
	expectedVersion = project.version.toString()
	expectedMinecraft = target.minecraft
	maxClassMajor = javaRelease + 44
}
tasks.named('check') { dependsOn verifyMixins, verifyArtifact }
```

`mc/devtools/src/main/resources/fabric.mod.json` declares `alumite-devtools`, depending on `alumite`, with its own entrypoint and mixin config.

`VerifyMixins` is the ASM checker from R02 §9 rewritten as a task. `VerifyArtifact` implements R07 §6.4 plus "no devtools classes".

### `alumite.mc.gradle` (26.x)

```groovy
plugins {
	id 'net.fabricmc.fabric-loom'
	id 'alumite.mc-common'
}
dependencies {
	minecraft "com.mojang:minecraft:${project.name}"
	implementation "net.fabricmc:fabric-loader:${property('loader_version')}"
	implementation "net.fabricmc.fabric-api:fabric-api:${property('fabric_version')}"
	implementation(include("net.kyori:adventure-platform-fabric:${property('adventure_version')}"))
	implementation(include("org.yaml:snakeyaml:${property('snakeyaml_version')}"))
	implementation(include("org.sejda.imageio:webp-imageio:${property('webp_version')}"))
	implementation(include("com.logisticscraft:occlusionculling:${property('occlusion_version')}"))
	// D9: publishing and resolution are untested [U]. A target without an Iris build omits iris_version
	if (project.hasProperty('iris_version')) {
		compileOnly "cc.fascinated.thirdparty:iris-api:${property('iris_version')}"
	}
}
```

### `alumite.mc-remap.gradle` (1.21.11)

```groovy
plugins {
	id 'net.fabricmc.fabric-loom-remap'
	id 'alumite.mc-common'
}
dependencies {
	minecraft "com.mojang:minecraft:${project.name}"
	mappings loom.officialMojangMappings()
	modImplementation "net.fabricmc:fabric-loader:${property('loader_version')}"
	modImplementation "net.fabricmc.fabric-api:fabric-api:${property('fabric_version')}"
	modImplementation(include("net.kyori:adventure-platform-fabric:${property('adventure_version')}"))
	implementation(include("org.yaml:snakeyaml:${property('snakeyaml_version')}"))
	implementation(include("org.sejda.imageio:webp-imageio:${property('webp_version')}"))
	implementation(include("com.logisticscraft:occlusionculling:${property('occlusion_version')}"))
	if (project.hasProperty('iris_version')) {
		modCompileOnly "cc.fascinated.thirdparty:iris-api:${property('iris_version')}" // [U]
	}
}
```

### Version projects

```groovy
// versions/26.3/build.gradle
plugins { id 'alumite.mc' }
// versions/1.21.11/build.gradle
plugins { id 'alumite.mc-remap' }
```

```properties
# versions/26.3/gradle.properties
fabric_version=0.170.0+26.3
adventure_version=7.2.0
iris_version=1.12.3+mc26.3
mc_dirs=gui-render-state,render-submit,chat-source,world-clock,draw-extractor,level-context,screen-extract,frame-extract,level-extractor,hud-class,screen-gui,input-sdl,renderpearl,level-partial-tick,debug-entry-register,map-render
```

| Project | `fabric_version` | `adventure_version` | `iris_version` | `mc_dirs` |
|---|---|---|---|---|
| 1.21.11 | 0.141.7+1.21.11 | 6.8.0 | 1.10.8+mc1.21.11 | `screen-minecraft,input-glfw,debug-entry-register,map-render` |
| 26.1.2 | 0.155.5+26.1.2 | 6.9.0 | 1.10.9+mc26.1.1 | `gui-render-state,render-submit,chat-source,world-clock,draw-extractor,level-context,screen-extract,screen-minecraft,input-glfw,debug-entry-register,map-render` |
| 26.2 | 0.161.2+26.2 | 7.1.1 | 1.11.4+mc26.2 | `gui-render-state,render-submit,chat-source,world-clock,draw-extractor,level-context,screen-extract,frame-extract,level-extractor,hud-class,screen-gui,input-glfw,debug-entry-register,map-render` |
| 26.3 | 0.170.0+26.3 | 7.2.0 | 1.12.3+mc26.3 | `gui-render-state,render-submit,chat-source,world-clock,draw-extractor,level-context,screen-extract,frame-extract,level-extractor,hud-class,screen-gui,input-sdl,renderpearl,level-partial-tick,debug-entry-register,map-render` |
| 26.4.1 | 0.170.1+26.4.1 | 7.3.0 | 1.12.5+mc26.4.1 | `gui-render-state,render-submit,chat-source,world-clock,frame-extract,level-extractor,hud-class,input-sdl,renderpearl,level-partial-tick` |

> **26.4.1 folds `screen-gui` into `draw-extractor`.** Neither `screen-gui` nor `draw-extractor` is in the 26.4.1 `mc_dirs`. The GUI, screen and debug code that those two capabilities provide on 26.3 lives in the `versions/26.4.1/src` forks instead. The 26.4.1 screen and map mixins are per-version forks in `versions/26.4.1/src/main/resources` (`alumite.screen-extract.mixins.json`, `alumite.map-render.mixins.json`), and the F3 "Alumite" entry is registered from `versions/26.4.1/src` through `BuiltInClientRegistries.DEBUG_SCREEN_ENTRY`.

### `mc/common/src/main/resources/fabric.mod.json`

```json
{
	"schemaVersion": 1,
	"id": "alumite",
	"version": "${version}",
	"name": "Alumite",
	"license": "All-Rights-Reserved",
	"icon": "assets/alumite/textures/gui/sprites/ui/mod_settings/close.png",
	"environment": "client",
	"entrypoints": {
		"client": ["cc.fascinated.fascinatedutils.minecraft.AlumiteClient"]
	},
	"mixins": ${mixin_configs},
	"depends": {
		"fabricloader": ">=${loader_version}",
		"fabric-api": ">=${fabric_version}",
		"minecraft": ${minecraft_depends},
		"java": ">=${java}"
	}
}
```

The template is not valid JSON until expanded. The empty `main` entrypoint (`AlumiteMod`) and the unused datagen entrypoint are dropped.

Each mixin config keeps `"required": true`, `"defaultRequire": 1` and `"compatibilityLevel": "JAVA_${java}"`.

### Reproducibility

Add `distributionSha256Sum` to the wrapper and `gradle/verification-metadata.xml` for every target (R04 §5). Loom's generated artifacts may need `trusted-artifacts` entries **[U]**.

---

## Walkthrough: 26.5 releases

1. **Check dependencies.** Fabric Loader, Fabric API, Adventure platform and Iris for 26.5. No Iris build yet means `IRIS_INTEGRATION` is unsupported for this target: leave `iris_version` out, write no Iris class in `versions/26.5/src`, and have the entrypoint report it.
2. **Add the target.** One line in `versions/targets.json`; `versions/26.5/build.gradle` (one line) and `gradle.properties`, starting with 26.4.1's `mc_dirs`. Settings, `depends`, CI and the manifest follow from `targets.json`.
3. **Publish the Iris API jar** if there is a new one.
4. **Compile:** `./gradlew -Pmc=26.5 build`, then `verifyMixins`. Sort each failure:

| Failure | Action |
|---|---|
| Nothing changed for this capability | Keep the directory listed |
| Shared directory no longer compiles on 26.5 | Drop it from 26.5's list. Write 26.5's variant in `versions/26.5/src`. Older versions are not edited |
| Code so far only in `versions/26.4.1/src` also fits 26.5 | Move it to a new `mc/<capability>` and list it in both. 26.4.1's jar must contain the same classes as before (compare) |
| Part of a shared file changed | Split the changed part into its own class or capability; do not add a version check |
| Feature cannot be supported | Report it through `PlatformCapabilities`; drop the hook |
| Core needs something no contract offers | Change the contract in `core`. This is the only case that touches every version |

5. **Entrypoint.** `versions/26.5/src/…/AlumiteClient.java` picks the implementations.
6. **Verify:** `core` tests, `verifyMixins`, `verifyArtifact`, client boot with runtime mixin audit, world load, UI shots, input script, perf smoke and coverage, then record a 26.5 baseline. The full perf gate moves to 26.5 as the newest target (D20).
7. **Release:** all targets together (D18); `allow_partial` only by hand.

What stays untouched: all of `core`, `mc/common`, and every older version, as long as contracts hold. What can spoil that: a change in a `mc/common` API forces `mc/common` to be split (moving code out into a capability directory that the older versions then list), and a game feature that core models differently forces a contract change.

A patch release such as 26.4.2 is smaller: boot the existing jar on it, run `verifyMixins` against it, append it to `minecraft` in `targets.json`.

---

## Open items to prove first (P2)

| # | Item | How |
|---|---|---|
| 1 | IntelliJ import with shared source roots | Import with and without `mc=`; check navigation and errors |
| 2 | Devtools source set as a second dev mod, on both Loom flavours | Run client on 26.3, then a scratch 1.21.11 |
| 3 | Client runs and client-class mixins under the new build | Boot 26.3, compare the jar's class list with the current build |
| 4 | Iris API publish and resolve from `maven.fascinated.cc` | Publish from a manual workflow, resolve anonymously; else Modrinth Maven |
| 5 | Core libraries and Lombok across `core` and versions | Full 26.3 build |
| 6 | Configuration cache with the real tasks | `--configuration-cache` twice |
| 7 | `verifyMixins` getting the named game jar from the compile classpath, and lower-patch jars | Run against 26.3 and 26.1 |
