# 03 — Rendering, HUD/GUI and input

Planning study only; no code was changed. Covers spec sections 10, 11 and the performance rules in section 3.
API facts were checked with decompiled sources (1.21.11, 26.1.2, 26.2, 26.3, 26.4, 26.4.1) and Fabric API jars
(0.141.7, 0.155.3, 0.161.2, 0.168.0, 0.169.4, 0.170.1). Only 26.1.2 is indexed for 26.1.x, so 26.1 and 26.1.1 are
unverified. Items marked **verify** were not checked.

## 1. Findings that change the plan

1. **Screen setting moves at 26.2, not 26.3.** 26.1.2 has `Minecraft.setScreen`; 26.2 has `Minecraft.gui.setScreen`.
   The HUD class `Hud` (target of `HudMixin`) also does not exist on 26.1.2.
2. **26.3 input is SDL.** Key codes are SDL scancodes (`KEY_A` 65 → 4, `KEY_ESCAPE` 256 → 41), mouse buttons are
   left/middle/right = 1/2/3 (was 0/2/1), and modifiers are SDL bits (`MOD_SHIFT` 1 → 3, `MOD_CONTROL` 2 → 192).
   `KeyEvent` also gains `keycode` and `shortcutKey()`.
3. **26.4 changes three things at once:** GUI elements return a `GuiPipeline` (not `RenderPipeline`); Fabric
   `HudElement.extractRenderState` loses `DeltaTracker` (new `update(DeltaTracker)`); level hooks take
   `LevelSubmitContext`. `Screen.extractRenderState` also loses the mouse/delta arguments.
4. **26.4 and 26.4.1 can share one backend.** The `net.minecraft.client` diff is two unrelated classes
   (`GameConfig$GameData`, `Camera`).
5. **Likely existing bug on 26.3 (verify in game).** SDL delivers text only after `SDL_StartTextInput`, reached
   through `Minecraft.textInputManager()`. Nothing in Alumite calls it; `TextInputNode` relies on `charTyped`.
6. **Likely existing bug on 26.3 (verify).** `TextInputHandler` matches Ctrl+Z/Y/A/C/X/V against `event.key()`,
   now a physical scancode. Non-QWERTY layouts need `event.shortcutKey()`.

## 2. Current state

- Recounted: `gui` 109 files (52 import game APIs, 24 of those only `Mth`/`ARGB`/`InputConstants`/`I18n`);
  `systems/hud` 19 (6 import); `renderer` 14 (all). 31 files name `GuiGraphicsExtractor`, 93 `Minecraft.getInstance`.
- The design is already well layered: nodes → `AlumiteGuiRenderer` (clip/alpha/transform stacks) → `Renderer2D`
  (cull, alpha, text cache) → `MeshRenderer` (vanilla render states). The seam goes under `AlumiteGuiRenderer`.
- Input is already abstract: `UiEvent` records, `UiInputRouter`, `UiFocusManager`. Only the integer values leak.
- Batching depends on: one element per shape/text run; all rounded rects sharing one pipeline and
  `TextureSetup.noTexture()` (parameters in vertex data); plain fills and glyphs using vanilla GUI pipelines; the
  `Matrix3x2f` pose copy shared while unchanged; `nextStratum()` per frame. All of it stays backend behaviour and
  must be identical in every backend.

## 3. Shared vs per-version

Three layers, no more:

| Layer | Depends on | Holds |
|---|---|---|
| `core` (plain Java) | JOML, Adventure API, no game jars | nodes, layout, themes, anim, focus, popups, overlays, toasts, HUD panels/anchors/merger/editor, `AlumiteGuiRenderer`, `Renderer2D` logic, `UiScale` maths, input types, contracts |
| `mc-common` (source set compiled into each target) | Mojang-named classes stable on all targets | geometry writers, `GlyphAtlas` baking, world box emission, host screen, pointer/window access |
| `versions/<target>` | one Minecraft | draw backend, render state shells, pipelines, screen access, key table, Fabric registrations, mixins, shaders |

