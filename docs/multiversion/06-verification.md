# Verification record

> **Historical.** This planning record predates the current layout (`core/`, `common/`, `versions/<mc>/`). Paths such as `mc/<capability>`, `mc_dirs` and `devtools_dirs` are kept as written at the time. For the current layout see [README.md](README.md) and [DECISIONS.md](DECISIONS.md).

Updated as tasks land. Anything not listed as passed has not been verified.

## Testing scope

On 2026-12-31 the owner asked for lighter per-task testing and plans to add integration tests later. From P3-T10 on, each task runs only the build command and the smoke run below. Screenshot comparison, performance runs and one-off live scenarios are skipped unless a change clearly needs them.

- Build: `sh ./gradlew -Pmc=26.3 :core:test :versions:26.3:build verifyMixins verifyArtifact`
- Smoke: `scripts/smoke.sh --target 26.3` (real client, hidden screen, runtime mixin audit)

## Checks by task (26.3)

| Task | Build | Smoke | Screenshot comparison | Extra | Commit |
|---|---|---|---|---|---|
| P2 | pass | pass | baseline | CI green on `b6c1baa7` | `b6c1baa7` |
| P3-T01 to T07 | pass | pass | pass | dependency cycle 268 to 89 | `47660153` to `5fbeed11` |
| P3-T08 | pass | pass | pass | click and Esc routes for viewer, mod settings and waypoint edit | `7abc40c3` |
| Gallery crash fix | tests pass | - | gallery viewed with 1 and 6 images | tests failed before the fix | `543b8450` |
| P3-T09 | pass | pass | pass | scoreboard and boss bar update live | `7953173f`, `e482606e`, `61e4d569` |
| P3-T10 | pass | pass | not run on the final tree | culling and particle stress tests | `a438cb7b` |
| P3-T11 | pass | pass | not run | capability test; no `INSTANCE` cycle outside the perf harness | `c60e4e5b`, `77dce0c8` |
| P9-T02 | pass | pass | not run | U4, U5 deletion, U6 trust and size limits | `31267b2d` |
| P3-T13 | pass | pass | not run | D4 to D17 data tests (D7 at overlay level only) | `22257996` |
| P3-T12 | pass | pass | not run | dependency cycle meter runs; entry point and perf classes left for T15 | `a8bfa8ff` |
| P3-T14 | pass | pass | viewed before merge: boss bar, sidebar, pause overlay, waypoint beam | reach and world size checked live on the worker tree | `d454bffc` |
| P3-T15 | pass | pass | not run | devtools mod loads in the dev client; largest dependency cycle 10 | `06da273c` |
| P3-T16 | pass | pass | not run | move list; its 158 "stays" entries led to the seam fixes below | `0a010905` |
| Seam fixes U0 to U4 (extra to the plan) | pass | pass | U3 captured 15 scenes, 3 viewed; top-left HUD overlap is also in the baseline | parity tests for easing and asset id parsing | `62dbc8e7`, `2d4ac118`, `b9ae6dd3`, `19974176`, `ace11e56` |
| P4-T01 to T03 | pass | pass | captured; the worker reported no new defect | 339 Java files in core; four fixture tests stay in 26.3 because they need Minecraft `Bootstrap` | `2d39883a`, `6a431210` |
| P4-T04 | pass (also `:core:build`) | pass | not run | `mc/` capability directories; largest dependency cycle 7 | `9a7ace3c` |
| P5-T01, T02 | pass (26.3); 26.4.1 compiles | pass (26.3) | not run | 26.4.1 not yet booted | `a0e751f6` |
| P6-T01, T02 | pass (26.3); 26.2 and 26.4.1 compile with devtools | pass (26.3) | not run | 26.2 mixins not yet verified, 26.2 not yet booted | `f737a340` |
| P7-T01, T02 | pass (26.3); 26.2 and 26.4.1 compile; 26.1.2 fails only in `GuiRendererMixin` (P7-T03) | pass (26.3) | not run | 26.1.2 not yet booted | `97b9d53b` |
| P7-T03 (26.1.2) | pass (26.1.2 build, verifyMixins 70/70, verifyArtifact, `:core:test`); 26.2, 26.3 and 26.4.1 build and verifyMixins 71/71 | pass (smoke 26.1.2 and 26.3, `boot-release.sh` 26.1.2) | viewed 26.1.2 ui-shots (idle, HUD overlays, HUD editor, settings, pause, title, waypoints, inventory) and the interact and worst_case world shots; block outline, waypoint beam, rain, snow and particles drawn; top-left HUD overlap is also in the 26.3 baseline | vibrancy fixed by unlocated shaders (`mc/unlocated-shaders`); rounded-rect panels fixed with `FUI_DYNAMIC_TRANSFORMS_LEGACY_ORDER` | `1eaf2a99` |
| Saved data (chat history, sessions) | pass (`:core:test`, `:versions:26.3:test`) | not run (tests only) | not needed | Fixtures are hand-written from the `main` serialisers, not produced by running `main` | `7e884c76` |
| P8-T01 to T03 | pass (all five targets: build, verifyMixins, verifyArtifact) | pass (26.3 smoke); 1.21.11 not booted | not run | 1.21.11 mixins, boot and capabilities are P8-T04. Dependency trust entries added for Loom's locally written mappings and remapped mod jars (no stable checksum) | `8127b933` |
| P8-T04 (1.21.11) | pass (build, verifyMixins 68/68, verifyArtifact) | pass (smoke 1.21.11 and 26.3; `boot-release.sh` 1.21.11 on the production client with the remapped jar) | 1.21.11 set looked at after the panel fix (dev client) | BLOCK_MODEL_CACHE unavailable (no `BlockModelRenderState`). Some perf-only tests are not ported. Time changer, vibrancy, tick skip and turbo particles not checked by eye. New dependency pins: intermediary, fabric-mixin-compile-extensions, mapping-io (checksums match Fabric Maven) | `e2414352` |
| P5-T03 to T05 (boot) | pass (26.3, 26.4.1 build, verifyMixins, verifyArtifact) | pass (26.3, 26.4.1); `boot-release.sh` pass (26.3, 26.4.1) | 26.4.1 set looked at | `boot-release.sh` uses the release jar's classes on the dev classpath with Iris and Sodium. Not checked: 26.4.1 container tooltip preview, F3 section by eye, 26.4 (not listed). 26.2 devtools does not compile until P6-T03 | `7d7a1437` |
| Translations in dev runs | pass | not run | 26.3 and 26.4.1 text shown | Raw translation keys in dev runs from `9a7ace3c` until this fix; smoke does not check text | `6c5bc21a` |
| P9-T03 | pass (26.3 gate); `scripts/tests/test_release_manifest.py` 4/4 | pass (26.3) | not run | Workflow never run: GitHub and Forgejo calls unexercised, forced-failure check (U8) outstanding, no actionlint. `release_info.json` dropped (no reader in this repo). Published jars are no longer replaced on re-run. `THIRD-PARTY-NOTICES.txt` source URLs and licence lines need owner review | `2596883b` |
| P6-T03 | pass (26.2, 26.3, 26.4.1) | pass (26.2, 26.3); `boot-release.sh` pass (26.2) | 26.2 set looked at | Fixed in `576acee0`: the world rendered garbled and the HUD editor background was flat (GL shaders without varying locations); `hud_overlays` checked by eye after the fix. Sodium pinned to 0.9.2 (Iris 1.11.4 does not load with 0.9.4). 26.2 fingerprints are first recordings | see log |

