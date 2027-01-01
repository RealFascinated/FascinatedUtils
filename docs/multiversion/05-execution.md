# 05 - Execution, completion criteria, risks

> **Historical.** This planning record predates the current layout (`core/`, `common/`, `versions/<mc>/`). Paths such as `mc/<capability>`, `mc_dirs` and `devtools_dirs` are kept as written at the time. For the current layout see [README.md](README.md) and [DECISIONS.md](DECISIONS.md).

Companion to [04-tasks.md](04-tasks.md). [DECISIONS.md](DECISIONS.md) is binding.

## 1. Agent order

Critical path: `P0-T01` -> P1 -> P2 -> P3 -> P4 -> P5 -> P6 -> P7 -> P8, then P9-T04. P9-T01 to T03 run beside it. P9-T04 may happen from CP5 on if the owner wants 26.4.1 released early.

At most: one agent in the sweep or draw lane of P3, plus up to three on the parallel tasks (T10, T13, T14, T15). Do not run two client gates at once: they share one GPU and timing becomes useless.

## 2. Ownership

One owner per area at a time. Others request a change (BLOCKED question) instead of editing.

| Area | Paths | Owner | Rule |
|---|---|---|---|
| Build configuration | `settings.gradle`, root `build.gradle`, `gradle.properties`, `gradle/`, `build-logic/`, `versions/targets.json` | build owner (one agent) | feature tasks never edit; T03/T04/T05 of P2 hand edits to this owner or run one after another |
| Contracts | `core/.../platform/**` | contract owner (the orchestrator decides changes) | a change lists every implementation it breaks and updates all in one task |
| Core features | `core/**` other than contracts | the task that names the files | ports may not edit |
| `mc/<capability>` | that directory and its mixin JSON | one porting agent at a time | changes must keep every consuming target green |
| `versions/<mc>` | that directory | that target's porting agent | free within the rules |
| Scripts and CI | `scripts/`, `.github/` | build owner | |
| `en_us.json` | `assets/alumite/lang/en_us.json` | any task | append or edit only its own keys |
| Backend | `RealFascinated/Alumite-API` | P0-T01, P9-T01 | deploy needs owner approval |

## 3. Briefing template

Fill the angle brackets. The brief plus the task entry must be enough; no history reading.

```text
Task: <id and title> in <repo/worktree path>. Read your entry in docs/multiversion/04-tasks.md and its section 0; DECISIONS.md is binding.

Already decided (do not reopen):
- core/ is Minecraft-free (--release 21); mc/<capability>/ are source dirs, not projects; versions/<mc>/ are thin Loom projects. No shared/api/platform module, no inheritance between dirs, duplicates fail.
- Contracts are in core under ...fascinatedutils.platform.{gui,input,client,environment,capability}; the version entrypoint builds Platform and injects by constructor.
- Group classes into subpackages by concern when creating or moving packages (D21). A small concern can stay in its parent package.
- Package cc.fascinated.fascinatedutils, mod id alumite, module/setting/panel ids unchanged.
- No Stonecutter or preprocessor. No compatibility shims; delete replaced code.
- Missing features are PlatformCapabilities entries; no stubs, no require = 0.

You may change: <files from the task>. Off limits: <paths>, build configuration unless named, anything another running task owns.

Preserve: behaviour, persisted data, keybind names, draw batching, turbo threading invariants, per-frame allocation, newer features.

Code rules (AGENTS.md): no final classes; full descriptive names; braces always; Lombok accessors, never on mixins; imports not qualified names; Javadoc blocks on public API; en_us.json entry for every new string; surgical diffs.

Verify: <gates from the task>. A green build alone is not proof a version works. Do not report a client gate as passed if you could not run it.

Done means: every acceptance line holds; report the commands run with results, files changed, anything left out, and new risks. Do not commit or push unless told to.

Blocked: stop on a contradiction, a missing symbol, a check that cannot pass within the constraints, a needed off-limits file, or two valid behaviours. Reply with the question, what you tried, options with your pick, and files changed.
```