| Class / area | Destination | Note |
|---|---|---|
| `gui/**` nodes, layout, core, anim, theme, toast | core | replace `Mth`, `ARGB`, `InputConstants`, `I18n`, `Identifier` |
| `AlumiteGuiRenderer` | core | draws through `GuiCanvas` |
| `Renderer2D` | core keeps cull/alpha/snap; native calls go to the backend | |
| `MeshRenderer`, `renderer/state/*` | split: vertex maths in `mc-common`, `implements GuiElementRenderState` per version | |
| `GuiBounds` | `mc-common` if `ScreenRectangle` compiles on 1.21.11 (**verify**) | |
| `GlyphAtlas` | `mc-common` (stb, `DynamicTexture`) | string measuring stays behind `TextService` |
| `TextCaches`, `VanillaTextRenderer` | backend or `mc-common` | holds `FormattedCharSequence`, `Font` |
| `ItemStackNode` | core, holding an `ItemIcon` | registry/components parsing moves to the platform |
| `TextureNode`, `SpriteNode` | core, holding `TextureRef`/`SpriteRef` | |
| `RootScreen`, `WidgetScreen`, concrete screens | screens become core `ScreenController`s; one `HostScreen` in `mc-common` | |
| `HudManager`, `HudPanel` and subclasses | core | panels read game state through domain services (other study) |
| `HudModuleWidgetsElement`, `HudElementRegistrar` | per version | |
| `WaypointLabelHudElement` | projection and nodes in core; registration per version | |
| `FascinatedWorldRenderTypes`, block outline, Iris | per version | `WorldBoxFaces` shared |

`Mth.clamp` becomes `Math.clamp` (Java 21+; 1.21.11 runs on Java 21, so `core` must compile with `release 21`).
`ARGB` becomes a small core `Argb` value class.

## 4. Compatibility boundaries

Boundaries differ per subsystem. `A | B` means two implementations.

| Subsystem | Implementations |
|---|---|
| Input codes | ≤26.2 (GLFW) \| ≥26.3 (SDL) |
| Text-input start/stop | ≤26.x per `TextInputManager` presence (**verify** 1.21.11) \| ≥26.3 mandatory |
| Set/get screen | ≤26.1.2 \| ≥26.2 |
| Draw context | 1.21.11 (`GuiGraphics`, `drawString`, `renderItem`) \| 26.1–26.3 (`GuiGraphicsExtractor`) \| 26.4 (`blit*(GuiPipeline…)`) |
| Render state shells | 1.21.11 (`client.gui.render.state`, `submitGuiElement`) \| 26.1–26.2 \| 26.3 (`renderpearl` pipeline type) \| 26.4 (`GuiPipeline`) |
| Pipeline construction | 1.21.11 (`withBlend`…) \| 26.1 (`withColorTargetState`, `withSampler`, `withVertexFormat`) \| 26.2 (bind group layouts, vertex bindings) \| 26.3 (`renderpearl`) \| 26.4 (+`GuiPipeline.of`, `RenderPipelines` moves package) |
| `GuiRenderer` mixins | ≤26.1 \| 26.2–26.3 (`StagedVertexBuffer`) \| 26.4 (`GuiPipeline`, `tryEnableScissor`) |
| Fabric HUD element | 1.21.11 `render(GuiGraphics, DeltaTracker)` \| 26.1–26.3 `extractRenderState(g, delta)` \| 26.4 `extractRenderState(g)` |
| World hooks | 1.21.11 `WorldRenderEvents`/`WorldRenderContext` \| 26.1–26.3 `LevelRenderContext` \| 26.4 `LevelSubmitContext` |
| `GlobalSettingsUniform.update` (blur mixin) | ≤26.2 takes `DeltaTracker` \| ≥26.3 takes `float` (**verify** ≤26.1) |
| Shaders (`fui_rounded_rect`, `globals.glsl`, `box_blur`, `vibrancy`) | current files are ≥26.2/26.3 style (separate shader objects, explicit locations); older targets need their own copies (**verify** against each vanilla asset) |

