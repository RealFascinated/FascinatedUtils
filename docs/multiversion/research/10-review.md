# 10 Review of 01-05

> **Historical.** This planning record predates the current layout (`core/`, `common/`, `versions/<mc>/`). Paths such as `mc/<capability>`, `mc_dirs` and `devtools_dirs` are kept as written at the time. For the current layout see [README.md](../README.md) and [DECISIONS.md](../DECISIONS.md).

Paths are relative to `docs/multiversion/`. Line numbers are as of this review; apply bottom-up per file so they stay valid.

Spec 19A-K: all covered (A-C, E, G in 01; D in 02; F in 03; H in 04; I-K in 05). Not re-checked: the Gradle files in 01 G against research/05, the Fabric/Iris versions against research/04, the capability enum against research/08 section 4. No build was run.

## Blockers

### B1. Three different rules for which `mc/` directories P4 creates
`01-architecture.md:78` (only `mc/common`, `mc/devtools`), `04-tasks.md:533-546` (also `input-sdl`, `screen-gui`, `draw-extractor`), `02` "Destination" and `03` "Owner" (every capability directory). No P5-P8 task moves code out of `versions/26.3`, so 02/03 must win.
- `01-architecture.md:78`: replace the second and third sentences' rule "After P4 only ... proves it is shared." with: "P4 creates every directory that 26.3 compiles (the 26.3 column of B.2) and moves code to the destinations in `02-class-inventory.md`. `mc/input-glfw` and `mc/screen-minecraft` are created in P6 and P7."
- `04-tasks.md` P4-T04 **Files**: replace "new `mc/common`, `mc/input-sdl`, `mc/screen-gui`, `mc/draw-extractor`, `mc/devtools`" with "new `mc/devtools` and every directory in the 26.3 row of `01-architecture.md` section G, plus `mc/common`".
- P4-T04 **Changes**: replace "a capability directory holds one variant of one subsystem that two or more targets will share (...). Everything else stays in `versions/26.3`." with "a capability directory holds one variant of one subsystem; the destination of each file is the one in `02-class-inventory.md`. Only files listed there as `versions/26.3` stay."
- P4-T04 **Guidance**: replace "when in doubt leave a class in `versions/26.3`; a port moves it out when a second user appears." with "follow `02-class-inventory.md`; a class that fails on a later target moves then."

### B2. Per-target `mc_dirs` in 04 is wrong or incomplete
`01` section G (table at about line 1033) is correct. `common` must not be listed (`01:842` adds it itself).
- `04-tasks.md:565` (P5-T01): `1.12.5+26.4.1` -> `1.12.5+mc26.4.1`; replace "`mc_dirs` common, input-sdl, screen-gui, draw-extractor" with "`mc_dirs` as the 26.4.1 row of `01-architecture.md` section G (no `draw-extractor`; `GuiCanvas` for 26.4.1 lives in `versions/26.4.1`)".
- `04-tasks.md:645` (P6-T01): replace "`mc_dirs` common, input-glfw, screen-gui, draw-extractor" with "`mc_dirs` as the 26.2 row of `01-architecture.md` section G".
- `04-tasks.md:686` (P7-T01): replace "Iris API compiled against `1.10.9`; `mc_dirs` common, input-glfw, screen-minecraft, draw-extractor" with "Iris API `1.10.9+mc26.1.1`; `mc_dirs` as the 26.1.2 row of `01-architecture.md` section G".
- `04-tasks.md:727` (P8-T01): append to **Changes** "; `mc_dirs=screen-minecraft,input-glfw,debug-entry-register,map-render`".
- `02-class-inventory.md` "Source directories" table: add rows "`mc/screen-minecraft` | 1.21.11, 26.1.2 | `Screens` implementation using `Minecraft.setScreen`" and "`mc/input-glfw` | 1.21.11, 26.1.2, 26.2 | GLFW key/button translation".

### B3. P3-T15 / P2-T04 assertion "no `debug/perf` in the jar" cannot pass
`02-class-inventory.md:211,226,227,231,233` put `PerfMode`, `NanoSamples`, `PerfAllocation`, `PerfProbe`, `PerfStartup` in `core` (shipped). `01` also describes a `core/src/devtools` source set that 02 and 04 never create.
- `04-tasks.md` P2-T04 (line 240) and P3-T15 **Verify** (line 470): replace "no `debug/perf` class" / "`unzip -l` of the jar shows no `debug/perf`" with "the only `debug/perf` classes in the jar are `PerfMode` and `core/{NanoSamples,PerfAllocation,PerfProbe,PerfStartup}` (plus their nested classes)".
- `01-architecture.md`: delete the tree line `devtools/java/  perf runner, report, comparison (not shipped)` (line 107); delete the `core` devtools table row (line 183); in line 217 delete "`core/src/devtools`, "; delete the `devtoolsJar`/`devtoolsElements` block (lines 815-821); delete line 885 `devtoolsBundled project(path: ':core', ...)`; in line 968 delete the sentence starting "The core devtools classes must be part" to the end of that paragraph.

