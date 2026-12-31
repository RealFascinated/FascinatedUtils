# Gradle prototype: multi-version build

Spec sections 7, 18, 19B, 19G. Disposable prototype in `/mnt/data/liam/claude/temp/alumite-mv/gradle/`. Nothing was published or committed.

**Toolchain used:** Gradle 9.8.0, Fabric Loom 1.19.7, Fabric Loader 0.20.1, JDK 25.0.5 (Gradle), JDK 21.0.13 (one production boot), Linux.

## Result

One Gradle invocation builds 1.21.11 (remapped, Java 21) and 26.1.2, 26.2, 26.3, 26.4.1 (unremapped, Java 25) from a Java 21 core and shared Minecraft-dependent sources, with the configuration cache on. All five jars booted on a **production Fabric dedicated server** and in the **dev server**, with the core called, the shared mixin and the per-version mixin applied.

| MC | Loom plugin | `release` | Fabric API | adventure-platform-fabric |
|---|---|---|---|---|
| 1.21.11 | `net.fabricmc.fabric-loom-remap` | 21 | 0.141.7+1.21.11 | 6.8.0 |
| 26.1.2 | `net.fabricmc.fabric-loom` | 25 | 0.155.5+26.1.2 | 6.9.0 |
| 26.2 | `net.fabricmc.fabric-loom` | 25 | 0.161.2+26.2 | 7.1.0 |
| 26.3 | `net.fabricmc.fabric-loom` | 25 | 0.170.0+26.3 | 7.2.0 |
| 26.4.1 | `net.fabricmc.fabric-loom` | 25 | 0.170.1+26.4.1 | 7.3.0 |

The adventure versions follow each jar's own `fabric.mod.json` `depends.minecraft`; no single version covers all five.

## Proven

| Claim | Evidence |
|---|---|
| Both Loom flavours coexist in one build | One `net.fabricmc:fabric-loom` artifact on the `build-logic` classpath provides both plugin ids |
| 1.21.11 is remapped, 26.x is not | `javap` on 1.21.11 shows `net/minecraft/class_155.method_16673`, mixin target `method_29741`, manifest `Fabric-Mapping-Namespace: intermediary`; 26.3 keeps official names, namespace `official` |
| Core bytecode is Java 21 | major 65 in the merged jar; 26.x classes are major 69 |
| 1.21.11 runs on a real Java 21 | `prodServer` with JDK 21 printed `java 21` and reached `Done` |
| Core cannot import Minecraft | `error: package net.minecraft.client does not exist` |
| Core cannot use post-21 APIs | `Stream.gather` rejected by `release = 21` |
| Shared MC code is held to Java 21 by 1.21.11 | `unnamed variables are not supported in -source 21` |
| Shared source dir compiles per version | Same files compiled five times; 1.21.11 with Mojang mappings shares names such as `Identifier` and `SharedConstants` |
| API drift is caught | Shared import of `GuiGraphics` compiles on 1.21.11 and fails on all four 26.x |
| Version-group source dirs work | `shared_dirs=shared-26` compiles `GuiGraphicsExtractor` code into the 26.x jars only |
| Shared + per-version mixin configs | Both listed in one templated `fabric.mod.json`; `compatibilityLevel` expanded per version; both injections logged in dev and production |
| Resources merge, duplicates fail | Lang files merged by `MergeLang`; duplicate translation key, duplicate resource, duplicate class (shared vs version) and a shared class shadowing a core class all fail the build |
| Per-version dependencies and run dirs | `versions/<mc>/gradle.properties`; separate `run/` and `run-prod/` worlds (10 total) |
| Configuration cache | Stored and reused, no problems |
| Isolated projects | Passes after using `isolated.rootProject.projectDirectory`; `rootProject.layout` failed with 5 violations |
| No Gradle deprecation warnings | `--warning-mode all` output had none |
| Single-version builds | `-Pmc=26.3` includes only that project; `:versions:26.3:build` also works |

## Core packaging comparison

All four were built and their jars inspected. Only **merge** was boot-tested.

| Option | Jar result | Extra wiring | Verdict |
|---|---|---|---|
| **merge** (`bundled` configuration unzipped into `jar`) | `demo/core/*.class` beside mod classes; `remapJar` picks it up on 1.21.11 | ~8 lines; needs `inputs.files(bundled)` or Gradle fails with "implicit dependency" | **Recommended** |
| include (jar-in-jar) | `META-INF/jars/core.jar`; Loom generates a mod `demo_core`, version `unspecified` | 2 lines | Works, but the core becomes a second mod with its own id and version that Loader has to resolve |
| shadow (9.6.1) | 1.21.11: `remapJar` input rewired, core lands in the normal jar. 26.x: core only in the extra `-all.jar` | Per-flavour wiring, classifier changes, extra plugin; a dynamic `apply plugin` failed | No benefit without relocation |
| source (core dir as `srcDir`) | Core classes compiled into each jar | 1 line | Core recompiled per version at each version's `release`; the boundary then holds only because `:core` is also compiled |