## 4. Definition of done

### Every task
- Its gates pass; output summarised in the report; no weakened or skipped check.
- G-build green for every target that existed before the task.

### Per phase

| Phase | Done when |
|---|---|
| P0 | each fix verified and separate; live API returns only matching jars; P0-T04 fixed or recorded as not reproducible |
| P1 | dependencies bumped; JUnit runs in `build`; 39 ids and 18 panel ids under test; secret-free fixtures; baseline reports, shots and SHA stored |
| P2 | one 26.3 jar from the new layout with the same entries; `verifyMixins`, `verifyArtifact`, runtime audit, CI and target-aware scripts work; release workflow still ships exactly one jar; no `libs/` (or a recorded Modrinth fallback) |
| P3 | no game type reachable from core-bound code; D1 to D18 green; shots, draw counts, perf and allocation equal to baseline; harness absent from the jar |
| P4 | core builds without Minecraft; G-core empty; 26.3 parity; feature code edits need no version directory |
| P5 to P8 | the added-target checklist below; sharing review done after P5 and P8 |
| P9 | U1 to U8 green; upgrade from old releases tested; forced failure publishes nothing |

### Added-target checklist
- Build, core and version tests, G-mixins, G-jar.
- Startup with audit, `full` scenario, G-cov on that target.
- Every row of the test matrix, with its own run dir, world, options, config, mods and golden set.
- Capability list reviewed; each gap has a translated reason.
- Built jar boots in a production launcher (required for 1.21.11).
- Every version listed in `targets.json` booted.
- Earlier targets still pass smoke.

### Whole migration
- All targets meet the checklist; one release carries all jars.
- `rg -n '1\.21\.11|26\.[0-9]' core/src/main` finds no version check.
- Dry run of the next Minecraft version: adding its `versions/<mc>` changes no core file unless a contract is shown to be wrong.
- Turbo on beats off by at least 2% where supported.
- Release jars contain no perf harness.
- A developer can add a feature by editing core only, unless it needs a new game hook.

## 5. Test matrix

`MC` as in 04. Commands marked **[NEW]** are created by the task shown.

| Layer | Command | Targets | Pass |
|---|---|---|---|
| Core unit | `sh ./gradlew :core:test` **[NEW P2-T01]** | once | green |
| Platform contract (key table, vertex bytes, adapters) | `sh ./gradlew :versions:$MC:test` **[NEW P2-T01]** | each | green |
| Compile | `sh ./gradlew :versions:$MC:compileJava` **[NEW P2-T01]** | each | 0 errors |
| Artifact | `sh ./gradlew :versions:$MC:verifyArtifact` **[NEW P2-T04]** | each | exit 0 |
| Mixins static | `sh ./gradlew :versions:$MC:verifyMixins` **[NEW P2-T03]** | each | exit 0 |
| Start, world, mixin audit | `scripts/smoke.sh --target $MC` **[NEW P2-T02/T03]** | each | no FAILED, done marker |
| Coverage | `:versions:$MC:runClient --offline -Dalumite.perf.coverage=true -Dalumite.perf.exit=true` | each | `uncovered=0 unknown=0` |
| World, render, input | same task with `-Dalumite.perf.scenario=full` | each | no failures |
| UI shots | `scripts/ui-shots.sh --target $MC --gui-scale 2` then `scripts/shots-compare.sh` **[NEW P1-T05]** | each | matches own golden set |
| Input manual | type, paste, Ctrl+Z on a non-QWERTY layout, capture key and mouse binds, click, drag, Esc | each | behaves like vanilla |
| Resource and shader reload | F3+T in world and in a mod screen, then shots; add a scene if practical | each | no stale texture, no log errors, block model cache cleared |
| Micro perf and allocation | `-Dalumite.perf.run=after -Dalumite.perf.compare=before`; `-Dalumite.perf.allocProfile=true` | each | no significant regression, no new hot site |
| World perf | `scripts/perf-gate.sh --target $MC <before> <after> 3 --world full --turbo-check` | full gate on 26.3 or newest; smoke and coverage everywhere | exit 0 |
| Thread safety | core stress tests (P3-T10); `scripts/perf-deep.sh --target $MC 5 10` | all for release | exit 0, no leak |
| Low end | `scripts/perf-compare.sh --target $MC <a> <b> 3 --world quick --low-end` | release | no regression |
| Iris and Sodium | full scenario with jars in `versions/$MC/run/mods`, shader on and off | each with a build | same as world row |

