# 04 - Version matrix and dependencies (spec sections 6, 13, 19C)

Metadata collected 2026-12-31. **[V]** = verified from the Mojang manifest/jars, Fabric meta/Maven, Maven Central, codemc, Modrinth or this repo. **[A]** = assumed or proposed, not proven by a build. Nothing was built or published.

## 1. Minecraft releases [V]

All stable releases from 1.21.11 to 26.4.1 (26.4.1 is the newest release).

| MC | Released | Java | Obfuscated | Protocol | Data ver | Resource / data pack | Loom plugin [A: id choice] |
|---|---|---|---|---|---|---|---|
| 1.21.11 | 2025-12-09 | 21 | **yes** (mappings published) | 774 | 4671 | 75.0 / 94.1 | `net.fabricmc.fabric-loom-remap` |
| 26.1 | 2026-03-24 | 25 | no | 775 | 4786 | 84.0 / 101.1 | `net.fabricmc.fabric-loom` |
| 26.1.1 | 2026-04-01 | 25 | no | 775 | 4788 | 84.0 / 101.1 | same |
| 26.1.2 | 2026-04-09 | 25 | no | 775 | 4790 | 84.0 / 101.1 | same |
| 26.2 | 2026-06-16 | 25 | no | 776 | 4903 | 88.0 / 107.1 | same |
| 26.3 | 2026-09-15 | 25 | no | 777 | 5023 | 97.1 / 121.0 | same |
| 26.4 | 2026-12-08 | 25 | no | 778 | 5136 | 104.0 / 129.0 | same |
| 26.4.1 | 2026-12-17 | 25 | no | 779 | 5141 | 104.0 / 129.0 | same |

## 2. Which patches can share a jar

Method: compared every class in the client jars by hash, then compared member signatures of the changed classes (own class-file parser; synthetic members ignored).

| Pair | Classes changed | Signature changes | Mixin targets among changed |
|---|---|---|---|
| 26.1 vs 26.1.1 | 3 | 0 | none |
| 26.1 vs 26.1.2 | 9 | `Checkbox` only (2 members added) | none |
| 26.4 vs 26.4.1 | 56 + 1 new | 16 classes (Realms upload, renderpearl debug, game rules, `GameConfig`) | `Camera` (field added only), `Minecraft` (inner classes/bodies) |

So **5 jars**: `1.21.11`, `26.1-26.1.2`, `26.2`, `26.3`, `26.4-26.4.1`. [V] for the signatures; [A] that mixin injection points still apply: boot each patch before claiming it, especially `Minecraft` and `Camera` on 26.4/26.4.1. `26.2`, `26.3`, `26.4` each have a different protocol, resource format and dependency set, so no sharing across minors.

Compile each shared jar against the lowest patch (26.1, 26.4) so newer-only API cannot leak in [A]. `fabric.mod.json` `minecraft` ranges: `1.21.11`, `>=26.1 <=26.1.2`, `~26.2` (or exact `26.2`), `26.3`, `>=26.4 <=26.4.1`. List exact upper bounds so an untested patch is refused. Today the file expands to one exact version.

Source sharing is a separate question from jar sharing. Current (26.3) source against each jar's class list [V] (name presence only, not signatures; 1.21.11 checked against Mojang mappings):

| MC | Mixin target classes missing (of 63) | Imported MC classes missing (of 295) | `com.mojang.renderpearl` classes | `com.mojang.blaze3d` classes | Render era [A] |
|---|---|---|---|---|---|
| 1.21.11 | 10 | 60 | 0 | 219 | A: pre-`GuiGraphicsExtractor` GUI, obfuscated |
| 26.1 - 26.1.2 | 3 | 29 | 0 | 249 | B: extraction GUI, blaze3d |
| 26.2 | 1 | 24 | 0 | 355 | C: blaze3d expanded |
| 26.3 | 0 | 7* | 249 | 147 | D: renderpearl split |
| 26.4 - 26.4.1 | 0 | 12 | 285 | 159 | D: renderpearl |

