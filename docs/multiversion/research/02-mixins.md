# Mixin audit: 1.21.11 to 26.4.1

Spec sections 9 and 19F. Read-only study of commit `85ac389`. No source changed.

## 1. Summary

- 69 configured entries (68 `client`, 1 `mixins`), all with `required: true`, `defaultRequire: 1`.
- Stable releases, from Mojang's version manifest: 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1.
- Failing entries: **1.21.11: 38, 26.1.x: 18, 26.2: 8, 26.3: 0, 26.4.x: 8**. Patch releases inside 26.1.x and inside 26.4.x give identical results.
- 29 entries apply on all 8 releases. 40 need a variant, a redesign or removal somewhere.
- Previous 26.4.1 claim: `ChatScreen`, `PauseScreen`, `AbstractContainerScreen`, `Hud`, `PlayerTabOverlay` and `GuiRenderer` are confirmed broken. **`LevelMixin` and `WorldListEntryMixin` are not**: the target signatures changed, but the handlers take no target arguments and the selectors have no descriptor. Two unlisted ones do break: `DebugScreenEntriesInvokerMixin` and `MapRendererBackCullingMixin`.

## 2. Method and confidence

**Verified (by tool):** official client jars for all 8 releases (SHA-1 checked). 1.21.11 was remapped to Mojang names with tiny-remapper using Mojang's `client_mappings`. The current mixins were compiled by Gradle against 26.3 in a scratch copy. An ASM checker (`MixinCheck.java`) then tested each compiled mixin against each jar:

- target classes; `@Shadow`, `@Accessor` and `@Invoker` names, descriptors and staticness
- injector selectors, including lambdas and wildcards, and handler signatures
- `INVOKE` targets, ordinals and counts; `@ModifyConstant` constants
- `@Local` captures against the LocalVariableTable
- every `net.minecraft` / `com.mojang` member referenced inside mixin bodies
- a bytecode fingerprint of each target method, to find behaviour drift

26.3 passes 69/69, which is the control.

**Not verified:** nothing was launched. The checker is not Mixin: it does not model visibility and `@Final` rules, bridge handling, or MixinExtras' exact local computation. A ✓ means "structurally applies", not "behaves the same". "Fabric replacement" entries are verified only as *the event exists*; equivalent ordering and behaviour is assumed. Risk levels, ownership proposals and design sections are judgement. Failure lists show what the checker found first; porting may expose more (for example a second rename behind a missing class). 1.21.11 lambda names come from Mojang mappings and need confirming in a real Loom remap build.

## 3. Compatibility matrix

✓ applies, ✗ fails. "Source ownership" is where the unchanged current source can live; a `shared` source is still compiled once per target (Java 21 for 1.21.11, Java 25 for 26.x).