Never gate on numbers compared across Minecraft versions.

### Data tests (core unit, P1-T04 and P3-T13)

| ID | Case | Expect |
|---|---|---|
| D1 | module ids | exactly the 39, no duplicates |
| D2 | panel ids | exactly the 18 |
| D3 | load fixture, save | semantically equal |
| D4 | unknown module key; save, switch profile, stop | preserved |
| D5 | unknown setting in known module | preserved |
| D6 | unknown sound and particle ids | preserved with value |
| D7 | unknown panel and unknown panel field | preserved |
| D8 | unknown enum constant | raw kept until user picks a value |
| D9 | wrong JSON type | others load, raw not destroyed |
| D10 | two profiles with different unknowns | no cross contamination |
| D11 | newer module version | blob unchanged |
| D12 | newer `profile_version` | file untouched |
| D13 | newer `config.json` version | throws, file untouched |
| D14 | corrupt profile, config, waypoints | quarantined or `.corrupt` backup |
| D15 | unknown waypoint type and field | survive |
| D16 | registry A, B (lacks module X and sound S), A | X and S intact |
| D17 | `death_color`, `outline_color`, `block_color` | survive restart |
| D18 | synthetic session file of the current format | loads unchanged |
| D19 | in game per target: keybinds registered, rebinds carry over | same binding |

Also: chat history written by one target loads on each other target (manual, per added target); an `options.txt` with a key name unknown to an older version does not abort options loading (check in P6 to P8).

### Updater and release tests

| ID | Case | Expect | Task |
|---|---|---|---|
| U1 | every legacy version string against mixed releases | only matching Minecraft version | P0-T01, P9-T01 |
| U2 | partial, draft, broken manifest, digest mismatch | previous good artifact | P9-T01 |
| U3 | released client's `UpdateCheckResult` against new response | parses and installs | P9-T01 |
| U4 | wrong hash, truncated, wrong id, version, Minecraft range, Java | nothing staged | P9-T02 |
| U5 | stale staged file for another target | deleted, not applied | P9-T02 |
| U6 | untrusted redirect, oversize body | rejected | P9-T02 |
| U7 | wrong `depends`, class version or missing mixin | CI fails | P9-T03 |
| U8 | one forced target failure | no release; `allow_partial` lists it | P9-T03 |

## 6. Risks

| Risk | Level | Mitigation |
|---|---|---|
| 267-class cycle makes P3 and P4 larger than expected | high | cycle meter from P3-T01; contracts first; move only after CP3 |
| Silent rendering regressions (batching, paint order, shader layout) | high | draw counts, vertex byte tests, per-target shots |
| Async particle thread safety per target (intermittent crashes) | high | invariants in P3-T10; soak; declare unsupported if randoms cannot be made safe |
| 1.21.11: remap, Java 21, about 38 mixins, different GUI and models | high | last; owner gate; production-jar boot |
| 26.4.1 GUI and container redesign | high | ported first, while context is fresh |
| Cross-version jar served or installed | high | P0-T01 now; P9-T01/T02 before any multi-jar release |
| Data loss when switching versions | high | fixtures before refactor; D1 to D19 |
| Replacement-style mixins keep applying while vanilla changes | medium-high | fingerprint gate (P2-T03) |
| Client gates need a display and GPU; agents without one cannot verify | high | run on the owner's machine; never report unrun gates |
| Perf noise (10 to 40% on live sections) | medium | one machine, 3+ launches, ABAB |
| Perf harness tied to current APIs (about 7,900 lines) and needed to verify ports | medium-high | split in P3-T15; port harness adapters with each target's skeleton work |
| Unproven pieces: client runtime in the prototype, mixed Loom on real source, mixin audit, Maven publishing, IDE import | medium | each is first exercised in P2 or P8-T01; report failures, do not work around silently |
| Iris/Sodium pairing differs across 26.1 patches | medium | compile against 1.10.9, smoke both |
| Mixin conflicts with other mods (redirects, method replacement) | medium | unverified; prefer chaining injectors when touching them |