### B4. `Mth.clamp` stays in files that 26.4.1 compiles
26.4.1 `Mth` has no `clamp`. P3-T01 excludes `renderer/` and `mixin/`, but `CameraMixin.java:35`, `ClientLevelMixin.java:130`, `RoundedRectRenderState.java:117-134` and `Renderer2D.java:99,135` use it and are not 26.3-only.
- `04-tasks.md:283` (P3-T01 **Files**): replace "all `Mth.`/`ARGB` users outside `renderer/` and `mixin/`" with "all `Mth.`/`ARGB` users outside `renderer/` and `mixin/`, plus every `Mth.clamp` call inside them".
- Same task **Verify**: add "; `rg 'Mth\.clamp' $SRC` prints nothing".

### B5. `Screens`/`UiScreen` signature differs
`01-architecture.md` E.4 (Screens block, about line 435) vs `04-tasks.md:375`.
- `04-tasks.md:375`: replace "`UiScreen` (abstract: title key, render, dispatch, pausesGame, onClose), `Screens { open; back; close; anyOpen; setTextInputActive }`" with "`UiScreen` and `Screens { open; close; isOpen; setTextInputActive }` exactly as in `01-architecture.md` E.4".

### B6. No P3 task makes the three screen-mixin fixes that 03 assigns to P3
`ChatScreenMixin.java:55,109` (`gui.hud`), `PauseScreenMixin.java:39` and `JoinMultiplayerScreenMixin.java:16` (`gui.setScreen`); see `03-mixin-matrix.md:33,52,56,61`.
- `04-tasks.md:374` (P3-T08 **Files**): add "`PauseScreenMixin`, `JoinMultiplayerScreenMixin` (open and close through `Screens`)".
- `04-tasks.md:387` (P3-T09 **Files**): add "`ChatScreenMixin` (reach chat through `ChatLog`)".
- `04-tasks.md:451` (P3-T14 **Prerequisites**): "after T05 for the files it shares" -> "after T05 and T08 for the files it shares".

## Should fix

### S1. "Fails today" counts miss those three mixins (26.1.2 has no `Gui.setScreen`/`Gui.hud`)
Today: 1.21.11 = 39, 26.1.x = 21. After P3-T08/T09: 38 and 18, so the porting estimates (`04:711,765`, `05:159,184,185`, `09:17`) stay.
- `03-mixin-matrix.md:52` and `:56`: second mark (26.1) ✓ -> ✗.
- `03-mixin-matrix.md:61`: first two marks (1.21.11, 26.1) ✓ ✓ -> ✗ ✗.
- `03-mixin-matrix.md:120`: `**38** | **18**` -> `**39** | **21**`.
- `03-mixin-matrix.md:33`: replace "The ✓ marks for 1.21.11 and 26.1.x in research/02 missed these calls; after the P3 change they hold as far as this check goes." with "research/02 missed these calls; this table marks them ✗. After P3-T08/T09 they apply, leaving 38 (1.21.11) and 18 (26.1.x)."
- `01-architecture.md:289`: `| 38 | 18 | 8 | 0 | 8 |` -> `| 39 | 21 | 8 | 0 | 8 |`.
- `research/02-mixins.md:9`: "1.21.11: 38, 26.1.x: 18" -> "1.21.11: 39, 26.1.x: 21"; line 10: "29 entries" -> "28 entries", "40 need" -> "41 need"; line 36 second mark ✓ -> ✗; line 40 second mark ✓ -> ✗; line 45 first two marks ✓ ✓ -> ✗ ✗ and "shared (all 8)" -> "group 26.2–26.4".

### S2. `java_release` in gradle.properties contradicts D7
`04-tasks.md:200`: delete "`java_release`, " and after "`targets.json`: [...]" add "; the Java release comes from its `java` field".

### S3. Contract names in 02 differ from 01/04
`02-class-inventory.md`:
- lines 119, 179, 197, 522, 837, 883, 886, 899: `KeyBindings` -> `Keybinds`.
- line 179: `KeybindHandle` -> `BindingHandle`.
- line 405: `GameText contents` -> Adventure `Component contents`.
- line 419: `MouseButton button` -> `PointerButton button`.
- line 522: `InputKey` -> `InputBinding`.

