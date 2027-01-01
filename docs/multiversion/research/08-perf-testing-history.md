# 08 — Performance systems, testing and history

Scope: spec sections 12, 16, 17 and 19J. Read-only study, nothing was compiled or launched.

Evidence labels: **[V]** verified in repo, git or decompiled Minecraft (minecraft-src MCP); **[R]** recommendation; **[A]** assumption still to be checked.

Versions checked: 1.21.11, 26.1.2, 26.2, 26.3, 26.4.1. 26.1, 26.1.1 and 26.4 are not indexed (or not inspected) and are **[A]**.

## 1. Version boundaries in the optimisation hooks [V]

| Hook | 1.21.11 | 26.1.2 | 26.2 | 26.3 (current) | 26.4.1 |
|---|---|---|---|---|---|
| Entity extraction host | `LevelRenderer` | `LevelRenderer` | `LevelExtractor` | `LevelExtractor` | `LevelExtractor` |
| `EntityRenderDispatcher.shouldRender` | no `partialTicks` | none | none | `+float partialTicks` | `+float` |
| `getBoundingBoxForCulling` | `(entity)` | `(entity)` | `(entity)` | `(entity, float)` [1] | [A] as 26.3 |
| `tryExtractRenderState` (block entity) | 3 args | 3 args | `+boolean` | `+boolean` | unchanged from 26.3 |
| `BlockModelRenderState` / `BlockModelResolver` | **absent** | present, no `blockLightCoords` | adds `blockLightCoords` | same | same as 26.3 |
| `AbstractSignRenderer.submitSignText` 4th arg | `boolean` | `SignText` | [A] | `SignText` | `SignText` |
| `WeatherEffectRenderer.extractRenderState` | `(Level,int,float,Vec3,state)` | same | `(ClientLevel,float,Vec3,state)` | [A] as 26.2 | as 26.2 |
| Weather precipitation call | private renderer method | private renderer method | `ClientLevel.getPrecipitationAt` | [A] | `ClientLevel.getPrecipitationAt` |
| Weather light call | `LevelRenderer.getLightColor` | `LevelRenderer.getLightCoords` | `LightCoordsUtil` | `LightCoordsUtil` | `LightCoordsUtil` |
| Camera accessor | `getMainCamera()` [A] | `getMainCamera()` | `mainCamera()` | `mainCamera()` | [A] as 26.3 |
| Block-break effect method | `addBreakingBlockEffect(pos,dir)` | same | same | `addBreakingBlockEffects(pos,dir,boolean)` | as 26.3 |
| `Level.random` | `public final` (plus private `threadSafeRandom`) | `protected final` | [A] | [A] | `protected final` |
| `Mth.clamp` | present | [A] present | [A] | present | **absent** |

[1] From the `06957d5` diff, which compiles against 26.3.

Stable across the checked versions: `Frustum.cubeInFrustum(DDDDDD)I` private (1.21.11, 26.1.2, 26.4.1); `QuadParticleGroup.extractRenderState` body (1.21.11, 26.4.1); `ParticleEngine` member set (1.21.11 = 26.1.2; 26.3 adds `getRandom()`); `RandomSource.createThreadSafe()` (1.21.11, 26.4.1); `ClientLevel.tickNonPassenger` exists (1.21.11, 26.4.1).

`ParticleEngine` internals that changed [V]:
- 26.3 `tick()`: a particle rejected by its group now decrements the limit counter, so `updateCount` is called on the tick thread. The existing `synchronized` wrappers cover it.
- 26.4.1: `trackedParticleCounts` becomes `Reference2IntOpenHashMap`; queues are still non-concurrent `ArrayDeque`, so the queue swap is still required.

## 2. Shared policy versus per-version internals (spec 12)

Rule [R]: shared code decides *whether and when*; the platform module decides *how to hook and read Minecraft*. `common/culling` is not Minecraft-free today: `AbstractCullTask` uses `Minecraft`, `Camera`, `Frustum`, `Vec3`, `AABB` [V].