\* 7 names miss even on 26.3, the version this repo builds on, so they are matcher noise (nested/static imports). Subtract 7 from the other rows for a rough real count (~53 / 22 / 17 / 0 / 5).

## 3. Dependency matrix per jar

| | 1.21.11 | 26.1-26.1.2 | 26.2 | 26.3 | 26.4-26.4.1 |
|---|---|---|---|---|---|
| Java release | 21 | 25 | 25 | 25 | 25 |
| Fabric Loader [V] | 0.20.1 | 0.20.1 | 0.20.1 | 0.20.1 | 0.20.1 |
| Fabric API [V] | 0.141.7+1.21.11 | 0.155.5+26.1.2 (declares all three) | 0.161.2+26.2 | 0.170.0+26.3 | 0.170.1+26.4.1 (declares 26.4 too) |
| Adventure platform fabric [V] | 6.8.0 | 6.9.0 | 7.1.1 | 7.2.0 | 7.3.0 |
| bundled adventure-api [V] | 4.25.0 | 4.26.1 | 5.2.0 | 5.2.0 | 5.2.0 |
| Iris (compile API) [V] | 1.10.8 | 1.10.9 (26.1, 26.1.1) / 1.11.4 (26.1.2) | 1.11.4 | 1.12.3 | 1.12.5+26.4.1 |
| Iris Modrinth version id [V] | ka9PDlsN | MwcLS51S / sZbVsl2Q | gxZWWnKH | fvZhQOqk | nBF8yX1c |
| Sodium Iris pairs with [V] | 0.8.x (0.8.14, latest 0.8.15) | 0.8.9 (26.1, 26.1.1) / 0.9.x (26.1.2) | 0.9.x | >=0.9.3 | >=0.9.3 |
| Lombok [V] | 1.18.48 | 1.18.48 | 1.18.48 | 1.18.48 | 1.18.48 |
| SnakeYAML [V] | 2.7 | 2.7 | 2.7 | 2.7 | 2.7 |
| webp-imageio [V] | 0.1.6 | 0.1.6 | 0.1.6 | 0.1.6 | 0.1.6 |
| occlusionculling [V] | 0.0.8 (snapshot) | same | same | same | same |

Notes:
- **Iris/Sodium trap [V]:** Iris 1.11.x for 26.1 needs Sodium 0.9.x, which exists only for 26.1.2 (Sodium 26.1/26.1.1 stops at 0.8.9). The shared 26.1 jar must work with Iris 1.10.9 and 1.11.4. The mod uses only `IrisApi` and `IrisProgram` (both present in all six jars); compile against 1.10.9 and smoke-test both [A].
- The mod does not import Sodium; it is needed only to run Iris in dev. ModMenu is not a dependency today (latest: 17.0.1 / 18.0.2 / 20.0.5 / 21.0.3 / 22.0.0-rc.3 beta).
- **Adventure:** 6.x on 1.21.11 is intermediary-mapped (`modImplementation` + `include`); 6.9.0 onwards is unobfuscated. Ranges in its `fabric.mod.json`: 6.8.0 `>1.21.10 <1.22`, 6.9.0 `>1.21.11 <26.2`, 7.1.1 `~26.2-`, 7.2.0 `~26.3-`, 7.3.0 `~26.4`. The 4.x to 5.x API jump falls between 26.1 and 26.2; shared code must compile against both (the mod uses `MiniMessage` and `MinecraftClientAudiences`, the latter present in 6.8.0/6.9.0 shared jars).
- **Fabric API renames [V]:** 1.21.11 has `ClientCommandManager`, `KeyBindingHelper`, `WorldRenderEvents`; 26.x has `ClientCommands`, `KeyMappingHelper`, `LevelRenderEvents`. 26.4 also has no class named `LevelRenderContext`, which this repo imports: inspect before porting.
- Loader: 26.4 Fabric API needs >=0.20.0 and Adventure 7.3.0 needs >=0.20.1, so 0.20.1 everywhere. `depends.fabricloader` should be `>=0.20.1`; add `java` per jar, and replace `"fabric-api": "*"` with a floor [A].