## 7. Effort

**Basis.** Estimates are agent working time, not calendar time, and none of it is measured. A *loop* is one edit, compile and check cycle. It is assumed to take 5 to 12 minutes, dominated by Gradle builds and client launches (generation itself is small at about 6 seconds per 1,000 output tokens). A full perf gate counts as several loops. Loop counts are judgement from file counts and the mixin failure counts in `research/02`. Owner review, in-game manual checks and waiting for approvals are excluded. Re-estimate after CP2 from the actual loop times.

| Phase | Loops | Agent time | Main driver |
|---|---|---|---|
| P0 | 10-20 | 1-4 h | backend repo, reproduction |
| P1 | 12-24 | 1-5 h | baseline runs |
| P2 | 20-40 | 2-8 h | two verification tasks |
| P3 | 80-160 | 7-32 h | 298 game-referencing files, cycle |
| P4 | 30-60 | 3-12 h | moves and source splits |
| P5 | 40-90 | 3-18 h | GUI pipeline, 8 mixins |
| P6 | 20-45 | 2-9 h | 8 mixins |
| P7 | 35-80 | 3-16 h | 18 mixins, older GUI |
| P8 | 90-220 | 8-44 h | 38 mixins, remap, backend |
| P9 | 20-40 | 2-8 h | workflow and backend |
| **Total** | **357-779** | **about 30-155 h** | dropping 1.21.11 removes P8 |

The research reports quote 4 to 7 agent-days for 1.21.11 alone, also as unmeasured judgement; treat the upper end of P8 as plausible.

## 8. Open owner decisions

Defaults apply unless the owner says otherwise.

| # | Decision | Default | Needed before |
|---|---|---|---|
| 1 | Keep 1.21.11 (largest cost) | keep, last | P8-T01 |
| 2 | Port order | 26.4.1, 26.2, 26.1.2, 1.21.11 | P5 |
| 3 | Perf harness excluded from release jars (D20) | excluded | P3-T15 |
| 4 | Release policy (D18) | all or nothing, manual `allow_partial` | P9-T03 |
| 5 | Package rename to `alumite` (D6) | not part of this migration | any time, separately |
| 6 | Deploy backend changes (live service) | ask at the time | P0-T01 (urgent), P9-T01 |
| 7 | Maven publish credentials and first publish; else Modrinth Maven | publish | P2-T05 |
| 8 | Which machine runs client gates (needs display, GPU, JDK 21 for 1.21.11) | owner's PC | P1-T04 |
| 9 | Whether anything outside the mod and backend reads `release_info.json` | nothing does | P9-T03 |
| 10 | Release 26.4.1 as soon as CP5 and P9 allow, or wait for all targets | owner's call; no default | P9-T04 |

## 9. Unverified at planning time

Nothing in the plan was built or launched against the real project. Still to be proven by the task that first meets it: `ClientLevelMixin` drift effect (P0-T02), SDL text input bug (P0-T04), Fabric event equivalence (P3-T14), 1.21.11 GUI internals (P8-T02), older vanilla shaders (P6 to P8), patch releases 26.1, 26.1.1 and 26.4 (P7-T03, P5-T04).
