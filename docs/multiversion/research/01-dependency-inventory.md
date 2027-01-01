# 01: Dependency inventory and platform contracts

Scope: spec sections 1-4, 8, 19D, 19E. Read-only study at commit `85ac389`. Paths below are relative to `src/main/java/cc/fascinated/fascinatedutils/` unless stated.

Signatures and module names here are **proposals**. Nothing in section 6 has been compiled.

## 1. Method

1. The mod was copied to a scratch directory and compiled with `gradlew --offline compileJava` against 26.3 (success, 583 class files).
2. `jdeps -verbose:class` on those classes, merged with a source scan (imports and same-package references, comments and literals stripped). The source scan is needed because `javac` inlines constants and `jdeps` then loses the edge.
3. "Game" means `net.minecraft`, `net.fabricmc`, `com.mojang`, Mixin, MixinExtras, Iris, `adventure-platform`.
4. Closure: **D** = references a game type itself. **T*n*** = reaches one through *n* mod classes. **C** = never reaches one.

Scripts: `/mnt/data/liam/claude/temp/alumite-mv/inventory/{analyze,hubs,gen,edges}.py`.

Limits: reflective and string-based references (mixin `targets`, access by name) are not edges. LWJGL, AWT, JFR and `com.sun.management` are not counted as game dependencies; see 4.4. Dispositions in section 9 are judgement from imports, member-usage digests and reading the hub classes, not a line-by-line read of all 492 files.

## 2. Recounted figures

| Metric | Earlier | Now |
|---|---:|---:|
| Java files | 485 | **492** (485 under `cc/fascinated` + 7 vendored Orbit) |
| GUI | 109 | 109 |
| Feature modules (`systems/modules`) | 87 | 87 |
| Debug and performance | 83 | 83 |
| Mixins | 69 | 69 files (68 `client` + 1 common in `alumite.mixins.json`) |
| `common` | 33 | 33 |
| `systems/hud` | 19 | 19 |
| `renderer` | 14 | 14 |
| `event` | 14 | 14 |
| `api` | 13 | 13 |
| Files directly referencing game types | ~292 | **298** |
| Files only transitively game-dependent | - | **123** |
| Files with no game dependency at all | - | **71** |
| Registered modules and widgets | ~39 | 39 (`ModuleRegistry.initialize`) |
| `@Inject` | 119 | 119 in 52 files |
| Files with `Minecraft.getInstance()` | 93 | 93 (164 occurrences) |
| Files mentioning `GuiGraphicsExtractor` | 31 | 31 |
| Files mentioning RenderPearl | 11 | 11 |
| `Mth.clamp(` | 66 in 36 | 66 in 36 (all `Mth.*` calls: 91 in 40 files) |

Per area (D / T / C):

| Area | Files | D | T | C |
|---|---:|---:|---:|---:|
| gui | 109 | 54 | 38 | 17 |
| systems.modules | 87 | 58 | 28 | 1 |
| debug | 83 | 42 | 33 | 8 |
| mixin | 69 | 69 | 0 | 0 |
| common | 33 | 14 | 7 | 12 |
| systems.hud | 19 | 6 | 8 | 5 |
| renderer | 14 | 14 | 0 | 0 |
| event | 14 | 9 | 1 | 4 |
| api | 13 | 3 | 1 | 9 |
| systems.config | 11 | 1 | 5 | 5 |
| orbit | 7 | 0 | 0 | 7 |
| mixininterface | 5 | 4 | 0 | 1 |
| client | 5 | 5 | 0 | 0 |
| all other | 28 | 19 | 4 | 5 |

## 3. Findings that shape the architecture

1. **One 267-class dependency cycle.** 267 of the 492 files form a single strongly connected component (153 of them direct). GUI, HUD, modules, config, perf, client bootstrap and turbo systems all reach each other. A Gradle core module cannot be grown file by file out of this: the cycle has to be broken first, inside the current single module. Causes: static singletons (`ModuleRegistry.INSTANCE`, `ModConfig`, `Settings.INSTANCE`, `HudManager.INSTANCE`), `Client.LOG` and `Client.TURBO_*`, `PerfTestRegistry` referencing every test, and `Settings` opening screens.
2. **A few hubs carry the transitive taint.** `Constants` (FabricLoader) reaches into 118 of the 123 transitive classes, `Setting`/`SettingCategory` (`I18n`) 117/115, `Colors` (`ARGB`, `Mth`) 115, `AnimHandle` and `UiTheme` (`Mth`) 115/114. Fixing them is mechanical and cheap, but because of the cycle it unlocks nothing alone.
3. **The real coupling is the drawing and text surface.** `AlumiteGuiRenderer` (referenced by 22 non-game classes) exposes `Component`, `Identifier`, `ItemStack`, `LivingEntity`, and every `UiNode` takes it. Replacing those four types is the gate for the whole GUI and HUD.
4. **74 platform classes are referenced from core-bound code** (section 10). Each is a dependency to invert. `ModUiTextures` (16 users), `KeybindsWrapper` and the Wawla extensions are the large clusters.
5. **Key and mouse codes are not stable.** Up to 26.2 `InputConstants` holds GLFW numbers; 26.3 holds SDL numbers (`KEY_RSHIFT` 344 vs 229, `MOUSE_BUTTON_LEFT` 0 vs 1, `KEY_A` 65 vs 4; checked in 1.21.11, 26.2, 26.3). Core must never hold a raw code. Saved data is safe: `SettingsJsonCodec` skips `KeybindSetting`, so bindings live in vanilla `options.txt`.
6. **Java level.** 1.21.11 runs on Java 21 and the build targets 25. Compiled at `--release 21` (still against 26.3 jars), the only errors are unnamed variables `_` (`Client`, `TextureManager`, `ItemStackSizeCalculator`, `ActionsOverlay`). After renaming them it compiles with 0 errors. Core should compile at `release 21` from the start.
7. **Screen API moved at 26.2, not 26.3.** `Minecraft.setScreen` exists in 26.1.2 and is gone in 26.2. `GuiGraphicsExtractor` is absent in 1.21.11, which has `GuiGraphics`. Compatibility boundaries differ per subsystem: group source by subsystem, not by one version line.
8. **Perf harness is 83 files (17% of the mod), ships in the production jar and is wired into `Client`.** Porting it per version costs about as much as a feature area. Decide early: keep it in a separate `devtools` source set, maintained on the newest version first.

## 4. Dependency inventory notes

### 4.1 Hidden dependency kinds found (spec section 4)

| Kind | Where |
|---|---|
| Event payloads | `ClientTickEvent(Minecraft)`, `ChatMessageEvent(Component, GuiMessageSource)`, `PlayerDeathEvent(LocalPlayer)`, `ClientFovEvent(Camera)`, `MouseClickEvent(MouseButtonInfo)`, `Packet*Event(Packet)` |
| Superclass / interface | `WidgetScreen extends Screen`, `HudModuleWidgetsElement implements HudElement`, `renderer/state/* implements GuiElementRenderState`, `OcclusionProvider implements DataProvider` |
| Static initialisation | `Settings` registers `KeyMapping`s in field initialisers; `KeybindsWrapper.CATEGORY`; `Client.TURBO_*`; `ScoreboardHudPanel.VALUE_SEPARATOR`; `ItemStackNode` item caches; `PerfProbe.Section` statics |
| Generic parameters | `Function<Options, OptionInstance<Boolean>>` in `MovementModule`; `CullSnapshotBuffers<Entity>`; `LRUCache<String, FormattedCharSequence>` |
| Callbacks | `KeybindSetting(Supplier<KeyMapping>)`, `BooleanSetting.bind` onto vanilla options, `ModuleRestriction.when(...)` |
| Identity of game objects | `Module.matchesSearch` caches on `Language.getInstance()`; `WaypointRepository` caches on `ClientLevel`/`ServerData`/connection |
| Annotations | Only Mixin family; no game annotations in feature code |
| Serialisers | `ChatHistory` uses `ComponentSerialization.CODEC` (persisted data whose shape follows the game); `ItemStackSizeCalculator` uses `StreamCodec` |
| Access to other mixins | `ScoreboardHudPanel`, `BossbarHudPanel`, `AbstractCullTask`, `ContainerPreviewModule` call accessor mixins directly |

### 4.2 Types allowed in core

Allowed: JDK 21, Gson, Guava, SLF4J, JSpecify, Lombok (compile only), JOML, SnakeYAML, occlusionculling, `adventure-api` + MiniMessage, the vendored Orbit. Forbidden: everything in section 1 item 3, and `org.lwjgl`.

Enforce by not putting Minecraft on core's classpath (a plain `java-library` project without Loom). No lint rule is then needed.

Unverified: whether `occlusionculling`, `webp-imageio` and `adventure-platform-fabric` have suitable artifacts or bytecode levels for 1.21.11.

### 4.3 External libraries that are version-bound

| Library | Note |
|---|---|
| `adventure-platform-fabric` | Pinned per Minecraft version; only `adventure-api` goes in core |
| `libs/iris-fabric-1.11.7+mc26.3.jar` | 26.3 only; each version needs its own `compileOnly` jar or no Iris integration |
| `fabric-api` | Per version |

### 4.4 Non-game but not portable or not neutral

| Dependency | Users | Treatment |
|---|---|---|
| `org.lwjgl.sdl.SDLMouse` | `PlayerUtils` | Platform; does not exist before SDL |
| `org.lwjgl.opengl` | `HudFrameProfiler`, `GlobalSettingsUniformMixin` | Platform |
| `org.lwjgl.stb`, `system` | `GlyphAtlas`, `TextureManager` | Platform for now |
| `java.awt`, `javax.imageio` | `Screenshot` and clipboard/image paths | Core allowed; behaviour already OS-guarded |
| `jdk.jfr`, `com.sun.management` | perf | devtools core |

## 5. Breaking the cycle (prerequisites referenced in section 9)

All inside the current single module, each leaving the build green. Verify each with `./gradlew compileJava` and re-running `analyze.py` (the SCC size must fall).

| Id | Step | Done when |
|---|---|---|
| P0 | Replace `Mth`/`ARGB` in non-renderer code (section 8); rename `_` | `rg 'net\.minecraft\.util\.(Mth\|ARGB)'` hits only renderer, mixin, platform |
| C1 | `BuildInfo`, `Path` roots, per-class loggers replace `Constants`/FabricLoader/`Client.LOG` | No `import .*client\.Client` outside mc-bound code |
| C2 | `Translator`, `AssetId`, Adventure `Component`/`GameText` | No `I18n`, `Language`, `Identifier`, vanilla `Component` in core-bound code |
| C3 | `Keybinds`, `UiKey`, `MouseButton`, `Clipboard` | No `InputConstants` in core-bound code |
| C4 | Game-state views (section 6.5) | HUD panels have no `Minecraft` |
| C5 | `GuiCanvas`, `WindowMetrics`, `Screens`, `UiScreen` | `gui/` has no `net.minecraft` import |
| C6 | `FrameInput`/`FrustumView`, `TextureSink`, `ShaderPackStatus`, `ResourceProbe` | Turbo and texture cores compile without game types |
| S1 | Orbit lambda factory prefix, mixin package config for multiple modules | Game starts, events fire |
| S3 | Constructor injection for `ModuleRegistry`, `Settings`, `HudManager`, `ModConfig` | No `*.INSTANCE` reference from a class to a class that references it back |
| S4 | Platform-only subscribers/listeners split out of modules | Core modules have no mc subscribers |
| G1 | Move GUI/HUD batch to core together (after C2, C3, C5) | Core compiles |

Order: P0, C1, C2 and C3 can run in parallel on disjoint files after their contract files are merged; C4 then C5; S3 alongside; physical module split last.

## 6. Platform contracts

