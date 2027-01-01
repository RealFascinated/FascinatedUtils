# Mixin migration matrix

> **Historical.** This planning record predates the current layout (`core/`, `common/`, `versions/<mc>/`). Paths such as `mc/<capability>`, `mc_dirs` and `devtools_dirs` are kept as written at the time. For the current layout see [README.md](README.md) and [DECISIONS.md](DECISIONS.md).

Spec 19F. Compatibility from [research/02](research/02-mixins.md) (structural check of commit `85ac389`, nothing launched), re-expressed in the layout of [DECISIONS.md](DECISIONS.md). All 69 entries of `alumite.mixins.json` appear exactly once, in configuration order. Class paths are relative to `cc.fascinated.fascinatedutils.mixin`. Targets and core calls per mixin are in [02-class-inventory.md](02-class-inventory.md).

✓ applies structurally today, ✗ fails. **Owner** is where the current (26.3) source goes in P4; **Variants** are the other implementations each port phase writes. 26.1 and 26.1.1 behave as 26.1.2, 26.4 as 26.4.1, in the structural check.

## Configuration (D17)

One JSON and one package per source directory. Existing subpackages are kept under it (for example `mixin.common.network.ConnectionMixin`). `compatibilityLevel` is templated (`JAVA_21` on 1.21.11). Keep `required: true` and `defaultRequire: 1`; no `require = 0`, no version-checking plugin.

| Source directory | Mixins | Config | Package (`cc.fascinated.fascinatedutils.mixin.*`) | Compiled by |
|---|---:|---|---|---|
| `mc/common` | 27 | `alumite.common.mixins.json` | `common` | all five |
| `mc/devtools` | 1 | `alumite.devtools.mixins.json` | `devtools` | all five |
| `mc/gui-render-state` | 6 | `alumite.gui-render-state.mixins.json` | `guirenderstate` | 26.1.2, 26.2, 26.3, 26.4.1 |
| `mc/render-submit` | 6 | `alumite.render-submit.mixins.json` | `rendersubmit` | 26.1.2, 26.2, 26.3, 26.4.1 |
| `mc/chat-source` | 1 | `alumite.chat-source.mixins.json` | `chatsource` | 26.1.2, 26.2, 26.3, 26.4.1 |
| `mc/world-clock` | 1 | `alumite.world-clock.mixins.json` | `worldclock` | 26.1.2, 26.2, 26.3, 26.4.1 |
| `mc/screen-extract` | 4 | `alumite.screen-extract.mixins.json` | `screenextract` | 26.1.2, 26.2, 26.3 |
| `mc/frame-extract` | 1 | `alumite.frame-extract.mixins.json` | `frameextract` | 26.2, 26.3, 26.4.1 |
| `mc/level-extractor` | 6 | `alumite.level-extractor.mixins.json` | `levelextractor` | 26.2, 26.3, 26.4.1 |
| `mc/hud-class` | 2 | `alumite.hud-class.mixins.json` | `hudclass` | 26.2, 26.3, 26.4.1 |
| `mc/renderpearl` | 3 | `alumite.renderpearl.mixins.json` | `renderpearl` | 26.3, 26.4.1 |
| `mc/level-partial-tick` | 4 | `alumite.level-partial-tick.mixins.json` | `levelpartialtick` | 26.3, 26.4.1 |
| `mc/debug-entry-register` | 1 | `alumite.debug-entry-register.mixins.json` | `debugentryregister` | 1.21.11, 26.1.2, 26.2, 26.3 |
| `mc/map-render` | 1 | `alumite.map-render.mixins.json` | `maprender` | 1.21.11, 26.1.2, 26.2, 26.3 |
| `versions/26.3` | 1 | `alumite.v26_3.mixins.json` | `v26_3` | 26.3 |
| deleted, replaced by Fabric events | 4 | - | - | - |
| **total** | **69** | | | |

A variant written in a port phase goes in `versions/<mc>` if one target uses it, otherwise in a new capability directory named like its sibling. Variants keep the class name, so each target compiles exactly one; duplicates fail the build (D3). Debug-only hooks split out of feature mixins live in `mc/devtools` with their own config. Splits add classes not counted above.

