# 06 — Prior art for multi-version architecture

> **Historical.** This planning record predates the current layout (`core/`, `common/`, `versions/<mc>/`). Paths such as `mc/<capability>`, `mc_dirs` and `devtools_dirs` are kept as written at the time. For the current layout see [README.md](../README.md) and [DECISIONS.md](../DECISIONS.md).

Scope: task prompt sections 2 and 5. Method: shallow clones read on 2026-12-31. No third-party build was run, so every statement about a project is "this is what its source and build files say", not "this was seen to work". Counts are `rg`/`find` approximations (marker-line counts include closing markers where the syntax has them).

## Recommendation

**Keep the preference for ordinary Gradle subprojects, but not in its plain form.** "Interfaces plus one implementation module per version" on its own leads to copied classes. Use this:

1. `core`: plain `java-library`, no Loom, no Minecraft, `--release 21`. It owns features, settings, GUI/HUD layout, and the platform contracts (interfaces). Compiled once. Its classes are merged into every version jar.
2. `mc/…`: Minecraft-dependent **source directories** (not Gradle projects), compiled once inside each version project that lists them. Organise by subsystem and capability (`mc/common`, `mc/render-blaze3d`, `mc/render-renderpearl`, `mc/gui-pre-26`, …), not as one inheritance chain.
3. `versions/<id>`: a small Loom project that lists the source directories it uses, supplies what is unique to it, and wires the platform objects by constructor in its entrypoint.
4. No comment preprocessor at the start. A class that differs between versions is reduced until only a small facade differs, and that facade exists once per compatible range.
5. A CI mixin audit plus a client boot for every target.