Ownership: contracts live in **core** under `cc.fascinated.fascinatedutils.platform.{gui,input,client,environment,capability}`. See [architecture § E.1](../01-architecture.md#e1-how-the-three-kinds-of-code-talk) for the type assignments. A separate `api` module would have the same single consumer and the same implementers, so it adds a build edge and nothing else.

Direction:

```
mixin (mc)  --calls-->  core module policy methods (primitives / core types only)
core        --calls-->  platform interfaces (implemented in mc)
mc entry    --builds--> Platform record --> AlumiteRuntime(platform)
```

No interface is needed for mc-to-core calls. No service locator, no reflection, no `ServiceLoader`: the version entrypoint constructs the implementations.

```java
public record Platform(
        BuildInfo build,
        ModInstall install,
        Translator translator,
        ClientView client,
        PlayerView player,
        PlayerActions actions,
        WindowMetrics window,
        Screens screens,
        Keybinds keybinds,
        Clipboard clipboard,
        TextureSink textures,
        SoundControl sounds,
        MainThread mainThread) {
}
```

A record is a composition root, not something to pass everywhere: each class takes only the interfaces it uses.

| Contract | Implemented in | Shareable across versions | Lifecycle / cost | Users migrating |
|---|---|---|---|---|
| `BuildInfo`, `ModInstall` | mc shared | all | immutable | `Constants`, `Updater`, `PerfReport`, `HudEditorScreen` |
| `Translator` | mc shared | all | `generation()` bumps on resource reload | `Setting`, `Module`, `HudPanel`, screens |
| `GuiCanvas` | mc per render group | expected: 1.21.11 / 26.1 / 26.2+ (unverified) | one instance per frame source, rebound, as `Renderer2D.rebind` does today | `AlumiteGuiRenderer`, `ToastManager`, `HudManager` |
| `Screens` | mc | split at 26.2 | owns the hosted `Screen`; disposes `UiHost` on removal | every screen, `Settings`, `ActionsOverlay` |
| `Keybinds`, input translation | mc | split at 26.3 (GLFW/SDL) | handles live for the game's lifetime | `Settings`, `ZoomModule`, `FreelookModule`, `WaypointsModule`, `KeybindNode` |
| `ClientView`, `PlayerView`, feature views | mc | mostly all | stateless or reused scratch objects | HUD panels, widgets |
| `TextureSink` | mc | probably all | core cache owns eviction and calls `release`; upload on main thread | `TextureManager`, screenshot screens |

### 6.1 Value types

```java
public record AssetId(String namespace, String path) {
}

/** Text the game already built; core can measure and draw it but not inspect its structure. */
public interface GameText {
    String plain();
}

public enum MouseButton { LEFT, RIGHT, MIDDLE, OTHER }

public enum UiKey { ESCAPE, ENTER, SPACE, TAB, BACKSPACE, DELETE, LEFT, RIGHT, UP, DOWN, HOME, END, PAGE_UP, PAGE_DOWN, A, C, F, V, X, Y, Z, OTHER }
```

Mod-authored text becomes Adventure `Component` (already a dependency, already the MiniMessage output type). Game-authored text (scoreboard names, boss bars, tooltips, chat) stays native behind `GameText`, implemented by an mc record, to avoid a native-to-Adventure conversion per frame. Ids and records are created at load or on change, never per vertex or per entity.

### 6.2 Drawing

```java
public interface GuiCanvas {
    void pushClip(int left, int top, int right, int bottom);
    void popClip();
    void pushTransform(float translateX, float translateY, float scaleX, float scaleY);
    void popTransform();
    void fillRect(float x, float y, float width, float height, int topArgb, int bottomArgb);
    void roundedRect(float x, float y, float width, float height, float radius, int topArgb, int bottomArgb, int cornerMask, float ringStroke);
    void texture(AssetId texture, float x, float y, float width, float height, float radius, int tintArgb, float u0, float v0, float u1, float v1);
    void sprite(AssetId sprite, float x, float y, float width, float height, int tintArgb);
    void text(String text, float x, float y, int argb, boolean shadow, boolean bold);
    void text(Component text, float x, float y, int argb, boolean shadow);
    void text(GameText text, float x, float y, int argb, boolean shadow);
    int textWidth(String text, boolean bold);
    int textWidth(GameText text);
    int fontHeight();
    void item(ItemIcon icon, float x, float y);
}

/** Implemented by an mc record holding the ItemStack and optional holder. */
public interface ItemIcon {
    int count();
}
```

`dottedOutline`, borders, frames and `nextStratum` follow the same shape; derive the final list from `AlumiteGuiRenderer`'s public methods (section 3 item 3). The clip, alpha and transform **stacks stay in `AlumiteGuiRenderer`** (core); the canvas only applies the current value.

Performance: the hot path gains one interface call with a single implementation per jar (monomorphic, inlinable) and no allocation. Glyph runs, vertex emission and `GuiElementRenderState` stay entirely inside mc. Verify with `HudRenderPerfTest`, `HudPanelPerfTest`, `ScreenFramePerfTest` and allocation profiling, baseline before C5.

### 6.3 Screens

```java
public abstract class UiScreen {
    public abstract Component title();
    protected abstract UiNode composeContent();
    public void onEscape(Screens screens) { screens.back(); }
    public boolean usesHudCanvas() { return false; }
}

public interface Screens {
    void open(UiScreen screen);
    void back();
    void close();
    boolean anyOpen();
}
```

mc provides `HostedScreen extends Screen` which holds the `UiScreen`, its `UiHost` and the previous native screen, and translates `MouseButtonEvent`/`KeyEvent` into `UiEvent`s. Keeping the parent inside the host means core never holds a `Screen`, including when the parent is the vanilla pause menu.

Before (`gui/screens/RootScreen.java:176`, `systems/settings/Settings.java`):

```java
Minecraft.getInstance().gui.setScreen(parentScreen);
() -> Minecraft.getInstance().gui.setScreen(new ScreenshotScreen())
```

After:

```java
screens.back();
() -> screens.open(new ScreenshotScreen(screenshots))
```

mc 26.2+: `minecraft.gui.setScreen(hosted)`; older: `minecraft.setScreen(hosted)`. That one line is the only per-group difference in this class (input event signatures may add more; unverified for 1.21.11).

### 6.4 Input, translation, window

```java
public interface Keybinds {
    KeybindHandle register(String translationKey, DefaultKey defaultKey, Runnable onPress);
    KeybindHandle register(String translationKey, DefaultKey defaultKey);
}

public interface KeybindHandle {
    boolean isDown();
    String label();
    boolean isDefault();
    void bind(InputKey key);
    void reset();
}

/** Logical default; mc maps it to the GLFW or SDL number. */
public enum DefaultKey { RIGHT_SHIFT, U, M, Z, C }

/** A captured physical key, opaque to core. */
public interface InputKey {
    boolean isUnbound();
}

public interface Translator {
    String translate(String key, Object... arguments);
    boolean has(String key);
    int generation();
}

public interface WindowMetrics {
    int framebufferWidth();
    int framebufferHeight();
    int guiScale();
    double pointerX();
    double pointerY();
}
```

`UiScale` becomes an instance over `WindowMetrics`, keeping its cached-on-change computation.

### 6.5 Game state

Narrow, per-consumer interfaces; primitives and caller-owned outputs, no entity wrappers.

```java
public interface ClientView {
    boolean inWorld();
    boolean isSingleplayer();
    boolean isPaused();
    String serverAddress();
    int pingMillis();
}

public interface PlayerView {
    boolean present();
    double x();
    double y();
    double z();
    float yaw();
    boolean isSprinting();
    boolean isFlying();
    AssetId dimension();
    long worldDay();
}

public interface SidebarView {
    /** Mixes everything that affects the sidebar into the signature; allocates nothing. */
    void hashInto(HudInputSignature signature);
    /** Called only when the signature changed. */
    Sidebar read(boolean hideScores);
}

public record Sidebar(GameText title, List<SidebarRow> rows) {
}

public record SidebarRow(GameText name, @Nullable GameText score) {
}
```

The same two-method shape (`hashInto` + `read`) serves `BossBarView`, `StatusEffectView`, `EquipmentView` and `TargetProbe`. It matches the existing `hashInputs`/`compose` split in `HudPanel`, so per-frame work does not grow.

Real example, `ScoreboardHudPanel`. Before:

```java
ClientLevel level = Minecraft.getInstance().level;
Objective objective = level == null ? null : level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
entries.sort(GuiScoreDisplayOrderAccessor.scoreDisplayOrder());
```

After (core):

```java
@Override
protected void hashInputs(HudInputSignature signature) {
    sidebar.hashInto(signature);
}
```

The vanilla iteration and the accessor mixin move into `MinecraftSidebarView` in mc.

`ModuleRestriction`, before:

```java
return when(() -> isInWorld() && !Minecraft.getInstance().hasSingleplayerServer(),
        Component.translatable("alumite.module.restriction.singleplayer_only"));
```

After:

```java
return when(() -> client.inWorld() && !client.isSingleplayer(),
        Component.translatable("alumite.module.restriction.singleplayer_only")); // Adventure Component
```

### 6.6 Mixin to core

Before (`mixin/camera/CameraMixin.java`):

```java
Camera camera = (Camera) (Object) this;
ClientFovEvent event = new ClientFovEvent(camera, partialTicks, true, vanillaFov);
```

After:

```java
ClientFovEvent event = new ClientFovEvent(partialTicks, true, vanillaFov);
```

For `BlockOutlineModule` the settings stay in core and `onBeforeBlockOutline(LevelRenderContext, ...)` moves to an mc `BlockOutlineSubmitter` that reads `module.getShowBlockColor()` and `module.getBlockColor().getResolvedArgb()`. Feature code never sees `LevelRenderContext`.

### 6.7 Remaining small contracts

```java
public interface PlayerActions {
    void sendCommand(String command);
    void sendChat(String message);
}

public interface MainThread {
    void execute(Runnable task);
}

public interface Clipboard {
    String get();
    void set(String text);
}

public interface SoundControl {
    void stopAllExceptMusic();
}

public interface TextureSink {
    /** Takes ownership of the pixels and returns once the texture is registered. Main thread only. */
    void upload(AssetId id, DecodedImage image);
    void release(AssetId id);
}

public record DecodedImage(int width, int height, ByteBuffer rgba) {
}

public interface SessionService {
    String accountId();
    String minecraftAccessToken();
}
```

`SessionService` replaces `AlumiteAuthManager`'s `getUser().getProfileId()` and `getUser().getAccessToken()` (lines 49-50); the token must not be logged or cached in core beyond the handshake. `DecodedImage` changes who decodes (today `NativeImage.read`); decide in C6 whether decoding stays in mc instead, which is the smaller change.

Culling keeps the library's `DataProvider` as the world seam (`OcclusionProvider` already implements it). The frustum seam is an interface the accessor mixin implements on `Frustum`, so no wrapper is allocated beyond the copy made today:

```java
public interface FrustumView {
    int intersect(double minX, double minY, double minZ, double maxX, double maxY, double maxZ);
}
```

## 7. Feature modules, one by one

All 39 registered entries. "Core" means the module class needs no game type after the shared base classes are fixed.

| Module | Verdict | Platform work |
|---|---|---|
| Scoreboard | core + `SidebarView` | Sidebar read; `HudMixin` cancel; score-order accessor |
| StatusEffects | core + `StatusEffectView` | Effect list and sprites; `HudMixin` cancel |
| Movement | split | Toggle-sprint/sneak bind vanilla options; key state (GLFW/SDL); fly-speed mixins |
| Titles | core | `HudMixin` `@ModifyArgs` on title scale |
| Chat | split | Component restyle, history codec, `ChatComponent`/`ChatScreen` mixins; one of the most version-sensitive |
| Zoom | split | Keybind, mouse scroll, `CameraMixin`, held-item mixin |
| Freelook | split | Perspective, mouse turn, camera redirects |
| Tab | core (Adventure) | `PlayerTabOverlayMixin` constants |
| Vibrancy | split | Iris state, post chain |
| Blur | core | `Screen`/`Options`/uniform mixins |
| Hurtcam | core | `GameRendererMixin` |
| Bossbar | core + `BossBarView` | Accessor, overlay cancel |
| InventoryTweaks | mostly platform | `AutoSwapTool`, `QuickMove`, `ScrollMove`, container mixins |
| Hypixel (+ AutoGG) | core | Server address, command send, main-thread hop |
| FogCustomizer | core | Two fog-environment mixins |
| FPS, Memory, SystemCPU, Clock | core | Mixin-fed frame counter; JDK metrics |
| CPS | core | Core `MouseClickEvent` |
| TPS | split | Integrated-server tick time and packet time |
| DaysCounter, Coordinates, Speed, Ping | core + `PlayerView`/`ClientView` | Biome id and name for Coordinates |
| Armor | core + `EquipmentView` | Item counts, durability, item icons |
| Wawla | split, mostly platform | Raycast, all 13 block/entity extensions; core renders `TargetInfo` |
| TimeChanger | core | Client clock mixins (26.x clock API; 1.21.11 differs, unverified) |
| BlockOutline | split | World submit |
| SoundFilter, ParticleFilter | split | Registry listing; mixin filter by id |
| Reach | core | Mixin passes distance |
| Fullbright | core | Lightmap mixin |
| ItemTooltip | split | Tooltip callback, stack size codec |
| ContainerPreview | mostly platform | Components, tooltip rendering |
| Waypoints | split | World key, death packet, beam and label rendering |
| WorldSize | core | World-list mixins |
| Music | split | Sound engine and music manager |
| McUtils | split | Player-info packet decoding |

Also `Settings` global features: turbo entities/particles/weather keep policy, threading and caches in core; per-entity, per-particle and per-column access stays in mc with no wrapper objects.

## 8. JDK replacements

Run against the 26.3 jar with 2,000,000 mixed values (random bits, edge values including NaN, infinities, -0).

| Minecraft | Replacement | Result | Rule |
|---|---|---|---|
| `Mth.clamp(int)` | `Math.clamp` | 0 mismatches for min<=max | **Throws if min > max**; `Mth` returns `min` when value < min, else `min(value,max)` |
| `Mth.clamp(float)` | `Math.clamp` | 0 mismatches for min<=max | Also throws on NaN bounds. Check every call with computed bounds |
| `Mth.clamp(double)` | `Math.clamp` | 1 mismatch in the run: `Mth` keeps -0.0 when min is 0.0 | Harmless for layout; same throwing rule |
| `Mth.floor(float)` | `(int) Math.floor` | 0 mismatches | safe |
| `Mth.ceil(float)` | `(int) Math.ceil` | 0 mismatches | safe |
| `Mth.lerp(t,a,b)` | `a + t * (b - a)` | 0 mismatches | safe |
| `Mth.lerpDiscrete` | `a + (int)floor(t*(b-a-1)) + (t>0?1:0)` | 0 mismatches for (0,182) | copy exactly |
| `Mth.hsvToRgb` | **not** `Color.HSBtoRGB` | 173,953 of 200,000 RGB results differ (rounding) | copy the algorithm (`(int)(c*255)`, sector `(int)(h*6)%6`) |
| `ARGB.srgbLerp` | copy | per channel `Mth.lerpInt` | copy into core `Argb` with a parity test |
| `ARGB.color/red/green/blue/transparent` | bit operations | trivial | copy |

Clamp call sites with a computed upper bound must be checked: `HudPanel.applyHudAnchorToPosition` is safe (`maxOffsetX/Y` are floored with `Math.max(0f, ...)`); `UiScale.computeScreenScale` uses `clamp(snapped, 1, guiScale)`, safe only while `guiScale >= 1`. Do not add a generic `MathUtil.clamp` for the rest.

Acceptance for P0: a parity unit test in an mc test source set comparing `Argb`/math helpers with the vanilla ones over random input.

## 9. Class migration inventory

Actions: **MOVE** to core with source unchanged (once prerequisites land); **EDIT** mechanical type swaps then core; **SPLIT** into a core part and an mc part; **REWRITE** game types replaced by core contracts, lives in core; **PLAT** stays Minecraft-side. Destination `mc` = shared Minecraft source compiled into each version; `mc (per group)` = expect separate implementations per compatibility group (which versions group together needs the compatibility matrix). "Needs" refers to section 5.

| Action | Files | Lines |
|---|---:|---:|
| MOVE | 139 | 8,599 |
| EDIT | 103 | 12,054 |
| SPLIT | 31 | 5,114 |
| REWRITE | 38 | 4,654 |
| PLAT (incl. 69 mixins) | 181 | 12,159 |

311 of 492 files (63%) end up wholly or partly in core (MOVE + EDIT + SPLIT + REWRITE).

#### (root)

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AlumiteMod | 11 | D | ModInitializer | PLAT | mc | Fabric `ModInitializer`; `MOD_ID` constant moves to core `BuildInfo` | P0 |
| Constants | 22 | D | FabricLoader, ModContainer, ModMetadata, Version | SPLIT | core + mc | Executors/Gson stay; version and `DEBUG_MODE` from FabricLoader become injected `BuildInfo` | C1 |

#### api

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Alumite | 51 | D | Minecraft | EDIT | core | Drop `Minecraft` access; receive `SessionService` | C1 |
| AlumiteAuthManager | 199 | D | Minecraft, User | SPLIT | core + mc | Token/refresh flow to core; `Minecraft.getUser()` + join-server proof behind `SessionService` | C1 |
| AlumiteTokenStore | 81 | T1 | - | EDIT | core | `Client.LOG`, `ModConfig.getDirectory` replaced by logger and injected `Path` | C1 |
| AlumiteApiException | 28 | C | - | MOVE | core | - | - |
| Errors | 33 | C | - | MOVE | core | - | - |

#### api.auth.json

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ChallengeResponseDTO | 3 | C | - | MOVE | core | - | - |
| RefreshRequestDTO | 3 | C | - | MOVE | core | - | - |
| RefreshResponseDTO | 4 | C | - | MOVE | core | - | - |
| VerifyRequestDTO | 3 | C | - | MOVE | core | - | - |
| VerifyResponseDTO | 4 | C | - | MOVE | core | - | - |

#### api.user.json

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| PublicUserDTO | 16 | C | - | MOVE | core | - | - |
| UserDTO | 10 | C | - | MOVE | core | - | - |

#### api.internal

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AlumiteHttpClient | 189 | D | GsonHelper, Mth | EDIT | core | `Mth.clamp` to `Math.clamp`; `GsonHelper` to plain Gson | P0 |

#### client

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Client | 141 | D | BlockOutlineRenderState, ClientCommandRegistrationCallback, ClientLifecycleEvents, ClientModInitializer +16 | SPLIT | core + mc | Core `AlumiteRuntime` (bootstrap order, subscriptions, turbo state); mc entrypoint registers Fabric events and builds `Platform` | all contracts |
| DataGenerator | 12 | D | DataGeneratorEntrypoint, FabricDataGenerator | PLAT | mc | Datagen entrypoint | - |
| ModBranding | 17 | D | Component, MutableComponent | REWRITE | core | Return Adventure `Component` | C2 |
| ModUiTextures | 86 | D | AbstractTexture, DynamicTexture, Identifier, Minecraft +4 | PLAT | mc (per group) | NativeImage/DynamicTexture/ResourceManager | - |

#### client.keybind

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| KeybindsWrapper | 48 | D | Identifier, InputConstants, KeyMapping, KeyMappingHelper | PLAT | mc | Implements `Keybinds` | C3 |

#### common

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AlumiteEnvironment | 9 | T1 | - | EDIT | core | Reads `BuildInfo` instead of `Constants` | C1 |

#### common.collection

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| LRUCache | 100 | C | - | MOVE | core | - | - |
| SynchronizedLRUCache | 62 | C | - | MOVE | core | - | - |

#### common.color

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Colors | 51 | D | ARGB, Mth | EDIT | core | `ARGB`/`Mth` to core `Argb` helper (bit-exact copies, see 8) | P0 |
| PingColors | 41 | D | ARGB, Mth | EDIT | core | `ARGB`/`Mth` to core `Argb` helper (bit-exact copies, see 8) | P0 |
| SettingColor | 208 | D | ARGB, Mth | EDIT | core | `ARGB`/`Mth` to core `Argb` helper (bit-exact copies, see 8) | P0 |
| RainbowColors | 37 | T1 | - | MOVE | core | - | - |
| TpsColors | 22 | T1 | - | MOVE | core | - | - |

#### common.culling

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AbstractCullTask | 373 | D | AABB, Camera, ClientLevel, Frustum +3 | SPLIT | core + mc | Thread, pacing, buffers, occlusion test on doubles to core; camera/frustum/pause read through `FrameInput` + `FrustumView` | C6 |
| CullThreadLifecycle | 112 | D | ClientLevel, Minecraft | EDIT | core | `Minecraft.level` to `BooleanSupplier inWorld` | C1 |
| OcclusionProvider | 33 | D | BlockPos, BlockState, ClientLevel, Minecraft | PLAT | mc | Block reads; implements library `DataProvider` directly (already the right seam) | - |
| BiomeColors | 38 | D | Identifier | REWRITE | core | `Identifier` to `AssetId` | C2 |
| CullCounters | 47 | C | - | MOVE | core | - | - |
| CullDistances | 16 | C | - | MOVE | core | - | - |
| CullSnapshotBuffers | 97 | C | - | MOVE | core | - | - |
| Cullable | 21 | C | - | MOVE | core | - | - |

#### common.item

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ItemStackSizeCalculator | 37 | D | ClientPacketListener, ItemStack, Minecraft, RegistryAccess +2 | PLAT | mc (per group) | Codec and packet buffer; exposed via `ItemTooltipModule` line hook | - |

#### common.setting

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Setting | 253 | D | I18n, Language | EDIT | core | `I18n`/`Language` to `Translator` | C2 |
| SettingCategory | 29 | D | I18n | EDIT | core | `I18n`/`Language` to `Translator` | C2 |
| SettingCategoryGrouper | 60 | T1 | - | MOVE | core | - | - |

#### common.setting.impl

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| BooleanSetting | 54 | T1 | - | MOVE | core | - | - |
| ColorSetting | 70 | T1 | - | MOVE | core | - | - |
| EnumSetting | 116 | T1 | - | MOVE | core | - | - |
| SliderSetting | 138 | D | Mth | EDIT | core | `Mth.clamp` to `Math.clamp` | P0 |
| KeybindSetting | 77 | D | Component, InputConstants, KeyMapping, Minecraft +1 | REWRITE | core | Holds a `KeybindHandle`; options persistence stays vanilla (config already skips keybinds) | C3 |

#### common.timing

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| FrameCounter | 105 | C | - | MOVE | core | - | - |
| ValueSmoother | 51 | C | - | MOVE | core | - | - |

#### common.util

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ByteUtils | 78 | C | - | MOVE | core | - | - |
| EnumUtils | 30 | C | - | MOVE | core | - | - |
| NumberUtils | 85 | C | - | MOVE | core | - | - |
| StringUtils | 25 | C | - | MOVE | core | - | - |
| ClientUtils | 12 | D | MacosUtil | PLAT | mc | `MacosUtil` | - |
| PlayerUtils | 89 | D | Abilities, ClientPacketListener, InputConstants, KeyMapping +5 | SPLIT | core + mc | Flight-speed policy to `MovementModule` (primitives); key state, SDL/GLFW mouse read, chat/command send to `PlayerActions` | C3,C4 |

#### debug

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AlumiteDebugScreenEntry | 175 | D | Component, DebugEntryCategory, DebugScreenDisplayer, DebugScreenEntry +6 | PLAT | mc (per group) | Vanilla debug screen / GuiRenderState internals | - |
| HudFrameProfiler | 292 | D | DebugScreenEntryList, DebugScreenEntryStatus, GuiElementRenderState, GuiRenderState +2 | PLAT | mc (per group) | Vanilla debug screen / GuiRenderState internals | - |

#### debug.perf

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| PerfIds | 52 | C | - | EDIT | core | Perf runtime used by core and mixins | C1 |
| PerfMode | 17 | C | - | EDIT | core | Perf runtime used by core and mixins | C1 |
| PerfOut | 52 | T1 | - | EDIT | core | Perf runtime used by core and mixins | C1 |
| PerfProperties | 35 | C | - | EDIT | core | Perf runtime used by core and mixins | C1 |
| PerfSuite | 102 | T1 | - | SPLIT | devtools core + mc | Registry/run logic vs game bootstrap | C1 |

#### debug.perf.command

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| PerfCommand | 212 | D | ArgumentBuilder, ArgumentType, ChatFormatting, ClientCommands +12 | PLAT | mc devtools | Brigadier + Fabric client commands | - |

#### debug.perf.core

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| NanoSamples | 26 | C | - | EDIT | core | JDK-only measurement; `PerfProbe` must be in core because core code opens sections | P0 |
| PerfAllocation | 45 | C | - | EDIT | core | JDK-only measurement; `PerfProbe` must be in core because core code opens sections | P0 |
| PerfAllocationProfiler | 159 | T2 | - | EDIT | core | JDK-only measurement; `PerfProbe` must be in core because core code opens sections | P0 |
| PerfGcSnapshot | 90 | C | - | EDIT | core | JDK-only measurement; `PerfProbe` must be in core because core code opens sections | P0 |
| PerfJvmSnapshot | 62 | T1 | - | EDIT | core | JDK-only measurement; `PerfProbe` must be in core because core code opens sections | P0 |
| PerfProbe | 363 | T1 | - | EDIT | core | JDK-only measurement; `PerfProbe` must be in core because core code opens sections | P0 |
| PerfRunner | 91 | D | Mth | EDIT | core devtools | `Mth`/`Screen` types removed | C1,C5 |
| PerfStartup | 60 | C | - | EDIT | core devtools | `Mth`/`Screen` types removed | C1,C5 |
| PerfTest | 71 | T1 | - | EDIT | core devtools | `Mth`/`Screen` types removed | C1,C5 |
| PerfTestRegistry | 158 | D | Screen | EDIT | core devtools | `Mth`/`Screen` types removed | C1,C5 |
| PerfSparkProfiler | 233 | D | ClientCommands, ClientPacketListener, ClientSuggestionProvider, CommandDispatcher +4 | PLAT | mc devtools | spark client command dispatch | - |

#### debug.perf.coverage

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| PerfCoverage | 457 | D | FabricLoader, KeyMapping, Minecraft, ModContainer +2 | PLAT | mc devtools | Introspects FabricLoader mods, keybinds, screens | - |

#### debug.perf.report

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| PerfAggregate | 67 | T1 | - | EDIT | core devtools | Loggers/paths injected | C1 |
| PerfComparison | 209 | T1 | - | EDIT | core devtools | Loggers/paths injected | C1 |
| PerfReportStore | 113 | T1 | - | EDIT | core devtools | Loggers/paths injected | C1 |
| PerfResult | 206 | C | - | EDIT | core devtools | Loggers/paths injected | C1 |
| PerfReport | 104 | D | SharedConstants, WorldVersion | EDIT | core devtools | `SharedConstants` version string from `BuildInfo` | C1 |

#### debug.perf.run

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| PerfAutoRun | 163 | D | Gui, Minecraft, Overlay, Screen +1 | PLAT | mc devtools (per group) | World creation, options, screenshots | - |
| PerfClientOptions | 65 | D | FabricLoader, InactivityFpsLimit, Minecraft, OptionInstance +1 | PLAT | mc devtools (per group) | World creation, options, screenshots | - |
| PerfScreenshots | 86 | D | GameRenderer, Minecraft, NativeImage, OptionInstance +4 | PLAT | mc devtools (per group) | World creation, options, screenshots | - |
| PerfWorldScenario | 599 | D | Abilities, ClientLevel, Difficulty, GameType +20 | PLAT | mc devtools (per group) | World creation, options, screenshots | - |

#### debug.perf.scene

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| PerfScenario | 107 | T1 | - | PLAT | mc devtools | Scenes drive vanilla screens/keys/commands | - |
| PerfScene | 77 | T1 | - | PLAT | mc devtools | Scenes drive vanilla screens/keys/commands | - |
| PerfSceneContext | 141 | D | ClientPacketListener, Gui, InputConstants, KeyMapping +3 | PLAT | mc devtools | Scenes drive vanilla screens/keys/commands | - |
| PerfSceneRegistry | 195 | D | PauseScreen, Screen, SelectWorldScreen, TitleScreen | PLAT | mc devtools | Scenes drive vanilla screens/keys/commands | - |

#### debug.perf.scene.impl

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| BigScoreboardPerfScene | 70 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| CameraPerfScene | 63 | D | InputConstants, KeyMapping, Minecraft, MouseButtonInfo +2 | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| ChatFloodPerfScene | 49 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| EntitiesPerfScene | 82 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| FlythroughPerfScene | 42 | D | LocalPlayer, Minecraft, Vec3 | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| HeavyLoadPerfScene | 58 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| HudOverlaysPerfScene | 67 | D | KeyMapping, Minecraft, Options | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| IdlePerfScene | 47 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| InteractPerfScene | 77 | D | AABB, ClientLevel, Entity, EntityHitResult +9 | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| InventoryPerfScene | 75 | D | ClientLevel, Gui, InputConstants, Inventory +11 | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| KeybindsPerfScene | 53 | D | Gui, KeyMapping, Minecraft, Screen | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| PacketFloodPerfScene | 122 | D | ClientPacketListener, Minecraft | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| ParticlesPerfScene | 61 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| ScreenPerfScene | 46 | D | Screen | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| SoundsPerfScene | 34 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| TurboOffPerfScene | 96 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| TurboWorldPerfScene | 71 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| WaterPerfScene | 35 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |
| WorstCasePerfScene | 67 | T1 | - | PLAT | mc devtools | Keep scenario ids identical across versions so reports compare | - |

#### debug.perf.tests.calibration

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| CalibrationPerfTest | 25 | T2 | - | MOVE | core devtools | - | - |

#### debug.perf.tests.config

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ConfigLoadProfilePerfTest | 79 | T1 | - | EDIT | core devtools | Follow config DI | S3 |
| ConfigWriteChangedProfilePerfTest | 77 | T1 | - | EDIT | core devtools | Follow config DI | S3 |
| ConfigWriteProfilePerfTest | 66 | T1 | - | EDIT | core devtools | Follow config DI | S3 |

#### debug.perf.tests.module

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ModuleLookupPerfTest | 48 | T1 | - | EDIT | core devtools | Follow registry DI | S3 |
| ModuleTogglePerfTest | 49 | T1 | - | EDIT | core devtools | Follow registry DI | S3 |

#### debug.perf.tests.waypoint

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| WaypointLookupPerfTest | 34 | T1 | - | EDIT | core devtools | Follow waypoint split | S3 |

#### debug.perf.tests.event

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ClientTickDispatchPerfTest | 44 | D | Minecraft | PLAT | mc devtools | Construct vanilla event payloads | - |
| EventDispatchPerfTest | 44 | D | ClientboundKeepAlivePacket, Component, GuiMessageSource, MutableComponent +1 | PLAT | mc devtools | Construct vanilla event payloads | - |

#### debug.perf.tests.chat

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ChatDuplicateStackPerfTest | 84 | D | ChatComponent, Component, Gui, GuiMessage +6 | PLAT | mc devtools | Vanilla chat | - |
| ChatSearchPerfTest | 83 | D | ChatComponent, Component, Gui, GuiMessage +6 | PLAT | mc devtools | Vanilla chat | - |

#### debug.perf.tests.entity

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| BlockModelCachePerfTest | 60 | D | Block, BlockDisplayContext, BlockModelRenderState, BlockModelResolver +4 | PLAT | mc devtools | World/entities | - |
| CullCorrectnessPerfTest | 134 | D | AABB, Block, BlockHitResult, BlockPos +12 | PLAT | mc devtools | World/entities | - |
| EntityCullPassPerfTest | 54 | D | Camera, GameRenderer, Minecraft, Vec3 | PLAT | mc devtools | World/entities | - |
| EntitySnapshotPublishPerfTest | 50 | D | Minecraft | PLAT | mc devtools | World/entities | - |

#### debug.perf.tests.hooks

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| BlockOutlineRenderPerfTest | 115 | D | PoseStack, VertexConsumer | PLAT | mc devtools | Exercise mixin targets | - |
| ScoreboardSidebarPerfTest | 30 | T1 | - | PLAT | mc devtools | Exercise mixin targets | - |
| SoundFilterPlayPerfTest | 77 | D | BuiltInRegistries, Identifier, Registry | PLAT | mc devtools | Exercise mixin targets | - |
| StatusEffectsRenderPerfTest | 30 | T1 | - | PLAT | mc devtools | Exercise mixin targets | - |
| TitleRenderPerfTest | 62 | T1 | - | PLAT | mc devtools | Exercise mixin targets | - |

#### debug.perf.tests.hud

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| HudPanelMergerPerfTest | 50 | T1 | - | EDIT | core devtools | Pure layout | S3 |
| HudPanelPerfTest | 81 | D | GuiGraphicsExtractor, GuiRenderState, Minecraft | PLAT | mc devtools | Real GuiGraphics | - |
| HudRenderPerfTest | 48 | D | DeltaTracker, GuiGraphicsExtractor, GuiRenderState, Minecraft | PLAT | mc devtools | Real GuiGraphics | - |

#### debug.perf.tests.particle

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ParticleCullPassPerfTest | 56 | D | Camera, GameRenderer, Minecraft, ParticleEngine +1 | PLAT | mc devtools | Particle engine | - |
| ParticleFilterPerfTest | 36 | D | ParticleOptions, ParticleTypes, SimpleParticleType | PLAT | mc devtools | Particle engine | - |

#### debug.perf.tests.text

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ItemTooltipPerfTest | 51 | D | ClientLevel, Component, Inventory, Item +8 | PLAT | mc devtools | Real items/font | - |
| MiniMessageCacheChurnPerfTest | 59 | D | Component, GuiGraphicsExtractor, GuiRenderState, Minecraft | PLAT | mc devtools | Real items/font | - |
| MiniMessageParsePerfTest | 50 | D | Component, GuiGraphicsExtractor, GuiRenderState, Minecraft | PLAT | mc devtools | Real items/font | - |

#### debug.perf.tests.ui

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ScreenFramePerfTest | 49 | D | Gui, GuiGraphicsExtractor, GuiRenderState, Minecraft +1 | PLAT | mc devtools | Real screen render | - |
| ScreenOpenPerfTest | 49 | D | GuiGraphicsExtractor, GuiRenderState, Minecraft, Screen +1 | PLAT | mc devtools | Real screen render | - |
| TextWidthCacheChurnPerfTest | 57 | D | GuiGraphicsExtractor, GuiRenderState, Minecraft | PLAT | mc devtools | Real screen render | - |

#### event

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| FascinatedEventBus | 82 | T1 | - | EDIT | core | `registerLambdaFactory` prefix must cover every module package | S1 |
| CancellableFascinatedEvent | 11 | C | - | MOVE | core | - | - |

#### event.impl

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ClientTickEvent | 7 | D | Minecraft | REWRITE | core | Drop `Minecraft` payload | C1 |
| PlayerDeathEvent | 7 | D | LocalPlayer | REWRITE | core | Payload `BlockPosition` + `AssetId dimension`, not `LocalPlayer` | C4 |

#### event.impl.chat

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ChatMessageEvent | 26 | D | Component, GuiMessageSource | REWRITE | core | `GameText contents`, core `ChatSource` enum | C2 |

#### event.impl.lifecycle

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AlumiteAuthenticatedEvent | 3 | C | - | MOVE | core | - | - |
| ClientStartedEvent | 7 | D | Minecraft | REWRITE | core | Empty events | - |
| ClientStoppingEvent | 7 | D | Minecraft | REWRITE | core | Empty events | - |

#### event.impl.mouse

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| MouseClickEvent | 16 | D | MouseButtonInfo | REWRITE | core | `MouseButton button, KeyAction action` | C3 |
| MouseScrollEvent | 15 | C | - | MOVE | core | - | - |

#### event.impl.packet

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| PacketReceiveEvent | 20 | D | Packet | PLAT | mc | Vanilla `Packet`; only `McUtilsModule`-style platform code subscribes | S4 |
| PacketSendEvent | 19 | D | Packet | PLAT | mc | Vanilla `Packet`; only `McUtilsModule`-style platform code subscribes | S4 |

#### event.impl.render

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ClientFovEvent | 40 | D | Camera | REWRITE | core | Drop unused-in-core `Camera`; floats only | - |
| FirstPersonHeldItemRenderEvent | 5 | C | - | MOVE | core | - | - |

#### gui.anim

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AnimHandle | 48 | D | Mth | EDIT | core | `Mth.lerp` to core `MathUtil.lerp` | P0 |
| FadeInAnim | 72 | T1 | - | MOVE | core | - | - |

#### gui.components

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| BackButton | 23 | D | I18n, Identifier | EDIT | core | `Identifier` to `AssetId`, `I18n` to `Translator` | C2 |
| CloseButton | 23 | D | I18n, Identifier | EDIT | core | `Identifier` to `AssetId`, `I18n` to `Translator` | C2 |
| ColorPickerController | 85 | T1 | - | MOVE | core | Follows GUI batch | G1 |
| InputHost | 22 | T1 | - | MOVE | core | Follows GUI batch | G1 |
| PanelCard | 42 | T1 | - | MOVE | core | Follows GUI batch | G1 |
| ScrollHost | 21 | T1 | - | MOVE | core | Follows GUI batch | G1 |
| SurfaceCard | 18 | T1 | - | MOVE | core | Follows GUI batch | G1 |

#### gui.core

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| PixelSize | 4 | C | - | MOVE | core | Signatures mention `AlumiteGuiRenderer`; moves with it | G1 |
| TextLineLayout | 220 | C | - | MOVE | core | Signatures mention `AlumiteGuiRenderer`; moves with it | G1 |
| UiBounds | 75 | C | - | MOVE | core | Signatures mention `AlumiteGuiRenderer`; moves with it | G1 |
| UiComposeContext | 28 | C | - | MOVE | core | Signatures mention `AlumiteGuiRenderer`; moves with it | G1 |
| UiComposer | 8 | T2 | - | MOVE | core | Signatures mention `AlumiteGuiRenderer`; moves with it | G1 |
| UiHost | 186 | T1 | - | MOVE | core | Signatures mention `AlumiteGuiRenderer`; moves with it | G1 |
| UiNode | 690 | T1 | - | MOVE | core | Signatures mention `AlumiteGuiRenderer`; moves with it | G1 |
| UiReconciler | 123 | T2 | - | MOVE | core | Signatures mention `AlumiteGuiRenderer`; moves with it | G1 |
| UiTooltips | 99 | T1 | - | MOVE | core | Signatures mention `AlumiteGuiRenderer`; moves with it | G1 |
| UiScale | 165 | D | Minecraft, MouseHandler, Mth, Window | REWRITE | core | Instance fed by `WindowMetrics` | C5 |

#### gui.core.input

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| UiEvent | 21 | C | - | MOVE | core | - | G1 |
| UiFocusManager | 190 | T2 | - | MOVE | core | - | G1 |
| UiInputRouter | 378 | D | InputConstants | REWRITE | core | `UiKey` enum + modifier booleans replace `InputConstants` numbers | C3 |
| UiKeys | 18 | D | InputConstants | REWRITE | core | `UiKey` enum + modifier booleans replace `InputConstants` numbers | C3 |

#### gui.core.overlay

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| UiOverlay | 188 | D | GuiGraphicsExtractor, Minecraft, MouseHandler, Window | SPLIT | core + mc | Layout/dispatch in core; native draw entry and mouse-grab in mc | C5 |
| UiOverlays | 91 | T1 | - | MOVE | core | - | G1 |

#### gui.core.state

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| UiScrollState | 17 | C | - | MOVE | core | - | - |
| UiState | 31 | C | - | MOVE | core | - | - |
| UiStateStore | 87 | C | - | MOVE | core | - | - |

#### gui.layout

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Axis | 9 | C | - | MOVE | core | - | G1 |
| AxisConstraints | 232 | C | - | MOVE | core | - | G1 |
| BoxLayoutSpec | 14 | C | - | MOVE | core | - | G1 |
| MeasuredSize | 11 | C | - | MOVE | core | - | G1 |
| PositionedNode | 514 | T1 | - | MOVE | core | - | G1 |
| SpacerNode | 6 | T2 | - | MOVE | core | - | G1 |
| StackNode | 6 | T2 | - | MOVE | core | - | G1 |

#### gui.node.base

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ToggleNode | 97 | T1 | - | MOVE | core | - | G1 |
| InteractiveNode | 89 | D | InputConstants | EDIT | core | `MouseButton` enum | C3 |

#### gui.node.control

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ButtonNode | 216 | D | ARGB, Identifier | EDIT | core | `ARGB` to `Argb`; `Identifier` to `AssetId`; `CheckboxNode` `Ease` copied | C2 |
| CheckboxNode | 75 | D | ARGB, Ease, Identifier | EDIT | core | `ARGB` to `Argb`; `Identifier` to `AssetId`; `CheckboxNode` `Ease` copied | C2 |
| SwitchNode | 56 | D | ARGB | EDIT | core | `ARGB` to `Argb`; `Identifier` to `AssetId`; `CheckboxNode` `Ease` copied | C2 |
| ClickOverlayNode | 36 | D | InputConstants | EDIT | core | `UiKey`/`MouseButton`, `Math.clamp` | C3 |
| SliderNode | 165 | D | ARGB, InputConstants, Mth | EDIT | core | `UiKey`/`MouseButton`, `Math.clamp` | C3 |
| KeybindNode | 79 | D | InputConstants, KeyEvent | REWRITE | core | Captures opaque `InputKey` from `Keybinds` | C3 |

#### gui.node.display

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AlphaNode | 41 | T1 | - | MOVE | core | - | G1 |
| CardNode | 158 | T1 | - | MOVE | core | - | G1 |
| PanelBoxNode | 100 | T1 | - | MOVE | core | - | G1 |
| PanelNode | 18 | T1 | - | MOVE | core | - | G1 |
| ParagraphNode | 101 | T1 | - | MOVE | core | - | G1 |
| RectNode | 90 | T1 | - | MOVE | core | - | G1 |
| TooltipNode | 47 | T1 | - | MOVE | core | - | G1 |
| LoadingSpinnerNode | 33 | D | Mth | EDIT | core | `Math.clamp` | P0 |
| ProgressBarNode | 67 | D | Mth | EDIT | core | `Math.clamp` | P0 |
| TextNode | 93 | D | Mth | EDIT | core | `Math.clamp` | P0 |
| SpriteNode | 30 | D | Identifier | EDIT | core | `AssetId`; `lerpDiscrete` copied | C2 |
| SpriteProgressBarNode | 72 | D | Identifier, Mth | EDIT | core | `AssetId`; `lerpDiscrete` copied | C2 |
| TextureNode | 152 | D | Identifier | EDIT | core | `AssetId`; `lerpDiscrete` copied | C2 |
| RichTextNode | 78 | D | Component | REWRITE | core | Accept `GameText` or Adventure `Component` | C2 |
| ItemStackNode | 115 | D | BuiltInRegistries, DataComponentMap, DataComponentPatch, DataComponentType +12 | REWRITE | core | Takes `ItemIcon`; preview/icon stack building moves to mc `ItemIcons` | C4 |

#### gui.node.input

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| TextInputHandler | 541 | D | InputConstants, KeyboardHandler, Minecraft, Mth | EDIT | core | `UiKey`, `Clipboard`, `Math.clamp`, OS flag | C3,C5 |
| TextInputNode | 354 | D | InputConstants, Mth, Util | EDIT | core | `UiKey`, `Clipboard`, `Math.clamp`, OS flag | C3,C5 |
| TextParser | 86 | C | - | MOVE | core | - | - |

#### gui.node.layout

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ColumnNode | 19 | T2 | - | MOVE | core | - | G1 |
| DividerNode | 15 | T1 | - | MOVE | core | - | G1 |
| GridNode | 128 | T1 | - | MOVE | core | - | G1 |
| OverlayNode | 24 | T1 | - | MOVE | core | - | G1 |
| PadNode | 79 | T1 | - | MOVE | core | - | G1 |
| RowNode | 19 | T2 | - | MOVE | core | - | G1 |
| SplitRowNode | 56 | T1 | - | MOVE | core | - | G1 |
| WidestNode | 39 | T1 | - | MOVE | core | - | G1 |
| ScrollColumnNode | 366 | D | InputConstants, Mth | EDIT | core | `UiKey`, `Math.clamp` | C3 |

#### gui.node.popup

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ConfirmPopupNode | 40 | T1 | - | MOVE | core | - | G1 |
| TextPromptPopupNode | 66 | T1 | - | MOVE | core | - | G1 |
| PopupNode | 173 | D | InputConstants | EDIT | core | `UiKey`, `Translator`, `Argb.hsvToRgb` | C2,C3 |
| DialogPopupNode | 179 | D | I18n, Mth | EDIT | core | `UiKey`, `Translator`, `Argb.hsvToRgb` | C2,C3 |
| ColorPickerPopupNode | 356 | D | ARGB, I18n, InputConstants, Mth | EDIT | core | `UiKey`, `Translator`, `Argb.hsvToRgb` | C2,C3 |

#### gui.render

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AlumiteGuiRenderer | 439 | D | Component, FormattedCharSequence, GuiGraphicsExtractor, Identifier +5 | REWRITE | core | Keeps clip/alpha/transform stacks; calls `GuiCanvas` instead of `GuiGraphicsExtractor`/`Renderer2D` | C5 |
| ClipRegion | 45 | C | - | MOVE | core | - | - |
| RectCornerRoundMask | 48 | C | - | MOVE | core | - | - |

#### gui.screens

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| RootScreen | 200 | D | CharacterEvent, Component, Gui, GuiGraphicsExtractor +5 | SPLIT | core + mc | Core `UiScreen`; mc `HostedScreen extends Screen` | C5 |
| WidgetScreen | 32 | D | Component, GuiGraphicsExtractor, Screen | PLAT | mc | Absorbed into `HostedScreen` | C5 |

#### gui.screens.impl

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ActionsOverlay | 139 | D | Gui, GuiGraphicsExtractor, I18n, Identifier +3 | SPLIT | core + mc | Buttons in core; pause-menu parent, server list and disconnect in mc | C5 |

#### gui.screens.impl.hudeditor

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| HudEditorBackdropNode | 31 | D | InputConstants | EDIT | core | `MouseButton`/`UiKey` | C3 |
| HudScaleHandleNode | 64 | D | InputConstants | EDIT | core | `MouseButton`/`UiKey` | C3 |
| HudEditorPointerSession | 210 | D | InputConstants, Mth | EDIT | core | `MouseButton`/`UiKey` | C3 |
| HudEditorChrome | 180 | T1 | - | MOVE | core | - | G1 |
| HudEditorCrosshairNode | 45 | T1 | - | MOVE | core | - | G1 |
| HudEditorPanelNode | 136 | D | Gui, I18n, Identifier, InputConstants +2 | EDIT | core | `Screens`, `Translator`, `AssetId` | C5 |
| HudEditorScreen | 239 | D | Component, DeltaTracker, Gui, GuiGraphicsExtractor +10 | REWRITE | core | `extends UiScreen`; delta time passed in; version label from `BuildInfo` | C5 |

#### gui.screens.impl.screenshot

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ScreenshotScreen | 186 | D | Blaze3D, Component, Gui, I18n +4 | REWRITE | core | `extends UiScreen`; `Blaze3D` clock to `System.nanoTime`; open-folder via `Desktop` service | C5 |
| ScreenshotViewerScreen | 215 | D | Component, I18n, Identifier, InputConstants +3 | REWRITE | core | `extends UiScreen`; `Blaze3D` clock to `System.nanoTime`; open-folder via `Desktop` service | C5 |

#### gui.screens.impl.settings

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ModSettingsScreen | 207 | D | Component, Gui, I18n, Identifier +4 | REWRITE | core | `extends UiScreen` | C5 |
| GlobalSettingsTab | 51 | D | I18n | EDIT | core | `Translator`, Adventure text, `AssetId` | C2 |
| ModuleDetailTab | 124 | D | Component, I18n, Identifier, MutableComponent | EDIT | core | `Translator`, Adventure text, `AssetId` | C2 |
| ModuleGridTab | 198 | D | Component, I18n, Identifier, MutableComponent | EDIT | core | `Translator`, Adventure text, `AssetId` | C2 |
| ModuleSort | 24 | D | I18n | EDIT | core | `Translator`, Adventure text, `AssetId` | C2 |
| ProfilesTab | 195 | D | Component, I18n, Identifier, MutableComponent | EDIT | core | `Translator`, Adventure text, `AssetId` | C2 |
| SettingSectionsBuilder | 269 | D | I18n | EDIT | core | `Translator`, Adventure text, `AssetId` | C2 |
| SettingsTabContext | 32 | D | Component | EDIT | core | `Translator`, Adventure text, `AssetId` | C2 |
| SettingsLayout | 47 | D | Mth | EDIT | core | `Math.clamp` | P0 |
| SettingsState | 83 | T1 | - | MOVE | core | - | G1 |
| SettingsTab | 31 | T2 | - | MOVE | core | - | G1 |

#### gui.screens.impl.waypoint

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| CreateEditWaypointScreen | 248 | D | Component, Gui, I18n, Identifier +7 | REWRITE | core | `extends UiScreen`; position/dimension from `PlayerView` | C4,C5 |
| WaypointsScreen | 235 | D | Component, Gui, I18n, Identifier +6 | REWRITE | core | `extends UiScreen`; position/dimension from `PlayerView` | C4,C5 |

#### gui.theme

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| UiColor | 25 | C | - | MOVE | core | - | - |
| UiMetrics | 83 | C | - | MOVE | core | - | - |
| UiTheme | 423 | D | Mth | EDIT | core | `Math.clamp` | P0 |

#### gui.toast

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Toast | 127 | D | Component, MutableComponent | REWRITE | core | Adventure `Component` | C2 |
| ToastManager | 183 | D | GuiGraphicsExtractor | EDIT | core | Draws through `GuiCanvas` | C5 |
| ToastNode | 85 | D | Identifier | EDIT | core | `AssetId` | C2 |

#### mixininterface

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| BlockModelRenderStateCopy | 12 | D | BlockModelRenderState | PLAT | mc | Stay beside their mixins. `GuiItemRenderStateAlpha` has no game import and could move but should not | - |
| ChatComponentAccess | 33 | D | Component, GuiMessage | PLAT | mc | Stay beside their mixins. `GuiItemRenderStateAlpha` has no game import and could move but should not | - |
| GuiItemRenderStateAlpha | 10 | C | - | PLAT | mc | Stay beside their mixins. `GuiItemRenderStateAlpha` has no game import and could move but should not | - |
| MultiPlayerGameModeAccess | 14 | D | BlockPos | PLAT | mc | Stay beside their mixins. `GuiItemRenderStateAlpha` has no game import and could move but should not | - |
| ParticleEngineAccess | 17 | D | ParticleGroup, ParticleRenderType | PLAT | mc | Stay beside their mixins. `GuiItemRenderStateAlpha` has no game import and could move but should not | - |

#### renderer

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Renderer2D | 614 | D | ARGB, AbstractTexture, Component, DeltaTracker +18 | SPLIT | core + mc (per group) | mc `GuiCanvasImpl`; MiniMessage parse/width cache policy may stay in core keyed on `GameText` | C5 |
| MeshRenderer | 242 | D | AbstractTexture, BlitRenderState, ColoredRectangleRenderState, FilterMode +11 | PLAT | mc (per group) | RenderPipeline/GuiElementRenderState | - |

#### renderer.pipeline

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| FascinatedUiPipelines | 51 | D | BindGroupLayout, BindGroupLayouts, BlendFunction, ColorTargetState +6 | PLAT | mc (per group) | Pipeline builders | - |

#### renderer.state

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| DottedOutlineRenderState | 96 | D | GuiElementRenderState, RenderPipeline, RenderPipelines, ScreenRectangle +2 | PLAT | mc (per group) | Implement `GuiElementRenderState` | - |
| FrameRenderState | 93 | D | GuiElementRenderState, RenderPipeline, RenderPipelines, ScreenRectangle +2 | PLAT | mc (per group) | Implement `GuiElementRenderState` | - |
| GlyphRunRenderState | 99 | D | GuiElementRenderState, RenderPipeline, RenderPipelines, ScreenRectangle +2 | PLAT | mc (per group) | Implement `GuiElementRenderState` | - |
| RoundedRectRenderState | 152 | D | GuiElementRenderState, Mth, RenderPipeline, ScreenRectangle +2 | PLAT | mc (per group) | Implement `GuiElementRenderState` | - |
| GuiBounds | 76 | D | Mth, ScreenRectangle | PLAT | mc (per group) | Returns `ScreenRectangle`; transform math could be core but not worth it | - |

#### renderer.text

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| GlyphAtlas | 220 | D | ARGB, AbstractTexture, DynamicTexture, Identifier +4 | SPLIT | core + mc | STB packing/metrics may be shared; texture upload is mc. Keep whole in mc unless 1.21.11 LWJGL differs | - |
| TextCaches | 159 | D | Component, Font, FormattedCharSequence, Minecraft +3 | PLAT | mc (per group) | `Font`/`FormattedCharSequence` | - |
| TextVariant | 43 | D | FontDescription, Identifier, Style | PLAT | mc (per group) | `Font`/`FormattedCharSequence` | - |
| VanillaTextRenderer | 80 | D | Component, Font, FormattedCharSequence, FormattedText +2 | PLAT | mc (per group) | `Font`/`FormattedCharSequence` | - |

#### renderer.world

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| FascinatedWorldRenderTypes | 45 | D | BindGroupLayout, BindGroupLayouts, BlendFunction, ColorTargetState +13 | PLAT | mc (per group) | Render types, Iris registration, vertex emission | - |
| WorldBoxFaces | 64 | D | ARGB, PoseStack, VertexConsumer | PLAT | mc (per group) | Render types, Iris registration, vertex emission | - |

#### systems.chat

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ChatHistory | 176 | D | ChatComponent, ChatFormatting, ClientPacketListener, Codec +9 | SPLIT | core + mc | File policy in core; component codec and replay into `ChatComponent` in mc via `ChatLog` | C2 |
| ChatSearch | 72 | D | ChatComponent, Component, GuiMessage | PLAT | mc | Filters vanilla `GuiMessage`; matcher is small | - |

#### systems.config

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ConfigManager | 126 | T1 | - | EDIT | core | Logger | C1 |
| ModConfig | 61 | D | FabricLoader | REWRITE | core | Instance built from injected config `Path` | C1 |
| ConfigVersion | 12 | C | - | MOVE | core | - | - |

#### systems.config.impl.config

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ConfigRepository | 27 | T1 | - | EDIT | core | Inject `Settings`, Gson | S3 |
| FascinatedConfig | 44 | C | - | MOVE | core | - | - |

#### systems.config.impl.profiles

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Profile | 61 | C | - | MOVE | core | - | - |
| ProfileRepository | 271 | T1 | - | EDIT | core | Inject registry and logger | S3 |

#### systems.config.io

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AtomicFiles | 95 | C | - | MOVE | core | - | - |
| GsonSerializable | 24 | C | - | MOVE | core | - | - |
| SettingsJsonCodec | 58 | T1 | - | EDIT | core | Logger | C1 |
| YMLConfigFile | 40 | T1 | - | EDIT | core | Logger | C1 |

#### systems.hud

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| HudDefaults | 20 | C | - | MOVE | core | - | - |
| HudHostModule | 239 | T1 | - | MOVE | core | - | S3 |
| ModuleHudState | 103 | T1 | - | MOVE | core | - | S3 |
| HudElementRegistrar | 23 | D | HudElement, HudElementRegistry, Identifier, VanillaHudElements | PLAT | mc | Fabric HUD registry | - |
| HudModuleWidgetsElement | 42 | D | DebugOptionsScreen, DeltaTracker, Gui, GuiGraphicsExtractor +6 | PLAT | mc | Calls `HudManager.render(canvas, w, h, dt)` | C5 |
| HudManager | 240 | D | DebugScreenEntryList, Gui, GuiGraphicsExtractor, GuiRenderState +2 | EDIT | core | Takes `GuiCanvas`; debug-overlay and current-screen checks via `ClientView` | C5 |
| HudWidgetAppearanceBuilders | 72 | D | I18n, Language | EDIT | core | `Translator` | C2 |

#### systems.hud.anchor

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| HUDWidgetAnchor | 33 | C | - | MOVE | core | - | - |
| HudAnchorContentAlignment | 29 | C | - | MOVE | core | - | - |
| HudAnchorLayout | 11 | C | - | MOVE | core | - | - |

#### systems.hud.editor

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| HudEditorSnap | 123 | D | Mth | EDIT | core | `Math.clamp` | P0 |

#### systems.hud.layout

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| HudLayoutCanvas | 39 | T1 | - | MOVE | core | Follows `UiScale` | C5 |
| HudPanelMerger | 159 | T1 | - | EDIT | core | Inject `Settings` | S3 |

#### systems.hud.node

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| HudLayerNode | 58 | T1 | - | MOVE | core | - | G1 |
| HudPanelNode | 132 | T1 | - | MOVE | core | - | G1 |

#### systems.hud.panel

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| HudComposeContext | 185 | T1 | - | MOVE | core | `HudInputSignature.add(Object)` receives only core values afterwards | G1 |
| HudInputSignature | 91 | C | - | MOVE | core | `HudInputSignature.add(Object)` receives only core values afterwards | G1 |
| MiniMessageHudPanel | 133 | T1 | - | MOVE | core | `HudInputSignature.add(Object)` receives only core values afterwards | G1 |
| HudPanel | 476 | D | I18n, LanguageManager, Minecraft, Mth +2 | EDIT | core | `Translator.generation()` replaces language polling; profiler via `PerfProbe` | C2 |

#### systems.modules

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Feature | 11 | C | - | EDIT | core | `Restriction` uses Adventure text and `ClientView.isSingleplayer()` | C2,C4 |
| ModuleRestriction | 78 | D | ClientLevel, Component, Minecraft, MutableComponent | EDIT | core | `Restriction` uses Adventure text and `ClientView.isSingleplayer()` | C2,C4 |
| Module | 306 | D | I18n, Language | EDIT | core | `Translator` | C2 |
| ModuleCategory | 16 | D | I18n | EDIT | core | `Translator` | C2 |
| ModuleIcons | 90 | D | Identifier, Minecraft | REWRITE | core | `AssetId` + `ResourceProbe.exists` | C2 |
| ModuleRegistry | 175 | T1 | - | EDIT | core | Receives module list; version module appends platform-only modules | S3 |

#### systems.modules.impl

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| armor.ArmorModule | 77 | T1 | - | MOVE | core | - | S3 |
| armor.hud.ArmorHudPanel | 240 | D | DataComponentType, DataComponents, EquipmentSlot, Inventory +6 | REWRITE | core | Reads `EquipmentView` | C4 |
| blockoutline.BlockOutlineModule | 83 | D | AABB, BlockOutlineRenderState, BlockPos, CameraRenderState +8 | SPLIT | core + mc | Settings in core; `BlockOutlineSubmitter` in mc | S4 |
| blur.BlurModule | 105 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| bossbar.BossbarModule | 35 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| fogcustomizer.FogCustomizerModule | 24 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| fps.FpsWidget | 28 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| fps.hud.FpsHudPanel | 60 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| fullbright.FullbrightModule | 17 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| hurtcam.HurtcamModule | 18 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| memory.MemoryWidget | 33 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| memory.hud.MemoryHudPanel | 43 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| scoreboard.ScoreboardModule | 24 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| statuseffects.StatusEffectsModule | 74 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| systemcpu.SystemCpuUsageWidget | 38 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| titles.TitlesModule | 16 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| timechanger.TimeChangerModule | 25 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| inventorytweaks.InventoryTweaksModule | 30 | T1 | - | MOVE | core | No game types; moves once base classes do | S3 |
| bossbar.hud.BossbarHudPanel | 119 | D | BossEvent, BossHealthOverlay, Component, Font +6 | REWRITE | core | Reads `BossBarView` | C4 |
| chat.ChatModule | 152 | D | ChatFormatting, Component, FormattedText, GuiMessage +5 | SPLIT | core + mc | Settings and text policy in core (Adventure); component restyling in mc `ChatDecorator` | C2 |
| clock.ClockWidget | 68 | D | I18n | EDIT | core | `Translator` | C2 |
| clock.hud.ClockHudPanel | 44 | T1 | - | EDIT | core | Inject `Settings` | S3 |
| containerpreview.ClientContainerPreviewTooltip | 49 | D | ClientTooltipComponent, Font, GuiGraphicsExtractor, Identifier +3 | PLAT | mc (per group) | Vanilla tooltip component | - |
| containerpreview.ContainerPreviewModule | 91 | D | BundleContents, ClientTooltipComponent, ClientTooltipPositioner, Component +16 | SPLIT | core + mc | Settings in core; item/component reads in mc | S4 |
| coordinates.CoordinatesWidget | 34 | T1 | - | MOVE | core | - | S3 |
| coordinates.hud.CoordinatesHudPanel | 146 | D | BlockPos, Component, Holder, I18n +5 | REWRITE | core | Reads `PlayerView` (position, facing, biome id) | C4 |
| cps.CpsWidget | 23 | T1 | - | MOVE | core | - | S3 |
| cps.hud.CpsHudPanel | 30 | T1 | - | MOVE | core | - | S3 |
| cps.MouseClickRateTracker | 106 | D | Gui, InputConstants, Minecraft, MouseButtonInfo +1 | REWRITE | core | Consumes core `MouseClickEvent`; `ClientView.hasScreen()` | C3 |
| days.DaysCounterWidget | 15 | T1 | - | MOVE | core | - | S3 |
| days.hud.DaysHudPanel | 32 | D | ClientLevel, Minecraft | REWRITE | core | `PlayerView.worldDay()` | C4 |
| freelook.FreelookModule | 63 | D | CameraType, InputConstants, KeyMapping, Minecraft +2 | SPLIT | core + mc | Yaw/pitch state in core; `CameraControl` for perspective and keybind | C3,C4 |
| hypixel.HypixelModule | 38 | D | ClientPacketListener, LocalPlayer, Minecraft | EDIT | core | `ClientView.serverAddress()` | C4 |
| hypixel.feature.AutoGG | 118 | D | Minecraft | EDIT | core | `MainThread` executor + `PlayerActions.sendCommand` | C4 |
| inventorytweaks.AutoSwapTool | 76 | D | ClientPacketListener, ContainerInput, Gui, Inventory +12 | PLAT | mc | Container clicks; all vanilla menu types | - |
| inventorytweaks.QuickMove | 36 | D | ContainerInput, Slot | PLAT | mc | Container clicks; all vanilla menu types | - |
| inventorytweaks.ScrollMove | 109 | D | AbstractContainerMenu, Container, ContainerInput, Inventory +5 | PLAT | mc | Container clicks; all vanilla menu types | - |
| inventorytweaks.SlotClickAction | 10 | D | ContainerInput, Slot | PLAT | mc | Container clicks; all vanilla menu types | - |
| itemtooltip.ItemTooltipModule | 48 | D | Component, I18n, ItemStack, MutableComponent +1 | SPLIT | core + mc | Size formatting returns Adventure lines; mc tooltip callback converts | C2 |
| mcutils.McUtilsModule | 245 | D | ClientboundPlayerInfoUpdatePacket, GameProfile, Minecraft, Packet | SPLIT | core + mc | Lookup/schedule in core; player-info packet decoding in mc | S4 |
| mcutils.hud.McUtilsHudPanel | 48 | T1 | - | MOVE | core | - | S3 |
| movement.MovementModule | 121 | D | Abilities, ClientLevel, LocalPlayer, Minecraft +2 | SPLIT | core + mc | Toggle settings bind `GameOptions`; HUD state from `PlayerView` | C4 |
| movement.hud.MovementHudPanel | 24 | T1 | - | MOVE | core | - | S3 |
| music.MusicModule | 99 | D | ClientLevel, Identifier, Minecraft, SoundManager +1 | SPLIT | core + mc | Retain state machine in core; `SoundControl` implementation in mc | C4 |
| music.feature.LegacyMusicFeature | 90 | D | Holder, Identifier, Music, ResourceKey +5 | PLAT | mc (per group) | Sound events/instances | - |
| particlefilter.ParticleFilterModule | 62 | D | BuiltInRegistries, I18n, Identifier, ParticleOptions +2 | SPLIT | core + mc | Core keeps a set of `AssetId`; mc supplies the registry list and `ParticleType` lookup (cache by identity, no per-particle allocation) | C2 |
| ping.PingWidget | 38 | D | ClientPacketListener, LocalPlayer, Minecraft, PlayerInfo | REWRITE | core | `ClientView.pingMillis()` | C4 |
| ping.hud.PingHudPanel | 35 | T1 | - | MOVE | core | - | S3 |
| reach.ReachWidget | 39 | D | ClientLevel, Minecraft | EDIT | core | Mixin passes distance as double | C4 |
| reach.hud.ReachHudPanel | 30 | T1 | - | MOVE | core | - | S3 |
| scoreboard.hud.ScoreboardHudPanel | 129 | D | ClientLevel, Component, DisplaySlot, Font +10 | REWRITE | core | Reads `SidebarView` | C4 |
| soundfilter.SoundFilterModule | 36 | D | BuiltInRegistries, I18n, Identifier, Registry | SPLIT | core + mc | Same pattern as particle filter | C2 |
| speed.SpeedWidget | 109 | D | ClientLevel, LocalPlayer, Minecraft, Vec3 | EDIT | core | Sample `PlayerView` position | C4 |
| speed.hud.SpeedHudPanel | 39 | T1 | - | MOVE | core | - | S3 |
| statuseffects.hud.StatusEffectsHudPanel | 205 | D | Component, Holder, Hud, Identifier +6 | REWRITE | core | Reads `StatusEffectView` | C4 |
| systemcpu.hud.SystemCpuUsageHudPanel | 60 | D | ARGB, Mth | EDIT | core | `Argb` | P0 |
| tab.TabModule | 68 | D | Component, MutableComponent, Style, TextColor | EDIT | core | Adventure text | C2 |
| tps.TpsWidget | 108 | D | ClientLevel, IntegratedServer, Minecraft, MinecraftServer | SPLIT | core + mc | Smoothing in core; tick-time source (integrated server / packet time) in mc | C4 |
| tps.hud.TpsHudPanel | 52 | T1 | - | MOVE | core | - | S3 |
| vibrancy.VibrancyModule | 69 | D | Component, FabricLoader, Identifier, IrisApi +2 | SPLIT | core + mc | Core asks `ShaderPackStatus.isActive()`; Iris impl in mc; PostChain reload in mc | C6 |
| wawla.WawlaWidget | 159 | D | *, BeehiveBlock, Block, BlockHitResult +41 | SPLIT | core + mc | Core keeps settings; mc `TargetProbe` produces `TargetInfo` | C4 |
| wawla.hud.WawlaHudPanel | 160 | D | ItemStack, Mth | REWRITE | core | Renders `TargetInfo` | C4 |
| wawla.WawlaBlockExtension | 23 | D | Block, BlockState | PLAT | mc | Operate on `BlockState`/`Entity` | - |
| wawla.WawlaEntityExtension | 23 | D | Entity | PLAT | mc | Operate on `BlockState`/`Entity` | - |
| wawla.extensions.BeehiveExtension | 20 | D | BeehiveBlock, Block, BlockState, I18n +2 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.ComparatorExtension | 28 | D | Block, BlockState, BooleanProperty, ComparatorBlock +4 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.ComposterExtension | 24 | D | Block, BlockState, ComposterBlock, I18n +2 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.CropGrowthExtension | 22 | D | Block, BlockState, CropBlock, I18n | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.DaylightDetectorExtension | 22 | D | Block, BlockState, BooleanProperty, DaylightDetectorBlock +3 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.FarmlandExtension | 20 | D | Block, BlockState, FarmlandBlock, I18n +2 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.HealthExtension | 25 | D | Entity, LivingEntity | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.NetherWartExtension | 24 | D | Block, BlockState, I18n, IntegerProperty +2 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.RedstoneWireExtension | 20 | D | Block, BlockState, I18n, IntegerProperty +2 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.RepeaterExtension | 20 | D | Block, BlockState, I18n, IntegerProperty +2 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.SculkSensorExtension | 27 | D | Block, BlockState, I18n, IntegerProperty +3 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.SweetBerryExtension | 24 | D | Block, BlockState, I18n, IntegerProperty +2 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| wawla.extensions.TargetExtension | 21 | D | Block, BlockState, BlockStateProperties, I18n +3 | PLAT | mc | Block/entity state; lines become `InfoLine(key,args)` | - |
| waypoint.WaypointsModule | 69 | D | ClientLevel, Gui, Identifier, InputConstants +5 | SPLIT | core + mc | Settings in core; keybind via `Keybinds` | C3,C5 |
| waypoint.WaypointLabelHudElement | 176 | D | Camera, ClientLevel, DeltaTracker, GameRenderer +8 | PLAT | mc (per group) | Projection and draw; distance/label formatting may call core | - |
| worldsize.WorldSizeModule | 70 | D | LevelStorageSource, Minecraft | EDIT | core | Saves directory injected as `Path` | C1 |
| zoom.ZoomModule | 226 | D | Gui, InputConstants, KeyMapping, Minecraft +3 | SPLIT | core + mc | Zoom factor/smoothing in core; keybind and scroll input via contracts | C3 |

#### systems.screenshot

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Screenshot | 88 | D | Component, MutableComponent | REWRITE | core | Adventure text | C2 |
| ScreenshotManager | 98 | D | Minecraft | EDIT | core | Game directory injected | C1 |

#### systems.settings

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Settings | 131 | D | Gui, I18n, InputConstants, KeyMapping +3 | REWRITE | core | Constructed with `Keybinds`, `Screens`, OS flag | C3,C5 |
| TimeFormat | 54 | D | I18n | EDIT | core | `Translator` | C2 |

#### systems.texture

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| TextureManager | 240 | D | AbstractTexture, DynamicTexture, Identifier, Minecraft +2 | SPLIT | core + mc | Cache, decode, eviction in core over `TextureSink`; NativeImage upload/release on main thread in mc | C6 |

#### systems.turboentities

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| EntitiesCullTask | 196 | D | AABB, ArmorStand, BannerBlockEntity, BlockEntity +18 | PLAT | mc (per group) | Extends core `AbstractCullTask`; all entity logic | C6 |
| TurboEntities | 161 | D | Display, Entity, EntityType, EntityTypes +2 | SPLIT | core + mc | Enable/lifecycle in core; entity-type rules in mc | C6 |
| BlockModelCache | 50 | D | BlockDisplayContext, BlockModelRenderState, BlockModelResolver, BlockModelSet +3 | PLAT | mc (per group) | - | - |
| EntityRendererAccess | 11 | D | AABB, Entity | PLAT | mc (per group) | - | - |

#### systems.turboparticles

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| AsyncParticleTicker | 77 | T1 | - | EDIT | core | `Client.LOG`; verify it carries no game types | C1 |
| CulledParticleIterator | 53 | D | SingleQuadParticle | PLAT | mc (per group) | Particle types | C6 |
| ParticleCullTask | 128 | D | AABB, Particle, ParticleGroup, SingleQuadParticle +1 | PLAT | mc (per group) | Particle types | C6 |
| TurboParticles | 82 | T1 | - | EDIT | core | Inject `Settings`; holds `ParticleCullTask` through core supertype | C6 |

#### systems.turboweather

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| TurboWeather | 138 | D | Level | REWRITE | core | `beginFrame(WorldToken level, long gameTime, boolean enabled)`; column table unchanged | C6 |

#### systems.waypoint

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Waypoint | 105 | D | LocalPlayer, Minecraft | EDIT | core | Distance takes `PlayerView` | C4 |
| WaypointRepository | 235 | D | ClientLevel, ClientPacketListener, Connection, IntegratedServer +4 | SPLIT | core + mc | Storage in core; world key from `WorldIdentity` | C4 |
| WaypointType | 5 | C | - | MOVE | core | - | - |

#### updater

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| Updater | 384 | D | FabricLoader, ModContainer, ModMetadata, ModOrigin +2 | SPLIT | core + mc | HTTP/stage/apply in core; installed jar path, game dir, version from `ModInstall`. Release asset choice must include MC version | C1 |
| UpdateCheckResult | 10 | C | - | MOVE | core | - | - |

#### orbit

| Class | Lines | Dep | Game symbols | Action | Destination | Change / abstraction | Needs |
|---|---:|---|---|---|---|---|---|
| ICancellable | 22 | C | - | MOVE | core | Vendored Orbit, JDK only | - |
| EventBus | 181 | C | - | MOVE | core | Vendored Orbit, JDK only | - |
| EventPriority | 5 | C | - | MOVE | core | Vendored Orbit, JDK only | - |
| EventHandler | 15 | C | - | MOVE | core | Vendored Orbit, JDK only | - |
| NoLambdaFactoryException | 7 | C | - | MOVE | core | Vendored Orbit, JDK only | - |
| IListener | 27 | C | - | MOVE | core | Vendored Orbit, JDK only | - |
| LambdaListener | 117 | C | - | MOVE | core | Vendored Orbit, JDK only | - |

#### mixin (all PLATFORM; source shared per compatible group)

"Core calls" are the non-game classes the mixin reaches into; each is a hook that must remain a game-type-free method on the core side.

| Mixin | Lines | Game targets/types | Core or platform classes called |
|---|---:|---|---|
| GameRendererMixin | 180 | CameraRenderState, CommandEncoder, DeltaTracker, GameRenderState +19 | BlurModule, BooleanSetting, FrameCounter, HurtcamModule, Module, ModuleRegistry, PerfProbe, ToastManager, UiOverlays, UiScale, VibrancyModule, WidgetScreen |
| HudMixin | 98 | DeltaTracker, GuiGraphicsExtractor, Hud, Objective | ModuleRegistry, PerfProbe, ScoreboardModule, SliderSetting, StatusEffectsModule, TitlesModule |
| PauseScreenMixin | 77 | Button, Component, GridLayout, Gui +7 | ActionsOverlay, BooleanSetting, Settings |
| accessor.DebugScreenEntriesInvokerMixin | 23 | DebugScreenEntries, DebugScreenEntry, Identifier | - |
| blockoutline.BlockOutlineMixin | 29 | LevelRenderer | BlockOutlineModule, BooleanSetting, ColorSetting, ModuleRegistry |
| blur.GlobalSettingsUniformMixin | 48 | CommandEncoder, GlobalSettingsUniform, GpuBuffer, GpuBufferSlice +5 | BlurModule, ModuleRegistry, SliderSetting |
| blur.OptionsMixin | 21 | Options | BlurModule, ModuleRegistry, SliderSetting |
| blur.ScreenMixin | 42 | GuiGraphicsExtractor, Screen | BlurModule, ModuleRegistry, SliderSetting |
| bossbar.BossHealthOverlayEventsAccessor | 16 | BossHealthOverlay, LerpingBossEvent | - |
| bossbar.BossHealthOverlayMixin | 21 | BossHealthOverlay, GuiGraphicsExtractor | BossbarModule, ModuleRegistry |
| camera.CameraMixin | 46 | Camera, Entity, Mth | ClientFovEvent, FascinatedEventBus, FreelookModule, Module, ModuleRegistry |
| chat.ChatComponentMixin | 127 | ChatComponent, Component, GuiMessage, GuiMessageSource +3 | ChatComponentAccess, ChatHistory, ChatMessageEvent, ChatModule, ChatSearch, FascinatedEventBus, ICancellable, ModuleRegistry, PerfProbe |
| chat.ChatScreenMixin | 112 | ChatComponent, ChatFormatting, ChatScreen, Component +12 | BooleanSetting, ChatModule, ChatSearch, ModuleRegistry |
| clientlevel.ClientLevelMixin | 157 | AABB, AngerLevel, BlockPos, BlockState +14 | Client, Cullable, EntitiesCullTask, ModuleRegistry, ParticleFilterModule, PerfProbe, TurboEntities |
| culling.FrustumAccess | 26 | Frustum | - |
| fogcustomizer.AtmosphericFogModifierMixin | 50 | AtmosphericFogEnvironment, Camera, ClientLevel, DeltaTracker +3 | FogCustomizerModule, ModuleRegistry, SliderSetting |
| fogcustomizer.WaterFogModifierMixin | 35 | Camera, ClientLevel, DeltaTracker, FogData +1 | FogCustomizerModule, ModuleRegistry, SliderSetting |
| fullbright.LightmapRenderStateExtractorMixin | 46 | LightmapRenderState, LightmapRenderStateExtractor | FullbrightModule, ModuleRegistry, SliderSetting |
| gui.ContainerEventHandlerMixin | 28 | ContainerEventHandler, MouseButtonEvent, PauseScreen | ActionsOverlay |
| gui.GuiItemRenderStateMixin | 26 | GuiItemRenderState | GuiItemRenderStateAlpha, Renderer2D |
| gui.GuiRenderStateMixin | 72 | BlitRenderState, GuiElementRenderState, GuiItemRenderState, GuiRenderState +2 | HudFrameProfiler |
| gui.GuiRendererMixin | 200 | GuiElementRenderState, GuiItemAtlas, GuiItemRenderState, GuiRenderer +6 | GuiItemRenderStateAlpha, HudFrameProfiler, PerfProbe |
| gui.JoinMultiplayerScreenMixin | 20 | Gui, JoinMultiplayerScreen, LocalPlayer, Minecraft +1 | - |
| input.MouseHandlerMixin | 84 | InputConstants, Minecraft, MouseButtonInfo, MouseHandler +1 | FascinatedEventBus, FreelookModule, ICancellable, Module, ModuleRegistry, MouseClickEvent, MouseScrollEvent, UiOverlays, ZoomModule |
| interaction.MultiPlayerGameModeMixin | 53 | BlockPos, Entity, EntityHitResult, InteractionHand +3 | ModuleRegistry, MultiPlayerGameModeAccess, ReachWidget |
| inventorytweaks.AbstractContainerScreenMixin | 193 | AbstractContainerMenu, AbstractContainerScreen, ContainerInput, CreativeModeInventoryScreen +9 | ContainerPreviewModule, InventoryTweaksModule, ModuleRegistry, QuickMove, ScrollMove, SlotClickAction |
| inventorytweaks.GuiGraphicsExtractorTooltipInvoker | 18 | ClientTooltipComponent, ClientTooltipPositioner, Font, GuiGraphicsExtractor +1 | - |
| inventorytweaks.InventoryItemBreakMixin | 33 | Inventory, ItemStack, LocalPlayer, Player | AutoSwapTool, InventoryTweaksModule, ModuleRegistry |
| level.LevelMixin | 32 | Level, RandomSource | - |
| macosresolution.WindowMixin | 31 | Window | BooleanSetting, ClientUtils, Settings |
| minecraft.MinecraftMixin | 67 | ClientLevel, Holder, Minecraft, Music +2 | LegacyMusicFeature, ModuleRegistry, MusicModule, PerfProbe |
| movement.ClientPlayerEntityMixin | 19 | Abilities, LocalPlayer, Player | PlayerUtils |
| movement.PlayerEntityMixin | 22 | Player | PlayerUtils |
| music.MusicManagerMixin | 65 | ClientLevel, Minecraft, MusicManager, SoundInstance +1 | ModuleRegistry, MusicModule |
| network.ConnectionMixin | 56 | Connection, Packet | FascinatedEventBus, ICancellable, PacketReceiveEvent, PacketSendEvent, PerfProbe |
| particleengine.ParticleEngineMixin | 148 | Camera, ClientLevel, Frustum, Particle +9 | AsyncParticleTicker, Client, ModuleRegistry, ParticleCullTask, ParticleEngineAccess, ParticleFilterModule, TurboParticles |
| perf.MouseHandlerPerfInvoker | 21 | MouseHandler | - |
| render.GlyphRenderStateMixin | 48 | GlyphRenderState, TextRenderable, VertexConsumer | - |
| render.LivingEntityRendererMixin | 22 | LivingEntity, LivingEntityRenderer, LocalPlayer | BooleanSetting, Settings |
| render.ModelPartChildrenMixin | 60 | ModelPart, PoseStack, VertexConsumer | - |
| render.ParticleLightCoordsMixin | 63 | BlockAndLightGetter, BlockPos, LightCoordsUtil, Minecraft +2 | - |
| render.TextureSetupMixin | 33 | FilterMode, GameRenderer, GpuSampler, GpuTextureView +4 | - |
| render.VillagerProfessionLayerIdentifierMixin | 46 | Identifier, VillagerProfessionLayer | - |
| scoreboard.GuiScoreDisplayOrderAccessor | 17 | Hud, PlayerScoreEntry | - |
| screenshot.ScreenshotMixin | 42 | Component, ComponentContents, Minecraft, TranslatableContents | Screenshot, ScreenshotManager |
| soundengine.SoundEngineMixin | 55 | Identifier, SoundEngine, SoundInstance | BooleanSetting, LegacyMusicFeature, ModuleRegistry, MusicModule, PerfProbe, SoundFilterModule |
| tab.PlayerTabOverlayMixin | 71 | Component, Font, FormattedText, GuiGraphicsExtractor +3 | EnumSetting, ModuleRegistry, SliderSetting, TabModule |
| timechanger.ClientClockInstanceMixin | 22 | ClientClockManager | ModuleRegistry, SliderSetting, TimeChangerModule |
| timechanger.ClientClockManagerMixin | 27 | ClientClockManager | ModuleRegistry, TimeChangerModule |
| turboentities.BlockDisplayRendererMixin | 24 | BlockDisplayContext, BlockModelRenderState, BlockModelResolver, BlockState +1 | BlockModelCache, Client, TurboEntities |
| turboentities.BlockEntityRenderDispatcherMixin | 38 | BlockEntity, BlockEntityRenderDispatcher, BlockEntityRenderState, BlockEntityRenderer +2 | Client, Cullable, TurboEntities |
| turboentities.BlockModelRenderStateMixin | 49 | BlockModelRenderState, BlockStateModelPart, RandomSource, RenderType +1 | BlockModelRenderStateCopy |
| turboentities.CullableMixin | 26 | BlockEntity, Entity, Particle | Cullable |
| turboentities.EntityRenderDispatcherMixin | 36 | Entity, EntityRenderDispatcher, Frustum | Client, Cullable, TurboEntities |
| turboentities.EntityRendererMixin | 30 | AABB, Entity, EntityRenderer | EntityRendererAccess |
| turboentities.ItemFrameBackCullingMixin | 37 | CameraRenderState, Direction, ItemFrameRenderState, ItemFrameRenderer +3 | Client, CullCounters, TurboEntities |
| turboentities.LevelRendererMixin | 94 | Camera, DeltaTracker, Entity, EntityRenderState +9 | Client, Cullable, EntitiesCullTask, TurboEntities |
| turboentities.MapRendererBackCullingMixin | 47 | MapRenderState, MapRenderer, PoseStack, SubmitNodeCollector | Client, CullCounters, TurboEntities |
| turboentities.SignBackCullingMixin | 49 | AbstractSignRenderer, BlockPos, Camera, GameRenderer +7 | Client, CullCounters, TurboEntities |
| turboparticles.ParticleGroupAccessor | 15 | Particle, ParticleGroup | - |
| turboparticles.QuadParticleGroupCullMixin | 28 | QuadParticleGroup, SingleQuadParticle | Client, CulledParticleIterator, TurboParticles |
| turboparticles.SingleQuadParticleMixin | 26 | Particle, SingleQuadParticle | Client, Cullable, TurboParticles |
| waypoints.ClientPacketListenerDeathMixin | 28 | ClientLevel, ClientPacketListener, ClientboundPlayerCombatKillPacket, Entity +2 | FascinatedEventBus, PlayerDeathEvent |
| waypoints.LevelRendererMixin | 98 | CameraRenderState, ClientLevel, Identifier, LevelRenderState +9 | BooleanSetting, FascinatedWorldRenderTypes, ModuleRegistry, PerfProbe, SettingColor, Waypoint, WaypointRepository, WaypointsModule, WorldBoxFaces |
| weather.WeatherEffectRendererMixin | 87 | Biome, BlockAndLightGetter, BlockPos, ClientLevel +5 | Client, PerfProbe, TurboWeather |
| worldsize.SelectWorldScreenMixin | 18 | SelectWorldScreen | ModuleRegistry, WorldSizeModule |
| worldsize.WorldListEntryMixin | 52 | Component, ComponentUtils, LevelSummary, MutableComponent +3 | ModuleRegistry, WorldSizeModule |
| worldsize.WorldSelectionListMixin | 23 | WorldSelectionList | ModuleRegistry, WorldSizeModule |
| zoom.HeldItemRendererMixin | 26 | FirstPersonHandsAndItemsRenderState, FirstPersonHandsAndItemsRenderer, PlayerRenderState, PoseStack +1 | FascinatedEventBus, FirstPersonHeldItemRenderEvent, ICancellable |

## 10. Edges to invert: platform classes referenced by core-bound code

Generated from the dependency graph and section 9. Each row must be replaced by a contract, moved behind a registration, or split.

| Platform class referenced from core-bound code | Referencing classes |
|---|---|
| client.ModUiTextures | Client, BackButton, CloseButton, CheckboxNode, ActionsOverlay, HudEditorPanelNode, HudEditorScreen, ScreenshotScreen, ScreenshotViewerScreen, ModSettingsScreen, ModuleDetailTab, ProfilesTab, CreateEditWaypointScreen, WaypointsScreen, ToastNode, ModuleIcons |
| debug.perf.coverage.PerfCoverage | PerfTest, ConfigLoadProfilePerfTest, ConfigWriteChangedProfilePerfTest, ConfigWriteProfilePerfTest, HudPanelMergerPerfTest, ModuleLookupPerfTest, ModuleTogglePerfTest, WaypointLookupPerfTest |
| AlumiteMod | Constants, Client, GlyphAtlas, ModConfig, ModuleIcons, TextureManager, Updater |
| client.keybind.KeybindsWrapper | Client, FreelookModule, WaypointsModule, ZoomModule, Settings |
| mixininterface.ChatComponentAccess | ChatHistory, ChatModule |
| renderer.world.FascinatedWorldRenderTypes | Client, BlockOutlineModule |
| renderer.MeshRenderer | Renderer2D, GlyphAtlas |
| systems.turboentities.BlockModelCache | TurboEntities |
| systems.turboentities.EntitiesCullTask | TurboEntities |
| mixin.inventorytweaks.GuiGraphicsExtractorTooltipInvoker | ContainerPreviewModule |
| systems.modules.impl.containerpreview.ClientContainerPreviewTooltip | ContainerPreviewModule |
| common.item.ItemStackSizeCalculator | ItemTooltipModule |
| systems.modules.impl.music.feature.LegacyMusicFeature | MusicModule |
| event.impl.packet.PacketReceiveEvent | McUtilsModule |
| mixin.bossbar.BossHealthOverlayEventsAccessor | BossbarHudPanel |
| mixininterface.MultiPlayerGameModeAccess | WawlaWidget |
| systems.modules.impl.wawla.WawlaBlockExtension | WawlaWidget |
| systems.modules.impl.wawla.WawlaEntityExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.BeehiveExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.ComparatorExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.ComposterExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.CropGrowthExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.DaylightDetectorExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.FarmlandExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.HealthExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.NetherWartExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.RedstoneWireExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.RepeaterExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.SculkSensorExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.SweetBerryExtension | WawlaWidget |
| systems.modules.impl.wawla.extensions.TargetExtension | WawlaWidget |
| systems.modules.impl.inventorytweaks.AutoSwapTool | InventoryTweaksModule |
| systems.modules.impl.inventorytweaks.QuickMove | InventoryTweaksModule |
| systems.modules.impl.inventorytweaks.ScrollMove | InventoryTweaksModule |
| renderer.world.WorldBoxFaces | BlockOutlineModule |
| mixin.scoreboard.GuiScoreDisplayOrderAccessor | ScoreboardHudPanel |
| systems.turboparticles.ParticleCullTask | TurboParticles |
| debug.HudFrameProfiler | HudManager |
| gui.screens.WidgetScreen | RootScreen |
| common.culling.OcclusionProvider | AbstractCullTask |
| mixin.culling.FrustumAccess | AbstractCullTask |
| debug.perf.tests.chat.ChatDuplicateStackPerfTest | PerfTestRegistry |
| debug.perf.tests.chat.ChatSearchPerfTest | PerfTestRegistry |
| debug.perf.tests.entity.BlockModelCachePerfTest | PerfTestRegistry |
| debug.perf.tests.entity.CullCorrectnessPerfTest | PerfTestRegistry |
| debug.perf.tests.entity.EntityCullPassPerfTest | PerfTestRegistry |
| debug.perf.tests.entity.EntitySnapshotPublishPerfTest | PerfTestRegistry |
| debug.perf.tests.event.ClientTickDispatchPerfTest | PerfTestRegistry |
| debug.perf.tests.event.EventDispatchPerfTest | PerfTestRegistry |
| debug.perf.tests.hooks.BlockOutlineRenderPerfTest | PerfTestRegistry |
| debug.perf.tests.hooks.ScoreboardSidebarPerfTest | PerfTestRegistry |
| debug.perf.tests.hooks.SoundFilterPlayPerfTest | PerfTestRegistry |
| debug.perf.tests.hooks.StatusEffectsRenderPerfTest | PerfTestRegistry |
| debug.perf.tests.hooks.TitleRenderPerfTest | PerfTestRegistry |
| debug.perf.tests.hud.HudPanelPerfTest | PerfTestRegistry |
| debug.perf.tests.hud.HudRenderPerfTest | PerfTestRegistry |
| debug.perf.tests.particle.ParticleCullPassPerfTest | PerfTestRegistry |
| debug.perf.tests.particle.ParticleFilterPerfTest | PerfTestRegistry |
| debug.perf.tests.text.ItemTooltipPerfTest | PerfTestRegistry |
| debug.perf.tests.text.MiniMessageCacheChurnPerfTest | PerfTestRegistry |
| debug.perf.tests.text.MiniMessageParsePerfTest | PerfTestRegistry |
| debug.perf.tests.ui.ScreenFramePerfTest | PerfTestRegistry |
| debug.perf.tests.ui.ScreenOpenPerfTest | PerfTestRegistry |
| debug.perf.tests.ui.TextWidthCacheChurnPerfTest | PerfTestRegistry |
| debug.perf.scene.PerfSceneRegistry | PerfTest |
| debug.perf.scene.impl.HudOverlaysPerfScene | HudPanelMergerPerfTest |
| renderer.text.TextCaches | Renderer2D |
| renderer.text.TextVariant | Renderer2D |
| renderer.text.VanillaTextRenderer | Renderer2D |
| renderer.state.GlyphRunRenderState | GlyphAtlas |
| debug.AlumiteDebugScreenEntry | Client |
| debug.perf.command.PerfCommand | Client |
| debug.perf.run.PerfAutoRun | Client |
| systems.hud.HudElementRegistrar | Client |

The `PerfTestRegistry` rows disappear by moving the registry to the devtools mc side and registering tests from there.