Recommended modules: `1.21.11`, `26.1.2`, `26.2`, `26.3`, `26.4.1` (also covering 26.4). Share between modules with
explicit source directories named by capability (`input-glfw`, `input-sdl`, `screen-minecraft`, `screen-gui`,
`draw-extractor`), not by chains of "inherits from previous version". 1.21.11 is obfuscated and needs a remapping
Loom setup; its `mc-common` sources still use Mojang names.

## 5. Contracts

All contracts live in `core`. Each game jar has exactly one implementation of each.

### 5.1 Handles

Core cannot name `Identifier`, `ItemStack`, `Component` or `FormattedCharSequence`.

```java
/** A namespaced asset name; declare as a constant, never build per frame. */
public record AssetId(String namespace, String path) {}

/** Resolved texture, created once by the backend and cached until a resource reload. */
public interface TextureRef {}

/** Resolved GUI atlas sprite. */
public interface SpriteRef {}

/** A laid-out, cached line of styled text. */
public interface TextLine {
	int width();
}

/** Something drawable as an inventory item. ItemStack implements this through a duck mixin. */
public interface ItemIcon {
	boolean isEmptyIcon();
}
```

`TextureRef`/`SpriteRef` replace today's per-draw `HashMap<Identifier, AbstractTexture>` lookup with a field read
plus a reload-generation check. `ItemIcon` by duck interface means no wrapper per stack. The backend casts a handle
back to its own type (`((NativeTextLine) line).sequence()`): the cast is confined to the backend and each handle has
one implementation.

### 5.2 Draw backend

```java
/** Native 2D submission for one frame. Coordinates are local units under the current transform; colours are ARGB. */
public interface GuiCanvas {
	void beginStratum();
	void pushTransform(float translateX, float translateY, float scaleX, float scaleY);
	void pushIdentityScale(float scaleX, float scaleY);
	void popTransform();
	void pushScissor(int left, int top, int right, int bottom);
	void popScissor();

	void fillRect(float x, float y, float width, float height, int colorTop, int colorBottom);
	void border(float x, float y, float width, float height, float thickness, int color);
	void dottedOutline(float width, float height, float dotSize, float step, int color);
	void roundedRect(float x, float y, float width, float height, float radius, int colorTop, int colorBottom, int cornerMask, float ringStroke);
	void texture(TextureRef texture, float x, float y, float width, float height, int tint);
	void roundedTexture(TextureRef texture, float x, float y, float width, float height, float radius, int tint, float u0, float v0, float u1, float v1);
	void sprite(SpriteRef sprite, float x, float y, float width, float height, int tint);
	void spriteRegion(SpriteRef sprite, int textureWidth, int textureHeight, int sourceX, int sourceY, float x, float y, float width, float height);
	void text(TextLine line, float x, float lineTop, int color, boolean shadow);
	/** Draws a literal string, using the glyph atlas when guiFont is set and it covers the string. */
	void text(String text, float x, float lineTop, int color, boolean shadow, boolean bold, boolean guiFont);
	void item(ItemIcon icon, int x, int y, float alpha);
}

/** Text parsing, measuring and caching; render thread only. */
public interface TextService {
	TextLine miniMessage(String source);
	TextLine component(net.kyori.adventure.text.Component component);
	int width(String text, boolean bold, boolean guiFont);
	int lineHeight();
	void clearCaches();
}

/** Resolves asset names to handles. */
public interface GuiAssets {
	TextureRef texture(AssetId id);
	SpriteRef sprite(AssetId id);
}
```

- All arguments are primitives or pre-built handles: no varargs, boxing, builder or command objects.
- Item decorations (bar, cooldown, count) move inside `item(...)` in the backend; they need player and font state.
  `drawGuiItem(LivingEntity, …)` becomes `item(icon, …)`; the only holder used is the local player's seed
  (**verify** no other holder is passed).