† **Audit correction.** These mixin bodies call `Gui.setScreen` or `Gui.hud`, which 26.1.2 does not have (`Gui#setScreen` checked: present in 26.2, absent in 26.1.2, where it is `Minecraft#setScreen`). research/02 missed these calls; this table marks them ✗. After P3-T08/T09 they apply, leaving 38 (1.21.11) and 18 (26.1.x). `verifyMixins` must also check member references in mixin bodies and lambdas.

Rows that differ from today's matrix because of the planned P3 change: `HudMixin` (also applies on 26.4.x once the effects hook is gone) and `MultiPlayerGameModeMixin` (also on 1.21.11 once reach recording is an event; accessor unverified there).

## Validation

Every retained mixin, on every target that compiles it:

1. `verifyMixins` (static check against the target's named jar) after `compileJava`.
2. Runtime mixin audit in the client smoke test, on the production jar for 1.21.11.
3. The extra check in the table. **A** runtime audit is the main guard, **B** behaviour test, **S** screenshot, **F** target-method body fingerprint that must be re-reviewed on change, **P** perf comparison, **M** manual on macOS.

Fabric replacements (D17) land on 26.3 in P3, each with its behaviour check, before any port.

## Matrix

| Mixin | 1.21.11 | 26.1.x | 26.2 | 26.3 | 26.4.x | Owner | Variants for other targets | Required change | Extra validation | Risk (today) | Phase |
|---|---|---|---|---|---|---|---|---|---|---|---|
| `chat.ChatComponentMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/chat-source | P8: 1.21.11 (`addMessage` without `GuiMessageSource`) | keep; no event can replace a message for all callers | B chat stacking, re-entrant add | med: re-entrant addMessage | P3, P4, P8 |
| `chat.ChatScreenMixin` | ✗ | ✗ | ✓ | ✓ | ✗ | mc/screen-extract | P5: 26.4.1 (no mouse/partialTick args); P8: 1.21.11 (`render(GuiGraphics)`) | visibility update to `ScreenEvents.beforeExtract` (equivalence unverified); P3: reach chat through `ChatLog`, not `gui.hud` (†) | B chat focus, S | med: focus juggling | P3, P4, P5, P8 |
| `network.ConnectionMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep; move `PerfProbe` hook to a `mc/devtools` mixin | B packet events off-thread | med: netty thread; other packet mods | P3, P4 |
| `accessor.DebugScreenEntriesInvokerMixin` | ✓ | ✓ | ✓ | ✓ | ✗ | mc/debug-entry-register | P5: none; 26.4.1 registers into `BuiltInClientRegistries.DEBUG_SCREEN_ENTRY` at bootstrap, no mixin (timing unverified) | keep up to 26.3 | B entry listed | med | P4, P5 |
| `gui.ContainerEventHandlerMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | deleted (P3) | none (Fabric event) | replace with `ScreenMouseEvents.allowMouseClick/Release` on `PauseScreen` | B pause overlay click and release | med: interface-default inject | P3 |
| `PauseScreenMixin` | ✗ | ✗ | ✓ | ✓ | ✗ | mc/screen-extract | P5: 26.4.1 (no `disconnectButton`); P8: 1.21.11 (`render`) | P3 done: overlay to `ScreenEvents.afterExtract` and clicks to `ScreenMouseEvents`; disconnect confirm via `@ModifyArgs` on the `Button.builder` call (replaces `Button.onPress` reflection); server-list row inject kept; P3: open the server list through `Screens` (†) still pending | B disconnect confirm, S | HIGH: reflection on Button.onPress (breaks under intermediary names on 1.21.11) | P3, P4, P5, P8 |
| `GameRendererMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | mc/frame-extract | P7: 26.1.2 (`GuiRenderer.render(GpuBufferSlice)`); P8: 1.21.11 (no `extract`/`update`) | split blur/hurtcam/vibrancy and overlay pass; `PerfProbe` hooks to `mc/devtools` | A, B overlay pass, S, P | HIGH: overlay pass is a second GUI render | P3, P4, P7, P8 |
| `gui.GuiItemRenderStateMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/gui-render-state | P8: 1.21.11 (package rename) | keep | S item alpha | low | P4, P8 |
| `gui.GuiRendererMixin` | ✗ | ✗ | ✗ | ✓ | ✗ | versions/26.3 | P5: 26.4.1; P6: 26.2; P7: 26.1.2; P8: 1.21.11 (each differs) | split: item-alpha `@ModifyArg` (needed) from `HudFrameProfiler` hooks (debug) | A (4 synthetic lambdas, `@Local` ordinal), F, S item fade | HIGH: 4 synthetic lambdas, @Local ordinal=2 | P3, P4, P5, P6, P7, P8 |
| `gui.GuiRenderStateMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/gui-render-state | P8: 1.21.11 (package rename, re-check synthetic lambda) | keep; profiler only | A, B debug profiler | HIGH: synthetic lambda | P4, P8 |
| `gui.JoinMultiplayerScreenMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | mc/common | none | keep; P3: close through `Screens` instead of `gui.setScreen` (†) | - | low | P3, P4 |
| `render.LivingEntityRendererMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | S name tag | low | P4 |
| `input.MouseHandlerMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep; translate to `PointerButton` at the boundary, turn scaling in core | B click, scroll, zoom, freelook | med: other zoom/freelook mods | P3, P4 |
| `blockoutline.BlockOutlineMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | mc/level-extractor | P7: 26.1.2 (`renderHitOutline`, shared later with 1.21.11); P8: 1.21.11 | keep; ordinal 0 of 5 identical calls | A, S outline colour | med: ordinal 0 of 5 identical calls | P4, P7, P8 |
| `blur.GlobalSettingsUniformMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | mc/renderpearl | P6: 26.2 (blaze3d buffer, `DeltaTracker` args; shared with 26.1.2 at P7); P8: 1.21.11 (`Camera` arg) | prefer `@ModifyVariable` on menu blur over HEAD-cancel rewrite (unverified) | F, S blur | HIGH: full reimplementation of update() | P4, P6, P7, P8 |
| `blur.OptionsMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | B blur strength | low | P4 |
| `blur.ScreenMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/gui-render-state | P8: 1.21.11 (`render*Background(GuiGraphics)`) | keep | S blur | low | P4, P8 |
| `bossbar.BossHealthOverlayEventsAccessor` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep; wrap behind the boss bar view | A | low | P3, P4 |
| `bossbar.BossHealthOverlayMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | deleted (P3) | none (Fabric event) | replace with `HudElementRegistry.replaceElement(BOSS_BAR)` (1.21.11 needs no variant) | B vanilla bar hidden only when module on, S | low | P3 |
| `fogcustomizer.AtmosphericFogModifierMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | S fog | low | P4 |
| `fogcustomizer.WaterFogModifierMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | S water fog | low | P4 |
| `camera.CameraMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/render-submit | P8: 1.21.11 (`Camera.setup`; FOV in `GameRenderer.getFov`) | keep; prefer `@ModifyExpressionValue` over `@Redirect`; drop `Camera` from `ClientFovEvent` | B zoom, freelook | HIGH: @Redirect conflicts with other camera mods | P3, P4, P8 |
| `fullbright.LightmapRenderStateExtractorMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/render-submit | P8: 1.21.11 (`LightTexture.updateLightTexture`) | keep | S fullbright | med | P4, P8 |
| `inventorytweaks.AbstractContainerScreenMixin` | ✗ | ✓ | ✓ | ✓ | ✗ | mc/screen-extract | P5: 26.4.1 (`SlotWidget` redesign); P8: 1.21.11 (`ClickType`, `renderTooltip`) | P3 done: mouse input to `ScreenMouseEvents` (`InventoryMouseGestures`); hover/click through `AbstractContainerScreenAccess` duck; tooltip inject kept | B shift-drag, scroll move, tooltip preview (26.4 empty-space click returns true) | HIGH: 26.4 mouseClicked returns true on empty space, inverting drag-start logic | P3, P4, P5, P8 |
| `inventorytweaks.GuiGraphicsExtractorTooltipInvoker` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/gui-render-state | P8: 1.21.11 (`GuiGraphics`) | keep behind a platform method | B container preview | med | P3, P4, P8 |
| `inventorytweaks.InventoryItemBreakMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | B auto swap | low | P4 |
| `macosresolution.WindowMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | M (no Linux check possible) | med: macOS only, untestable on Linux CI | P4 |
| `movement.ClientPlayerEntityMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep; `@ModifyExpressionValue` instead of `@Redirect` | B fly speed | med | P3, P4 |
| `movement.PlayerEntityMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | B fly speed | low | P4 |
| `minecraft.MinecraftMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | split music hook from `PerfProbe` (to `mc/devtools`) | B music | med | P3, P4 |
| `music.MusicManagerMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | B music | low | P4 |
| `perf.MouseHandlerPerfInvoker` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/devtools | none | move to devtools mixin config (not in release jars) | A in dev run | low | P3, P4 |
| `weather.WeatherEffectRendererMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | mc/level-extractor | P7: 26.1.2 (`extractRenderState(Level,int,..)`, shared later with 1.21.11); P8: 1.21.11 | keep; `PerfProbe` hooks to `mc/devtools` | A, S weather, P | med: 3 WrapOperations | P3, P4, P7, P8 |
| `clientlevel.ClientLevelMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | mc/level-partial-tick | P6: 26.2 (singular `addBreakingBlockEffect`; shared with 26.1.2/1.21.11) | P0: call `commonTick()` on culled ticks; P3: split particle cancel from tick throttle | B culled entity ticking, F, P | HIGH: copies vanilla tick; drifted on 26.3+ (see 4) | P0, P3, P4, P6 |
| `particleengine.ParticleEngineMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/render-submit | P8: 1.21.11 (`ParticlesRenderState` package) | keep; logic already in the shared ticker | B async particles, P | HIGH: thread safety; async tick | P4, P8 |
| `interaction.MultiPlayerGameModeMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/common | none | P3 done: reach via `AttackEntityCallback`/`UseEntityCallback`; shadow `destroyBlockPos` kept (`@Accessor` on 1.21.11 unverified) | B reach widget, WAWLA break progress | low | P3, P4 |
| `HudMixin` | ✗ | ✗ | ✓ | ✓ | ✗ | mc/hud-class | P7: 26.1.2 (class `Gui`, shared later with 1.21.11); P8: 1.21.11 | P3 done: sidebar/effects via `HudElementRegistry.replaceElement`; only title scaling stays (ordinals 0/1) | B titles, sidebar, effects, S | med: scale ordinals 0/1 | P3, P4, P7, P8 |
| `scoreboard.GuiScoreDisplayOrderAccessor` | ✗ | ✗ | ✓ | ✓ | ✓ | mc/hud-class | P7: 26.1.2 (target `Gui`, shared with 1.21.11); P8: 1.21.11 | keep | B sidebar order | low | P4, P7, P8 |
| `screenshot.ScreenshotMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | B screenshot recorded | med: parses translation args | P4 |
| `soundengine.SoundEngineMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep; `PerfProbe` hook to `mc/devtools` | B sound filter | low | P3, P4 |
| `tab.PlayerTabOverlayMixin` | ✗ | ✓ | ✓ | ✓ | ✗ | mc/screen-extract | P5: 26.4.1 (constant moved to `extractContents`); P8: 1.21.11 (`render`, `renderPingIcon`) | keep | S tab list | med: @ModifyConstant | P4, P5, P8 |
| `timechanger.ClientClockManagerMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/world-clock | P8: 1.21.11 (no clock system; `ClientLevel` time methods) | keep | B time changer | low | P4, P8 |
| `timechanger.ClientClockInstanceMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | mc/level-partial-tick | P6: 26.2 (nested `ClockInstance`, shared with 26.1.2); P8: none, no clock system | keep | B time changer | med | P4, P6 |
| `culling.FrustumAccess` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep; implements core `FrustumView` | A | low | P3, P4 |
| `turboentities.BlockDisplayRendererMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/render-submit | P8: 1.21.11 (different block model API; variant or omit, unverified) | keep | S block displays, P | med | P4, P8 |
| `turboentities.BlockEntityRenderDispatcherMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | mc/level-extractor | P7: 26.1.2 (no boolean, shared later with 1.21.11); P8: 1.21.11 | keep | B block entity culling | med | P4, P7, P8 |
| `turboentities.BlockModelRenderStateMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | mc/level-extractor | P7: 26.1.2 (no `blockLightCoords`); P8: none, class absent | copy must list every field | F, S | HIGH: new vanilla fields silently not copied | P4, P7 |
| `turboentities.CullableMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep; implements core `Cullable` | A | low | P3, P4 |
| `turboentities.EntityRendererMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | mc/level-partial-tick | P6: 26.2 (no `partialTicks`, shared with 26.1.2/1.21.11) | keep | B culling | low | P4, P6 |
| `turboentities.ItemFrameBackCullingMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/render-submit | P8: 1.21.11 (`CameraRenderState` package) | give the full descriptor, drop `submit*` wildcard | S item frames | med: wildcard also matches bridge | P3, P4, P8 |
| `turboentities.LevelRendererMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | mc/level-extractor | P7: 26.1.2 (methods on `LevelRenderer`, shared later with 1.21.11); P8: 1.21.11 | rename to `LevelExtractorMixin` | B culling, P | med | P3, P4, P7, P8 |
| `turboentities.EntityRenderDispatcherMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | mc/level-partial-tick | P6: 26.2 (no `partialTicks`, shared with 26.1.2/1.21.11) | keep | B culling | med | P4, P6 |
| `render.TextureSetupMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | mc/renderpearl | P6: 26.2 (blaze3d imports, shared with 26.1.2/1.21.11) | keep; static cache | F, S, P | med: static cache | P4, P6 |
| `render.ModelPartChildrenMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep; replaces `ModelPart.render` | F, S entities, model-mod compatibility | HIGH: cancels ModelPart.render; conflicts with model mods | P3, P4 |
| `render.ParticleLightCoordsMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | mc/level-extractor | P7: 26.1.2 (`LevelRenderer.getLightCoords`); P8: 1.21.11 (`getLightColor`) | `@WrapOperation` instead of `@Redirect` | A, S particles | med | P3, P4, P7, P8 |
| `render.VillagerProfessionLayerIdentifierMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | S villagers | low | P4 |
| `render.GlyphRenderStateMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/gui-render-state | P8: 1.21.11 (package rename) | keep; replaces `buildVertices` | F, S text | HIGH: replaces buildVertices | P3, P4, P8 |
| `turboentities.MapRendererBackCullingMixin` | ✓ | ✓ | ✓ | ✓ | ✗ | mc/map-render | P5: 26.4.1 (`render` renamed `submit`) | keep | B maps culled from behind | med | P4, P5 |
| `turboentities.SignBackCullingMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/render-submit | P8: 1.21.11 (`submitSignText` signature) | keep | B sign text culling | med | P4, P8 |
| `turboparticles.ParticleGroupAccessor` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | A | low | P4 |
| `turboparticles.QuadParticleGroupCullMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | B particle culling, P | med | P4 |
| `turboparticles.SingleQuadParticleMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | B particle culling | low | P4 |
| `waypoints.ClientPacketListenerDeathMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | B death waypoint | low | P4 |
| `waypoints.LevelRendererMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | deleted (P3) | P5: 26.4.1 and P8: 1.21.11 event adapters | replace with `LevelRenderEvents.COLLECT_SUBMITS` in `mc/level-context`; P5: 26.4.1 (`LevelSubmitContext`), P8: 1.21.11 (`WorldRenderEvents` + buffer source) | B beam order with outline, S with and without shader pack | med | P3, P5, P8 |
| `worldsize.SelectWorldScreenMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | deleted (P3) | none (Fabric event) | replace with `ScreenEvents.AFTER_INIT` | B world size refresh | low | P3 |
| `worldsize.WorldListEntryMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | mc/gui-render-state | P8: 1.21.11 (`renderContent`) | keep | S world list | low | P4, P8 |
| `worldsize.WorldSelectionListMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | B world size | low | P4 |
| `zoom.HeldItemRendererMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | mc/renderpearl | P6: 26.2 (`ItemInHandRenderer`); P7: 26.1.2; P8: 1.21.11 (each method name differs) | keep; shared event post | B hand hidden while zoomed | low | P4, P6, P7, P8 |
| `level.LevelMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | mc/common | none | keep | - | low | P4 |
| **fail today** | **39** | **21** | **8** | **0** | **8** | | | | | | |