### S4. Contracts used by 02 but missing from 01's catalogue, and inventory items with no task
`WorldIdentity`, `CameraControl`, `ShaderPackStatus`, `ChatDecorator`, `ResourceProbe`, `Desktop` appear in 02 only. No 04 task lists `AlumiteAuthManager`/`Alumite` (`SessionService`), `MusicModule`, `VibrancyModule`, `WaypointRepository`, `ScreenshotScreen`/`ScreenshotViewerScreen`, `AutoGG` as P3 work.
- `01-architecture.md` E.3 table: add rows (all "Implemented in `mc/common`"): `WorldIdentity` (world/server key for waypoint storage; user `WaypointRepository`), `CameraControl` (perspective and freelook keybind; `FreelookModule`), `ShaderPackStatus` (`boolean isActive()`, Iris; `VibrancyModule`), `ChatDecorator` (component restyling; `ChatModule`), `ResourceProbe` (`boolean exists(AssetId)`; `ModuleIcons`), `Desktop` (open folder; screenshot screens). Add the six to the `Platform` record.
- `04-tasks.md:297` (P3-T02 **Changes**): add "`WorldIdentity`, `CameraControl`, `ShaderPackStatus`, `ChatDecorator`, `ResourceProbe`, `Desktop`, " before "`Capability {`".
- `04-tasks.md:387-388` (P3-T09): add to **Files** "`Alumite`, `AlumiteAuthManager`, `MusicModule`, `VibrancyModule`, `WaypointRepository`, `FreelookModule`, `AutoGG`, `ModuleIcons`, screenshot screens"; add to **Changes** "implement `SessionService`, `SoundControl`, `MainThread`, `WorldIdentity`, `CameraControl`, `ShaderPackStatus`, `ResourceProbe`, `Desktop`".

### S5. `Platform` record is assigned to two tasks
`04-tasks.md:297` (P3-T02): delete "`Platform` record of the above" (keep the rest). P3-T11 **Changes** (about line 414): prefix "create the `Platform` record as in `01-architecture.md` E.1; ".

### S6. Entrypoints: 01 and 02 disagree, and no task creates `AlumiteClient`
`01-architecture.md:1065` drops `AlumiteMod` and datagen; `02-class-inventory.md:70,111` keep them. `DataGenerator` only creates an empty pack.
- `02-class-inventory.md:70`: Destination `deleted (P3)`; Refactoring "`MOD_ID` moves to core `BuildInfo`; `main` entrypoint removed".
- `02-class-inventory.md:111`: Destination `deleted (P3)`; Refactoring "remove with the datagen entrypoint and `fabricApi.configureDataGeneration`".
- `01-architecture.md:1065`: delete "; **[U]** confirm datagen is unused before deleting it" (keep the closing punctuation).
- `04-tasks.md:414` (P3-T11 **Changes**): add "rename the client entrypoint to `minecraft/AlumiteClient`; delete `AlumiteMod`, `DataGenerator`, their `fabric.mod.json` entrypoints and `configureDataGeneration`". `02` line 110 (`Client`) keeps its split.

### S7. Order table allows overlapping or premature work
- `04-tasks.md:42` (P0 row): "any time before P1-T05" -> "any time before P1-T05; T03 before P1-T04".
- `04-tasks.md:44` (P2 row): "then T02, T03, T04, T05; T06 after T04" -> "then T02, T04, T05; T03 after T02; T06 after T03 and T04".
- P3-T10 (lines 399 and 407): prerequisites/depends "T02" -> "T02, T03" (T03 moves `Client.TURBO_*` into the turbo packages).

### S8. Debug entry registry name (26.4.1)
It is `BuiltInClientRegistries.DEBUG_SCREEN_ENTRY` (checked in 26.4.1 sources).
- `02-class-inventory.md:968` and `03-mixin-matrix.md:54`: `BuiltInRegistries` -> `BuiltInClientRegistries.DEBUG_SCREEN_ENTRY`.

## Minor
- `01-architecture.md:655`: `"zoommodule"` -> `"zoom"` (`Module.idFromModuleClass` strips the `Module` suffix).
- `02-class-inventory.md` "Depends on" bullet: append "`S1`, `S3`, `S4`, `G1` are the steps of the same names there."
- `02-class-inventory.md:138-140`: "see 8" -> "see research/01 section 8".