- `drawMiniMessageText` stays one cached lookup. Replace vanilla `Component` in nodes with Adventure `Component`
  (already a dependency, platform-neutral); the backend converts once and caches by identity.
- `AlumiteGuiRenderer` receives `GuiCanvas`, `TextService`, `GuiAssets` in its constructor. Keep one instance per
  host and `rebind` it; today `RootScreen.renderCustom` allocates a renderer (and `Renderer2D`, `MeshRenderer`) every
  frame.

### 5.3 Render states

Keep vertex writing shared and put only the game interface in the version class. An inherited public method satisfies
the interface, so there is no wrapper object and no added dispatch per vertex:

```java
// mc-common
public abstract class RoundedRectGeometry {
	public void buildVertices(VertexConsumer buffer) { /* today's packing, unchanged */ }
}

// per render-state group (~25 lines: pipeline(), textureSetup(), scissorArea(), bounds())
public class RoundedRectRenderState extends RoundedRectGeometry implements GuiElementRenderState {}
```

Same for frame, dotted outline and glyph run: four geometry classes shared, four shells per group. On 1.21.11,
**verify** `addVertexWith2DPose`, `setUv1`, `setUv2` and the float-position `addVertex` overload.

### 5.4 Window, pointer, screens

```java
public interface WindowMetrics {
	int framebufferWidth();
	int framebufferHeight();
	int guiScale();
	int guiScaledWidth();
	int guiScaledHeight();
	double pointerX();
	double pointerY();
	boolean pointerGrabbed();
}

/** A shared screen: what RootScreen is today, without extending Screen. */
public abstract class ScreenController {
	public abstract String titleKey();
	public void render(AlumiteGuiRenderer renderer, float deltaSeconds) {}
	public boolean dispatch(UiEvent event) { /* host.dispatch */ }
	public boolean pausesGame() { return false; }
	public void onClose() {}
}

public interface ScreenNavigator {
	void open(ScreenController controller);
	/** Returns to whatever screen was open before the controller, including a vanilla one. */
	void close(ScreenController controller);
	boolean isOpen(Class<? extends ScreenController> type);
	void setTextInputActive(Object owner, boolean active);
}

public interface Clipboard {
	String read();
	void write(String text);
}
```

`HostScreen extends Screen` (mc-common) owns a controller and the parent `Screen`, so `Screen` never enters core
(`RootScreen(title, parentScreen)` and `onEscapePressed` use `close`). `MouseButtonEvent`, `KeyEvent` and
`CharacterEvent` exist on 1.21.11 too, so the overrides are shared; only key translation and navigation differ.
The draw entry stays the `GameRenderer` mixin pass, which is per version (26.2 changed `GuiRenderer`).
`setTextInputActive` is called by the focus manager when a text node gains or loses focus, which fixes finding 5.

Overlays are unchanged: `UiOverlay.render(GuiCanvas canvas, float width, float height, float pointerX,
float pointerY, float deltaSeconds)`. `MouseHandlerMixin` translates the button and calls
`UiOverlays.dispatchMouseButton`.

### 5.5 HUD

- Core: `HudManager.renderHud(GuiCanvas canvas, float width, float height, float deltaSeconds)`, composition, merger,
  anchors, editor, scaling, input signatures.
- Platform: registers the Fabric element and supplies real-time delta. On 26.4 it stores the delta in
  `update(DeltaTracker)` and draws in `extractRenderState` (**verify** `update` runs once per rendered frame).
- Real-time delta (not game delta) must be kept so animations run while paused.
- `HudPanel` translations/language come from a `Translator { String language(); String translate(String key); }`.
  Keep the existing per-panel caches.
- `Profiler.push/pop` in per-panel code goes through `PerfProbe` with a platform hook, not a new interface per call
  site.

### 5.6 World rendering

Only two consumers exist: waypoint labels (projected 2D, core) and block outline/beam geometry.