Snippets for the rejected options:

```groovy
// include
implementation project(':core'); include project(':core')
// shadow (remap flavour only needs the second line)
tasks.named('shadowJar') { configurations = [project.configurations.shaded] }
tasks.named('remapJar') { inputFile = tasks.named('shadowJar').flatMap { it.archiveFile } }
// source
sourceSets.main.java.srcDir isolated.rootProject.projectDirectory.dir('core/src/main/java')
```

## Caching and parallel timings (prototype only)

Five runs each, `clean build --no-build-cache`, warm daemon, configuration cache reused:

| Run | 1 | 2 | 3 | 4 | 5 | median |
|---|---|---|---|---|---|---|
| parallel (ms) | 3267 | 2767 | 2273 | 2712 | 2727 | 2727 |
| `--no-parallel` (ms) | 3005 | 2457 | 2503 | 2761 | 2778 | 2761 |

No measurable difference. The prototype has too little source for this to predict the real project.

Other single measurements: up-to-date build with cache reuse 0.75 s; after a new edit to a shared file 6.9 s (17 tasks executed, all five versions recompile); `~/.gradle/caches/fabric-loom` is 1.1 GB.

A shared-source edit invalidates every included version. Use `-Pmc=<version>` while iterating.

## Layout and dependency rules

```text
settings.gradle            includes core + every directory under versions/
gradle.properties
build-logic/               included build (convention plugins, MergeLang)
core/                      Gradle project, no Minecraft, release 21
shared/src/main/           NOT a project: sources/resources added to every version
shared-26/src/main/java/   NOT a project: version-group sources, opt-in per version
versions/<mc>/             Gradle project: build.gradle, gradle.properties, src/, run/
```

- `versions/*` -> `core`. Nothing depends on a version project, so no cycles are possible between versions.
- `core` has no Minecraft or Fabric on its classpath. `shared*` is compiled only as part of a version.
- The platform implementation is selected at compile time: each version supplies a class with the same name (`demo.platform.VersionPlatform`), and shared code constructs it. No `ServiceLoader` or reflection needed.
- A class must live in exactly one of shared, group dir, or version dir. There is no override mechanism, by design: duplicates fail.
- `versions/` itself becomes an empty intermediate project `:versions`; harmless.

## Pitfalls hit

1. The included build's plugin dependencies resolve through the **root** `pluginManagement.repositories`; without the Fabric repo there, `fabric-loom` is not found.
2. Inside `tasks.named {}` closures, `property('x')` resolves against the task. Read project properties outside.
3. The bundled-classes `from { }` closure drops the task dependency; declare `inputs.files`.
4. `gradlew` must be executable.
5. `mod_version=dev` produces `dev+<mc>`, which Loader warns is not SemVer. Use a SemVer value for releases.

## Implications for the real project (not tested on real code)

- `alumite.mixins.json` hardcodes `compatibilityLevel: JAVA_25`; it must be templated or be `JAVA_21`.
- A regex search found 3 lines in `src/` that look like unnamed variables (`_`), which cannot sit in a directory 1.21.11 compiles.
- 31 files in `src/` import `GuiGraphicsExtractor`, which does not exist on 1.21.11. They cannot go in the all-version `shared/` as they are.

## Unproven