| Piece | Shared core (no Minecraft types) | Per platform (or Minecraft-shared source set) |
|---|---|---|
| Thread infrastructure | `CullSnapshotBuffers`, `CullCounters`, `CullDistances`, `CullThreadLifecycle` (replace the `Minecraft.level != null` check with an injected `BooleanSupplier`) | thread-owning setup |
| `AbstractCullTask` | loop, park/unpark, fail-visible, tally, frame hand-off record | frustum copy and test, `OcclusionProvider`, `isPaused` (inject) |
| TurboEntities | distance caps, snapshot cadence (5 ticks), vehicle/glow/display exemptions as predicates, tick-skip interval (4) | entity iteration, `EntityRendererAccess`, extraction and dispatcher mixins |
| Turbo tick skip | the decision `shouldRunFullTick` | the minimal tick replica in `ClientLevelMixin` (copies vanilla behaviour, Warden heartbeat) |
| TurboParticles | `TurboParticles` cadence, `AsyncParticleTicker` (already pure Java), `CulledParticleIterator` (make it generic over `Cullable`) | `ParticleCullTask` collection and bounds, four mixins |
| TurboWeather | `ColumnTable` cache and refresh policy (take `long gameTime` and a level identity `Object`) | the three wrap targets |
| Block model cache | nothing worth sharing (50 lines) | whole class plus `BlockModelRenderStateMixin` |
| Back-face culling (sign, item frame, map) | the dot-product test (`CullCounters.cullIfFacingAway`) | hook and state reading |
| Perf instrumentation | `PerfProbe`, `PerfRunner`, `report/*`, comparison | scenes, tests, coverage, screenshots, mixin probes |

Block model caching has `BlockModelSet` identity invalidation: keep it in the platform implementation, since resource-reload behaviour is version-specific.

## 3. Threading and extraction lifecycle

Invariants every platform must keep [V from current code]:
1. The cull thread only reads published snapshots and writes `volatile` culled flags. It restores all flags to visible when it exits.
2. The frustum is copied on the client thread and published together with the camera position.
3. Never two cull threads of one kind at once; never block the client thread waiting for a stopped one.
4. The async particle tick is awaited before extraction, `setLevel`, `clearParticles` and `countParticles`, and before a synchronous tick when Turbo is off.
5. Off-thread `ClientLevel.playLocalSound` (both overloads) is re-posted to the client thread.
6. `trackingEmitters` and `particlesToAdd` are concurrent; `ParticleEngine.random` and the **client** `Level.random` are thread-safe (`85ac389`); `add` and `updateCount` are synchronized.
7. The local player is never given the placeholder render state (`df34337`).

`85ac389` consists of `mixin/level/LevelMixin` (listed under the common `mixins` key, applied only when `isClientSide`) and the `ParticleEngine.random` swap. It must be in every target that has async particle ticking. [R] If a platform cannot make both randoms thread-safe, it must report async particle ticking unsupported, not ship it.

Per-version differences:
- Ownership of extraction moved from `LevelRenderer` (1.21.11, 26.1.2) to `LevelExtractor` (26.2+) [V]. The hook moves; the lifecycle order assumed by the shared policy (hand-off at `extractVisibleEntities`, then per-entity extract) exists in all checked versions.
- `LevelExtractor.applyFrustum` (26.4.1) checks `isSameThread()`, so vanilla may call it off the client thread [V text, A meaning]. No Alumite hook targets it; do not add client-thread-only state there.
- **[A] risk:** in newer versions something else may read `ParticleEngine` state while the async tick runs. Run `references` on `ParticleEngine#particles`/readers for each new target and add an await point.
- **[A]** 1.21.11 particle subclasses may draw from `Level.random` or the public `threadSafeRandom` in new places; verify with the soak plus a particle-heavy scene.
- `ItemFrameBackCullingMixin` and `MapRendererBackCullingMixin` use `method = "submit*"` / `"render*"` wildcards: a rename can silently change what matches. [R] Use explicit descriptors per platform.

## 4. Unsupported capabilities

[R] One immutable descriptor supplied by the platform at bootstrap; no version checks in feature code.

```java
public enum Capability {
    ENTITY_CULLING, ENTITY_TICK_SKIP, BLOCK_MODEL_CACHE, ASYNC_PARTICLE_TICK, PARTICLE_CULLING, WEATHER_CACHE, BACK_FACE_CULLING, IRIS_INTEGRATION
}

public interface PlatformCapabilities {
    /**
     * Why a capability is missing on this target, or empty when it is supported.
     */
    Optional<String> unavailableReason(Capability capability);

    default boolean supports(Capability capability) {
        return unavailableReason(capability).isEmpty();
    }
}
```

- Settings UI: hide or grey out from the capability, with the reason as a translation key. Keep the stored config value untouched, so a profile round-trips between versions.
- Lifecycle: the effective state is `setting && supports(capability)`; no thread starts for an unsupported one.
- Mixins: the platform's mixin config simply does not list the hook. No `require = 0` to paper over a missing target.
- Perf: record the capability set in report meta; the Turbo on/off check skips scenes whose capability is absent; `PerfCoverage` reads the platform's own mixin configs.

