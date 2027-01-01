# 04 - Implementation tasks

> **Historical.** This planning record predates the current layout (`core/`, `common/`, `versions/<mc>/`). Paths such as `mc/<capability>`, `mc_dirs` and `devtools_dirs` are kept as written at the time. For the current layout see [README.md](README.md) and [DECISIONS.md](DECISIONS.md).

[DECISIONS.md](DECISIONS.md) is binding and overrides `research/`. Ownership, briefing template, definitions of done, risks and effort are in [05-execution.md](05-execution.md).

Each task is one reviewable change that leaves the build green. Commit only when the owner asks.

## 0. Conventions

### Paths

| Alias | Before P2-T01 | After P2-T01 |
|---|---|---|
| `$SRC` | `src/main/java/cc/fascinated/fascinatedutils` | `versions/26.3/src/main/java/cc/fascinated/fascinatedutils` (until P4 moves the class) |
| `$RES` | `src/main/resources` | `versions/26.3/src/main/resources` (until P4) |

`$CORE` is `core/src/main/java/cc/fascinated/fascinatedutils`. `MC` is one of `1.21.11 26.1.2 26.2 26.3 26.4.1`.

Group classes into subpackages by concern when creating or moving packages, including in `core/` and `versions/` (D21). Keep small concerns in the parent package where appropriate and use the same packages for tests.

### Verification gates

Tasks name these instead of repeating commands. **[NEW Px-Tyy]** means the command does not exist until that task is done.

| Gate | Command | Pass |
|---|---|---|
| G-build | `sh ./gradlew build` | exit 0, every included target |
| G-test | `sh ./gradlew test` **[NEW P1-T02]**; after P2-T01 also `sh ./gradlew :core:test :versions:$MC:test` | green |
| G-smoke | until P2-T02: `sh ./gradlew runClient --offline -Dalumite.perf.scenario=quick -Dalumite.perf.exit=true > $TMPDIR/smoke.log 2>&1`; then `scripts/smoke.sh --target $MC` **[NEW P2-T02]** | log has `ALUMITE_PERF_DONE`; no `FAILED`, `Mixin apply failed`, `cull pass failed`, `Async particle tick failed` |
| G-cov | `sh ./gradlew runClient --offline -Dalumite.perf.coverage=true -Dalumite.perf.exit=true` (after P2: `:versions:$MC:runClient`) | `uncovered=0 unknown=0` |
| G-shots | `scripts/ui-shots.sh --gui-scale 2 --out $TMPDIR/shots` (after P2 add `--target $MC`), then `scripts/shots-compare.sh <golden> $TMPDIR/shots` **[NEW P1-T05]** | no unexplained pixel difference |
| G-perf | `scripts/perf-gate.sh <before> WORKTREE 3 --world full --turbo-check` (after P2 add `--target $MC`) | exit 0 |
| G-mixins | `sh ./gradlew :versions:$MC:verifyMixins` **[NEW P2-T03]** | every mixin member resolves |
| G-jar | `sh ./gradlew :versions:$MC:verifyArtifact` **[NEW P2-T04]** | exit 0 |
| G-core | `rg -n 'import (static )?(net\.minecraft\|com\.mojang\|net\.fabricmc\|org\.lwjgl\|org\.spongepowered)' core/src` | no output |

The `runClient` gates need a display and GPU. Without one, stop and report BLOCKED; never mark them passed.

### Order and parallelism

"Parallel" means the tasks own disjoint files and may run at once in separate worktrees. Anything not listed as parallel is sequential.

| Phase | Sequence | Parallel groups | Checkpoint |
|---|---|---|---|
| P0 | any time before P1-T05; T03 before P1-T04 | T01, T02, T03, T04, T05 all parallel | CP0: fixes landed, T01 live |
| P1 | T01 then T05; T02 then T03 then T04; all before P2 | {T01} with {T02, T03, T04} | CP1: baseline frozen |
| P2 | T01 first | then T02, T04, T05; T03 after T02; T06 after T03 and T04 | CP2: one 26.3 jar from the new layout |
| P3 | T01, T02 first; then sweep lane T03, T04, T05; then draw lane T06, T07, T08; then T09, T11, T12, T16 | T10, T13, T14, T15 beside the lanes (rules in each task) | CP3: no game types in core-bound code, cycle gone |
| P4 | T01, T02, T03, T04 in order | none | CP4: core compiled without Minecraft |
| P5 | T01, T02, then T03 | T03 sub-tasks: T04 beside T03; T05, T06 last | CP5: two targets |
| P6, P7 | T01, T02, T03 | P6 and P7 may overlap only after CP5, one owner per `mc/` directory | CP6, CP7 |
| P8 | T01, T02, T03, T04, T05 | none | CP8: five targets |
| P9 | T01 then T02 then T03 then T04 | P9 may run beside P2 to P8 | CP9: first multi-jar release |

No release with more than one jar may happen before CP9.

---

## P0 - Fixes outside the migration (separate commits)

### P0-T01 Stop the updater serving an incompatible jar (urgent)
- **Objective:** `/updater/check` never returns a jar for another Minecraft version.
- **Prerequisites:** access to `RealFascinated/Alumite-API` (branch `master`, not checked out locally); owner approval to push, which deploys via Coolify.
- **Files:** that repo: `src/service/updater/index.ts`, the controller query schema, a new test.
- **Changes:** derive the Minecraft version from `version` up to the last `-`; accept no `minecraft` query parameter. Read `GET /repos/{repo}/releases?per_page=100` (skip drafts and prereleases, at most 3 pages) instead of `/releases/latest`. Choose the newest release with a jar named `alumite-<mc>-<sha>.jar` for exactly that `<mc>`. No match or no derivable version: `upToDate: true`, `downloadUrl: null`. Delete the "any jar" fallback.
- **Constraints:** response shape stays parseable by released clients; no database or auth change.
- **Guidance:** clone into a new directory under `$TMPDIR` or the owner's projects folder. Keep the 5 minute cache; unauthenticated GitHub allows 60 requests per hour.
- **Result:** 26.1.2 clients are offered only 26.1.2 jars.
- **Verify:** the repo's own test and build scripts; after deploy `curl 'https://alumite-api.fascinated.cc/updater/check?version=26.1.2-9eb620d'`, then the same for `26.3-85ac389`, `dev`, and no parameter.
- **Accept:** the 26.1.2 call never returns a `26.3` asset; `dev` returns `upToDate: true`.
- **Depends:** none. Blocks any release change (P2-T01, P9).
- **Failure modes:** last 26.1.2 jar falls outside 3 pages (client gets `upToDate`, acceptable); rate limit; already-broken users need the `*.jar.old` backup (non-Windows) and a release note.

### P0-T02 Fix culled-entity tick drift on 26.3
- **Objective:** throttled culled entities do the same common work as vanilla.
- **Prerequisites:** 26.3 sources available (minecraft-src MCP).
- **Files:** `$SRC/mixin/clientlevel/ClientLevelMixin.java`.
- **Changes:** on the throttled path call `Entity.commonTick()` instead of the manual `setOldPosAndRot()` and `++tickCount`.
- **Constraints:** no other behaviour change; keep the Warden heartbeat and tick interval.
- **Guidance:** read `ClientLevel.tickNonPassenger` and `Entity.commonTick` first; confirm `commonTick` covers `invulnerableTime` and client interpolation and does not run the expensive tick.
- **Result:** culled entities no longer freeze invulnerability time and interpolation.
- **Verify:** G-build, G-smoke, `scripts/perf-gate.sh HEAD WORKTREE 3 --world full --turbo-check`.
- **Accept:** gate passes, Turbo-on still at least 2% faster where checked.
- **Depends:** none. P6, P7, P8 must keep the old form in their older variant.
- **Failure modes:** `commonTick` does more than expected and removes the Turbo gain; report before shipping.

### P0-T03 Persist the three unsaved sub-settings
- **Objective:** death waypoint colour, block outline colour and block colour survive restart.
- **Prerequisites:** none.
- **Files:** `$SRC/systems/modules/impl/waypoint/WaypointsModule.java`, `$SRC/systems/modules/impl/blockoutline/BlockOutlineModule.java`.
- **Changes:** also register `deathColor`, `outlineColor`, `blockColor` with `addSetting`.
- **Constraints:** setting ids unchanged; no migration (nothing was ever stored).
- **Guidance:** `SettingsJsonCodec` only walks the `addSetting` list. Check the settings screen does not then show each colour twice; if it does, fix serialisation to include sub-settings in `SettingsJsonCodec` instead.
- **Result:** three values appear in the profile JSON.
- **Verify:** G-build; in client change each colour, restart, check `run/config/alumite/profiles/*.json`.
- **Accept:** values restored; one UI row each.
- **Depends:** none. Before P1-T04 so fixtures contain them.
- **Failure modes:** duplicate UI rows.

