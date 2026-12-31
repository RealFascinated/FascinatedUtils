# 07 — Persisted data, release pipeline and updater

Read-only study for spec sections 14 and 15. Paths are relative to `src/main/java/cc/fascinated/fascinatedutils/` unless they start with `src/`, `.github/` or `api:`. `api:` means `RealFascinated/Alumite-API` (branch `master`), the repo Coolify deploys as `alumite-api.fascinated.cc`.

Labels: **[V]** verified in source or by a live request, **[R]** recommendation, **[U]** unverified.

## 0. Urgent: live cross-version bug

**[V]** `GET https://alumite-api.fascinated.cc/updater/check?version=26.1.2-9eb620d` returns `latestVersion: 26.3-85ac389`, `upToDate: false` and the 26.3 jar URL.

- `api:src/service/updater/index.ts` serves the jar of GitHub's `releases/latest`, whatever the client's version is.
- `updater/Updater.java` installs it with no check (`check`, `downloadToStaged`, `applyStagedJar`).
- `fabric.mod.json` pins `minecraft` to one version, so a 26.1.2 instance that auto-updates gets a jar Fabric refuses to load, and the game does not start.
- Of 138 releases, 133 are 26.1.2 builds and 5 are 26.3 builds.

**[R]** Fix in the backend now (section 8, task B1), independently of the multi-version work. Released clients cannot be fixed any other way. Users already broken can restore the `*.jar.old` backup next to the jar (kept on non-Windows only); say so in release notes.

## 1. Persisted data inventory [V]

Data root: `<configDir>/alumite/` (`ModConfig.getDirectory`).

| Data | Location and format | Schema version | Keyed by | Cross-version hazard |
|---|---|---|---|---|
| Global config | `config.json`: `version`, `active_profile_id`, `settings` | `@ConfigVersion(1)` | setting id | Unknown settings and root fields dropped on save |
| Profiles | `profiles/<uuid>.json`: `profile_id`, `profile_name`, `profile_version`, `settings{moduleKey}` | `profile_version`, written as 1, never checked | UUID, module key | Unknown modules and settings dropped |
| Module blob | `enabled`, `lastUsed`, `version`, `settings`, `hudPanels` | per module (`ArmorModule` is 2, with no `migrate` override) | setting id, panel id | Unknown keys dropped; newer `version` not detected |
| HUD positions | `hudPanels.<panelId>`: `scale`, `anchor`, `anchor_offset_x/y`, `bottom_anchor_right_aligned`, `last_layout_*` | none | panel id | Unregistered panel dropped; unknown anchor becomes `TOP_LEFT` |
| Waypoints | `waypoints.json`, bare array | none | UUID, `world_key`, dimension id | Unparsable entries are preserved; unknown fields on parsed entries dropped |
| Chat history | `chat_history.jsonl`, `ComponentSerialization.CODEC` | vanilla codec | n/a | Unparsable lines are kept but re-appended at the end, outside the trim cap |
| Keybindings | vanilla `options.txt` (not mod files) | vanilla | `key_key.alumite.*` to key **name** | See section 3 |
| Auth | `alumite_sessions/<accountUuid>`, 3 lines: refresh, access, expiry; mode 600 on POSIX | none | account UUID | None; format is version independent |
| Staged update | `<gameDir>/mods/FascinatedUtils-update-<version>.staged` | n/a | version string | Applied without any validation |
| Perf output | `alumite/perf/` (dev only) | n/a | n/a | None |

No other persistent cache was found: `rg 'Files\.(write|newOutputStream|newBufferedWriter|copy)'` outside `debug/` hits only `Updater`, `AtomicFiles`.

Translation keys are not persisted. They must stay stable for `en_us.json` only.

## 2. Identifiers

### 2.1 Module keys [V]

`Module.idFromModuleClass` lowercases the simple class name and strips a trailing `Module` only. `Widget` is **not** stripped. These 39 strings are persisted and must not change:

```
scoreboard statuseffects movement titles chat zoom freelook tab vibrancy blur hurtcam
bossbar inventorytweaks hypixel fogcustomizer fpswidget cpswidget tpswidget
systemcpuusagewidget clockwidget dayscounterwidget memorywidget coordinateswidget
pingwidget armor wawlawidget timechanger blockoutline soundfilter particlefilter
speedwidget reachwidget fullbright itemtooltip containerpreview waypoints worldsize
music mcutils
```

`ModuleIcons.SLUGS_BY_MODULE_KEY` and `ScrollColumnNode` scroll ids also use them.

