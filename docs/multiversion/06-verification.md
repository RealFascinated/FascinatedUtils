# Verification record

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
| P3-T10 | pass | pass | not run on the final tree | culling and particle stress tests | this commit |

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
