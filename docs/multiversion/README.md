# Multi-version layout

This is the current layout and how to add a Minecraft version. Binding decisions are in [DECISIONS.md](DECISIONS.md). The numbered documents and `research/` are the migration plan and its evidence; they record the paths at the time and are not updated for the current layout.

## Layout

- `core/`: Minecraft-free Gradle project (`--release 21`). Holds the contracts that each version implements.
- `common/src/main/{java,resources}`: shared sources compiled identically into every version.
- `common/src/devtools/{java,resources}`: devtools source set (integration test harness and debug mixins). Not part of release jars.
- `versions/<mc>/`: one Loom project per Minecraft version (`:versions:<mc>`). Holds that version's implementations of the contracts (for example `platform/client/ClientAccess`), its version-only mixins and resources, its `src/devtools` part, and `gradle.properties` (Minecraft, Fabric API, Adventure, Iris and Sodium versions).
- `versions/targets.json`: one entry per version project with the project id, tested Minecraft versions and Java release. `settings.gradle` includes every entry; `-Pmc=<version>` builds only one.

## Adding a version

1. Copy the closest existing version directory (for example `versions/26.3`) to `versions/<mc>`. Its `build.gradle` applies the `alumite.mc` and `alumite.mc-common` build-logic plugins, which do the rest.
2. Set `gradle.properties`: `minecraft_version`, `minecraft_data_version`, `fabric_version`, `adventure_version`, and the Iris and Sodium Modrinth version ids.
3. Add an entry to `versions/targets.json` with the project id, the Minecraft version list and the Java release. The build logic reads it for `depends`, the manifest and the artifact checks.
4. Implement the version-specific contracts under `src/main/java`, for example `platform/client/ClientAccess` and `platform/hud/HudAccess`. Code that is identical across targets goes in `common/` instead, not into the new version.
5. Put the version's mixin configs in `src/main/resources`. `mixin-count.txt` and `mixin-fingerprints.txt` are read by `verifyMixins`; start from a sibling version's files and update them when `verifyMixins` reports a mismatch.
6. Verify: `sh ./gradlew -Pmc=<mc> :versions:<mc>:verifyMixins :versions:<mc>:verifyArtifact`, then run `scripts/smoke.sh` for the version and record the result.