HUD panel ids (persisted, different from module keys): `ping bossbar movement process_memory system_cpu clock armor_hud wawla fps coordinates scoreboard mcutils cps reach speed days tps status_effects`.

### 2.2 Registry lookup [V]

`ModuleRegistry.modulesByClass` is keyed by `module.getClass()`; `getModule` is an exact-class lookup used about 55 times, including from mixins.

Consequences of a per-version subclass such as `ZoomModule263 extends ZoomModule`:

- The persisted key becomes `zoommodule263`, so that module's settings are lost.
- `getModule(ZoomModule.class)` returns empty, so mixins silently stop working.

**[R]**

1. `Module` takes an explicit `String id` constructor argument. Pass the 39 current values. Delete `idFromModuleClass`.
2. Module classes live in shared code and are not subclassed per version. Version differences go behind platform interfaces that are injected or looked up.
3. Keep the class-keyed registry: it is allocation free and correct under rule 2. Fail registration on a duplicate id.

### 2.3 Setting ids [V]

- Ids are string literals, except `ParticleFilterModule` and `SoundFilterModule`, which create one `BooleanSetting` per registry entry with id `namespace:path`. The set of ids therefore differs by Minecraft version and by installed mods. Preservation is mandatory for these two.
- **Existing bug:** settings attached only with `addSubSetting` are never serialized, because `SettingsJsonCodec` walks the `addSetting` list and `BooleanSetting` does not write children. Affected: `WaypointsModule.deathColor`, `BlockOutlineModule.outlineColor`, `BlockOutlineModule.blockColor`. They reset on every restart. **[R]** add `addSetting(...)` for all three in a separate fix; no migration is needed since nothing was ever stored.

## 3. Keybindings [V unless marked]

- The mod never persists key codes. `SettingsJsonCodec.serialize` skips `KeybindSetting`; bindings are stored by vanilla as names (`KeyMapping.saveString` returns `key.getName()`).
- Codes and the enum changed in 26.3 (`Type.KEYSYM` and `SCANCODE` replaced by `KEYBOARD`; mouse left/right/middle went from 0/1/2 to 1/3/2). Names survive, so bindings carry across.
- Comparing name sets from the client jars: 26.1.2 has 131 `key.keyboard|mouse` strings, 26.3 and 26.4.1 have 257. Only `key.keyboard.f25` was removed.
- **[U]** An `options.txt` containing a 26.3-only name (for example a media key), then read by 26.1.2 or 1.21.11: `InputConstants.getKey` is not wrapped per line in 1.21.11 `Options.processOptions`. Verify it does not abort options loading. This is vanilla behaviour, not something the mod migrates.
- Vanilla writes only registered mappings. **[R]** every target must register all alumite keybinds, even for a module it cannot support, or the user's binding is erased on the next options save.
- Source constants (`InputConstants.KEY_*`, `Type`) stay in platform-compiled code. Never store or compare numeric codes across versions. See commits `d40072a`, `5991a17`.

## 4. Preservation design

### 4.1 Where data is lost today [V]

1. `ProfileRepository.saveActiveProfile` replaces `settings` with `captureModuleSettings()`, which only walks registered modules. Unknown **modules** vanish. This runs on profile switch and on client stop.
2. `saveModule` keeps other modules but replaces this module's blob, so unknown **settings** and **panels** vanish.
3. `ConfigRepository.save` replaces global `settings`.
4. A value a setting rejects (for example `EnumSetting.setFromPersistentName` on a newer constant) resets to default and is then saved over.

### 4.2 Design [R]

Merge known values onto the stored document. There is one format and one read path, so this is not a dual-read layer.

```java
/**
 * Writes the current state of a module over its stored blob, keeping entries this build does not know.
 */
public JsonObject mergeInto(JsonObject stored, Gson gson) {
    JsonObject merged = stored.deepCopy();
    // overwrite enabled, lastUsed, version
    // merged.settings: put each known setting id; keep every other key
    // merged.hudPanels: same, per panel id and per field inside a panel
    return merged;
}
```

Rules:

- `captureModuleSettings` starts from a deep copy of the **active profile's** stored `settings` and overlays registered modules. `saveModule` uses the same function.
- The overlay base is always the profile being written, so settings never leak between profiles.
- `ConfigRepository.save` overlays onto `globalSettings`. `Waypoint` keeps its source `JsonObject` and overlays onto it. `FascinatedConfig` overlays unknown root fields.
- `SettingsJsonCodec.serialize` takes the stored object. `Setting.deserializeValue` reports rejection (returns `boolean`); the setting remembers the rejected raw value and writes it back while still at default.
- Unavailable module on a target: do not instantiate it. Its blob passes through untouched. Do not register a stub.
- Stored module `version` higher than `getVersion()`: do not apply and do not overwrite that blob.
- `profile_version` higher than supported: load for listing, refuse to apply or save, log it.
- Numeric values outside this build's slider range are clamped and saved clamped. Accept this.
- Retiring a setting on purpose now needs an explicit migration that removes the key.

### 4.3 Versioning and migrations [R]

- Schema versions are integers owned by the data (`config.version`, `profile_version`, module `version`). None is derived from the Minecraft version. All targets built from one commit have identical schema versions.
- **The multi-version split itself needs no data migration**, provided module keys, setting ids and panel ids are unchanged. Adding the preservation behaviour changes no shape.
- Future shape changes: bump the version and migrate one way in `Module.migrate(storedVersion, blob)` (the hook exists) or an equivalent step for profile, config and waypoints. Delete the old reader in the same commit.
- A release that bumps any schema version must publish **all** targets. Otherwise a target left behind sees newer data; `ConfigManager.load` throws `IllegalStateException` by design and that instance will not start.
- Waypoints need a version only when their shape first changes; absence means 1. A bare array cannot carry it, so that migration would also wrap the array in an object.

### 4.4 Test cases

There is no `src/test` or test dependency today. **[R]** add JUnit to the shared core module; `Module`, `Setting` and the repositories must first be free of `Minecraft`, `I18n` and `KeyMapping` in the paths under test. Check in fixtures written by the current build (`26.3-85ac389`) before refactoring.

| ID | Case | Expect |
|---|---|---|
| D1 | Module ids of the registry equal the golden list of 39 | exact match, no duplicates |
| D2 | Panel ids equal the golden list of 18 | exact match |
| D3 | Load fixture profile, save without changes | semantically equal JSON |
| D4 | Fixture with an unknown module key; save, switch profile, stop | key and blob unchanged |
| D5 | Unknown setting inside a known module; `saveModule` | preserved |
| D6 | Unknown sound and particle ids in filter modules | preserved with their boolean |
| D7 | Unknown panel id and unknown field inside a known panel | preserved |
| D8 | Unknown enum constant, user changes nothing, then user picks a value | first: raw kept; second: new value written |
| D9 | Wrong JSON type for one setting | other settings load; raw value not destroyed |
| D10 | Two profiles with different unknown keys; switch back and forth | no cross contamination |
| D11 | Module `version` newer than code | blob byte-equivalent after save |
| D12 | `profile_version` newer than code | file untouched |
| D13 | `config.json` version newer than code | throws, file untouched |
| D14 | Corrupt profile, config, waypoints | quarantined or backed up to `.corrupt` |
| D15 | Waypoints with an unknown type and an unknown field | both survive a save |
| D16 | Round trip between two target registries (A has module X and sound S, B does not): A, B, A | X and S values intact |
| D17 | Sub-settings `death_color`, `outline_color`, `block_color` | survive restart |
| D18 | Session file written by the current build | loads unchanged |
| D19 | In game, per target: all alumite keybinds registered; rebind to a key and a mouse button, reopen on another target | same binding |

Note: preservation across Minecraft versions only matters when the instances share a config directory. With separate instance directories there is nothing to carry.

## 5. Release pipeline and metadata audit [V]

`.github/workflows/create-release.yml`:

- Triggers on push to `main` under `src/**` only. Build script or dependency changes release nothing.
- One Java 25 job, one Minecraft version from `gradle.properties`.
- `mod_version` is rewritten to `<mc>-<shortsha>`; the tag is the same string. This string is the updater's identity.
- Uploads `build/libs/*.jar` (main and sources) and `release_info.json` (`minecraft_version`, `artifact_sha256`). The backend never reads that file.
- Creates the release, then uploads assets in a second step, so a release is briefly public with no jar.
- No tests, no jar inspection, no concurrency group.
- GitHub also records a per-asset `digest: sha256:...`.

`src/main/resources/fabric.mod.json`: `minecraft` is the exact build version, `fabric-api` is `*`, no `java` dependency, `fabric-datagen` entrypoint ships. `alumite.mixins.json` uses `JAVA_25`, which 1.21.11 (Java 21) cannot use.