**Where this is weakest (challenge to the challenge).** Plain Java cannot vary an import, an annotation string or a method descriptor. A renamed package or a moved injection point therefore costs a whole file per range. The 26.3 RenderPearl package moves are exactly this case (see ReplayMod's [26.3→26.2 mapping file](https://github.com/ReplayMod/ReplayMod/blob/13ca34329be20fd3f3d2b2ccb4512c7d3f028871/versions/mapping-fabric-26.3-26.2.txt)). Mixins and renderer classes are where this will hurt. Set a measurable trigger: if near-identical copies under `mc/` exceed an agreed budget (suggested: more than ~10 files that differ by under ~10% of lines) after the first port to 1.21.11 and 26.4.1, adopt Stonecutter **for the Minecraft layer only**. `core` is unaffected, so the decision is reversible at low cost. I have not measured Alumite's actual per-version diff here; that number decides it.

## Comparison

| Approach | How differences are expressed | Duplication | Maintenance cost | Main limit | Fit for Alumite |
|---|---|---|---|---|---|
| Stonecutter | `//? if` comments in one source tree | Very low | Markers spread; one "active" version in the IDE | No compile-time MC-free boundary by itself | Good fallback for the MC layer |
| ReplayMod preprocessor | `//#if` plus automatic name remapping down a version chain, plus override files | Very low | Version chain and mapping files to maintain | Meaning of a file depends on the chain | Poor: built for very wide ranges |
| Manifold preprocessor | `#if` in shared template sources | Low | Compiler plugin and IDE plugin needed | Non-standard Java | Possible, no clear gain over Stonecutter |
| Gradle multi-project only | A class per version | High unless paired with shared directories | Low tooling, high editing | Copies drift | Rejected on its own |
| Shared source sets / directories | Which directories a project lists | Medium-low | Low; plain Java | File-level granularity only | **Use for the MC layer** |
| Custom platform API (compiled core) | Interfaces implemented per platform | None in core | Interface design effort | Only covers what is abstracted | **Use for the core boundary** |
| Branch per version | Git branches | Total, hidden in Git | Every fix is ported by hand | Against the one-branch requirement | Rejected |

## Approaches and evidence

### Compiled Minecraft-free core plus per-version platform

**MoulConfig** (config GUI library; closest match to the wanted shape).
- How: [`common`, `legacy`, `modern:<version>`](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/settings.gradle.kts#L31-L48) for 1.21.4 to 26.3. The core talks to the game through [`IMinecraft`](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/common/src/main/java/io/github/notenoughupdates/moulconfig/common/IMinecraft.java#L135-L148) and [`RenderContext`](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/common/src/main/java/io/github/notenoughupdates/moulconfig/common/RenderContext.java), with its own value types such as [`MyResourceLocation`](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/common/src/main/java/io/github/notenoughupdates/moulconfig/common/MyResourceLocation.kt). `common` has no `net.minecraft` import; it targets [Java 8](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/common/build.gradle.kts) while version projects use [21](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/modern/1.21.11/build.gradle.kts) or [25](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/modern/26.3/build.gradle.kts).
- Differences: all modern versions compile the same [template sources](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/build-src/src/main/kotlin/moulconfig.fabric.gradle.kts#L115-L136) with a Manifold [`MC` constant](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/build-src/src/main/kotlin/moulconfig.fabric.gradle.kts#L76). Deobfuscated versions skip mappings in the same convention plugin.
- Duplication: about 17k lines in `common` + `legacy` against about 1.9k in the modern templates, with 47 `#if` directives there, concentrated in [`MoulConfigRenderContext`](https://github.com/NotEnoughUpdates/MoulConfig/blob/4eaeb73cdaebb083d1d56d310fe1851ded1b7828/modern/templates/java/io/github/notenoughupdates/moulconfig/platform/MoulConfigRenderContext.java).
- Cost and limits: third-party compiler plugin; `RenderContext` is a wide interface that keeps growing with features.
- Take: the core boundary, core compiled at a lower Java release and merged into each jar, neutral ID/text/item types. Avoid: a global `ServiceLoader` singleton (the version entrypoint can simply construct and pass the objects) and one very large render interface.

**WorldEdit** (server-oriented, but the cleanest layering).
- How: [`worldedit-core`](https://github.com/EngineHub/WorldEdit/blob/ba2b907b118f51e55ef34b333e5f1ee4427e015d/settings.gradle.kts) has no `net.minecraft` import and defines [`Platform`](https://github.com/EngineHub/WorldEdit/blob/ba2b907b118f51e55ef34b333e5f1ee4427e015d/worldedit-core/src/main/java/com/sk89q/worldedit/extension/platform/Platform.java). [`worldedit-core-mc`](https://github.com/EngineHub/WorldEdit/blob/ba2b907b118f51e55ef34b333e5f1ee4427e015d/worldedit-core-mc/build.gradle.kts) is a middle module for Minecraft code shared across loaders, used by [`worldedit-fabric`](https://github.com/EngineHub/WorldEdit/blob/ba2b907b118f51e55ef34b333e5f1ee4427e015d/worldedit-fabric/build.gradle.kts).
- Differences: across loaders by module; across Minecraft versions mostly by release line (only the Bukkit side has per-version adapters).
- Take: the three tiers and dependency-enforced purity. Avoid: assuming it solves multi-version; it mainly solves multi-loader.

**OneConfig** (client GUI/HUD/config framework).
- How: [`modules/*`](https://github.com/Polyfrost/OneConfig/blob/b51cb588d245aebe348afda1ae86e95b82d77073/modules) (config, events, HUD, UI, utils; about 650 files) import no `net.minecraft`, `net.fabricmc` or `blaze3d`; platform hooks are found through [`ServiceLoader` bridges](https://github.com/Polyfrost/OneConfig/blob/b51cb588d245aebe348afda1ae86e95b82d77073/modules/ui/src/main/kotlin/org/polyfrost/oneconfig/api/ui/v1/internal/Bridges.kt). The Minecraft layer is a single Stonecutter tree.
- Differences: [Stonecutter](https://github.com/Polyfrost/OneConfig/blob/b51cb588d245aebe348afda1ae86e95b82d77073/settings.gradle.kts#L27-L65) picks `fabric.gradle.kts` for `>= 26.1` and [`fabric.obf.gradle.kts`](https://github.com/Polyfrost/OneConfig/blob/b51cb588d245aebe348afda1ae86e95b82d77073/minecraft/fabric.obf.gradle.kts) (remap plugin, Mojang mappings) below it.
- Cost: about 1,200 conditional marker lines across about 200 of 314 files in the Minecraft module, which is heavy.
- Take: **the hybrid (pure modules plus versioned Minecraft layer) is proven in one build**; the remap/no-remap build-script switch; its [mixin audit test](https://github.com/Polyfrost/OneConfig/blob/b51cb588d245aebe348afda1ae86e95b82d77073/minecraft/src/test/kotlin/org/polyfrost/oneconfig/test/mixin/MixinAuditTest.kt), which force-transforms mixin targets in a unit test. Avoid: letting the version layer become most of the mod.

**Elementa / UniversalCraft / Essential** (GUI stack).
- How: [UniversalCraft](https://github.com/EssentialGG/UniversalCraft/blob/81984cb5fb1af5fc076b2a510ce6a226e69792c0/src/main/kotlin/gg/essential/universal/UScreen.kt) is the only part preprocessed per version and also has a Minecraft-free [`standalone`](https://github.com/EssentialGG/UniversalCraft/blob/81984cb5fb1af5fc076b2a510ce6a226e69792c0/standalone/src/main/kotlin/gg/essential/universal/UScreen.kt) implementation. [Elementa](https://github.com/EssentialGG/Elementa/blob/54bef9fc59648c44529ddd49d82d3216f2f437d6/build.gradle.kts#L40-L56) is built **once**, against UniversalCraft with `net.minecraft` references [stripped](https://github.com/EssentialGG/Elementa/blob/54bef9fc59648c44529ddd49d82d3216f2f437d6/build.gradle.kts#L40-L42) and a tiny [`mc-stubs`](https://github.com/EssentialGG/Elementa/blob/54bef9fc59648c44529ddd49d82d3216f2f437d6/mc-stubs/src/main/java/net/minecraft) project. Essential's `gui/` sources (455 files) contain no `net.minecraft` reference.
- Differences: one low adapter library absorbs them. It costs about 1,100 `#if` lines in 59 files; the whole Essential mod has about 2,700 plus 238 override files against 681 shared.
- Take: GUI composition can be fully version-free if one narrow rendering/input layer sits beneath it. Avoid: stubs and reference stripping (needed only because their public API mentions Minecraft types), and publishing a second library.

**Sodium** (renderer).
- How: [`common`, `fabric`, `neoforge`](https://github.com/CaffeineMC/sodium/blob/aa9d23a023b9d501198eae4eca17d676ad8d8e94/settings.gradle.kts). `common` exports compiled output and resources through [custom configurations](https://github.com/CaffeineMC/sodium/blob/aa9d23a023b9d501198eae4eca17d676ad8d8e94/common/build.gradle.kts#L84-L131), and the platform jar [merges them](https://github.com/CaffeineMC/sodium/blob/aa9d23a023b9d501198eae4eca17d676ad8d8e94/fabric/build.gradle.kts#L36-L70). Loader differences use small interfaces loaded by [`Services`](https://github.com/CaffeineMC/sodium/blob/aa9d23a023b9d501198eae4eca17d676ad8d8e94/common/src/main/java/net/caffeinemc/mods/sodium/client/services/Services.java#L15-L40).
- Versions: **one branch per Minecraft version** (`26.3/stable`, `26.2/stable`, …).
- Take: merging core classes into one jar with `duplicatesStrategy = FAIL` ([convention](https://github.com/CaffeineMC/sodium/blob/aa9d23a023b9d501198eae4eca17d676ad8d8e94/buildSrc/src/main/kotlin/multiloader-platform.gradle.kts)); small cohesive service interfaces; resolving platform objects once and keeping hot loops monomorphic. Avoid: branch per version.

**Architectury API**: `common` + loader modules with `@ExpectPlatform` bytecode replacement, and [one branch per version](https://github.com/architectury/architectury-api/blob/8f3cd98a0586a3ee015cb19531e92431af79ed1f/gradle.properties). It abstracts loaders, not versions. Alumite is Fabric-only, so it adds a plugin for no benefit.

### Stonecutter (single tree, comment switching)

How: versions are declared in [settings](https://github.com/isXander/Controlify/blob/b7f93b3c22145f5840209ab19adfed60a91a496e/settings.gradle.kts#L40-L50); a [controller script](https://github.com/isXander/Controlify/blob/b7f93b3c22145f5840209ab19adfed60a91a496e/stonecutter.gradle.kts#L11) names the active one, and a [switch task](https://github.com/stonecutter-versioning/stonecutter/blob/393740de84bd2caa9caf7dae4a7cd41d56a3f3c1/stonecutter/src/main/kotlin/dev/kikugie/stonecutter/controller/task/StonecutterSwitchTask.kt) changes it. Differences use `//? if` blocks, constants and string [swaps](https://github.com/decce6/Gnetum/blob/c6eb32a783f1200d3dd183cb964bf93768b34f32/stonecutter.gradle.kts). Duplication is close to zero.

| Project | Versions | Scale of markers | Note |
|---|---|---|---|
| [Controlify](https://github.com/isXander/Controlify/blob/b7f93b3c22145f5840209ab19adfed60a91a496e/versions/versions.json) | 26.1–26.4 | ~380 lines in 95 of 773 files | Also has a [platform interface](https://github.com/isXander/Controlify/blob/b7f93b3c22145f5840209ab19adfed60a91a496e/src/main/java/dev/isxander/controlify/impl/platform/client/PlatformClientUtilImpl.java) with [Fabric implementation](https://github.com/isXander/Controlify/blob/b7f93b3c22145f5840209ab19adfed60a91a496e/src/fabric/java/dev/isxander/controlify/fabric/impl/platform/client/FabricPlatformClientImpl.java); older versions dropped from main |
| [Gnetum](https://github.com/decce6/Gnetum/blob/c6eb32a783f1200d3dd183cb964bf93768b34f32/settings.gradle.kts) | 1.20.1–26.4, two loaders | ~670 lines in 74 of 89 files | HUD rendering; uses [remap](https://github.com/decce6/Gnetum/blob/c6eb32a783f1200d3dd183cb964bf93768b34f32/build.loom.gradle.kts) and unobfuscated build scripts side by side |
| [SkyHanni](https://github.com/hannibal002/SkyHanni/blob/74f9868150b5366080b98a8c569868cfda67ed3a/settings.gradle.kts) | 26.2, 26.3 | ~100 lines in 20 of 2,440 files | Cheap when the range is narrow |
| [YACL](https://github.com/isXander/YetAnotherConfigLib/blob/830a955d6e63368ed215a93e33a1c7cd97d05e4d/stonecutter.gradle.kts) | 26.1–26.4 | ~130 lines in 24 files | |
| [Zoomify](https://github.com/isXander/Zoomify/blob/9254ed2aa8d3b7f88df0d099346e47883a0ab6d6/versions/versions.json) | 26.1–26.4 | ~20 lines in 5 files | [CI single-version switch](https://github.com/isXander/Controlify/blob/b7f93b3c22145f5840209ab19adfed60a91a496e/settings.gradle.kts#L41-L47) pattern is shared with Controlify |

Cost grows with range width and rendering exposure, not with mod size. For Alumite (rendering-heavy, straddling 1.21.11 and 26.x) Gnetum is the warning. Limits: inactive branches are comments, so they are not type-checked until that version builds; IDE support depends on a plugin.

### Preprocessor with remapping (ReplayMod)

How: a [version graph with mapping files](https://github.com/ReplayMod/ReplayMod/blob/13ca34329be20fd3f3d2b2ccb4512c7d3f028871/root.gradle.kts#L215-L260); sources are remapped and `//#if` evaluated per node; a file at the same path in `versions/<id>/src` [replaces the generated one](https://github.com/ReplayMod/preprocessor/blob/dc13fe6d5bd71a5eccbf895aa332c73f58e32e50/src/main/kotlin/com/replaymod/gradle/preprocess/PreprocessTask.kt#L422-L427). About 1,800 `#if` lines, 92 override files against 375 shared, 30 versions. Take: whole-file override for a version is a useful escape hatch, and mapping files are a compact record of renames. Avoid: chains where understanding one version means understanding the ones before it, which the requirements explicitly reject.

### Shared source directories with version subprojects (CastleShift)

How: [`-Ptarget_mc_version` selects the included projects](https://github.com/ksoichiro/CastleShift/blob/10615821df896092d9522316521a8c7a4175828d/settings.gradle); each `common/<version>` compiles [its own sources plus `common/shared`](https://github.com/ksoichiro/CastleShift/blob/10615821df896092d9522316521a8c7a4175828d/common/26.3/build.gradle#L8-L20); `fabric/<version>` adds [`base*` directories](https://github.com/ksoichiro/CastleShift/blob/10615821df896092d9522316521a8c7a4175828d/fabric/26.3/build.gradle#L65-L75).
Measured: under `common/<version>`, **306 Java files with only 57 distinct contents** across 16 versions (main and test sources). Shared directories were available but per-version copies still won.
Take: the directory-listing mechanism. Avoid: copying a version folder to start a new one, no rule for where code belongs, and configuring only one version per invocation (no whole-matrix compile in one build). Add a duplicate-content check in CI.

## Translating to Alumite

Current checkout: 492 Java files, about 290 importing `net.minecraft`, `com.mojang`, `net.fabricmc` or Mixin (`mixin` 69/69, `renderer` 14/14, `systems` 81/136, `gui` 52/109, `debug` 39/83). So a pure core is a large extraction, not a move.

| Take | From |
|---|---|
| Core module without Loom, so a Minecraft import fails to compile | MoulConfig, WorldEdit, OneConfig |
| Core `--release 21`, platforms 21 or 25, core classes merged into the jar, duplicates fail | MoulConfig, Sodium |
| Neutral value types for IDs, text, items, colours at the boundary | MoulConfig |
| One narrow 2D draw/input contract under all GUI and HUD code | UniversalCraft under Elementa |
| Several small platform interfaces by subsystem, built in the version entrypoint | Sodium (interfaces), without its global lookup |
| Two build conventions (remap for 1.21.11, no-remap for 26.x) | OneConfig, Gnetum, MoulConfig |
| Mixin audit test per target, `required` and `defaultRequire: 1` kept | OneConfig, [Gnetum config](https://github.com/decce6/Gnetum/blob/c6eb32a783f1200d3dd183cb964bf93768b34f32/src/main/resources/gnetum.mixins.json) |
| Single-target property for CI and local speed, without losing "build all" | Controlify |

| Avoid | Seen in |
|---|---|
| Branch per version | Sodium, Architectury |
| Copy-the-folder version onboarding | CastleShift |
| Markers in feature code | Gnetum, OneConfig's Minecraft layer |
| Remap chains | ReplayMod |
| Stubs or bytecode tricks to hide Minecraft types in APIs | Elementa, Architectury |

## Open items (not verified here)

- How many Alumite files actually differ between 1.21.11, 26.1.2, 26.3 and 26.4.1 after extraction. This decides whether the Stonecutter trigger fires.
- That remap (1.21.11) and no-remap (26.x) Loom projects configure together with Alumite's Loom 1.19.7. Gnetum and OneConfig declare both in source; neither was built here.
- That a mixin audit unit test runs under Alumite's setup on both mapping environments.
- How a shared source directory behaves in IntelliJ when several Gradle projects list it (it is normally attached to one module only). This is a real developer-experience risk of point 2 and needs a hands-on check.

## Sources (commit inspected)

- [CastleShift](https://github.com/ksoichiro/CastleShift/tree/10615821df896092d9522316521a8c7a4175828d) `10615821df`
- [Controlify](https://github.com/isXander/Controlify/tree/b7f93b3c22145f5840209ab19adfed60a91a496e) `b7f93b3c22`
- [Elementa](https://github.com/EssentialGG/Elementa/tree/54bef9fc59648c44529ddd49d82d3216f2f437d6) `54bef9fc59`
- [EntityCulling](https://github.com/tr7zw/EntityCulling/tree/9d0d4c13f7df21eaab01fa694b9a5fc9b72f8f73) `9d0d4c13f7`
- [Essential](https://github.com/EssentialGG/Essential/tree/e65e83a0699775e51a64272bf9fb0484e7449c49) `e65e83a069`
- [Gnetum](https://github.com/decce6/Gnetum/tree/c6eb32a783f1200d3dd183cb964bf93768b34f32) `c6eb32a783`
- [MoulConfig](https://github.com/NotEnoughUpdates/MoulConfig/tree/4eaeb73cdaebb083d1d56d310fe1851ded1b7828) `4eaeb73cda`
- [OneConfig](https://github.com/Polyfrost/OneConfig/tree/b51cb588d245aebe348afda1ae86e95b82d77073) `b51cb588d2`
- [ReplayMod](https://github.com/ReplayMod/ReplayMod/tree/13ca34329be20fd3f3d2b2ccb4512c7d3f028871) `13ca34329b`
- [SkyHanni](https://github.com/hannibal002/SkyHanni/tree/74f9868150b5366080b98a8c569868cfda67ed3a) `74f9868150`
- [UniversalCraft](https://github.com/EssentialGG/UniversalCraft/tree/81984cb5fb1af5fc076b2a510ce6a226e69792c0) `81984cb5fb`
- [WorldEdit](https://github.com/EngineHub/WorldEdit/tree/ba2b907b118f51e55ef34b333e5f1ee4427e015d) `ba2b907b11`
- [YACL](https://github.com/isXander/YetAnotherConfigLib/tree/830a955d6e63368ed215a93e33a1c7cd97d05e4d) `830a955d6e`
- [Zoomify](https://github.com/isXander/Zoomify/tree/9254ed2aa8d3b7f88df0d099346e47883a0ab6d6) `9254ed2aa8`
- [Arch](https://github.com/architectury/architectury-api/tree/8f3cd98a0586a3ee015cb19531e92431af79ed1f) `8f3cd98a05`
- [Preprocessor](https://github.com/ReplayMod/preprocessor/tree/dc13fe6d5bd71a5eccbf895aa332c73f58e32e50) `dc13fe6d5b`
- [Sodium](https://github.com/CaffeineMC/sodium/tree/aa9d23a023b9d501198eae4eca17d676ad8d8e94) `aa9d23a023`
- [Stonecutter](https://github.com/stonecutter-versioning/stonecutter/tree/393740de84bd2caa9caf7dae4a7cd41d56a3f3c1) `393740de84`