- **Client runtime.** No display here; nothing ran a client. Client-only mixins, client-class remapping and rendering are unverified. `Minecraft` use in shared code is compile-only.
- **Dev client run configs** and `-Dalumite.perf.*` forwarding.
- **IntelliJ import.** Known risk: one `shared/` source root is added to five modules, and the IDE generally attributes a source root to only one. Verify by importing, and check navigation with `-Pmc=<one version>`.
- Lombok annotation processing, access wideners / class tweakers, datagen, and `compileOnly` Iris jars per version (the repo's Iris jar is 26.3 only).
- adventure-platform-fabric APIs: each version loaded it, but no code called it. It is therefore also unproven that shared code can use one adventure API across 6.8.0 to 7.3.0 (adventure 4.x/5.x differences not checked).
- `source`, `include` and `shadow` jars were inspected, not booted.
- Cold-cache build time, memory use with real sources, CI, Windows.
- Maven publishing and resolution from the private repository (out of scope here).

## How to reproduce

```bash
./gradlew build                                   # all versions
./gradlew -Pmc=26.3 build                         # one version
./gradlew :versions:26.3:runServer                # dev server
./gradlew :versions:1.21.11:prodServer \
  -Porg.gradle.java.installations.paths=/path/to/jdk-21   # shipped jar, production server
```

The server runs need `eula.txt` in `run/` and `run-prod/`.

## Verified Gradle files

### `settings.gradle`

```groovy
pluginManagement {
    includeBuild 'build-logic'
    repositories {
        maven { url = 'https://maven.fabricmc.net/' }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.PREFER_PROJECT
    repositories { mavenCentral() }
}
rootProject.name = 'demo'
include 'core'
// -Pmc=26.3 limits the build to one version
def only = providers.gradleProperty('mc').orNull
file('versions').listFiles().findAll { it.directory }.sort().each {
    if (only == null || only == it.name) {
        include "versions:${it.name}"
    }
}
```

### `gradle.properties`

```properties
org.gradle.jvmargs=-Xmx3G
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
mod_version=dev
loader_version=0.20.1
```

### `build-logic/settings.gradle`

```groovy
rootProject.name = 'build-logic'
```

### `build-logic/build.gradle`

```groovy
plugins {
    id 'groovy-gradle-plugin'
}
repositories {
    maven { url = 'https://maven.fabricmc.net/' }
    mavenCentral()
    gradlePluginPortal()
}
dependencies {
    // one artifact provides both net.fabricmc.fabric-loom and net.fabricmc.fabric-loom-remap
    implementation 'net.fabricmc:fabric-loom:1.19.7'
}
```

### `build-logic/src/main/groovy/demo.core.gradle`

```groovy
plugins {
    id 'java-library'
}
tasks.withType(JavaCompile).configureEach {
    options.encoding = 'UTF-8'
    options.release = 21
}
```

### `build-logic/src/main/groovy/demo.mc-common.gradle`

```groovy
import net.fabricmc.loom.task.prod.ServerProductionRunTask

// Applied AFTER a Loom plugin by demo.mc / demo.mc-remap.
plugins {
    id 'java'
}

def mc = project.name
def javaRelease = Integer.parseInt(property('java_release').toString())
def loaderVersion = property('loader_version').toString()
def shared = isolated.rootProject.projectDirectory.dir('shared/src/main')

version = "${property('mod_version')}+${mc}"
base.archivesName = 'demo'

repositories {
    mavenCentral()
}

configurations {
    // plain libraries whose classes are merged into the mod jar
    bundled { transitive = false }
    implementation.extendsFrom bundled
}

dependencies {
    bundled project(':core')
}

sourceSets.main {
    java.srcDir shared.dir('java')
    resources.srcDir shared.dir('resources')
    resources.exclude '**/lang/**' // merged by mergeLang
}

// version-group source dirs, e.g. shared_dirs=shared-26
(findProperty('shared_dirs') ?: '').toString().split(',').findAll { it }.each {
    sourceSets.main.java.srcDir isolated.rootProject.projectDirectory.dir("${it}/src/main/java")
}

def mergeLang = tasks.register('mergeLang', MergeLang) {
    inputs.files(shared.dir('resources').asFileTree.matching { include 'assets/*/lang/*.json' })
    sources.from(shared.dir('resources').asFileTree.matching { include 'assets/*/lang/*.json' })
    sources.from(layout.projectDirectory.dir('src/main/resources').asFileTree.matching { include 'assets/*/lang/*.json' })
    roots.from(shared.dir('resources'), layout.projectDirectory.dir('src/main/resources'))
    output = layout.buildDirectory.dir('generated/lang')
}
sourceSets.main.output.dir(layout.buildDirectory.dir('generated/lang'), builtBy: mergeLang)

tasks.named('processResources') {
    def expansion = [version: project.version.toString(), minecraft_version: mc,
                     loader_version: loaderVersion, java: javaRelease]
    inputs.properties(expansion)
    duplicatesStrategy = DuplicatesStrategy.FAIL
    filesMatching(['fabric.mod.json', '*.mixins.json']) {
        expand expansion
    }
}

tasks.withType(JavaCompile).configureEach {
    options.encoding = 'UTF-8'
    options.release = javaRelease
}

tasks.named('jar') {
    duplicatesStrategy = DuplicatesStrategy.FAIL
    def bundledFiles = configurations.bundled
    inputs.files(bundledFiles)
    def archives = services.get(ArchiveOperations)
    from({ bundledFiles.collect { archives.zipTree(it) } }) {
        exclude 'META-INF/MANIFEST.MF'
    }
}

loom {
    runs {
        client { runDir = 'run' }
        server { runDir = 'run' }
    }
}

// Boots the shipped jar on a production Fabric server.
dependencies {
    productionRuntimeMods "net.fabricmc.fabric-api:fabric-api:${property('fabric_version')}"
}

tasks.register('prodServer', ServerProductionRunTask) {
    installerVersion = '1.1.1'
    loaderVersion = project.property('loader_version').toString()
    minecraftVersion = project.name
    runDir = layout.projectDirectory.dir('run-prod')
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(javaRelease) }
}
```

### `build-logic/src/main/groovy/demo.mc.gradle`

```groovy
plugins {
    id 'net.fabricmc.fabric-loom'
    id 'demo.mc-common'
}
dependencies {
    minecraft "com.mojang:minecraft:${project.name}"
    implementation "net.fabricmc:fabric-loader:${property('loader_version')}"
    implementation "net.fabricmc.fabric-api:fabric-api:${property('fabric_version')}"
    implementation(include("net.kyori:adventure-platform-fabric:${property('adventure_version')}"))
}
```

### `build-logic/src/main/groovy/demo.mc-remap.gradle`

```groovy
plugins {
    id 'net.fabricmc.fabric-loom-remap'
    id 'demo.mc-common'
}
dependencies {
    minecraft "com.mojang:minecraft:${project.name}"
    mappings loom.officialMojangMappings()
    modImplementation "net.fabricmc:fabric-loader:${property('loader_version')}"
    modImplementation "net.fabricmc.fabric-api:fabric-api:${property('fabric_version')}"
    modImplementation(include("net.kyori:adventure-platform-fabric:${property('adventure_version')}"))
}
```

### `build-logic/src/main/groovy/MergeLang.groovy`

```groovy
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.*

/** Merges lang files with the same relative path and fails on a key defined twice. */
@CacheableTask
abstract class MergeLang extends DefaultTask {
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract ConfigurableFileCollection getSources()

    @Internal
    abstract ConfigurableFileCollection getRoots()

    @OutputDirectory
    abstract DirectoryProperty getOutput()

    @TaskAction
    void merge() {
        Map<String, Map<String, String>> merged = [:]
        List<File> rootDirs = roots.files as List
        sources.files.sort().each { File file ->
            File root = rootDirs.find { file.toPath().startsWith(it.toPath()) }
            String path = root.toPath().relativize(file.toPath()).toString()
            Map<String, String> target = merged.computeIfAbsent(path) { new TreeMap<String, String>() }
            new JsonSlurper().parse(file, 'UTF-8').each { key, value ->
                if (target.put(key, value) != null) {
                    throw new GradleException("Duplicate translation key '${key}' in ${file}")
                }
            }
        }
        File outputDirectory = output.get().asFile
        outputDirectory.deleteDir()
        merged.each { path, entries ->
            File file = new File(outputDirectory, path)
            file.parentFile.mkdirs()
            file.setText(JsonOutput.prettyPrint(JsonOutput.toJson(entries)), 'UTF-8')
        }
    }
}
```

### `core/build.gradle`

```groovy
plugins { id 'demo.core' }
```

### `versions/1.21.11/build.gradle`

```groovy
plugins { id 'demo.mc-remap' }
```

### `versions/1.21.11/gradle.properties`

```properties
java_release=21
fabric_version=0.141.7+1.21.11
adventure_version=6.8.0
```

### `versions/26.3/build.gradle`

```groovy
plugins { id 'demo.mc' }
```

### `versions/26.3/gradle.properties`

```properties
java_release=25
fabric_version=0.170.0+26.3
adventure_version=7.2.0
shared_dirs=shared-26
```

The other 26.x versions match 26.3 except for the values in the table above.

## Fixtures the checks depend on

### `shared/src/main/resources/fabric.mod.json`

```json
{
  "schemaVersion": 1,
  "id": "demo",
  "version": "${version}",
  "environment": "*",
  "entrypoints": { "main": ["demo.mc.DemoMod"] },
  "mixins": ["demo.mixins.json", "demo.version.mixins.json"],
  "depends": { "fabricloader": ">=${loader_version}", "fabric-api": "*", "minecraft": "${minecraft_version}", "java": ">=${java}" }
}
```

### `shared/src/main/resources/demo.mixins.json`

```json
{
  "required": true,
  "package": "demo.mixin",
  "compatibilityLevel": "JAVA_${java}",
  "mixins": ["MinecraftServerMixin"],
  "injectors": { "defaultRequire": 1 }
}
```

### `versions/26.3/src/main/resources/demo.version.mixins.json`

```json
{
  "required": true,
  "package": "demo.mixin.version",
  "compatibilityLevel": "JAVA_${java}",
  "mixins": ["VersionMixin"],
  "injectors": { "defaultRequire": 1 }
}
```