### P0-T04 SDL text input and shortcuts
- **Objective:** typing and Ctrl shortcuts work on 26.3.
- **Prerequisites:** a client with a display.
- **Files:** `$SRC/gui/node/input/TextInputNode.java`, `TextInputHandler.java`, `$SRC/gui/core/input/UiFocusManager.java`, key translation where `KeyEvent` becomes a `UiEvent`.
- **Changes:** first reproduce: (a) type in any Alumite text field; (b) Ctrl+Z/Y/A/C/X/V on a non-QWERTY layout. Only if reproduced: start and stop text input through `Minecraft.textInputManager()` on focus change; match shortcuts on `KeyEvent.shortcutKey()`.
- **Constraints:** if neither reproduces, change nothing and report that.
- **Guidance:** stop text input on screen close as well as on blur.
- **Result:** bug fixed or recorded as not reproducible.
- **Verify:** G-build, G-smoke, the two manual steps.
- **Accept:** both steps behave as in vanilla text fields.
- **Depends:** none. P3-T05 keeps this behaviour behind the contract.
- **Failure modes:** IME left active after closing a screen; reproduction impossible headless (report BLOCKED).

### P0-T05 Ship LICENSE in the jar
- **Objective:** the jar contains the licence.
- **Prerequisites:** none.
- **Files:** `build.gradle`.
- **Changes:** `from("LICENSE")` becomes `from("LICENSE.txt")`, keeping the rename suffix.
- **Constraints:** nothing else.
- **Guidance:** third-party notices are out of scope here (P9-T03).
- **Result:** licence file inside the jar.
- **Verify:** G-build; `unzip -l build/libs/alumite-*.jar | rg LICENSE`.
- **Accept:** one match in the main jar.
- **Depends:** none. Before P2-T01.
- **Failure modes:** none expected.

---

## P1 - Safety net

### P1-T01 Dependency bump on the current project
- **Objective:** baseline on the dependency versions the migration will ship.
- **Prerequisites:** network.
- **Files:** `gradle.properties`, `build.gradle`, `libs/`.
- **Changes:** `fabric_version=0.170.0+26.3`; replace the Iris jar with `1.12.3+mc26.3` (Modrinth version id `fvZhQOqk`, SHA-256 `b05f37e8820296bdfcedd79951bc2ed47703289a9c6752d41ec2b533423b15b9`).
- **Constraints:** Adventure stays `7.2.0` on 26.3; no Loom or Gradle upgrade.
- **Guidance:** download into a new empty directory, verify the hash, then move into `libs/`. Update the jar in `run/mods` if one is used for dev.
- **Result:** project builds and runs on the matrix versions.
- **Verify:** G-build, G-smoke (with and without a shader pack under Iris).
- **Accept:** both pass.
- **Depends:** none. Blocks P1-T05.
- **Failure modes:** Iris API change breaks compile; Sodium in `run/mods` too old for the new Iris (needs `>=0.9.3`).

### P1-T02 JUnit in the current module
- **Objective:** unit tests can exist before the split (D19).
- **Prerequisites:** none.
- **Files:** `build.gradle`, `gradle.properties`, new `src/test/java`, `src/test/resources`.
- **Changes:** add JUnit 5 and `net.fabricmc:fabric-loader-junit:${loader_version}`; `useJUnitPlatform()`; one real test (`Setting` value round trip).
- **Constraints:** test dependencies never reach the jar.
- **Guidance:** tests that need registries call `SharedConstants.tryDetectVersion()` and `Bootstrap.bootStrap()` once in a shared helper.
- **Result:** `sh ./gradlew test` works; `build` runs it.
- **Verify:** G-build, G-test.
- **Accept:** the test runs and fails when its expectation is broken.
- **Depends:** none. Blocks P1-T03.
- **Failure modes:** mixins applied under the test loader and failing; `run/` picked up as the test working directory (set a temporary one).

### P1-T03 Explicit module ids
- **Objective:** persisted keys no longer depend on class names (D16).
- **Prerequisites:** P1-T02.
- **Files:** `$SRC/systems/modules/Module.java`, `ModuleRegistry.java`, all 39 module and widget classes, new test.
- **Changes:** enum `ModuleId` next to `Module`, one constant per module holding today's persisted key; `Module` and `HudHostModule` take it; delete `idFromModuleClass`; fail registration on a duplicate id.
- **Constraints:** values exactly: `scoreboard statuseffects movement titles chat zoom freelook tab vibrancy blur hurtcam bossbar inventorytweaks hypixel fogcustomizer fpswidget cpswidget tpswidget systemcpuusagewidget clockwidget dayscounterwidget memorywidget coordinateswidget pingwidget armor wawlawidget timechanger blockoutline soundfilter particlefilter speedwidget reachwidget fullbright itemtooltip containerpreview waypoints worldsize music mcutils` (`Widget` is not stripped). HUD panel ids unchanged: `ping bossbar movement process_memory system_cpu clock armor_hud wawla fps coordinates scoreboard mcutils cps reach speed days tps status_effects`.
- **Guidance:** keep the class-keyed lookup map. `ModuleIcons` and scroll ids keep using the same strings. No per-version subclasses.
- **Result:** golden tests for 39 module ids (D1) and 18 panel ids (D2).
- **Verify:** G-build, G-test, G-smoke.
- **Accept:** tests pass; an existing `run/config/alumite` profile loads with all settings intact.
- **Depends:** P1-T02. Blocks P1-T04.
- **Failure modes:** a typo silently resets a module's settings (golden test guards); module construction impossible in a unit test (assert against the ids written to a fixture profile instead).

### P1-T04 Config fixtures
- **Objective:** real data written by the pre-migration build is checked in.
- **Prerequisites:** client with a display.
- **Files:** new `src/test/resources/fixtures/26.3/`, new tests.
- **Changes:** capture `config.json`, one profile with every module and panel touched (non-default values), `waypoints.json` with a death waypoint, `chat_history.jsonl`; add D3 (load and save leaves semantically equal JSON) and D14 (corrupt files are quarantined).
- **Constraints:** never copy `alumite_sessions/`, tokens, real server addresses or real chat; hand-edit to placeholders. The session-file case (D18) uses a synthetic file.
- **Guidance:** produce the data in a clean run directory.
- **Result:** fixtures usable by P3-T13.
- **Verify:** G-test; `rg -i 'token|refresh|bearer' src/test/resources/fixtures` is empty.
- **Accept:** D3 and D14 pass.
- **Depends:** P0-T03, P1-T03.
- **Failure modes:** repositories too coupled to `Minecraft` to run in a test (pass a directory `Path` in; minimal seam only).

### P1-T05 Frozen performance and screenshot baseline
- **Objective:** a fixed reference for every later comparison.
- **Prerequisites:** P1-T01 done, idle machine with display, ImageMagick for comparison.
- **Files:** new `scripts/shots-compare.sh`; output kept outside git in a local directory (reports and PNGs; never committed).
- **Changes:** write `shots-compare.sh <golden> <candidate>`: per PNG `compare -metric AE`, exit 1 on any missing file or differing count above a `--tolerance` flag. Record: coverage output, 3-launch full world report (`scripts/perf-history.sh 3 --world full`), micro report (`-Dalumite.perf.run=baseline`), allocation run, `scripts/perf-deep.sh 5 10`, UI shots. Note the baseline commit SHA.
- **Constraints:** no code change to the mod; baseline is never regenerated to hide a regression.
- **Guidance:** run shots twice and set the tolerance from the run-to-run noise; list scenes that are inherently animated.
- **Result:** CP1.
- **Verify:** `scripts/shots-compare.sh` on two shot runs of the same commit exits 0.
- **Accept:** reports, shots and SHA recorded.
- **Depends:** P1-T01, P1-T03. Blocks P2.
- **Failure modes:** perf noise of 10 to 40% per launch (use 3+ launches); animated scenes; world-run differences between machines (always compare on one machine).

---

## P2 - Build skeleton

### P2-T01 build-logic, `versions/26.3`, near-empty `core`
- **Objective:** the D1 layout builds one 26.3 jar identical in content to today's.
- **Prerequisites:** CP1; P0-T01 live; no other branch in flight touching `src/`.
- **Files:** `settings.gradle`, `build.gradle`, `gradle.properties`, new `build-logic/`, `core/`, `versions/26.3/`, `versions/targets.json`, `.github/workflows/create-release.yml`, `.gitignore`.
- **Changes:** `git mv src versions/26.3/src` in its own commit before edits. Convention plugins `alumite.core` (`--release 21`), `alumite.mc-common`, `alumite.mc` and (unused until P8) `alumite.mc-remap`. Core classes merged into `jar` (D5). Per-version `gradle.properties` holds `fabric_version`, `adventure_version`, `iris_version`, `mc_dirs`. `targets.json`: `[{"project":"26.3","minecraft":["26.3"],"java":25}]`; the Java release comes from its `java` field; drives `settings.gradle` and `depends.minecraft`; `-Pmc=26.3` limits the build. Template `depends.minecraft`, `depends.java`, `depends.fabricloader >=0.20.1` and mixin `compatibilityLevel`. Forward `alumite.perf.*` and `alumite.perf.lowEnd` to `runClient` from the convention plugin. Point the release workflow at `:versions:26.3` with jar name `alumite-26.3-<sha>.jar`, one jar only, trigger paths `core/**`, `mc/**`, `versions/**`, `build-logic/**`, `**/*.gradle`, `gradle.properties`.
- **Constraints:** no Java source edit; package and mod id unchanged (D6); no `shared`, `api` or `platform` module; duplicate classes or resources fail the build.
- **Guidance:** start from the verified Gradle files in `research/05-gradle-prototype.md` (rename `demo` to `alumite`, `shared` sources do not exist). Declare `inputs.files` for the merged core. Include the Fabric repository in root `pluginManagement` for the included build. Developers' `run/` moves to `versions/26.3/run`.
- **Result:** `:versions:26.3:build` produces the shipping jar.
- **Verify:** G-build, G-test, G-core; `sh ./gradlew -Pmc=26.3 build`; compare `unzip -l` entry lists of old and new jar; `:versions:26.3:runClient` with the G-smoke flags; G-cov.
- **Accept:** entry lists equal apart from intended metadata; client loads a world; workflow YAML still uploads exactly one mod jar.
- **Depends:** CP1, P0-T01, P0-T05. Blocks everything later.
- **Failure modes:** release silently stops (path filter) or uploads a sources or core jar the old backend could pick; access to `rootProject.projectDirectory` breaking isolated projects; datagen output path; lost `run/` worlds.