Candidates: `BLOCK_MODEL_CACHE` on 1.21.11 is genuinely unavailable in its current form [V: `BlockDisplayRenderer` just assigns `blockRenderState`], so there is nothing to cache. `IRIS_INTEGRATION` depends on an Iris build per target [A]. Everything else has an equivalent hook on every checked version and should be ported, not disabled.

## 5. Testing infrastructure today [V]

| Asset | What it does | Multi-version problem |
|---|---|---|
| `perf-compare.sh` | two refs in throwaway worktrees, ABAB, merged reports | requires `src/main/java/.../debug/perf`; unqualified `compileJava`/`runClient`; copies `run/mods` and `run/options.txt` |
| `perf-gate.sh` | fails on significant slowdown; `--turbo-check` | scene list hard-coded; needs capability skip |
| `perf-history.sh` | measures HEAD, saves `<sha>.json` | one history dir for all versions |
| `perf-deep.sh` | soak leak check, startup medians | unqualified `runClient`; fixed log names in `$TMPDIR` collide across parallel targets |
| `ui-shots.sh` | PNG per UI scene into `build/ui-shots` | one output dir; `rm -rf` of it each run; no comparison step |
| `spark-dump.sh` | decode spark profiles | reads `run/mods` |
| In-game suite | micro tests, world scenes, scenarios `default/quick/gui/full/shots`, coverage check | "nothing asserts" (only soak and coverage print failures); `PerfReport` stores `gameVersion` but `PerfComparison` only refuses on scenario |

There are no unit tests (`src/test` does not exist) and CI only runs `./gradlew build` on `main`.

With several subprojects an unqualified `./gradlew runClient` would launch **every** target, so all scripts must take a target.

### Required changes [R]
1. Every script takes `--target <mc>`; tasks become `:<project>:compileJava` / `:<project>:runClient`; run dir `platforms/<mc>/run` (own `mods`, `options.txt`, `config`, `saves`); history `platforms/<mc>/run/config/alumite/perf/history`; shots `build/ui-shots/<mc>`; logs include `<mc>`.
2. `PerfComparison` refuses when `gameVersion` differs.
3. `perf-compare.sh` must handle a pre-migration "before" ref (root `runClient`) once, for the migration baseline. Simpler: take the baseline with the current scripts **before** the first move and keep the JSON; then no dual layout code is needed.
4. Forwarding of `alumite.perf.*` and `alumite.perf.lowEnd` (root `build.gradle`) moves into the shared convention plugin.
5. Add `-Dalumite.perf.failOnError=true` or grep for `FAILED` and `ALUMITE_PERF_DONE` in a `smoke` script; exit status of `runClient` is currently ignored by all scripts.

## 6. Test matrix and commands

Current layout (26.3 only), usable now for the baseline:

```bash
sh ./gradlew build
sh ./gradlew runClient --offline -Dalumite.perf.coverage=true -Dalumite.perf.exit=true
sh ./gradlew runClient --offline -Dalumite.perf.run=baseline -Dalumite.perf.exit=true
scripts/perf-history.sh 3 --world default
scripts/ui-shots.sh --out "$PWD/build/ui-shots-baseline"
scripts/perf-deep.sh 5 10
scripts/perf-gate.sh HEAD WORKTREE 3 --world full --turbo-check
```

Proposed layout. `MC` is one of `1.21.11 26.1.2 26.2 26.3 26.4.1`; project path `:platforms:$MC` is a placeholder for whatever the architecture section names it. Script flags and the custom tasks (`verifyArtifact`, `verifyMixins`) do not exist yet.