```java
/** Receives quads in camera-relative space. */
public interface WorldQuadSink {
	void vertex(float x, float y, float z, int argb);
}
```

Recommendation: do **not** route per-vertex emission through this unless a shared feature needs world geometry.
Keep `WorldBoxFaces` in `mc-common` writing to `VertexConsumer` directly; core only decides what to draw
(bounds, colours, caps) as primitives.

## 6. Input representation

```java
/** Keys the mod reacts to; everything else is UNKNOWN. Platform maps native codes. */
public enum Key { UNKNOWN, ESCAPE, ENTER, NUMPAD_ENTER, SPACE, TAB, BACKSPACE, DELETE, LEFT, RIGHT, UP, DOWN, HOME, END, PAGE_UP, PAGE_DOWN, A, C, V, X, Y, Z }

public enum PointerButton { LEFT, RIGHT, MIDDLE, OTHER }

public record Modifiers(boolean shift, boolean control, boolean alt, boolean command) {}

/** A bindable input, identified by Minecraft's stable name such as "key.keyboard.rshift" or "key.mouse.4". */
public record InputBinding(String name) {}
```

```java
record KeyPress(Key key, Key shortcut, int modifiers, InputBinding binding) implements UiEvent {}
record PointerPress(float pointerX, float pointerY, PointerButton button) implements UiEvent {}
```

- `modifiers` stays an int of core-defined bits (avoid a record per event); `Modifiers` is only a helper if wanted.
- `key` is the physical key (navigation); `shortcut` is layout-aware (`shortcutKey()` on 26.3+, `key` before).
- Persisted bindings are already safe: `options.txt` stores names, identical on GLFW and SDL. Never persist integers.
  `KeybindNode` captures `InputBinding`; `KeybindSetting` delegates to a `KeyBindings` service that owns
  `KeyMapping`s: `BindingHandle register(String translationKey, String defaultName)`, `boolean isDown()`,
  `void bind(InputBinding)`, `String label()`, `boolean isDefault()`.
- Defaults are declared by name (`"key.keyboard.c"`), so `ZoomModule`, `FreelookModule`, `WaypointsModule` and
  `Settings` stop referencing `InputConstants`.
- `UiOverlay` tracks captured buttons with a bit per `PointerButton.ordinal()`.
- Translation is a `switch`/`int[]` lookup at event rate; no allocation beyond today's event record.
- `MouseClickRateTracker`, `ChatScreenMixin`, `AbstractContainerScreenMixin` translate at the mixin boundary.

## 7. Dispatch and allocation analysis

| Path | Frequency | Added cost | Verdict |
|---|---|---|---|
| node → `AlumiteGuiRenderer` | per draw | none | unchanged |
| renderer → `GuiCanvas` | per draw, hundreds per frame | one interface call, one implementation loaded per JVM | JIT inlines through class hierarchy analysis; negligible |
| handle cast | per textured/text draw | checkcast | negligible |
| `buildVertices` | per element, then per vertex | none (inherited method) | unchanged; keep `VertexConsumer` unwrapped |
| glyph run | per atlas string | existing `float[]` | unchanged |
| pose | per element | existing shared-pose compare | unchanged |
| input translation | per event | switch | irrelevant |

Vanilla retains one immutable render state per element, so "zero allocation per draw" is not achievable while
keeping batching. The rule is: **no allocation beyond what the current renderer already does.** Two cautions:
tests that install fake canvases must run in separate JVM forks so call sites stay monomorphic in benchmarks; and
do not add a second production implementation (for example a recording canvas) to the shipped jar.

## 8. Verification

Record a multi-run baseline on the current 26.3 build **before** any refactor, then compare after each step.