| Mixin | 1.21.11 | 26.1.x | 26.2 | 26.3 | 26.4.x | Source ownership | What differs | Action / Fabric replacement | Risk |
|---|---|---|---|---|---|---|---|---|---|
| `LevelMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none (ctor signature differs 26.4, selector has no descriptor) | keep | low |
| `ChatComponentMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: addMessage(Component,MessageSignature,GuiMessageTag); no GuiMessageSource | keep (no event can replace a message for all callers) | med: re-entrant addMessage |
| `ChatScreenMixin` | ✗ | ✓ | ✓ | ✓ | ✗ | group 26.1–26.3 | 1.21.11: render(GuiGraphics..); 26.4: extractRenderState(GuiGraphicsExtractor) has no mouse/partialTick | visibility update -> ScreenEvents.beforeExtract (assumed) | med: focus juggling |
| `ConnectionMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | med: netty thread; other packet mods |
| `DebugScreenEntriesInvokerMixin` | ✓ | ✓ | ✓ | ✓ | ✗ | group 1.21.11–26.3 | 26.4: register() removed; register into BuiltInClientRegistries.DEBUG_SCREEN_ENTRY during bootstrap (timing/freeze assumed) | delete on 26.4, registry call | med |
| `ContainerEventHandlerMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | DELETE: ScreenMouseEvents.allowMouseClick/Release on PauseScreen | med: interface-default inject |
| `PauseScreenMixin` | ✗ | ✓ | ✓ | ✓ | ✗ | group 26.1–26.3 | 1.21.11: render(); 26.4: no disconnectButton (DraftIconButton built inline), extractRenderState(G) | overlay -> ScreenEvents.afterExtract; keep button row; replace reflection with @ModifyArg on the OnPress of the disconnect button | HIGH: reflection on Button.onPress (breaks under intermediary names on 1.21.11) |
| `GameRendererMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | group 26.2–26.4 | 1.21.11: no extract/update, bobHurt(PoseStack,F); 26.1: GuiRenderer.render(GpuBufferSlice) | split: blur/hurtcam/vibrancy vs PerfProbe vs overlay pass | HIGH: overlay pass is a second GUI render |
| `GuiItemRenderStateMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: package client.gui.render.state | keep | low |
| `GuiRendererMixin` | ✗ | ✗ | ✗ | ✓ | ✗ | version 26.3 | BlitRenderState ctor, executeDraw, previousDraw, lambda names all differ per group | split: item-alpha ModifyArg (needed) vs HudFrameProfiler hooks (debug only) | HIGH: 4 synthetic lambdas, @Local ordinal=2 |
| `GuiRenderStateMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: package rename; re-check lambda$sortElements$0 | profiler only; consider dev-only config | HIGH: synthetic lambda |
| `JoinMultiplayerScreenMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `LivingEntityRendererMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `MouseHandlerMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep; turn scaling in shared code | med: other zoom/freelook mods |
| `BlockOutlineMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | group 26.2–26.4 | 1.21.11 & 26.1: no submitHitOutline; target renderHitOutline (colour arg) | keep per group | med: ordinal 0 of 5 identical calls |
| `GlobalSettingsUniformMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | group 26.3–26.4 | buffer type blaze3d until 26.2; update() params differ until 26.2 (DeltaTracker; Camera on 1.21.11) | per group; better: @ModifyVariable on the menu blur int/float instead of HEAD-cancel rewrite (assumed) | HIGH: full reimplementation of update() |
| `OptionsMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `ScreenMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: renderBlurredBackground/renderTransparentBackground(GuiGraphics) | keep | low |
| `BossHealthOverlayEventsAccessor` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `BossHealthOverlayMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: render(GuiGraphics) | DELETE: HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR) | low |
| `AtmosphericFogModifierMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `WaterFogModifierMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `CameraMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: Camera.setup(..), no alignWithEntity/calculateFov; FOV is GameRenderer.getFov | keep; prefer @ModifyExpressionValue over @Redirect | HIGH: @Redirect conflicts with other camera mods |
| `LightmapRenderStateExtractorMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: LightTexture.updateLightTexture | separate 1.21.11 mixin | med |
| `AbstractContainerScreenMixin` | ✗ | ✓ | ✓ | ✓ | ✗ | group 26.1–26.3 | 1.21.11: ClickType, renderTooltip; 26.4: SlotWidget redesign (no hoveredSlot/extractTooltip/mouseScrolled; slotClicked(SlotWidget,..)) | input -> ScreenMouseEvents allow*; hover/click via duck; 26.4 scroll order and tooltip hook SlotWidget | HIGH: 26.4 mouseClicked returns true on empty space, inverting drag-start logic |
| `GuiGraphicsExtractorTooltipInvoker` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: GuiGraphics | per-group invoker behind a platform method | med |
| `InventoryItemBreakMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `WindowMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | med: macOS only, untestable on Linux CI |
| `ClientPlayerEntityMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep; @ModifyExpressionValue instead of @Redirect | med |
| `PlayerEntityMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `MinecraftMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none (body of updateLevelInEngines differs by group) | split music from PerfProbe | med |
| `MusicManagerMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `MouseHandlerPerfInvoker` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | move to debug/perf config | low |
| `WeatherEffectRendererMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | group 26.2–26.4 | 1.21.11/26.1: extractRenderState(Level,int,..); precipitation = private getPrecipitationAt; light = LevelRenderer.getLightCoords | second variant for <=26.1 | med: 3 WrapOperations |
| `ClientLevelMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | group 26.3–26.4 | <=26.2: addBreakingBlockEffect(BlockPos,Direction) (singular) | particle cancel split from entity-tick throttle | HIGH: copies vanilla tick; drifted on 26.3+ (see 4) |
| `ParticleEngineMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: ParticlesRenderState package | keep; logic already in shared ticker | HIGH: thread safety; async tick |
| `MultiPlayerGameModeMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: interact(Player,Entity,InteractionHand) + interactAt | reach -> AttackEntityCallback/UseEntityCallback; shadow -> @Accessor | low |
| `HudMixin` | ✗ | ✗ | ✓ | ✓ | ✗ | group 26.2–26.3 | 1.21.11/26.1: class Gui, render*; 26.4: extractEffects(G) only | sidebar/effects -> HudElementRegistry (all targets); keep title scale mixin | med: scale ordinals 0/1 |
| `GuiScoreDisplayOrderAccessor` | ✗ | ✗ | ✓ | ✓ | ✓ | group 26.2–26.4 | <=26.1: target Gui | per group | low |
| `ScreenshotMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | med: parses translation args |
| `SoundEngineMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `PlayerTabOverlayMixin` | ✗ | ✓ | ✓ | ✓ | ✗ | group 26.1–26.3 | 1.21.11: render/renderPingIcon; 26.4: constant 13 moved to private extractContents | keep per group | med: @ModifyConstant |
| `ClientClockManagerMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: no clock system; use ClientLevel time methods | separate 1.21.11 mixin | low |
| `ClientClockInstanceMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | group 26.3–26.4 | <=26.2: nested class is ClockInstance; 1.21.11: absent | per group | med |
| `FrustumAccess` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `BlockDisplayRendererMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: different block model API | omit/own variant on 1.21.11 | med |
| `BlockEntityRenderDispatcherMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | group 26.2–26.4 | 1.21.11/26.1: tryExtractRenderState has no boolean | variant <=26.1 | med |
| `BlockModelRenderStateMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | group 26.2–26.4 | 1.21.11: class absent; 26.1: no blockLightCoords | variants; copy must list every field | HIGH: new vanilla fields silently not copied |
| `CullableMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `EntityRendererMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | group 26.3–26.4 | <=26.2: getBoundingBoxForCulling(T) without partialTicks | variant | low |
| `ItemFrameBackCullingMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: CameraRenderState package | keep; give full descriptor, drop submit* | med: wildcard also matches bridge |
| `LevelRendererMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | group 26.2–26.4 | <=26.1: extractEntity/extractVisibleEntities live on LevelRenderer, no LevelExtractor | two variants; rename class LevelExtractorMixin | med |
| `EntityRenderDispatcherMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | group 26.3–26.4 | <=26.2: shouldRender without partialTicks | variant | med |
| `TextureSetupMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | group 26.3–26.4 | <=26.2: blaze3d GpuTextureView/GpuSampler | variant (import only) | med: static cache |
| `ModelPartChildrenMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none (body identical on all 8) | keep | HIGH: cancels ModelPart.render; conflicts with model mods |
| `ParticleLightCoordsMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | group 26.2–26.4 | 1.21.11: no getLightCoords (getLightColor); 26.1: LevelRenderer.getLightCoords | variants; @WrapOperation instead of @Redirect | med |
| `VillagerProfessionLayerIdentifierMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `GlyphRenderStateMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: package rename | keep | HIGH: replaces buildVertices |
| `MapRendererBackCullingMixin` | ✓ | ✓ | ✓ | ✓ | ✗ | group 1.21.11–26.3 | 26.4: MapRenderer.render renamed submit | variant; replace render* | med |
| `SignBackCullingMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: submitSignText(..,boolean front) | 1.21.11 variant | med |
| `ParticleGroupAccessor` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `QuadParticleGroupCullMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | med |
| `SingleQuadParticleMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `ClientPacketListenerDeathMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `LevelRendererMixin` | ✗ | ✗ | ✓ | ✓ | ✓ | group 26.2–26.4 | <=26.1: no submitBlockOutline | LevelRenderEvents.COLLECT_SUBMITS (26.x); 1.21.11 WorldRenderEvents + buffer source | med |
| `SelectWorldScreenMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | DELETE: ScreenEvents.AFTER_INIT | low |
| `WorldListEntryMixin` | ✗ | ✓ | ✓ | ✓ | ✓ | group 26.1–26.4 | 1.21.11: renderContent (26.4 signature change is harmless) | keep | low |
| `WorldSelectionListMixin` | ✓ | ✓ | ✓ | ✓ | ✓ | shared (all 8) | none | keep | low |
| `HeldItemRendererMixin` | ✗ | ✗ | ✗ | ✓ | ✓ | group 26.3–26.4 | <=26.2: class ItemInHandRenderer (26.1 renderHandsWithItems, 26.2 submitHandsWithItems; 5 args) | variants; shared event post | low |
## 4. Behaviour risks that a green matrix does not show

1. **Live on 26.3 (verified in source, effect inferred):** `ClientLevelMixin`'s throttled path calls `setOldPosAndRot()` and `++tickCount`. On 26.3+ vanilla does this through `Entity.commonTick()`, which also decrements `invulnerableTime` and runs client interpolation. Culled entities skip both on throttled ticks. Call `commonTick()` on 26.3+ and keep the current form below that (check where `commonTick` first appears before choosing the boundary; the `tickNonPassenger` body changed at 26.3).
2. **`PauseScreenMixin` reflection** (`Button.class.getDeclaredField("onPress")`): the name is remapped to intermediary in a 1.21.11 production jar, so this would throw (inferred from how intermediary works, not run). Use `@ModifyArg` on the button's `OnPress`, or an `@Accessor`.
3. **26.4 container screens:** `mouseClicked` now returns `true` over empty space, which breaks the shift-drag start condition even after the signatures are fixed. Scrolling moved to `SlotWidget.mouseScrolled` and slot tooltips to `SlotWidget.extractTooltipForNextRenderPass`.
4. **Replacement-style hooks** (`ModelPartChildrenMixin`, `GlyphRenderStateMixin`, `GlobalSettingsUniformMixin`, `BlockModelRenderStateMixin` copy) keep applying while vanilla changes underneath. Put them under the body-fingerprint gate (section 9). `ModelPart.render` and `GlyphRenderState.buildVertices` bodies are identical on every release where the class exists.
5. **Ordinals:** `BlockOutlineMixin` takes ordinal 0 of 5 identical `submitShapeOutline` calls; `HudMixin` relies on title = 0, subtitle = 1 (2 calls on 26.2–26.4.1); `GuiRendererMixin` uses `@Local(ordinal = 2) int`, which resolves to `i` on 26.3+ (the locals table has `startIndex`, `endIndex`, `i` on 26.1 and 26.2 too).
6. **`ItemFrameBackCullingMixin`:** `submit*` matches the real method and the `EntityRenderState` bridge. It works on 26.3 today; give the full descriptor so it does not depend on that.

## 5. Mod compatibility (assumed; no other mod was tested)

- Exclusive hooks: four `@Redirect`s (`CameraMixin` x2, `ClientPlayerEntityMixin`, `ParticleLightCoordsMixin` x2 in one class). Prefer `@ModifyExpressionValue` / `@WrapOperation`, which chain.
- Method replacement by cancel: `ModelPartChildrenMixin`, `GlyphRenderStateMixin`, `GlobalSettingsUniformMixin`. These are the likely clashes with Sodium, Iris and model or animation mods.
- `turboentities`, `turboparticles` and `render` overlap with what culling mods target.

## 6. Fabric-event replacements

The classes below exist in Fabric API for every target (1.21.11 `0.141.7`, 26.1.2 `0.155.5`, 26.2 `0.161.2`, 26.3 `0.170.0`, 26.4 `0.169.4`, 26.4.1 `0.170.1`).

| Replace | With | Gain |
|---|---|---|
| `BossHealthOverlayMixin`, sidebar and effects hooks in `HudMixin` | `HudElementRegistry.replaceElement` on `BOSS_BAR`, `SCOREBOARD`, `MOB_EFFECTS` | 3 hooks become version-neutral |
| `ContainerEventHandlerMixin`, pause overlay draw | `ScreenEvents.AFTER_INIT` + `afterExtract` (name on 26.x) + `ScreenMouseEvents.allowMouseClick/Release` | removes an interface mixin |
| mouse hooks in `AbstractContainerScreenMixin` | `ScreenMouseEvents.allow{MouseClick,MouseDrag,MouseRelease,MouseScroll}` | input logic shared on all 8; post-click logic needs `afterMouseClick` |
| `SelectWorldScreenMixin` | `ScreenEvents.AFTER_INIT` | deleted |
| reach recording in `MultiPlayerGameModeMixin` | `AttackEntityCallback`, `UseEntityCallback` | avoids 1.21.11 signature split |
| waypoint beams | `LevelRenderEvents.COLLECT_SUBMITS` (26.x). 1.21.11 has only `WorldRenderEvents`, without `COLLECT_SUBMITS` | one hook on 26.x |

Keep the mixin: title scaling (wrapping the HUD element would change the scale origin), chat add-message, packet send/receive, block outline colour, own-death detection, tick profiling (`ClientTickEvents` does not bracket the whole tick).

## 7. Config and source organisation

One mixin JSON per source layer, each in its own package, so no class is listed by condition:

```
shared/       alumite.mixins.json          cc.fascinated.alumite.mixin.shared
gui-26.1-26.3 alumite.screens.mixins.json  cc.fascinated.alumite.mixin.screens
26.4/         alumite.gui264.mixins.json   cc.fascinated.alumite.mixin.gui264
debug         alumite.debug.mixins.json    cc.fascinated.alumite.mixin.debug
```

- Gradle gives each target its layers and writes the matching `mixins` array into `fabric.mod.json`. `compatibilityLevel` is expanded per target (`JAVA_21` for 1.21.11).
- No `IMixinConfigPlugin` version checks, no `require = 0`. A mixin that is not for a target is not in that jar.
- Compatibility boundaries differ by subsystem, so group per subsystem, not per release. Boundaries observed: 1.21.11 | 26.1 (naming and HUD), 26.1 | 26.2 (LevelRenderer submits, extractor, `LightCoordsUtil`, weather), 26.2 | 26.3 (RenderPearl, GUI renderer, hand renderer, clock instance), 26.3 | 26.4 (screen/GUI extraction signatures, containers, debug registry).
- Split mixed-purpose mixins along those lines: `PerfProbe` / `HudFrameProfiler` hooks (`GameRenderer`, `Gui*`, `Minecraft`, `Connection`, `Weather`) go to debug mixins, so profiler drift cannot break features.

## 8. Duck interfaces and delegation

- Mixins stay integration points: read vanilla state, call a shared hook with primitives or core types, apply the result (`turn(dx, dy)` returning a scaled pair; `shouldHideBossBar()`).
- Two kinds of duck. **Core-safe** (no Minecraft types, e.g. `Cullable`) live in core and may be used by shared logic. **Platform** (`ChatComponentAccess` uses `Component`/`GuiMessage`; `ParticleEngineAccess`, `EntityRendererAccess`, `BlockModelRenderStateCopy` use game types) live in the platform layer and are never visible to core.
- Core asks a narrow port for behaviour, never for the game object:

```java
public interface ChatLog {
	void refresh();
	void removeNewest();
}
```

The platform implementation holds the only cast. Accessor mixins (`BossHealthOverlayEventsAccessor`, `FrustumAccess`, `ParticleGroupAccessor`, the tooltip invoker) are wrapped the same way. Ports must not allocate per entity or particle; keep `Cullable` as a direct interface on the object.
- Loom interface injection can remove the casts at compile time (assumed to work on both Loom plugins; verify before relying on it).

## 9. Automated validation

1. **Static, every target, every build:** a `validateMixins` Gradle task after `compileJava`, running the checker against that target's named jar (Loom already provides one, so 1.21.11 needs no extra remap). Fail on any FAIL row.
2. **Drift gate:** commit the fingerprint of each target method per target. A changed fingerprint on a replacement or copy hook (section 4) fails until a person re-reviews and updates it.
3. **Runtime:** a Fabric client gametest per target that runs `MixinEnvironment.getCurrentEnvironment().audit()` to force-apply every mixin, against the production (remapped) jar for 1.21.11. This catches what the static check cannot.
4. **Behaviour tests** for the HIGH rows: container input, pause-menu confirm, chat stacking, culled-entity ticking, async particles.

Checker source and `pg2tiny.py` are in `/mnt/data/liam/claude/temp/alumite-mv/mixins/` (scratch; copy into the repo during migration). Run: `java -cp asm:asm-tree MixinCheck <compiled mixin dir> <label>=<jar>...`.

## 10. Failure detail

- `ChatComponentMixin`: @Shadow method addMessage(Lnetwork/chat/Component;Lnetwork/chat/MessageSignature;Lclient/multiplayer/chat/GuiMessageSource;Lclient/multiplayer/chat/GuiMessageTag;)V (signature changed) [1.21.11]; onAddMessage[Inject] params != target [1.21.11,1.21.11]; afterAddMessage[Inject] params != target [1.21.11,1.21.11]
- `ChatScreenMixin`: updateSearchVisibility[Inject] no method extractRenderState [1.21.11]; updateSearchVisibility[Inject] params != target [26.4.x]
- `DebugScreenEntriesInvokerMixin`: @Invoker register(Lresources/Identifier;Lclient/gui/components/debug/DebugScreenEntry;)Lresources/Identifier; [26.4.x]
- `PauseScreenMixin`: drawPauseMenuOverlay[Inject] no method extractRenderState [1.21.11]; @Shadow field disconnectButton:Lclient/gui/components/Button; [26.4.x]; drawPauseMenuOverlay[Inject] params != target [26.4.x]
- `GameRendererMixin`: blurFrameBegin[Inject] no method extract [1.21.11]; blurFrameEnd[Inject] no method extract [1.21.11]; cancelHurtcamTilt[Inject] params != target [1.21.11]; extractBegin[Inject] no method extract [1.21.11]; extractEnd[Inject] no method extract [1.21.11]; requestVibrancy[Inject] no method update [1.21.11]; onRenderGui[Inject] INVOKE GuiRenderer.render x0 [1.21.11,26.1.x]
- `GuiItemRenderStateMixin`: missing class client/renderer/state/gui/GuiItemRenderState [1.21.11]
- `GuiRendererMixin`: @Shadow field previousDraw:Lclient/renderer/StagedVertexBuffer$Draw; [1.21.11,26.1.x]; fadeItemAtlasBlit[ModifyArg] INVOKE BlitRenderState.<init> x0 [1.21.11,26.1.x,26.2,26.4.x]; beginHudElement[Inject] params != target [1.21.11]; beginTextPrepare[Inject] no method lambda$prepareText$0 [1.21.11]; endTextPrepare[Inject] no method lambda$prepareText$0 [1.21.11]; beginItemPrepare[Inject] no method lambda$prepareItemElements$0 [1.21.11]; endItemPrepare[Inject] no method lambda$prepareItemElements$0 [1.21.11]; beginOversizedItemPrepare[Inject] no method lambda$prepareItemElements$1 [1.21.11]; endOversizedItemPrepare[Inject] no method lambda$prepareItemElements$1 [1.21.11]; beginPipPrepare[Inject] no method lambda$preparePictureInPicture$0 [1.21.11]; endPipPrepare[Inject] no method lambda$preparePictureInPicture$0 [1.21.11]; noteDrawOwner[Inject] params != target [1.21.11]; beforeDraw[Inject] INVOKE GuiRenderer.executeDraw x0 [1.21.11,26.1.x,26.2]; afterDraw[Inject] INVOKE GuiRenderer.executeDraw x0 [1.21.11,26.1.x,26.2]
- `GuiRenderStateMixin`: missing class client/renderer/state/gui/GuiRenderState [1.21.11]
- `BlockOutlineMixin`: modifyOutlineColor[ModifyArg] no method submitHitOutline [1.21.11,26.1.x]
- `GlobalSettingsUniformMixin`: @Shadow field buffer:Lrenderpearl/api/buffers/GpuBuffer; (signature changed) [1.21.11,26.1.x,26.2]; writeFloatBlurRadius[Inject] params != target [1.21.11,26.1.x,26.2]
- `ScreenMixin`: onBlurBackground[Inject] no method extractBlurredBackground [1.21.11]; onTransparentBackground[Inject] no method extractTransparentBackground [1.21.11]
- `BossHealthOverlayMixin`: cancelVanillaBossBar[Inject] no method extractRenderState [1.21.11]
- `CameraMixin`: redirectViewYRot[Redirect] no method alignWithEntity [1.21.11]; redirectViewXRot[Redirect] no method alignWithEntity [1.21.11]; postClientFov[Inject] no method calculateFov [1.21.11]
- `LightmapRenderStateExtractorMixin`: missing class client/renderer/LightmapRenderStateExtractor [1.21.11]
- `AbstractContainerScreenMixin`: @Shadow method slotClicked(Lworld/inventory/Slot;IILworld/inventory/ContainerInput;)V (signature changed) [1.21.11,26.4.x]; replaceTooltipWithPreview[Inject] no method extractTooltip [1.21.11,26.4.x]; @Shadow field hoveredSlot:Lworld/inventory/Slot; [26.4.x]; onMouseScrolled[Inject] no method mouseScrolled [26.4.x]
- `GuiGraphicsExtractorTooltipInvoker`: missing class client/gui/GuiGraphicsExtractor [1.21.11]
- `WeatherEffectRendererMixin`: weatherBegin[Inject] params != target [1.21.11,26.1.x]; weatherEnd[Inject] params != target [1.21.11,26.1.x]; beginWeatherFrame[Inject] params != target [1.21.11,26.1.x]; cachedHeight[WrapOperation] INVOKE ClientLevel.getHeight x0 [1.21.11,26.1.x]; cachedPrecipitation[WrapOperation] INVOKE ClientLevel.getPrecipitationAt x0 [1.21.11,26.1.x]; cachedLight[WrapOperation] INVOKE LightCoordsUtil.getLightCoords x0 [1.21.11,26.1.x]
- `ClientLevelMixin`: onAddBreakingBlockEffects[Inject] no method addBreakingBlockEffects [1.21.11,26.1.x,26.2]
- `ParticleEngineMixin`: onExtractHead[Inject] params != target [1.21.11]
- `MultiPlayerGameModeMixin`: recordInteractReach[Inject] params != target [1.21.11]
- `HudMixin`: missing class client/gui/Hud [1.21.11,26.1.x]; hideStatusEffects[Inject] params != target [26.4.x]
- `GuiScoreDisplayOrderAccessor`: missing class client/gui/Hud [1.21.11,26.1.x]
- `PlayerTabOverlayMixin`: tabListPingColumnWidthWhenMs[ModifyConstant] no method extractRenderState [1.21.11]; tabPingMode[Inject] no method extractPingIcon [1.21.11]; tabListPingColumnWidthWhenMs[ModifyConstant] constant 13 absent [26.4.x]
- `ClientClockManagerMixin`: missing class client/ClientClockManager [1.21.11]
- `ClientClockInstanceMixin`: missing class client/ClientClockManager$ClientClockInstance [1.21.11,26.1.x,26.2]
- `BlockDisplayRendererMixin`: cachedBlockModel[WrapOperation] INVOKE BlockModelResolver.update x0 [1.21.11]
- `BlockEntityRenderDispatcherMixin`: tryExtractRenderState[Inject] params != target [1.21.11,26.1.x]
- `BlockModelRenderStateMixin`: missing class client/renderer/block/BlockModelRenderState [1.21.11]; @Shadow field blockLightCoords:I [26.1.x]
- `EntityRendererMixin`: @Shadow method getBoundingBoxForCulling(Lworld/entity/Entity;F)Lworld/phys/AABB; (signature changed) [1.21.11,26.1.x,26.2]
- `ItemFrameBackCullingMixin`: cullBack[Inject] params != target [1.21.11,1.21.11]
- `LevelRendererMixin`: missing class client/renderer/extract/LevelExtractor [1.21.11,26.1.x]
- `EntityRenderDispatcherMixin`: skipCulledEntity[Inject] params != target [1.21.11,26.1.x,26.2]
- `TextureSetupMixin`: reuseLastSetup[Inject] params != target [1.21.11,26.1.x,26.2]; rememberSetup[Inject] params != target [1.21.11,26.1.x,26.2]
- `ParticleLightCoordsMixin`: reuseBlockPos[Redirect] no method getLightCoords [1.21.11]; cachedLightCoords[Redirect] no method getLightCoords [1.21.11]; cachedLightCoords[Redirect] INVOKE LightCoordsUtil.getLightCoords x0 [26.1.x]
- `GlyphRenderStateMixin`: missing class client/renderer/state/gui/GlyphRenderState [1.21.11]
- `MapRendererBackCullingMixin`: cullBack[Inject] no method render* [26.4.x]
- `SignBackCullingMixin`: cullSignText[Inject] params != target [1.21.11]
- `LevelRendererMixin`: renderWaypointBeams[Inject] no method submitBlockOutline [1.21.11,26.1.x]
- `WorldListEntryMixin`: prependSizeToInfoText[Inject] no method extractContent [1.21.11]
- `HeldItemRendererMixin`: missing class client/renderer/FirstPersonHandsAndItemsRenderer [1.21.11,26.1.x,26.2]