### P2-T02 Scripts take a target
- **Objective:** every script works on one named target.
- **Prerequisites:** P2-T01.
- **Files:** `scripts/*.sh`, new `scripts/smoke.sh`, `PerfComparison.java`, `spark-dump.sh`.
- **Changes:** add `--target <mc>` (required) to all; use `:versions:<mc>:` tasks, `versions/<mc>/run`, per-target history and log names, `build/ui-shots/<mc>`. `smoke.sh` runs the `quick` scenario and exits non-zero unless the G-smoke pass rule holds. `PerfComparison` refuses reports with different `gameVersion`.
- **Constraints:** no unqualified `runClient` (it would launch every target).
- **Guidance:** `perf-compare.sh` compares refs that have the new layout; the pre-migration numbers are the stored P1-T05 JSON, so add no dual-layout code.
- **Result:** commands in section 0 work.
- **Verify:** `scripts/smoke.sh --target 26.3`; G-shots; `scripts/perf-gate.sh --target 26.3 HEAD HEAD 1 --world quick`.
- **Accept:** all three run; a fake `FAILED` line makes smoke exit 1.
- **Depends:** P2-T01. Parallel with T03, T04, T05.
- **Failure modes:** Gradle exit status ignored (grep the log); shared `$TMPDIR` names colliding.

### P2-T03 Mixin verification (static and runtime)
- **Objective:** a missing target fails before a player sees it (D19).
- **Prerequisites:** P2-T01.
- **Files:** `build-logic/` (new task and checker), per-version fingerprint file, perf suite entrypoint for the audit.
- **Changes:** `verifyMixins`: ASM check of each compiled mixin against that target's named jar (targets, shadows, accessors, invokers, injector selectors, `INVOKE` targets and ordinals, `@Local`, referenced game members). Store a bytecode fingerprint of the target methods of replacement hooks (`ModelPartChildrenMixin`, `GlyphRenderStateMixin`, `GlobalSettingsUniformMixin`, `BlockModelRenderStateMixin`); a change fails until re-reviewed. Runtime: with `-Dalumite.perf.mixinAudit=true` **[NEW]** call `MixinEnvironment.getCurrentEnvironment().audit()` during the perf run and print `FAILED` on error; `smoke.sh` sets it.
- **Constraints:** `required: true` and `defaultRequire: 1` stay; no `require = 0`; no config plugin version checks.
- **Guidance:** method in `research/02-mixins.md` sections 2 and 9. Reuse `MixinCheck.java` from `/mnt/data/liam/claude/temp/alumite-mv/mixins/` if it still exists, else write it from that description. `check` depends on `verifyMixins`.
- **Result:** 69/69 pass on 26.3.
- **Verify:** G-mixins, G-build, `scripts/smoke.sh --target 26.3`; break one selector locally and confirm both checks fail.
- **Accept:** as above, break reverted.
- **Depends:** P2-T01; runtime part also P2-T02.
- **Failure modes:** checker false positives on wildcard or lambda selectors; audit untested in this project (if it cannot run, report it, do not drop it silently).

### P2-T04 Artifact verification
- **Objective:** a bad jar fails the build.
- **Prerequisites:** P2-T01.
- **Files:** `build-logic/`.
- **Changes:** `verifyArtifact` checks: `fabric.mod.json` id `alumite`, version equals the build property, `depends.minecraft` equals `targets.json`, `depends.java` present; class major at most 65 (1.21.11) or 69 (26.x) including nested jars; every mixin class and entrypoint exists; mixin `compatibilityLevel` suits the target; core classes present once; nested jars present; LICENSE present; exactly one publishable jar. Also assert the only `debug/perf` classes in the jar are `PerfMode` and `core/{NanoSamples,PerfAllocation,PerfProbe,PerfStartup}` (plus their nested classes) once P3-T15 is done; for 1.21.11 that game references are intermediary.
- **Constraints:** read the jar only; no network.
- **Guidance:** make each rule a separate message.
- **Result:** G-jar.
- **Verify:** G-jar; corrupt `depends` temporarily and see it fail.
- **Accept:** passes clean, fails corrupted.
- **Depends:** P2-T01. Blocks P2-T06, P9-T03.
- **Failure modes:** checking the `-dev` jar instead of the shipped one.

### P2-T05 Maven dependencies, remove `libs/`
- **Objective:** no jar checked into the repo (D9).
- **Prerequisites:** P2-T01; `MAVEN_USERNAME`/`MAVEN_PASSWORD` repo secrets from the owner for publishing.
- **Files:** new `thirdparty/artifacts.json`, `.github/workflows/publish-thirdparty.yml`, `build-logic/`, `versions/26.3/gradle.properties`, `libs/` (delete), `gradle/wrapper/gradle-wrapper.properties`, `gradle/verification-metadata.xml`.
- **Changes:** `workflow_dispatch` only: download Iris by locked hash, extract `net/irisshaders/iris/api/**`, publish `cc.fascinated.thirdparty:iris-api:<iris>+mc<mc>` with LGPL licence and source tag URL to `https://maven.fascinated.cc/releases`, skip existing coordinates. Resolve it with `exclusiveContent`, `compileOnly`. Add `distributionSha256Sum=bafd5ce9cfaea0fbccfdc8439a1ac42fbd4cd9c89dc9a988228d8a2639a58e6c` and verification metadata.
- **Constraints:** never host Sodium or the full Iris jar; never overwrite a version; publishing is an owner-approved action.
- **Guidance:** if publishing fails, use `maven.modrinth:iris:fvZhQOqk` `compileOnly` and report it. Dev runtime mods come from Modrinth Maven into the version `run/mods`.
- **Outcome:** owner override, nothing published: the fallback `maven.modrinth:iris:fvZhQOqk` was used; no `thirdparty/` and no publish workflow.
- **Result:** clean clone builds with an empty `~/.gradle` read-only cache of the repo.
- **Verify:** `sh ./gradlew --refresh-dependencies build`; G-jar.
- **Accept:** `libs/` gone; no jitpack need confirmed by `dependencies` output, then removed.
- **Depends:** P2-T01. Parallel with T02 to T04, but sole editor of `build-logic/` while running if T03/T04 are active (see 05).
- **Failure modes:** publish never tested on this server; verification metadata rejecting Loom-generated artifacts (add `trusted-artifacts`).

### P2-T06 CI checks
- **Objective:** pull requests and `main` run build, tests and verifications.
- **Prerequisites:** P2-T03, P2-T04.
- **Files:** new `.github/workflows/build.yml`.
- **Changes:** Java 25 matrix from `targets.json`, `fail-fast: false`: `:core:test`, `:versions:$MC:build verifyMixins verifyArtifact`.
- **Constraints:** no client launch in CI (D20); `contents: read`.
- **Guidance:** read the matrix in a `prepare` job; P9-T03 reuses it.
- **Result:** CP2.
- **Verify:** workflow run on the branch after the owner pushes.
- **Accept:** green; a broken test turns it red.
- **Depends:** P2-T03, P2-T04.
- **Failure modes:** codemc snapshot outage; cold Loom cache time.

---

## P3 - Seams inside `versions/26.3`

Rules for all P3 tasks: behaviour and persisted data unchanged; constructor injection, no new singleton, `ServiceLoader` or reflection; no allocation added on per-frame, per-entity or per-particle paths. Every task ends with G-build, G-test, G-smoke; "full gates" adds G-cov, G-shots against the P1 baseline and G-perf against the baseline commit.

### P3-T01 Cycle meter and JDK replacements
- **Objective:** measure the dependency cycle; remove trivial game maths and Java 22 syntax from core-bound code.
- **Prerequisites:** CP2.
- **Files:** new `scripts/dependency-cycle.py`; `$CORE/common` (`Argb`); all `Mth.`/`ARGB` users outside `renderer/` and `mixin/`, plus every `Mth.clamp` call inside them; `Client`, `TextureManager`, `ItemStackSizeCalculator`, `ActionsOverlay`; parity test.
- **Changes:** script (from `jdeps -verbose:class` plus a source scan, since constants are inlined) prints the largest strongly connected component and files naming game packages. `Mth.clamp` to `Math.clamp`, `floor/ceil/lerp` to JDK forms; copy `hsvToRgb`, `lerpDiscrete`, `srgbLerp` into core; rename `_`.
- **Constraints:** `Math.clamp` throws when `min > max` or bounds are NaN: check every computed-bound call. Do not use `Color.HSBtoRGB` (rounding differs). No generic `MathUtil.clamp`.
- **Guidance:** parity test compares core helpers with vanilla on random input including edge values.
- **Result:** the 26.3 meter measured 268 top-level classes in the largest component both before and after P3-T01. The number of production sources naming game packages fell from 293 to 279.
- **Verify:** full gates; `python3 -I scripts/dependency-cycle.py` after building **[NEW this task]**; `(cd "$SRC" && rg 'net\.minecraft\.util\.(Mth|ARGB)' -g '!renderer/**' -g '!mixin/**')` prints nothing; `rg 'Mth\.clamp' "$SRC"` prints nothing.
- **Accept:** parity test green; no `_` left in core-bound files.
- **Depends:** CP2. Before T03.
- **Clamp compatibility:** `UiScale.computeScreenScale` already floors the snapped scale at 1, so `Math.min` preserves vanilla's cap even when `guiScale < 1`. Slider bounds come from callers, so the slider paths retain vanilla's comparison for inverted or NaN bounds. The other computed bounds come from text lengths, nonnegative layout extents and scroll ranges, ordered world heights, or retry backoff below the delay cap.