| Layer | Command | Targets | Pass condition |
|---|---|---|---|
| Core unit tests | `sh ./gradlew :core:test` | once | green |
| Platform contract tests | `sh ./gradlew :platforms:$MC:test` | each | green |
| Compile | `sh ./gradlew :platforms:$MC:compileJava` | each | 0 errors |
| Artifact | `sh ./gradlew :platforms:$MC:build :platforms:$MC:verifyArtifact` | each | core classes present once, correct class version (65 for 1.21.11, 69 for 26.x), `fabric.mod.json` range, mixin configs, no foreign platform classes |
| Mixin targets | `sh ./gradlew :platforms:$MC:verifyMixins` | each | every injector resolves (launch with `-Dmixin.debug.verify=true` and call `MixinEnvironment.getCurrentEnvironment().audit()`) |
| Startup and coverage | `sh ./gradlew :platforms:$MC:runClient --offline -Dalumite.perf.coverage=true -Dalumite.perf.exit=true` | each | `uncovered=0 unknown=0`, `ALUMITE_PERF_DONE` |
| World, render, input | `sh ./gradlew :platforms:$MC:runClient --offline -Dalumite.perf.scenario=full -Dalumite.perf.exit=true` | each | no `FAILED`, no `Mixin apply failed`, no `cull pass failed`, no `Async particle tick failed` |
| UI screenshots | `scripts/ui-shots.sh --target $MC --gui-scale 2 --size 1920x1080` | each | reviewed against that target's own golden set |
| Micro perf | `sh ./gradlew :platforms:$MC:runClient --offline -Dalumite.perf.run=after -Dalumite.perf.compare=before -Dalumite.perf.exit=true` | each | no significant regression; check `allocBytesPerCall` |
| World perf gate | `scripts/perf-gate.sh --target $MC <before> <after> 3 --world full --turbo-check` | each | exit 0 |
| Allocation | `... -Dalumite.perf.scenario=default -Dalumite.perf.allocProfile=true` | release | no new hot sites |
| Soak and startup | `scripts/perf-deep.sh --target $MC 5 10` | release | exit 0 |
| Low-end | `scripts/perf-compare.sh --target $MC <a> <b> 3 --world quick --low-end` | release | no regression |
| Iris / Sodium | full scenario with the jars in `platforms/$MC/run/mods` | each with a build | same as world row; shader pack on/off toggle |

Whole matrix (sequential, one GPU and stable timings):

```bash
for MC in 1.21.11 26.1.2 26.2 26.3 26.4.1; do
    sh ./gradlew :platforms:$MC:build || exit 1
    sh ./gradlew :platforms:$MC:runClient --offline -Dalumite.perf.scenario=quick -Dalumite.perf.exit=true > "$TMPDIR/smoke-$MC.log" 2>&1
    grep -aq ALUMITE_PERF_DONE "$TMPDIR/smoke-$MC.log" || { echo "FAIL $MC"; exit 1; }
done
```

Gaps that need new tests [R] (none exist today):
- Input: `InputConstants` mapping for mouse buttons and keys (`d40072a`, `5991a17` show the failure mode); a scene that clicks a button, drags a slider and presses Esc/arrows with an assertion.
- Resource and shader reload: a scene that triggers `reloadResourcePacks`, then re-captures; asserts the block model cache was cleared.
- Profile round-trip: core unit test over serialisation, including settings for unsupported capabilities.
- Updater: core unit test over release metadata. Today's `release_info.json` carries one `minecraft_version` and CI takes the first jar in `build/libs`; both break with several jars.
- Thread safety: stress tests for `CullSnapshotBuffers` (publisher and reader) and `AsyncParticleTicker.await` in core; soak in game. `CullCorrectnessPerfTest` should assert, not only time.
- Worlds cannot be shared: a world opened by a newer version cannot be opened safely by an older one. Keep saves per target.

## 7. History and recovery (spec 17)

Order [V]: `e3c2f67` (last 26.1.2 state) → `1704475` (build bump; Java sources still 26.1.2) → `06957d5` (port) → `d40072a`, `5991a17` → later work. `git diff --stat 1704475^ HEAD`: 241 files, +2422/−3717 over 13 commits.

| Commit | What it shows | Boundary |
|---|---|---|
| `1704475` | Loom 1.16.1→1.19.7, Gradle 9.4.1→9.8, Fabric API `0.155.3+26.1.2`, Adventure `6.9.0`, Iris jar `1.10.9+mc26.1.1` | exact 26.1.2 dependency set; recover from here |
| `06957d5` | port plus a large cleanup | mixes compatibility and refactoring (below) |
| `d40072a` | `button == 0` → `InputConstants.MOUSE_BUTTON_LEFT`, 12 files | keep the constants; they compile to the right value per target **only if compiled per target** (constants are inlined by javac). A shared compiled core must not compare raw codes |
| `5991a17` | key codes in `ChatScreenMixin` | same |
| `85ac389` | thread-safe random | all targets |
| `8935265` | view-frustum tick culling; copies `blockLightCoords` | the `@Shadow blockLightCoords` fails on 26.1.2 (field absent) |
| `df34337` | never replace the local player's state | all targets |
| `248a5a8`, `9eb620d`, `f3db049` | cull thread hardening, async particles | already in the 26.1.2 tree at `e3c2f67` |