## Not verified

| Item | Reason |
|---|---|
| Performance baseline, gate and before/after chart | Not run yet |
| P3-T10 turbo on against off (at least 2%) | Long run, stopped on the owner's request |
| Micro-run regressions in `hud.panel.clock`, `waypoints.beams`, `event.packet_chat_dispatch` | Reported by one unrepeated run during P3-T10, not investigated; recheck at the performance gate |
| Ctrl shortcuts on a physical non-QWERTY keyboard | Needs the owner |
| The three colours survive a restart and show once each | Not run |
| A broken test turns CI red | Not run |
| Forgejo release step against the real server | Only runs on `main` |
| Gallery thumbnail click through to the viewer | Not run |
| IntelliJ sync after the verification metadata fix | Needs the owner |
| U5 "a stale staged file is not applied at shutdown", updater redirect loop over real HTTP | No test drives shutdown or a live redirect |
| D7 through the real HUD host module | Covered only at the generic overlay level |
| Status effect hiding, pause disconnect confirm on a multiplayer server, waypoint beam against block outline order | T14 live checks were inconclusive or not driven |
| Perf coverage (`uncovered=0 unknown=0`) after the devtools split | Needs a separate run with `-Dalumite.perf.coverage=true` |
| Production jar boot without devtools | `boot-release.sh` loads the shipped jar in a production client, but always beside the devtools harness mod, which holds the scenario and mixin audit |
| `alumite-dev-sources.jar` contains devtools sources | Only the binary jar is checked; the release workflow excludes sources jars |
| Container shift-drag last target and scroll-to-move | A live probe on 26.3 behaved the same before (`a8bfa8ff`) and after (`d454bffc`) the event move: two of three dragged slots moved and the wheel moved nothing. Not explained; may be the probe. Shift-click, pause overlay click and release worked |
| Performance, soaks and screenshot comparisons for 26.4.1, 26.2, 26.1.2 and 1.21.11 (including the P8-T04 soak and golden set) | Out of scope on the owner's lighter-testing instruction |
| UI screenshots after the package regrouping (`48693b5a`) | The looked-at sets were taken before it; it only moves classes, and build and boot pass after it |
| 1.21.11 time changer, vibrancy, entity tick skip, turbo particles, fullbright, outline colour, FOV | Compile and mixin checks only, not looked at in game |
| P9-T01 backend | **Blocked:** deploying changes production. Committed locally, not pushed |
| P9-T03 workflow run and forced failure (U8) | **Blocked:** publishes releases; see owner steps |
| P9-T04 first multi-jar release | **Blocked:** needs the owner's go-ahead |