| Decision | Check |
|---|---|
| `GuiCanvas` seam | `scripts/perf-compare.sh`; `ui.render`, `hud.render`, `gui.overlay_pass` CPU and allocation sections; fail on allocation increase per frame |
| Batching preserved | per scene, `GuiRenderer` draw count and element count (`HudFrameProfiler`) equal to baseline |
| Geometry moved to base classes | unit test per target: recording `VertexConsumer`, byte-for-byte expected vertices for rect, ring, textured, glyph run |
| Handle caching | allocation section for HUD with textures/sprites; resource reload then screenshot |
| Glyph atlas / text | `text` perf tests; `scripts/ui-shots.sh` per target with pixel diff |
| Scissor, transforms, paint order | UI shots with nested clips, scaled HUD panels, popups over text |
| Real-time animation | scripted pause, assert toast/HUD animation advances |
| Input mapping | core unit tests for router/text editing; per-target table test (every `Key` and button maps from the version's `InputConstants`; binding names round-trip) |
| Text input, clipboard, layouts | in-client script: type, paste, Ctrl+Z on a non-QWERTY layout, keybind capture of keyboard and mouse |
| Shaders and pipelines | client start per target on each backend the version offers; fail on shader/pipeline log errors; F3+T reload |
| `GuiRenderer` mixins | strict injections; `lambda$…` targets and `@Local(ordinal = 2)` asserted by a mixin apply test per target |
| World beam, Iris | screenshot with and without a shader pack where Iris exists for the target |

Perf baselines are per target; never compare numbers across versions as a pass/fail gate.

## 9. Order of work

1. Input types and translation on 26.3 only (small, fixes findings 5 and 6). Check: router tests, in-client typing.
2. `TextService`, `GuiAssets`, `ItemIcon`; then `GuiCanvas` under `AlumiteGuiRenderer`. Check: perf-compare, UI shots.
3. `ScreenController`/`HostScreen`, HUD element split. Check: UI shots, pause animation.
4. Move packages into `core` so the compiler enforces the boundary.
5. Add 26.4.1 (closest in input, biggest rendering change), then 26.2, 26.1.2, 1.21.11.

Doing 1–4 on one version first means each later target is a backend, not a port.

## 10. Risks and effort

Effort is relative: S is under 10 files, M 10–40, L over 40.

| Work | Effort | Risk |
|---|---|---|
| Input abstraction | M | low; text input behaviour differs by backend |
| Text/asset/item handles, Adventure `Component` in nodes | L | medium: style parity (fonts, shadow, MiniMessage) between Adventure and vanilla conversion |
| `GuiCanvas` and renderer split | M | medium: batching regressions are invisible without draw-count checks |
| Screen controllers (about 10 screens) | M–L | medium: screens that pass vanilla parents, narration, `isInGameUi` |
| HUD into core | M plus domain services | high dependency on game-state services from the other studies |
| 26.4.1 backend | M | high: `GuiPipeline`, `GuiRenderer`/HUD mixins, HUD timing |
| 26.2 backend | S–M | medium: pipeline builder, `renderpearl` absence |
| 26.1.2 backend | M | medium: older builder, shaders, `GuiRenderer` internals |
| 1.21.11 backend | L | high: obfuscated, Java 21, `GuiGraphics`, different package and method names, shaders, `WorldRenderEvents`; decide early whether it is worth carrying |
| Blur/vibrancy mixins and shaders across targets | M | high: UBO layout must match each version's `globals.glsl`; a mismatch renders wrong without failing |

Other risks: Java 21 for 1.21.11 limits language features in `core` and `mc-common` (`_` lambdas in `Client` are
Java 22); `java.awt.headless` clipboard for screenshots is platform-neutral but untested on SDL; Iris availability
per target must be a declared capability (`registerWorldPipelines()` is a no-op only where Iris is absent, and a
missing Iris build for a target is reported in that module's metadata, not checked in shared code).

## 11. Not verified

`GuiGraphics`/`ScissorStack` internals on 1.21.11 (pose and scissor access used by `MeshRenderer`); 26.1 and 26.1.1;
shader and `globals.glsl` contents of older vanilla jars; `TextInputManager` on 1.21.11; whether findings 5 and 6
reproduce in a running client; blur mixin targets before 26.2.