### P3-T02 Core contracts and value types
- **Objective:** every contract exists before any consumer changes (D10 to D15).
- **Prerequisites:** CP2.
- **Files:** `$CORE/platform/{gui,input,client,environment,capability}/`, matching test packages, `core/build.gradle`. Use the type assignments in [architecture § E.1](01-architecture.md#e1-how-the-three-kinds-of-code-talk).
- **Changes:** add, with Javadoc: `AssetId(namespace, path)`; `TextureRef`, `SpriteRef`, `TextLine { int width(); String plain(); }`, `ItemIcon { boolean isEmptyIcon(); }`; `GuiCanvas`, `TextService`, `GuiAssets` as in `research/03` section 5.2; `Key { UNKNOWN, ESCAPE, ENTER, NUMPAD_ENTER, SPACE, TAB, BACKSPACE, DELETE, LEFT, RIGHT, UP, DOWN, HOME, END, PAGE_UP, PAGE_DOWN, A, C, F, V, X, Y, Z }`, `PointerButton { LEFT, RIGHT, MIDDLE, OTHER }`, `InputBinding(String name)`, core modifier bit constants; `Keybinds`, `BindingHandle { isDown(); bind(InputBinding); label(); isDefault(); reset(); }`; `Translator { String translate(String key, Object... arguments); boolean has(String key); int generation(); String language(); }`; `WindowMetrics { framebufferWidth, framebufferHeight, guiScale, guiScaledWidth, guiScaledHeight, pointerX, pointerY, pointerGrabbed }`; `Clipboard { String read(); void write(String text); }`; `BuildInfo`, `ModInstall`, `MainThread`, `SoundControl`, `TextureSink`, `SessionService`, `PlayerActions`, `ClientView`, `PlayerView`; `WorldIdentity`, `CameraControl`, `ShaderPackStatus`, `ChatDecorator`, `ResourceProbe`, `Desktop`, `Capability { ENTITY_CULLING, ENTITY_TICK_SKIP, BLOCK_MODEL_CACHE, ASYNC_PARTICLE_TICK, PARTICLE_CULLING, WEATHER_CACHE, BACK_FACE_CULLING, IRIS_INTEGRATION }`, `PlatformCapabilities { Optional<String> unavailableReason(Capability capability); default supports }`. `core` gets `adventure-api:4.25.0` and test runs on 4.26 and 5.2.
- **Constraints:** no game types; signatures take primitives or handles; no varargs or builders on draw paths. Tasks that need contracts naming types still in `versions/26.3` declare them there under `...fascinatedutils.platform.gui` for screens (`UiScreen`, `Screens`) and `...fascinatedutils.platform.client` for game-state views. Keep these subpackages when moving the contracts to core in P4.
- **Guidance:** reason strings are translation keys. Do not implement anything here.
- **Result:** compiled contracts in core.
- **Verify:** G-build, G-test, G-core.
- **Accept:** core compiles at release 21 with no Minecraft on its classpath.
- **Depends:** CP2. Blocks T03 to T12.
- **Failure modes:** adventure 4/5 source incompatibility (restrict core to the common subset).

### P3-T03 Build info, paths, loggers
- **Objective:** remove `Constants`/FabricLoader/`Client.LOG` taint (reaches 118 classes).
- **Prerequisites:** T01, T02.
- **Files:** `Constants.java`, `client/Client.java`, every `Client.LOG` and `Constants` user, `ModConfig`, `Updater`, the turbo systems and their callers, and the indirect consumers and startup wiring for build info and paths (including `AlumiteHttpClient`, HUD and settings screens, chat history, waypoints, and perf reports).
- **Changes:** `BuildInfo` and data-root `Path`s injected; per-class SLF4J loggers; move `Client.TURBO_*` next to the turbo systems.
- **Constraints:** data root stays `<configDir>/alumite`.
- **Guidance:** mechanical; one change per concern.
- **Result:** no core-bound import of `client.Client`.
- **Verify:** standard; `rg 'import .*client\.Client;' $SRC` lists only platform-bound files.
- **Accept:** as above.
- **Depends:** T01, T02. Sweep lane: before T04.
- **Failure modes:** static initialisation order changing at startup.

### P3-T04 Translator, asset ids, Adventure text
- **Objective:** core-bound code names no `I18n`, `Language`, `Identifier` or vanilla `Component`.
- **Prerequisites:** T03.
- **Files:** `Setting`, `SettingCategory`, `Module` and restrictions, HUD panels, screens, `ModUiTextures` users, `en_us.json` untouched.
- **Changes:** replace with `Translator`, `AssetId`, Adventure `Component`; search caches keyed on `Translator.generation()`.
- **Constraints:** translation keys unchanged; game-authored text (scoreboard, boss bar, tooltip, chat) stays native behind `TextLine`, converted on change only.
- **Guidance:** adapters live in `versions/26.3` under `platform`.
- **Result:** those imports gone from core-bound files.
- **Verify:** full gates. Report `dependency-cycle.py` and separately scan the core-bound classes in [the inventory](02-class-inventory.md) for these imports. The cycle meter reports any game-package reference by source file and does not identify individual imports or distinguish the platform portions of split classes.
- **Accept:** no imports of these types in core-bound code; shots match.
- **Depends:** T03. Before T05.
- **Failure modes:** MiniMessage/Adventure conversion losing font, shadow or colour; per-frame conversion adding allocation.

### P3-T05 Input types, keybinds, clipboard, text input
- **Objective:** core never holds a native key code (D12).
- **Prerequisites:** T04.
- **Files:** `gui/core/input/**`, `gui/node/input/**`, `KeybindNode`, `KeybindSetting`, `KeybindsWrapper`, `Settings`, `ZoomModule`, `FreelookModule`, `WaypointsModule`, `MouseClickRateTracker`, `MovementModule`, `ChatScreenMixin`, `MouseHandlerMixin`, `AbstractContainerScreenMixin`; router tests; new per-version table test.
- **Changes:** `UiEvent.KeyPress(Key key, Key shortcut, int modifiers, InputBinding binding)`, `PointerPress(float x, float y, PointerButton button)`; 26.3 key table translates at the mixin and screen boundary; bindings and defaults by stable name (`key.keyboard.c`); explicit text-input start and stop on focus change.
- **Constraints:** `options.txt` names unchanged; all keybinds always registered (D15); no `InputConstants` constant in core-bound code (javac inlines it).
- **Guidance:** `key` is physical (navigation), `shortcut` is `shortcutKey()`. Keep P0-T04 behaviour.
- **Result:** input is version neutral.
- **Verify:** full gates; in client: type, paste, Ctrl+Z, capture a keyboard and a mouse bind, drag a slider, Esc.
- **Accept:** table test maps every `Key` and button and round-trips names.
- **Depends:** T04, P0-T04.
- **Failure modes:** mouse button numbers (1/2/3 on SDL); modifier bits; stuck captured button.
- **26.3 details:** the vanilla Right Shift name is `key.keyboard.right.shift`. Pointer press and release also carry an `InputBinding` because categorizing side buttons as `OTHER` loses the identity needed for binding and matching releases. Ctrl/Command word navigation and deletion use the physical key. The old text handler compared the layout-aware SDL keycodes with physical scancodes for those operations.

### P3-T06 Text, asset and item handles
- **Objective:** nodes use `TextLine`, `TextureRef`, `SpriteRef`, `ItemIcon`.
- **Prerequisites:** T05.
- **Files:** `gui/**` nodes, `AlumiteGuiRenderer`, `renderer/text/**`, `ItemStackNode`, `TextureNode`, `SpriteNode`, `TextureManager`, new duck mixin for `ItemStack`.
- **Changes:** implement `TextService`, `GuiAssets`; `ItemStack` implements `ItemIcon` by mixin; handle resolution cached until resource reload; item decorations move into the backend.
- **Constraints:** no per-draw lookup or wrapper (D11); one handle implementation per jar.
- **Guidance:** cast to the native type only inside the backend.
- **Result:** draw API free of game types except inside the renderer implementation.
- **Verify:** full gates; F3+T then screenshots.
- **Accept:** no allocation increase in `ui.render`/`hud.render` sections.
- **Depends:** T05. Before T07.
- **Failure modes:** stale handles after resource reload; new mixin without fingerprint or coverage entry.
- **26.3 details:** the backend already draws count, durability and cooldown overlays. This task moves count overflow and holder selection there too. The item duck and sprite invokers use static member verification and runtime coverage. The fingerprint gate covers replacement hooks with injection targets. MiniMessage handles reuse vanilla's prepared glyphs when draw inputs match. Resource reload invalidates the prepared state, and obfuscated glyphs keep their per-draw preparation.

### P3-T07 `GuiCanvas` under `AlumiteGuiRenderer`
- **Objective:** one narrow 2D boundary under all GUI and HUD code.
- **Prerequisites:** T06.
- **Files:** `gui/render/AlumiteGuiRenderer`, `renderer/**`, `ToastManager`, `HudManager`, `UiOverlay` users, vertex-output tests.
- **Changes:** renderer calls `GuiCanvas`; clip, alpha and transform stacks stay in the renderer; split render states into shared geometry base classes plus thin `GuiElementRenderState` shells; reuse one renderer per host and `rebind` it.
- **Constraints:** batching identical: one element per shape or text run, one rounded-rect pipeline with `TextureSetup.noTexture()`, shared pose copy, one stratum per frame. No second production canvas implementation in the jar.
- **Guidance:** record element and draw counts per scene with `HudFrameProfiler` before editing. Tests with fake canvases run in separate JVM forks.
- **Result:** `gui/` draws only through contracts.
- **Verify:** full gates; byte-for-byte vertex tests for rect, ring, textured, glyph run.
- **Accept:** element and draw counts equal baseline; no perf or allocation regression.
- **Depends:** T06. Before T08.
- **Failure modes:** silent batching loss; scissor or paint-order change; blur/vibrancy order.

### P3-T08 Screens and window metrics
- **Objective:** core never holds a `Screen`.
- **Prerequisites:** T07.
- **Files:** `gui/screens/**` (about 10 screens), `RootScreen`, `WidgetScreen`, `ActionsOverlay`, `Settings`, `UiScale`, HUD element registration, `PauseScreenMixin`, `JoinMultiplayerScreenMixin` (open and close through `Screens`).
- **Changes:** `UiScreen` and `Screens { open; close; isOpen; setTextInputActive }` exactly as in `01-architecture.md` E.4, `HostScreen extends Screen` owning the `UiScreen` and parent; `UiScale` as an instance over `WindowMetrics`, keeping cached computation; split HUD element registration from `HudManager.renderHud(canvas, width, height, deltaSeconds)` using real-time delta.
- **Constraints:** same Esc and parent-return behaviour, including from the vanilla pause menu; animations run while paused.
- **Guidance:** only `HostScreen` knows how to set a screen (differs at 26.2).
- **Result:** screens are version-neutral.
- **Verify:** full gates; open every screen from title and pause menus and back out.
- **Accept:** as above; paused toast still animates.
- **Depends:** T07.
- **Failure modes:** narration or `isInGameUi` differences; `UiHost` not disposed.

### P3-T09 Game-state views
- **Objective:** HUD panels, widgets and modules have no `Minecraft`.
- **Prerequisites:** T08.
- **Files:** `systems/hud/**`, `systems/modules/impl/**/hud`, Wawla, `ContainerPreviewModule`, inventory tweaks, accessor mixin callers, `ChatModule`/`ChatHistory`, `ChatScreenMixin` (reach chat through `ChatLog`), `Alumite`, `AlumiteAuthManager`, `MusicModule`, `VibrancyModule`, `WaypointRepository`, `FreelookModule`, `AutoGG`, `ModuleIcons`, screenshot screens.
- **Changes:** implement `ClientView`, `PlayerView`, `PlayerActions`; implement `SessionService`, `SoundControl`, `MainThread`, `WorldIdentity`, `CameraControl`, `ShaderPackStatus`, `ResourceProbe`, `Desktop`; add `SidebarView`, `BossBarView`, `StatusEffectView`, `EquipmentView`, `TargetProbe` with `hashInto(signature)` plus `read()` called only on change; `ChatLog { refresh(); removeNewest(); }`; accessor mixins used only by platform adapters.
- **Constraints:** per-frame work does not grow; no entity wrappers.
- **Guidance:** one view per change; the module list and verdicts are in `research/01` section 7. Disjoint views may run in parallel.
- **Result:** game reads live behind narrow ports.
- **Verify:** full gates.
- **Accept:** HUD shots equal; scoreboard and boss bar update live.
- **Depends:** T08.
- **Failure modes:** missing an input in `hashInto` gives a stale panel.
- **Outcome (26.3):** `ChatLog` (`refresh`, `removeNewest`, `newestIs`, `addDirect`, `addSessionMarker`) reaches the chat component through `MinecraftChatLog`, the only cast to `ChatComponentAccess`. `ChatModule`, `ChatHistory` and `HypixelModule` and `ModuleRestriction` read game state through `ClientView`/`SessionService`. `ChatModule` mention names come from `SessionService.username()`.
- **Stays platform (26.3), with why:**
  - `ChatSearch`, `ChatScreenMixin`: install a vanilla `ChatComponent` visible-message filter over `GuiMessage`; they move when chat search gets a filter port on `ChatLog`.
  - `MinecraftChatHistoryText`: `ComponentSerialization` codec for saved history.
  - `ContainerPreviewModule`: builds tooltips from `ItemStack` components, including the ender-chest read; research/01 §7 "mostly platform".
  - `InventoryTweaks` (`AutoSwapTool`, `QuickMove`, `ScrollMove`, `SlotClickAction`): `ContainerInput`, `Slot`, `ItemStack` and `gameMode.handleContainerInput`; research/01 §7 "mostly platform".
  - `ChatComponentAccess` and its mixins: used only by `MinecraftChatLog`, the chat perf tests and `ChatComponentMixin`.
- **Wawla probe:** `MinecraftTargetProbe` compares the entity name and extension lines each frame, as the panel did before the probe cached them, so renames and new extension state still change the panel.

### P3-T10 Turbo and texture seams
- **Objective:** culling, particle, weather and texture policy compile without game types.
- **Prerequisites:** T02, T03.
- **Files:** `common/culling/**`, `systems/turbo*/**`, `systems/texture/**`, related mixins.
- **Changes:** inject `BooleanSupplier` for "in world" and pause; `FrustumView` implemented by the frustum accessor; `CulledParticleIterator` generic over `Cullable`; `ColumnTable` takes `long gameTime` and a level identity; block model cache stays wholly platform; decode stays in mc and `TextureSink` receives ready images.
- **Constraints:** cull thread only reads snapshots and writes `volatile` flags and restores visibility on exit; never two threads of a kind; async particle tick awaited before extraction, `setLevel`, `clearParticles`, `countParticles`; off-thread sounds reposted; local player never replaced; both `Level.random` and `ParticleEngine.random` thread safe.
- **Guidance:** add core stress tests for `CullSnapshotBuffers` and `AsyncParticleTicker.await`.
- **As built:** both classes stay in `versions/26.3` until P4, so their stress tests are in `versions/26.3/src/test` and move to `core` with them.
- **Result:** turbo policy is portable.
- **Verify:** full gates with `--turbo-check`; `scripts/perf-deep.sh --target 26.3 5 10`.
- **Accept:** Turbo on beats off by at least 2% as before; soak clean.
- **Depends:** T02, T03. Parallel with sweep and draw lanes; touches only the files listed here.
- **Failure modes:** intermittent particle crashes; added interface call per entity.

### P3-T11 Platform record, injection, capabilities
- **Objective:** the entrypoint builds `Platform` and passes it down.
- **Prerequisites:** T09, T10.
- **Files:** `Client`, `AlumiteMod`, `ModuleRegistry`, `Settings`, `HudManager`, `ModConfig`, `FascinatedEventBus`, settings UI, `en_us.json`.
- **Changes:** create the `Platform` record as in `01-architecture.md` E.1; rename the client entrypoint to `minecraft/AlumiteClient`; delete `AlumiteMod`, `DataGenerator`, their `fabric.mod.json` entrypoints and `configureDataGeneration`; remove `*.INSTANCE` back-references; entrypoint constructs implementations and `AlumiteRuntime(platform)`; effective state is `setting && capabilities.supports(...)`; unsupported settings greyed with a translated reason; Orbit lambda factory prefix covers all mod packages.
- **Constraints:** all 39 modules instantiated, stored values untouched, no stubs (D15). A record is not passed around: each class takes only the interfaces it uses. 26.3 supports every capability.
- **Guidance:** mixins reach modules through the registry instance the runtime holds; keep that lookup allocation free.
- **Result:** no shared code constructs a per-version class.
- **Verify:** full gates; unit test with a fake capability set starts no thread for an unsupported one.
- **Accept:** events fire; `dependency-cycle.py` shows no `INSTANCE` cycle.
- **Depends:** T09, T10.
- **Failure modes:** initialisation order (keybinds registered too late); Orbit `NoLambdaFactoryException`.

### P3-T12 Split platform subscribers out of modules
- **Objective:** core-bound modules have no event handlers taking game types.
- **Prerequisites:** T11.
- **Files:** modules subscribing to events with `Minecraft`, `LocalPlayer`, `Camera`, `Packet`, `LevelRenderContext`; `event/impl/**`.
- **Changes:** core events carry core values (`ClientFovEvent(partialTicks, ..., fov)`); platform listeners such as `BlockOutlineSubmitter` read module getters.
- **Constraints:** event order unchanged.
- **Guidance:** `event/impl` types still needing game payloads stay platform-side.
- **Result:** remaining edges of `research/01` section 10 inverted.
- **Verify:** full gates.
- **Accept:** largest component in `dependency-cycle.py` contains no platform-bound file.
- **Depends:** T11.
- **Failure modes:** handler silently not subscribed.

### P3-T13 Preserve unknown and unavailable data
- **Objective:** saving never drops data this build does not know.
- **Prerequisites:** P1-T04.
- **Files:** `Module`, `Setting` subclasses, `SettingsJsonCodec`, `ProfileRepository`, `ConfigRepository`, `FascinatedConfig`, `Waypoint`, `WaypointRepository`; tests D4 to D13, D15 to D17.
- **Changes:** merge known values over a deep copy of the stored document (modules, settings, panels and panel fields, global settings, root fields, waypoint objects). Profile overlay base is the profile being written. `deserializeValue` returns `false` on rejection; the raw value is written back while the setting is still default. A module `version` newer than code is neither applied nor overwritten; a newer `profile_version` is listed but not applied or saved.
- **Constraints:** one format and one read path; schema versions stay independent of Minecraft versions; no schema bump.
- **Guidance:** out-of-range numbers may be clamped and saved. Removing a setting from now on needs an explicit migration.
- **Result:** data round trips between targets.
- **Verify:** G-build, G-test, G-smoke.
- **Accept:** D1 to D18 green.
- **Depends:** P1-T04. Parallel with other P3 tasks except while T04 or T11 edit the same files.
- **Failure modes:** settings leaking between profiles; rejected raw value overwriting a user's new choice.

### P3-T14 Replace mixins with Fabric events
- **Objective:** fewer hooks to port (D17).
- **Prerequisites:** CP2; after T05 and T08 for the files it shares.
- **Files:** `BossHealthOverlayMixin`, `HudMixin` (sidebar and effects hooks only), `ContainerEventHandlerMixin`, `PauseScreenMixin`, mouse hooks of `AbstractContainerScreenMixin`, `SelectWorldScreenMixin`, reach hooks of `MultiPlayerGameModeMixin`, waypoint `LevelRendererMixin`, mixin JSON.
- **Changes:** `HudElementRegistry.replaceElement` (`BOSS_BAR`, `SCOREBOARD`, `MOB_EFFECTS`); `ScreenEvents` and `ScreenMouseEvents`; `AttackEntityCallback`/`UseEntityCallback`; `LevelRenderEvents.COLLECT_SUBMITS`. Replace the pause-menu reflection on `Button.onPress` with `@ModifyArg` on the button's `OnPress`.
- **Constraints:** one hook per change, each behaviour-checked before the old one is deleted. Keep mixins for title scale, chat add, packets, outline colour, death detection, tick profiling.
- **Guidance:** `ScreenMouseEvents` has separate allow and after stages; container drag logic needs both.
- **Result:** fewer mixins, same behaviour.
- **Verify:** full gates, G-mixins; in client: disconnect confirmation, shift-drag, scroll move, hidden bars, reach readout, beams.
- **Accept:** each behaviour matches; coverage list updated.
- **Depends:** CP2.
- **Failure modes:** event ordering differs from the injection point; reflection name breaks under intermediary.

### P3-T15 Perf harness out of release jars
- **Objective:** `debug/perf` is not shipped but still runs in dev (D20).
- **Prerequisites:** T11.
- **Files:** `debug/**`, `Client`, `HudManager` profiler calls, `mixin/perf/**`, `build-logic/`, `verifyArtifact`.
- **Changes:** `devtools` source set (dev runs only) with its own entrypoint and mixin JSON `alumite.devtools.mixins.json`; test registration happens from devtools; production code keeps only a small `PerfProbe` hook that is a no-op without devtools; split profiler injectors out of feature mixins.
- **Constraints:** G-smoke, G-cov, G-perf keep working in dev; no measurable production cost.
- **Guidance:** remove the 25 `PerfTestRegistry` edges by moving the registry, not by interfaces per test.
- **Result:** release jar has no harness.
- **Verify:** full gates; the only `debug/perf` classes in the jar are `PerfMode` and `core/{NanoSamples,PerfAllocation,PerfProbe,PerfStartup}` (plus their nested classes).
- **Accept:** coverage `uncovered=0 unknown=0` across both mixin configs.
- **Depends:** T11. Blocks P4.
- **Failure modes:** harness loaded in production and crashing on missing classes; comparison against pre-P1 refs breaking.

### P3-T16 Seam checkpoint
- **Objective:** prove the core move is mechanical.
- **Prerequisites:** T01 to T15.
- **Files:** none, or small fixes; a move list in the task report.
- **Changes:** run the cycle meter; list every file as core, mc or versions; fix leftovers.
- **Constraints:** no new abstraction.
- **Guidance:** compare with `research/01` section 9.
- **Result:** CP3.
- **Verify:** full gates, G-mixins, G-jar, `python3 -I scripts/dependency-cycle.py`.
- **Accept:** no core-destined file reaches a game type directly or transitively.
- **Depends:** all P3. Blocks P4.
- **Failure modes:** hidden inlined constants.

---

## P4 - Move into `core` and `mc/<capability>`

Moves only: `git mv` plus package, import and build edits as needed for the grouped layout (D21). Every task ends with G-build, G-test, G-core, G-smoke, G-mixins, G-jar.

**Plan correction (P4-T02):** `core` also takes `net.kyori:adventure-text-minimessage` as a compile-only dependency at the adventure version (4.25.0; 4.26.1 and 5.2.0 on the extra test runtimes), the same way it takes `adventure-api`. `HudPanel.escapeMiniMessage` needs `MiniMessage.escapeTags`; 01-architecture.md already lists MiniMessage in the core allow-list. The Maven artifacts are pinned in `gradle/verification-metadata.xml`.

**Plan correction (P4-T02/T03):** Minecraft-bootstrapped data tests (`ConfigFixtureTest`, `WaypointFixtureTest`, `WaypointUnknownDataTest`, `ProfileUnknownDataTest`) and their `fixtures/26.3` stay in `versions/26.3/src/test`, because they call `SharedConstants`/`Bootstrap`. The other data tests move to `core/src/test`.

### P4-T01 Foundations to core
- **Objective:** move value, common, event, Orbit, config and data code.
- **Prerequisites:** CP3; no other branch touching the moved files.
- **Files:** `common/**`, `event/**` (core ones), `meteordevelopment/orbit/**`, `api/**`, `systems/config/**`, `systems/waypoint` data, deferred contracts under `platform/gui/` and `platform/client/`, their tests and fixtures.
- **Changes:** move to `core/src/main/java` and `core/src/test`.
- **Constraints:** retain the deferred contracts' subpackages and group any other moved classes by concern as needed (D21). No duplicate classes. Use only the types allowed in core (JDK 21, Gson, Guava, SLF4J, JSpecify, Lombok, JOML, SnakeYAML, occlusionculling, adventure-api, Orbit).
- **Guidance:** move leaf packages first, compile after each.
- **Result:** data tests run as core tests.
- **Verify:** standard.
- **Accept:** G-core empty.
- **Depends:** CP3.
- **Failure modes:** package-private access split across jars' source sets; Lombok not configured in core.

### P4-T02 GUI and HUD to core
- **Objective:** move the GUI and HUD batch in one change.
- **Prerequisites:** T01.
- **Files:** `gui/**`, `systems/hud/**` except element registration and `HostScreen`, core half of `renderer`.
- **Changes:** move.
- **Constraints:** as T01.
- **Guidance:** one batch because of mutual references.
- **Result:** shared UI compiled without Minecraft.
- **Verify:** standard plus G-shots, G-perf.
- **Accept:** shots equal; G-core empty.
- **Depends:** T01.
- **Failure modes:** resources (shaders, textures) left without owner.

### P4-T03 Modules and turbo policy to core
- **Objective:** feature work happens in core.
- **Prerequisites:** T02.
- **Files:** `systems/modules/**` core parts, `systems/settings`, turbo cores, texture and screenshot cores, `updater` (with an `os.name` check replacing `Util.getPlatform()`).
- **Changes:** move.
- **Constraints:** module classes are never subclassed per version.
- **Guidance:** platform halves (inventory tweaks, Wawla extensions, preview tooltip) stay.
- **Result:** most mod logic in core.
- **Verify:** standard plus G-cov, G-perf.
- **Accept:** as above.
- **Depends:** T02.
- **Failure modes:** a module still referencing an adapter class directly.

### P4-T04 `mc/` directories and mixin layout
- **Objective:** remaining game code is divided into shared and 26.3-specific.
- **Prerequisites:** T03.
- **Files:** `versions/26.3/src`, new `mc/devtools` and every directory in the 26.3 row of `01-architecture.md` section G, plus `mc/common`; `mc_dirs` in `versions/26.3/gradle.properties`; mixin JSONs; `build-logic/`.
- **Changes:** `mc/common` holds code expected to compile unchanged on every target (Java 21 syntax); a capability directory holds one variant of one subsystem; the destination of each file is the one in `02-class-inventory.md`. Only files listed there as `versions/26.3` stay. One mixin JSON and package per directory: `alumite.<dir>.mixins.json`, `...fascinatedutils.mixin.<dir>`, templated `compatibilityLevel`; merge duplicate lang files and fail on duplicate keys.
- **Constraints:** no inheritance or override chain between directories; duplicates fail; no directory named after a version (D3, D17).
- **Guidance:** follow `02-class-inventory.md`; a class that fails on a later target moves then. `mc/devtools` compiles only into the devtools source set.
- **Result:** CP4.
- **Verify:** full gates.
- **Accept:** 26.3 parity with baseline; `sh ./gradlew :core:build` needs no Minecraft.
- **Depends:** T03. Blocks P5.
- **Failure modes:** IDE attaches a shared source root to one module only (check with `-Pmc`); resource duplicates.

---

## Porting procedure (P5 to P8)

Each port has the same three core tasks: **skeleton**, **non-mixin compile**, **mixins and behaviour**. Common rules:

- Add `versions/<mc>/` (`build.gradle`, `gradle.properties`, `src/`) and one `targets.json` entry. List only patch versions that booted.
- Reuse an `mc/` directory only if it compiles unchanged. If two targets now share a variant, move it into a capability directory in the same change. Never edit core logic to suit one version; a needed contract change is a BLOCKED question (see 05).
- Compile and list failures once, group them, then fix. Check real signatures with the minecraft-src tools; do not guess from a neighbour.
- Recover old code with `git show e3c2f67:<path>` (last 26.1.2 tree), signatures only, then reapply newer behaviour: tick frustum (`8935265`), local player guard (`df34337`), thread-safe random (`85ac389`), input constants, HUD scale, time format, waypoint colour, HUD recompose. Do not revive `81a49c6`.
- A feature that truly cannot exist is declared through `PlatformCapabilities` with a translated reason, never stubbed.
- Before claiming async particles on a target, check readers of `ParticleEngine` state for new ones and add awaits.

## P5 - 26.4.1

### P5-T01 26.4.1 skeleton
- **Objective:** the target configures and resolves dependencies.
- **Prerequisites:** CP4.
- **Files:** `versions/26.4.1/`, `targets.json`, `thirdparty/artifacts.json`.
- **Changes:** Fabric API `0.170.1+26.4.1`, Adventure platform `7.3.0`, Iris API `1.12.5+mc26.4.1`, Java 25, `mc_dirs` as the 26.4.1 row of `01-architecture.md` section G (no `draw-extractor`; `GuiCanvas` for 26.4.1 lives in `versions/26.4.1`).
- **Constraints:** no change to 26.3 output.
- **Guidance:** publish the Iris API coordinate first (P2-T05 workflow).
- **Result:** `:versions:26.4.1:compileJava` runs and reports errors.
- **Verify:** G-build for 26.3 (`-Pmc=26.3`); `sh ./gradlew :versions:26.4.1:dependencies`.
- **Accept:** only source errors remain.
- **Depends:** CP4.
- **Failure modes:** `LevelRenderContext` no longer exists on 26.4.

### P5-T02 26.4.1 platform implementation
- **Objective:** all non-mixin code compiles.
- **Prerequisites:** P5-T01.
- **Files:** `versions/26.4.1/src` (draw backend, render state shells, pipelines, HUD element, world hooks, adapters), capability splits.
- **Changes:** `GuiPipeline` element types; `HudElement` delta stored in `update` and drawn in `extractRenderState`; level hooks on `LevelSubmitContext`; screen render without mouse/delta arguments.
- **Constraints:** same batching and contracts.
- **Guidance:** previous trial saw 37 errors in 13 files before these changes; expect more.
- **Result:** compiles.
- **Verify:** `:versions:26.4.1:build`, G-jar; G-build for all.
- **Accept:** as above.
- **Depends:** P5-T01.
- **Failure modes:** HUD `update` not once per frame; shader layout mismatch renders wrong without failing.

### P5-T03 26.4.1 mixins and behaviour
- **Objective:** every mixin applies and behaves.
- **Prerequisites:** P5-T02.
- **Files:** version or capability mixins for `ChatScreen`, `PauseScreen`, `DebugScreenEntries` invoker, `AbstractContainerScreen`, `Hud` effects, `GuiRenderer`, `PlayerTabOverlay`, `MapRenderer` (8 expected failures; `verifyMixins` is authoritative).
- **Changes:** debug entry registered into `BuiltInClientRegistries.DEBUG_SCREEN_ENTRY`; container logic hooks `SlotWidget` for scroll and tooltip; `mouseClicked` now returns true on empty space, so change the drag-start condition; `MapRenderer.submit`.
- **Constraints:** `required: true`; mixins stay thin.
- **Guidance:** container behaviour is the riskiest; test shift-drag, scroll move, preview tooltip.
- **Result:** client runs.
- **Verify:** G-mixins, `scripts/smoke.sh --target 26.4.1`, G-cov, G-shots against its own new golden set.
- **Accept:** all pass; manual container, pause and chat checks.
- **Depends:** P5-T02.
- **Failure modes:** regex-like wildcard selectors matching the wrong method; debug registry frozen too early.

### P5-T04 Iris and patch range for 26.4.1
- **Objective:** shader integration and tested patch list are real.
- **Prerequisites:** P5-T03.
- **Files:** `versions/26.4.1`, `targets.json`.
- **Changes:** run with Sodium `>=0.9.3` and Iris 1.12.5; boot the same jar on 26.4; list `26.4` only if smoke passes.
- **Constraints:** range `>=26.4 <=26.4.1` only when both boot.
- **Guidance:** check `Camera` and `Minecraft` mixins on 26.4.
- **Result:** honest metadata.
- **Verify:** smoke on both, shader on/off.
- **Accept:** as above.
- **Depends:** P5-T03.
- **Failure modes:** 26.4 Fabric API difference.

### P5-T05 26.4.1 golden set and release-level testing
- **Objective:** target meets the added-target definition of done (05).
- **Prerequisites:** P5-T03, P5-T04.
- **Files:** local 26.4.1 baseline directory (outside git), `.github/workflows/build.yml` (automatic from `targets.json`).
- **Changes:** record shots, perf reports, soak; production-launcher boot of the built jar.
- **Constraints:** never gate on cross-version numbers.
- **Guidance:** separate run dir, world, options and mods.
- **Result:** CP5.
- **Verify:** all gates for 26.4.1 and 26.3.
- **Accept:** 05 checklist filled.
- **Depends:** P5-T04.
- **Failure modes:** world opened by the newer version reused for 26.3.

## P6 - 26.2

### P6-T01 26.2 skeleton
- **Objective:** target configures.
- **Prerequisites:** CP5.
- **Files:** `versions/26.2/`, `targets.json`, `mc/input-glfw`, `thirdparty/artifacts.json`.
- **Changes:** Fabric API `0.161.2+26.2`, Adventure platform `7.1.1` (D8), Iris API `1.11.4+mc26.2`; `mc_dirs` as the 26.2 row of `01-architecture.md` section G; GLFW key table and its test.
- **Constraints:** as porting rules.
- **Guidance:** Adventure 5.x here; `adventure-api` core stays 4.25.0.
- **Result:** dependencies resolve.
- **Verify:** G-build for existing targets.
- **Accept:** only source errors remain.
- **Depends:** CP5.
- **Failure modes:** old codes hard-coded anywhere outside the table.

### P6-T02 26.2 platform implementation
- **Objective:** non-mixin code compiles.
- **Prerequisites:** P6-T01.
- **Files:** `versions/26.2/src`, capability splits.
- **Changes:** pipelines with bind group layouts (blaze3d, no renderpearl), shaders checked against 26.2 assets, adapters.
- **Constraints:** same contracts.
- **Guidance:** compare each shader and `globals.glsl` with the 26.2 vanilla asset.
- **Result:** compiles.
- **Verify:** `:versions:26.2:build`, G-jar.
- **Accept:** as above.
- **Depends:** P6-T01.
- **Failure modes:** UBO layout mismatch.

### P6-T03 26.2 mixins, behaviour, golden set
- **Objective:** target meets the added-target definition of done.
- **Prerequisites:** P6-T02.
- **Files:** mixins for `GuiRenderer`, `GlobalSettingsUniform`, `ClientLevel` (`addBreakingBlockEffect`, pre-`commonTick` form if absent), `ClientClockInstance`, `EntityRenderer`, `EntityRenderDispatcher`, `TextureSetup`, held item (`ItemInHandRenderer`); baseline folder.
- **Changes:** 26.2 variants; move those equal on 26.1.2 into capability directories.
- **Constraints:** as porting rules.
- **Guidance:** expected 8 failures; `verifyMixins` is authoritative.
- **Result:** CP6.
- **Verify:** all gates for 26.2; G-build all.
- **Accept:** 05 checklist filled.
- **Depends:** P6-T02.
- **Failure modes:** block model render state copy missing a field.

## P7 - 26.1.2

### P7-T01 26.1.2 skeleton
- **Objective:** target configures.
- **Prerequisites:** CP5 (CP6 preferred).
- **Files:** `versions/26.1.2/`, `targets.json`, `mc/screen-minecraft`, `thirdparty/artifacts.json`.
- **Changes:** Fabric API `0.155.5+26.1.2`, Adventure platform `6.9.0`, Iris API `1.10.9+mc26.1.1`; `mc_dirs` as the 26.1.2 row of `01-architecture.md` section G.
- **Constraints:** jar must work with Iris 1.10.9 and 1.11.4.
- **Guidance:** `Minecraft.setScreen` exists here.
- **Result:** dependencies resolve.
- **Verify:** G-build existing targets.
- **Accept:** only source errors remain.
- **Depends:** CP5.
- **Failure modes:** `TextInputManager` difference.

### P7-T02 26.1.2 platform implementation
- **Objective:** non-mixin code compiles.
- **Prerequisites:** P7-T01.
- **Files:** `versions/26.1.2/src`, capability splits.
- **Changes:** older pipeline builder, older shaders, `Gui` in place of `Hud`, `LevelRenderer` extraction.
- **Constraints:** same contracts.
- **Guidance:** recover from `e3c2f67`; trial saw 64 errors in 21 files against the old 26.3 source.
- **Result:** compiles.
- **Verify:** `:versions:26.1.2:build`, G-jar.
- **Accept:** as above.
- **Depends:** P7-T01.
- **Failure modes:** restoring deleted utilities or frameworks from history (do not).

### P7-T03 26.1.2 mixins, patches, golden set
- **Objective:** target meets the added-target definition of done.
- **Prerequisites:** P7-T02.
- **Files:** about 18 mixins (P6 set plus `GameRenderer`, block outline, weather, `HudMixin`, score order accessor, block entity dispatcher, block model render state, `LevelRenderer` turbo and waypoints, particle light); baseline folder.
- **Changes:** 26.1 variants; boot 26.1 and 26.1.1 before listing them.
- **Constraints:** range `>=26.1 <=26.1.2` only for booted patches.
- **Guidance:** `verifyMixins` is authoritative.
- **Result:** CP7.
- **Verify:** all gates for 26.1.2; smoke for each listed patch.
- **Accept:** 05 checklist filled.
- **Depends:** P7-T02.
- **Failure modes:** Iris/Sodium pairing differs per patch.

## P8 - 1.21.11 (owner may drop)

### P8-T01 1.21.11 skeleton (remap, Java 21)
- **Objective:** remapped target configures and core/mc/common compile at release 21.
- **Prerequisites:** CP7; owner confirms 1.21.11 is still wanted; JDK 21 available for boot tests.
- **Files:** `versions/1.21.11/`, `alumite.mc-remap`, `targets.json`, `thirdparty/artifacts.json`.
- **Changes:** `loom.officialMojangMappings()`, `modImplementation`, Fabric API `0.141.7+1.21.11`, Adventure platform `6.8.0`, Iris API `1.10.8`; `compatibilityLevel JAVA_21`; `mc_dirs=screen-minecraft,input-glfw,debug-entry-register,map-render`.
- **Constraints:** other targets' jars unchanged.
- **Guidance:** fix any Java 22+ syntax in `mc/common` for all targets at once.
- **Result:** dependencies resolve.
- **Verify:** G-build all others; `:versions:1.21.11:dependencies`.
- **Accept:** only source errors remain.
- **Depends:** CP7.
- **Failure modes:** bundled libraries lacking Java 21 bytecode; mixed Loom flavours unproven on real source.

### P8-T02 1.21.11 rendering and GUI backend
- **Objective:** draw, text, HUD and screens compile and render.
- **Prerequisites:** P8-T01.
- **Files:** `versions/1.21.11/src` draw backend, render states, pipelines, shaders, HUD element, `HostScreen` input overrides.
- **Changes:** `GuiGraphics`, `client.gui.render.state`, `submitGuiElement`, `WorldRenderEvents`, `KeyBindingHelper`, `ClientCommandManager`.
- **Constraints:** same contracts; no canvas change in core.
- **Guidance:** first verify `addVertexWith2DPose`, `setUv1/2`, scissor and pose access, and `ScreenRectangle`.
- **Result:** GUI renders.
- **Verify:** `:versions:1.21.11:build`.
- **Accept:** compiles (runtime in T04).
- **Depends:** P8-T01.
- **Failure modes:** a `GuiCanvas` method with no equivalent (BLOCKED).

### P8-T03 1.21.11 game adapters
- **Objective:** remaining views and adapters compile.
- **Prerequisites:** P8-T02.
- **Files:** `versions/1.21.11/src` adapters, capability declaration.
- **Changes:** views, keybinds, sounds, waypoints, Wawla, inventory tweaks; `BLOCK_MODEL_CACHE` declared unavailable.
- **Constraints:** capability, not stub.
- **Guidance:** no `ClientClockManager`; use level time methods.
- **Result:** non-mixin code compiles.
- **Verify:** build, G-jar.
- **Accept:** as above.
- **Depends:** P8-T02.
- **Failure modes:** obfuscated-era names for reflection anywhere.

### P8-T04 1.21.11 mixins, production boot, golden set
- **Objective:** target meets the added-target definition of done.
- **Prerequisites:** P8-T03.
- **Files:** about 38 failing mixins as 1.21.11 variants; baseline folder.
- **Changes:** port in groups (gui/screen, hud, turbo, particles, rest); give back-face culling mixins explicit descriptors.
- **Constraints:** as porting rules; lambda names must be confirmed in the remapped build.
- **Guidance:** test the built (remapped) jar in a production launcher on Java 21, not only dev.
- **Result:** CP8.
- **Verify:** all gates for 1.21.11; soak; 26.3 gates.
- **Accept:** 05 checklist filled.
- **Depends:** P8-T03.
- **Failure modes:** works in dev, fails remapped; new `Level.random` users off-thread.

---

## P9 - Release matrix, manifest, updater client

### P9-T01 Backend reads the manifest
- **Objective:** the API selects by Minecraft version from `manifest.json`.
- **Prerequisites:** P0-T01.
- **Files:** `RealFascinated/Alumite-API` updater service and schemas.
- **Changes:** select by `artifacts[].minecraft`; `latestVersion` from `artifacts[].version`; return `sha256`, `size`, `minecraft`; skip drafts, unknown `schema`, missing assets, hash not matching GitHub's asset `digest`; cache by release id and `updated_at`; keep legacy jar-name matching for old releases.
- **Constraints:** old clients still parse the response; deploy needs owner approval.
- **Guidance:** manifest shape: `{"schema":1,"commit","build","artifacts":[{"target","minecraft":[],"java","version","file","size","sha256"}],"failed":[]}`.
- **Result:** API ready before any multi-jar release.
- **Verify:** tests U1 to U3 (05); `curl` as in P0-T01.
- **Accept:** green, deployed.
- **Depends:** P0-T01. Blocks T03's first release.
- **Failure modes:** unauthenticated rate limit.

### P9-T02 Client updater validation
- **Objective:** the client never installs an incompatible or corrupt jar.
- **Prerequisites:** CP2 (runs on the current `Updater`); T01 deployed before release.
- **Files:** `updater/Updater.java`, `UpdateCheckResult.java`, tests.
- **Changes:** send only `version` (the API derives the Minecraft version from it); refuse a response without `sha256` or without the running version; verify size and SHA-256, then `id`, `version`, `depends.minecraft` and `depends.java`; delete staged files from earlier sessions at startup; apply only the file validated this session after re-checking; delete on any failure.
- **Constraints:** keep host allowlist, redirect checks, 50 MiB cap, Windows helper.
- **Guidance:** no newest-mtime scan.
- **Result:** safe self-update.
- **Verify:** G-test (U4 to U6), G-build, G-smoke.
- **Accept:** all cases stage nothing when invalid.
- **Depends:** CP2. Coordinate with P4-T03, which moves the class.
- **Failure modes:** refusing all updates if the API lags (ship only after T01).

### P9-T03 Matrix release workflow
- **Objective:** one release per commit with every jar, all or nothing (D18).
- **Prerequisites:** P2-T04, P2-T06, T01, T02.
- **Files:** `.github/workflows/create-release.yml`, `versions/targets.json`, third-party notices file, `build-logic/`.
- **Changes:** `prepare` (short SHA, matrix), `build` (`fail-fast: false`, `contents: read`, `-Pbuild_id`, verify tasks, upload artifact and hash), `publish` (manifest, `SHA256SUMS`, draft release, upload, publish). Version `<target>-<sha>`, jar `alumite-<target>-<sha>.jar`, tag `build-<sha>`; `concurrency: release`; `workflow_dispatch` input `allow_partial`, listing failures in `failed`; no sources or intermediate jars; drop `release_info.json`.
- **Constraints:** never `allow_partial` when a persisted schema version changed; never replace a published jar. No `sed` on `gradle.properties`.
- **Forgejo:** the rewritten workflow must keep Forgejo publishing (same tag, release and assets on `git.fascinated.cc`, via `FORGEJO_TOKEN`, last step, never undoing the GitHub release).
- **Guidance:** ask the owner whether anything reads `release_info.json`.
- **Result:** release pipeline for N targets.
- **Verify:** U7, U8 on a fork or draft-only dry run.
- **Accept:** forced failure publishes nothing.
- **Depends:** P2-T04, P9-T01, P9-T02.
- **Failure modes:** release visible while half filled; asset name not matching the old-client regex.

### P9-T04 First multi-jar release
- **Objective:** existing users upgrade to the right jar.
- **Prerequisites:** T03, at least CP5; owner go-ahead.
- **Files:** release notes only.
- **Changes:** upgrade test from the last single-version 26.3 and 26.1.2 releases to the new one; then publish.
- **Constraints:** if 26.1.2 is not yet built, its clients must get the legacy jar or `upToDate`.
- **Guidance:** test on a copy of a real instance.
- **Result:** CP9.
- **Verify:** `curl` per target; in-game update per built target.
- **Accept:** each instance starts after restart with data intact.
- **Depends:** T03.
- **Failure modes:** broken instance (restore `*.jar.old`, pull the release).