## Final run (commit `48693b5a`)

From a fresh clone of the branch with `--no-build-cache` (Gradle's dependency cache was shared).

| Command | Targets | Result |
|---|---|---|
| `sh ./gradlew --no-build-cache -Pmc=<v> :core:test :versions:<v>:test :versions:<v>:build verifyMixins verifyArtifact` | 26.3, 26.4.1, 26.2, 26.1.2, 1.21.11 | pass; mixins 71/71, 71/71, 71/71, 70/70, 68/68 |
| `scripts/boot-release.sh --target <v>` (shipped jar in a production client, joins a world, quick scenario, mixin audit) | all five | pass |
| `scripts/smoke.sh --target 26.3` | 26.3 | pass |
| `python3 scripts/tests/test_release_manifest.py` (at `e78c1330`) | - | 4/4 |
| Backend `bun test`, `tsc`, `eslint` (backend commit `3ae60b9`, run before the commit) | - | 21 pass, 0 errors |

## Owner steps

1. **Shortcuts on a non-QWERTY keyboard:** switch the OS layout (for example AZERTY), run `sh ./gradlew -Pmc=26.3 :versions:26.3:runClient`, open the menu and check Ctrl+F and the Ctrl shortcuts in text fields.
2. **IntelliJ:** open the project and run Gradle sync; it must finish with no dependency verification error. Repeat with `-Pmc=1.21.11` in the Gradle VM options.
3. **Review:** the dependency trust entries and pins added in `gradle/verification-metadata.xml` for 1.21.11, the source URLs and licence lines in `THIRD-PARTY-NOTICES.txt`, and the Sodium pins (26.2 0.9.2, 26.1.2 0.8.12).
4. **Backend (deploys to production through Coolify):** in `/mnt/data/liam/claude/temp/alumite-mv/alumite-api` run `git show`, then `git push origin master`. The same commit is saved as a patch beside that folder. Then `curl 'https://alumite-api.fascinated.cc/updater/check?version=26.1.2-9eb620d'`, and again with `?version=26.3-85ac389`, `?version=dev` and no parameter. `dev` and no parameter must answer `upToDate: true`; the 26.1.2 caller must never be offered a 26.3 jar.
5. **Workflow dry run:** fork the repository, do not add `FORGEJO_TOKEN`, and push this branch to the fork's `main`. Expect a GitHub release with five jars, `manifest.json` and `SHA256SUMS`; the Forgejo step fails for lack of the token. Then push a commit with a compile error in one target and expect no release.
6. **First release:** after step 4, merge the PR, which runs the workflow on `main`. Upgrade a copy of a real 26.3 and a real 26.1.2 instance in game and check they start with their settings. `release_info.json` is no longer produced and published jars are no longer replaced on a re-run.