`updater/`: sends only `?version=`; polls every 30 minutes; host allowlist and 50 MiB cap are good; no hash or content check; `applyStaged` installs the newest `.staged` file, including one left from an earlier session or another Minecraft version; uses `net.minecraft.util.Util` only for the OS check.

Backend: `checkForUpdate` compares `currentVersion === release.tag_name`; `pickJarAsset` takes the **first** asset matching `^[^-]+-[\d.]+-[a-f0-9]+\.jar$`, else any non-source jar. Cache refreshes every 5 minutes, unauthenticated.

**Publishing several jars in one release before the backend changes would serve an arbitrary Minecraft version to every user.**

## 6. Multi-version release design [R]

### 6.1 Versions and names

| Item | Value |
|---|---|
| Artifact mod version | `<target>-<shortsha>`, e.g. `26.3-1a2b3c4` (same as today, so old clients compare correctly) |
| Jar name | `alumite-<target>-<shortsha>.jar` (matches the current regex) |
| Release tag | `build-<shortsha>`, one release per commit |
| Release assets | one jar per target, `manifest.json`, `SHA256SUMS` |

Do not upload sources or intermediate jars (core, `-dev`): the backend's fallback picks any jar.

`release_info.json` is replaced by `manifest.json`. Nothing in the mod or backend reads it. **[U]** if something else does, that consumer needs a deprecation window.

### 6.2 Manifest

```json
{
  "schema": 1,
  "commit": "<full sha>",
  "build": "1a2b3c4",
  "artifacts": [
    {
      "target": "26.3",
      "minecraft": ["26.3"],
      "java": 25,
      "version": "26.3-1a2b3c4",
      "file": "alumite-26.3-1a2b3c4.jar",
      "size": 4087688,
      "sha256": "<hex>"
    }
  ],
  "failed": []
}
```

`minecraft` lists only versions that were actually tested. One checked-in file (for example `versions/targets.json`) is the source for the CI matrix, the `depends.minecraft` value and this list.

### 6.3 Workflow

1. `prepare`: short SHA, read the targets file into a matrix output.
2. `build` (matrix, `fail-fast: false`, `contents: read`): build and test that target with `-Pbuild_id=<sha>`, validate the jar (6.4), upload it as a workflow artifact with its SHA-256. Pass the version as a property instead of `sed` on `gradle.properties`.
3. `publish` (`contents: write`): download artifacts, generate manifest and sums, create a **draft**, upload everything, then publish. It is never visible half filled.

Also: `concurrency: release`; trigger paths include `**/*.gradle*`, `gradle/**`, `gradle.properties`, the targets file and the workflow.

Affected-only builds: not recommended. There are few targets, shared code makes almost every commit affect all, and a wrong path filter would silently strand a target. Build all.

Failed builds: by default publish nothing if any target fails. A `workflow_dispatch` input `allow_partial` publishes the successful ones and lists the rest in `failed`. Never allow it when a schema version changed (4.3). Re-running failed jobs may add missing assets and regenerate the manifest; never replace a published jar.

### 6.4 Artifact validation in CI

Fail the target unless:

- `fabric.mod.json`: `id` is `alumite`, `version` equals `<target>-<sha>`, `depends.minecraft` equals the targets file, `depends.java` present.
- Class major version is at most 65 for 1.21.11 and 69 for 26.x, nested jars included.
- Every class in every mixin config and every entrypoint exists in the jar; `compatibilityLevel` suits the target.
- Declared nested jars are present; no classes from another target's platform module.
- 1.21.11: the shipped jar is the remapped one (no unmapped Mojang names in Minecraft references).
- Exactly one publishable jar; name matches `alumite-<target>-<sha>.jar`.
- The client starts and loads a world (spec section 16). A green compile alone does not add a version to `minecraft`.

## 7. Updater design [R]

Request: `GET /updater/check?version=<modVersion>&minecraft=<running version>`.

Response (old clients use Gson and ignore extra fields):

```json
{ "latestVersion": "26.3-1a2b3c4", "upToDate": false, "downloadUrl": "https://github.com/...",
  "sha256": "<hex>", "size": 4087688, "minecraft": ["26.3"] }
```

Client:

1. Read the running version from Fabric Loader's `minecraft` container. Do not parse it from the mod version.
2. Refuse a response without `sha256`, or whose `minecraft` lacks the running version.
3. After download verify size and SHA-256, then open the jar and check `id == alumite`, `version == latestVersion`, and that `depends.minecraft` (parsed with Fabric's `VersionPredicate`) and `depends.java` are satisfied by this runtime.
4. Stage as `FascinatedUtils-update-<version>.staged`; keep the expected hash in memory or a sidecar.
5. At startup delete staged files from earlier sessions. In `applyStaged` install only the file validated in this session, after re-checking hash and predicate. This removes the newest-mtime scan.
6. On any failure delete the download and keep the current jar.
7. Move the class to shared code; replace `Util.getPlatform()` with an `os.name` check.

Keep the host allowlist, redirect checking, size cap and Windows helper. The hash comes from the same trust domain as the URL, so it detects corruption and mix-ups, not a compromised backend or repo. Signing is out of scope.

## 8. Required backend changes (Alumite-API)

**B1 (now, before anything else):**

- Derive the client's Minecraft version: `minecraft` query parameter if present, otherwise `version` up to the last `-`. Add `minecraft: z.string().optional()` to the controller schema.
- Fetch `GET /repos/{repo}/releases?per_page=100` (skip drafts and prereleases) instead of `/releases/latest`; keep following pages until each Minecraft version seen in requests or the manifest has a match, or cap at 3 pages.
- Pick the newest release holding an artifact for that version: legacy releases by jar name `alumite-<mc>-<sha>.jar`, exact `<mc>` match.
- No match, or no derivable version (`dev`, missing): return `upToDate: true`, `latestVersion` = the sent version (or empty), `downloadUrl: null`. Old clients stop at `upToDate`. Never fall back to another version's jar; delete the "any jar" fallback.

**B2 (with the new release format):**

- Read `manifest.json` from each release; select by `artifacts[].minecraft`; take `latestVersion` from `artifacts[].version`, never from the tag.
- Return `sha256`, `size`, `minecraft`; extend `UpdateCheckResultSchema`, `GitHubReleaseSchema` (`draft`, `prerelease`, `published_at`).
- Cross-check the manifest hash against GitHub's asset `digest`; skip the artifact on mismatch.
- A release with an unknown manifest `schema`, or a missing asset, is skipped, not served.
- Cache parsed manifests by release id and `updated_at` to stay within the unauthenticated rate limit (60/h), since jar and manifest downloads do not count.

No database or auth change is needed.

Old-client outcomes after B2:

| Client | Sends | Gets |
|---|---|---|
| Released 26.1.2 build | `26.1.2-<sha>` | newest 26.1.2 artifact if that target is still built, else the last legacy 26.1.2 jar |
| Released 26.3 build | `26.3-<sha>` | newest 26.3 artifact |
| Partial release without the client's target | any | that target's previous release, or `upToDate` |
| `dev` or unparseable | `dev` | `upToDate` |

Caveat: after many releases the last 26.1.2 jar can fall outside the pages scanned; the client then gets `upToDate`, which is safe.

Released clients have no validation, so the backend is their only protection.

## 9. Order of work and tests

1. B1, deployed and checked with `curl` for `26.1.2-*`, `26.3-*`, `dev`, no parameter.
2. Data: fixtures, then explicit module ids, then preservation merge, then the sub-setting fix.
3. Updater validation (client) and B2.
4. Matrix workflow and manifest. Last, because it depends on B1 and B2 and on the module split.

| ID | Updater or release test | Expect |
|---|---|---|
| U1 | Backend: each legacy version string against mixed old and new releases | only the matching Minecraft version |
| U2 | Backend: partial release, draft, broken manifest, digest mismatch | previous good artifact |
| U3 | Current released client response shape against B2 (contract fixture for `UpdateCheckResult`) | parses; upgrade installs |
| U4 | Client: wrong hash, truncated file, wrong `id`, wrong version, wrong Minecraft predicate, needs newer Java | nothing staged |
| U5 | Client: stale staged file for another target, then shutdown | deleted, not applied |
| U6 | Client: untrusted redirect, oversize body | rejected (existing behaviour) |
| U7 | CI: jar with wrong `depends`, class version or missing mixin | validation fails |
| U8 | Workflow with one forced target failure | no release; with `allow_partial`, release lists the failure |

## 10. Unverified items

- Whether any user instances run 1.21.11 builds: none of the 138 release tags is 1.21.11, so assume it is a new target.
- Behaviour of older Minecraft with 26.3-only key names (section 3).
- Chat component JSON compatibility across 1.21.11, 26.1.2, 26.3 and 26.4.x. Test by loading one fixture history on each.
- The deployed API commit: Coolify tracks `master` at `HEAD`; the live response matches that source, but the exact deployed SHA was not checked.