### Build tooling
- [V] Repo today: Gradle 9.8.0, Loom 1.19.7, single project, `release = 25`.
- [V] Both plugin ids are published for 1.19.7. Loom 1.19.7's Gradle metadata requires a **Java 25 JVM** and plugin API 9.8.0; so the whole build (including 1.21.11) runs on JDK 25, with `options.release = 21` for 1.21.11 and any shared Java-only core.
- [V] Newer exist: Loom 1.20.2 (needs Gradle 9.9.0+), Gradle 9.9.4. [A] Keep 1.19.7 + 9.8.0 for the migration and upgrade as a separate change.
- [V] Intermediary exists for 1.21.11 only (26.x returns the `0.0.0` placeholder). 1.21.11 uses `mappings loom.officialMojangMappings()` so names match 26.x [A].
- [A] Mixing the two plugin ids in one build is unproven (the spec only reports a two-subproject 26.3 prototype); prove 1.21.11 + 26.x in one Gradle invocation as the first spike.

## 4. My Maven repository

Found [V]: `Prism/clients/java/build.gradle.kts` publishes to `https://maven.fascinated.cc/releases` (Reposilite) with Gradle properties `mavenUsername` / `mavenPassword`; its workflow `.github/workflows/java-client.yml` maps repo secrets `MAVEN_USERNAME` / `MAVEN_PASSWORD` to `ORG_GRADLE_PROJECT_*`. No `~/.gradle/gradle.properties` or `~/.m2/settings.xml` exists on this machine.

Not verified: that the `releases` repo exists or is publicly readable. Anonymous lookups return 404 (including `/api/maven/details/releases`: "Repository releases not found"), the root listing is empty, `private` returns 401, and Prism has no `java-client-v*` tag, so nothing seems to have been published yet. **Confirm in the Reposilite dashboard before relying on it.**

### Proposed coordinates [A]
Only host what has no reliable public source. Never reuse upstream group ids.

| Artifact | Coordinate | Host? |
|---|---|---|
| Iris API only | `cc.fascinated.thirdparty:iris-api:<irisVersion>+mc<mc>` e.g. `1.12.5+mc26.4.1` | yes (recommended) |
| Iris full jar (dev runtime) | `cc.fascinated.thirdparty:iris:<irisVersion>+mc<mc>` | only if wanted, see section 6 |
| occlusionculling | `cc.fascinated.thirdparty:occlusionculling:0.0.8-20240302.230836-1` | yes: snapshot-only upstream, can be purged (MIT) |
| Everything else | upstream coordinates (Fabric Maven, Maven Central) | no |

Alternative with no rehosting: Modrinth Maven, `maven.modrinth:iris:<version id from section 3>` (POM for nBF8yX1c resolves [V]). The spec asks for Iris on your Maven, so this is the fallback, and the natural source for Sodium in dev runs.

### Publishing workflow [A]
1. Commit a lock file (e.g. `thirdparty/artifacts.json`): coordinate, upstream URL, upstream version id, size, SHA-512 (Modrinth) or SHA-256, licence, source tag URL.
2. A `workflow_dispatch`-only workflow downloads each entry, verifies the hash and fails on mismatch, optionally extracts `net/irisshaders/iris/api/**`, writes a POM (licence, SCM URL, upstream version) plus licence file, and publishes with `maven-publish`.
3. Skip coordinates that already exist; keep redeploy disabled on the repo. Never overwrite a published version.
4. Secrets: `MAVEN_USERNAME` / `MAVEN_PASSWORD`, a deploy token limited to `/cc/fascinated/thirdparty`. PR builds need no credentials (public read). If the repo must be private, CI and every developer need read tokens in `~/.gradle/gradle.properties`.
5. Bootstrap order: publish first, then delete `libs/` and `compileOnly files(...)`.