**Inlined constants** matter for the whole design: a Java 21 core jar compiled once must get key and button codes through a platform contract (or its own logical enum), never `InputConstants` constants.

Compatibility boundaries visible in `06957d5` [V imports/diff]: `com.mojang.blaze3d.pipeline.*` → `com.mojang.renderpearl.api.*` (26.3 rendering API); `LevelRenderer` → `LevelExtractor` (by 26.2); `Gui` → `Hud`; `EntityType.X` → `EntityTypes.X` (by 26.2); `getMainCamera()` → `mainCamera()`; weather and dispatcher signatures (table 1). Not boundaries: deletion of the custom command framework, `JsonUtils`, `TimeUtils`, theme repository and similar, and the mixins replaced by Fabric events. Do not restore those [A: confirm the Fabric replacements exist in the older Fabric API before relying on them for 1.21.11].

Worth recovering for 26.1.x, read from `git show e3c2f67:<path>`:
- `mixin/turboentities/{BlockEntityRenderDispatcherMixin, EntityRenderDispatcherMixin, EntityRendererMixin, LevelRendererMixin, SignBackCullingMixin}` — correct old signatures and hosts.
- `mixin/turboweather/WeatherEffectRendererMixin` — old wrap targets.
- The old blaze3d pipeline, HUD and key mapping call sites as reference.

Recover signatures only, then reapply on top: tick-culling frustum (`8935265`), local player guard (`df34337`), `LevelMixin` and particle random (`85ac389`), consolidated `ClientLevelMixin`/`ParticleEngineMixin`, input constants, and the newer features (`bc273cc` HUD scale, `5311e79` time format, `a68bcd3` waypoint colour, `b5a2bff` HUD recompose). `81a49c6` was reverted by `233c6d8`; do not revive it.

Cheap dependency removals [R]: `Mth.clamp` → `Math.clamp` (Java 21+). Check each site: `Math.clamp` throws when `min > max`, returns `int` for the `long,int,int` overload, and has its own NaN/−0.0 rules. `Mth.floor` has no exact `Math` equivalent returning `int` for doubles: keep, or `(int) Math.floor` after checking ranges.

## 8. Definition of done (spec 19J)

Every phase:
- `sh ./gradlew build` green for every target that existed at phase start.
- Startup plus `quick` scenario on each, with `ALUMITE_PERF_DONE` and no `FAILED`.
- 26.3 perf gate against the frozen pre-migration baseline: no significant regression.

| Phase | Extra done criteria |
|---|---|
| Baseline (before any move) | 3-launch `full` report, micro report, UI shots, coverage output stored outside `run/` |
| Core extraction | core has no `net.minecraft` import (`rg -n 'import (net\.minecraft|com\.mojang\.blaze3d)' core/src` empty); core unit tests exist for moved logic |
| First platform (26.3) | functional parity: coverage `uncovered=0 unknown=0`, UI shots match baseline |
| Each added target | every row of the matrix; capability list reviewed; jar tested in a production launcher (not only Loom dev) |
| Tooling | all scripts take `--target`; cross-version comparison refused |
| Release | per-target jar names and metadata, updater picks the matching jar, upgrade from the last single-version release tested |

Whole migration: all targets pass the release rows; no Minecraft version checks in core (`rg` for version strings); adding a target changes no core file (dry run with the newest version); Turbo on beats off by at least 2% where the capability is supported.

## 9. Risks and effort

| Risk | Level | Effort |
|---|---|---|
| 1.21.11 port (Java 21, obfuscated, no block model states, old extraction) | high | 4–7 agent-days |
| Async particle thread safety on each target | high (crashes are intermittent) | 1–2 |
| Perf scenes/tests/coverage tied to current APIs (about 7,900 lines under `debug/`) | medium-high; needed early or nothing can be verified | 3–5 |
| Scripts and run isolation | low | 1 |
| Missing assertions, input and reload tests | medium | 2–4 |
| Perf noise on one machine (live sections vary 10–40% per launch) | medium | use 3+ launches |

Effort figures are rough judgement, not measurement.

Decide before implementation: (1) whether the perf suite ships in every target or only compiles in dev; (2) supported patch releases to test (26.1/26.1.1, 26.4); (3) whether world/render tests run in CI (needs a display and GPU) or stay local.

## 10. Not verified
Nothing was built or launched. Method bodies for 26.1.x/26.2 were only sampled; Sodium compatibility and per-version Iris builds were not checked; the Mojang `-Dmixin.debug.verify` / audit approach has not been tried in this project; items marked [A] in table 1 need `method_info` checks when each platform is written.