### Gradle resolution [A]
```groovy
repositories {
    exclusiveContent {
        forRepository { maven { url = 'https://maven.fascinated.cc/releases' } }
        filter { includeGroup 'cc.fascinated.thirdparty' }
    }
    mavenCentral()
}
```
- Drop `jitpack.io` (nothing in the dependency list needs it) and the codemc snapshot repo once occlusionculling is rehosted [A: confirm with `./gradlew dependencies`].
- Per version module: `minecraft`, loader, Fabric API, Adventure (`include`), Iris API (`compileOnly`). Shared: Lombok (`compileOnly` + `annotationProcessor`), SnakeYAML / webp / occlusionculling (`implementation` + `include` in every jar). 1.21.11 uses `modImplementation` / `modCompileOnly` for mod jars; plain libraries stay `implementation` + `include`.
- `include` is not transitive. SnakeYAML, webp-imageio and occlusionculling have no runtime dependencies [V: POMs show test scope only, or none]; Adventure and Fabric API jars nest their own.
- Put versions in `gradle/libs.versions.toml` or per-version `gradle.properties`; no dynamic versions or snapshots.

## 5. Checksums and reproducibility

- Today there is no `gradle/verification-metadata.xml` and no `distributionSha256Sum` [V].
- Add `gradle/verification-metadata.xml` (`./gradlew --write-verification-metadata sha256 build` for every target), and `distributionSha256Sum=bafd5ce9cfaea0fbccfdc8439a1ac42fbd4cd9c89dc9a988228d8a2639a58e6c` for gradle-9.8.0-bin [V, from services.gradle.org]. Loom's generated/remapped artifacts may need `trusted-artifacts` entries [A].
- Set `preserveFileTimestamps = false`, `reproducibleFileOrder = true` on archive tasks [A].
- Modrinth downloads in section 7 matched the published SHA-512 [V]. Mojang version JSONs and client jars matched the manifest SHA-1 [V].
- The current local `libs/iris-fabric-1.11.7+mc26.3.jar`: sha1 `fa03640ba1e4ef2f7ae3619c6373a06e46d0ba2c` [V]; not compared with an upstream file.

## 6. Redistribution licences

Not legal advice.

| Component | Licence [V] | Effect |
|---|---|---|
| Iris | LGPL-3.0-only | Rehosting unmodified jar is allowed with licence text and source link. |
| glsl-transformer 3.0.0-pre3 (nested in Iris) | **AGPL-3.0** (upstream LICENSE/README on `main`); the nested jar ships no licence file | Publicly rehosting the full Iris jar also conveys AGPL object code: must pass on the licence and corresponding source. Its extra permissions are granted to specific projects, do not assume they cover you. |
| jcpp / antlr4 runtime (nested in Iris) | Apache-2.0 / BSD-3-Clause [A] | keep notices |
| Sodium | Polyform Shield 1.0.0 | Do not rehost; not needed for compile. Use Modrinth Maven for dev runs. |
| Fabric API | Apache-2.0 | from Fabric Maven, not bundled |
| Adventure platform fabric | MIT | bundled: include notice |
| SnakeYAML, webp-imageio | Apache-2.0 | bundled: include licence; webp-imageio also embeds native libwebp (BSD) [A] |
| occlusionculling | MIT (jar contains LICENSE) | rehost and bundle OK |
| Lombok | MIT | compile only |

Recommendation [A]: publish an **API-only** Iris jar (the `net/irisshaders/iris/api` classes, LGPL, with licence and source tag URL). It is all the mod compiles against and excludes the AGPL code. If the full jar must be hosted, make that repo private or ship the AGPL/LGPL notices and source links.

Related finding [V]: `build.gradle` copies `LICENSE` into the jar but the file is `LICENSE.txt`, so nothing is copied. Release jars should also carry third-party notices.

## 7. Release/updater points that touch this matrix

- [V] `create-release.yml` builds one jar (`ls build/libs/*.jar | head -n1`), one `minecraft_version` in `release_info.json`, tags `<mc>-<sha>`.
- [V] `Updater` calls `/updater/check?version=<mod version>`; `UpdateCheckResult` has no checksum or MC field. Releases set the mod version to `<mc>-<sha>`, so the backend can derive MC from it; whether it does is unverified (backend source not found under `~/Projects`).
- [A] Name artifacts `alumite-<modVersion>+mc<lowestPatch>.jar`, send the running MC version, return SHA-256, and check the downloaded jar's `fabric.mod.json` range before staging. Existing clients must keep receiving the right jar from their version string.

## 8. Open items
1. Does `maven.fascinated.cc/releases` exist, is it public-read, and which token may publish `cc.fascinated.thirdparty`?
2. API-only Iris jar (recommended) or full jar?
3. Spike: build 1.21.11 (remap) and 26.x in one Gradle build.
4. Boot test each patch in the two shared jars; test Iris 1.10.9 and 1.11.4 against the 26.1 jar.

## Appendix: SHA-256 of inspected files [V]
```
5b6b5124c74407ffe4945f8da61491731cbf697f0bba4b14257e0ff977dac087  iris-fabric-1.10.8+mc1.21.11.jar
aea0eefb174d19ad97a812b6de2e304f0d3abc50357b316908cf1035f1514b07  iris-fabric-1.10.9+mc26.1.1.jar
69bdb6899ba006cf91b16565e4445a7a4f331e39b790c81c99626814bf6e22df  iris-fabric-1.11.4+mc26.1.2.jar
f1f7ab57c974d193ba33aa285864a0ded949216f402116fceaf4dc7739b4dd7c  iris-fabric-1.11.4+mc26.2.jar
b05f37e8820296bdfcedd79951bc2ed47703289a9c6752d41ec2b533423b15b9  iris-fabric-1.12.3+mc26.3.jar
86b1bc1c18d1ea41d2a752a35ec1f1b4bf2fc0f5c957fda5895ba1fcc247f51d  iris-fabric-1.12.5+mc26.4.1.jar
63bcf20cf433fd6eade427be0303827b0b84c2bc48669a40037276c5e339c6be  fabric-api-0.141.7+1.21.11.jar
3cc16f548efd65e5adfd3e842f46ae927ee87cd01e702fad890c3975209395bd  fabric-api-0.155.5+26.1.2.jar
4bedc5106b3d27aa77f55a2c496249279e8051ce206935a7e30dba2c9bac040f  fabric-api-0.161.2+26.2.jar
b09d2387498d66f1abaf68a88ad7d26e9f59d2a3eb75e6f7c4cd25b4972ce63b  fabric-api-0.170.0+26.3.jar
f12968c58ba86ada3840f3cab59db7e695974498b7aa85f7b8c759201a1f977b  fabric-api-0.170.1+26.4.1.jar
9b2e5e6ae111c4f9eae770a2f8f16ab1c6434410e6293b40f5549ff682d74a5d  adv-6.8.0.jar
8e7ed6b6ceb71c6f0f8dd79f9394605d5ea1ba74171323803ef963611f6be98a  adv-6.9.0.jar
077f1e66b49a54b820164b34742618543fa1a90a2000283d52335cb135c33bce  adv-7.1.1.jar
feef99c49b05f38ff2e8a8e4ea7dbac141cd2ccca26a08aad258a756c6f37cdb  adv-7.2.0.jar
a1d64129d2a3325d02a246f4fe40ea0825ec47bcb51b7c94c0d5ce148d950d34  adv-7.3.0.jar
2e194eba45a67dee19a4e272f4a04b18de8054e9f598b094382f6dae0b0e4b5e  snakeyaml-2.7.jar
3d30473ef5cadf126a25b2613cbe36218ba7d4184be873edc8f28a183a9fb29d  webp-imageio-0.1.6.jar
436d63fb7f301fc73374d02b1498ea4726d6829a7419bcf4e3123ea63063ff75  occlusionculling-0.0.8-20240302.230836-1.jar
```
