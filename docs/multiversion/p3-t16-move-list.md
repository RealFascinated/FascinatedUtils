# P3-T16 move list (seam checkpoint)

> **Historical.** This planning record predates the current layout (`core/`, `common/`, `versions/<mc>/`). Paths such as `mc/<capability>`, `mc_dirs` and `devtools_dirs` are kept as written at the time. For the current layout see [README.md](README.md) and [DECISIONS.md](DECISIONS.md).

Generated from the 26.3 and core source trees after `sh ./gradlew -Pmc=26.3 :core:testClasses :versions:26.3:testClasses`, using [02-class-inventory.md](02-class-inventory.md) for destinations and a transitive game-reach walk over the compiled class graph plus the source-token scan from `scripts/dependency-cycle.py`. P4-T01..T04 execute from this list. Each core file has one P4 task.

## Result

- **Accept (no core-destined file reaches a game type, directly or transitively): met only by reclassification.** Every file that reached a game type was moved from `core` to `versions/26.3` ("stays" below). Those files still need a seam fix before they can move; see Notes.
- Core-destined files reaching game after reclassification: 0 (checked by the walk; the walk does not see inlined constants that the source scan misses).
- Split files (`core + ...`) are not verified: 27 files, of which 24 reach game as a whole. Their core half must be cut and re-checked in P4 before they count as core.
- `scripts/dependency-cycle.py` is unchanged in result: 10-class SCC, 193 files naming game packages before this task; see Notes for the after-run.

## Counts

| Destination | Files |
|---|---:|
| core | 218 |
| versions/26.3 | 158 |
| mc/devtools | 81 |
| mc/common | 61 |
| split | 27 |
| mc/draw-extractor | 9 |
| mc/level-extractor | 8 |
| core-test | 8 |
| mc/gui-render-state | 7 |
| mc/render-submit | 7 |
| mc/level-partial-tick | 6 |
| mc/common + versions/26.3 | 5 |
| mc/screen-extract | 4 |
| mc/renderpearl | 3 |
| mc | 3 |
| mc/hud-class | 2 |
| mc/chat-source | 2 |
| mc/frame-extract | 1 |
| mc/debug-entry-register | 1 |
| mc/world-clock | 1 |
| mc/map-render | 1 |
| **total** | **613** |

## Core files to move (P4 task per package)

Each line lists the package, P4 task and file names. Reason: inventory `core` with no game reach, or no inventory row and no game reach.

- `api` | P4-T01 | inventory core, no game reach | Alumite, AlumiteApiException, AlumiteTokenStore, Errors
- `api.auth.json` | P4-T01 | inventory core, no game reach | ChallengeResponseDTO, RefreshRequestDTO, RefreshResponseDTO, VerifyRequestDTO, VerifyResponseDTO
- `api.internal` | P4-T01 | inventory core, no game reach | AlumiteHttpClient
- `api.user.json` | P4-T01 | inventory core, no game reach | PublicUserDTO, UserDTO
- `common` | P4-T01 | inventory core, no game reach | AlumiteEnvironment
- `common.collection` | P4-T01 | inventory core, no game reach | LRUCache, SynchronizedLRUCache
- `common.color` | P4-T01 | inventory core, no game reach | Colors, PingColors, RainbowColors, SettingColor, TpsColors
- `common.culling` | P4-T01 | 5 inventory core, 1 with no inventory row (no game reach) | BiomeColors, CullCounters, CullDistances, CullSnapshotBuffers, Cullable, FrustumView
- `common.setting` | P4-T01 | inventory core, no game reach | Setting, SettingCategory, SettingCategoryGrouper
- `common.setting.impl` | P4-T01 | inventory core, no game reach | BooleanSetting, ColorSetting, EnumSetting, KeybindSetting, SliderSetting
- `common.timing` | P4-T01 | inventory core, no game reach | FrameCounter, ValueSmoother
- `common.util` | P4-T01 | inventory core, no game reach | ByteUtils, EnumUtils, NumberUtils, StringUtils
- `event` | P4-T01 | inventory core, no game reach | CancellableFascinatedEvent, FascinatedEventBus
- `event.impl` | P4-T01 | inventory core, no game reach | ClientTickEvent, PlayerDeathEvent
- `event.impl.chat` | P4-T01 | inventory core, no game reach | ChatMessageEvent
- `event.impl.lifecycle` | P4-T01 | inventory core, no game reach | AlumiteAuthenticatedEvent, ClientStartedEvent, ClientStoppingEvent
- `event.impl.mouse` | P4-T01 | inventory core, no game reach | MouseClickEvent, MouseScrollEvent
- `event.impl.render` | P4-T01 | inventory core, no game reach | ClientFovEvent, FirstPersonHeldItemRenderEvent
- `meteordevelopment.orbit` | P4-T01 | inventory core, no game reach | EventBus, EventHandler, EventPriority, ICancellable, NoLambdaFactoryException
- `meteordevelopment.orbit.listeners` | P4-T01 | 0 inventory core, 2 with no inventory row (no game reach) | IListener, LambdaListener
- `platform.capability` | P4-T01 | 0 inventory core, 1 with no inventory row (no game reach) | MinecraftPlatformCapabilities
- `systems.config` | P4-T01 | inventory core, no game reach | ConfigManager, ConfigVersion
- `systems.config.impl.config` | P4-T01 | inventory core, no game reach | FascinatedConfig
- `systems.config.impl.profiles` | P4-T01 | inventory core, no game reach | Profile
- `systems.config.io` | P4-T01 | 4 inventory core, 1 with no inventory row (no game reach) | AtomicFiles, GsonSerializable, JsonOverlay, SettingsJsonCodec, YMLConfigFile
- `gui.anim` | P4-T02 | inventory core, no game reach | AnimHandle, FadeInAnim
- `gui.components` | P4-T02 | inventory core, no game reach | InputHost, PanelCard, ScrollHost, SurfaceCard
- `gui.core` | P4-T02 | inventory core, no game reach | PixelSize, TextLineLayout, UiBounds, UiComposeContext, UiComposer, UiHost, UiNode, UiReconciler, UiScale, UiTooltips
- `gui.core.input` | P4-T02 | inventory core, no game reach | UiEvent, UiFocusManager, UiInputRouter, UiKeys
- `gui.core.state` | P4-T02 | inventory core, no game reach | UiScrollState, UiState, UiStateStore
- `gui.layout` | P4-T02 | inventory core, no game reach | Axis, AxisConstraints, BoxLayoutSpec, MeasuredSize, PositionedNode, SpacerNode, StackNode
- `gui.node.base` | P4-T02 | inventory core, no game reach | InteractiveNode, ToggleNode
- `gui.node.control` | P4-T02 | inventory core, no game reach | ButtonNode, ClickOverlayNode, KeybindNode, SliderNode, SwitchNode
- `gui.node.display` | P4-T02 | inventory core, no game reach | AlphaNode, CardNode, ItemStackNode, LoadingSpinnerNode, PanelBoxNode, PanelNode, ParagraphNode, ProgressBarNode, RectNode, RichTextNode, SpriteNode, SpriteProgressBarNode, TextNode, TooltipNode
- `gui.node.input` | P4-T02 | inventory core, no game reach | TextInputHandler, TextInputNode, TextParser
- `gui.node.layout` | P4-T02 | inventory core, no game reach | ColumnNode, DividerNode, GridNode, OverlayNode, PadNode, RowNode, ScrollColumnNode, SplitRowNode, WidestNode
- `gui.node.popup` | P4-T02 | inventory core, no game reach | ConfirmPopupNode, DialogPopupNode, PopupNode, TextPromptPopupNode
- `gui.render` | P4-T02 | inventory core, no game reach | AlumiteGuiRenderer, ClipRegion, RectCornerRoundMask
- `gui.screens.impl.hudeditor` | P4-T02 | inventory core, no game reach | HudEditorCrosshairNode
- `gui.screens.impl.settings` | P4-T02 | inventory core, no game reach | ModuleSort, SettingSectionsBuilder, SettingsLayout, SettingsTab
- `gui.theme` | P4-T02 | inventory core, no game reach | UiColor, UiMetrics, UiTheme
- `systems.hud` | P4-T02 | inventory core, no game reach | HudDefaults
- `systems.hud.anchor` | P4-T02 | inventory core, no game reach | HUDWidgetAnchor, HudAnchorContentAlignment, HudAnchorLayout
- `systems.hud.layout` | P4-T02 | inventory core, no game reach | HudLayoutCanvas
- `client` | P4-T03 | inventory core, no game reach | ModBranding
- `debug.perf` | P4-T03 | inventory core, no game reach | PerfMode
- `debug.perf.core` | P4-T03 | inventory core, no game reach | NanoSamples, PerfAllocation, PerfProbe, PerfStartup
- `systems.modules` | P4-T03 | 2 inventory core, 1 with no inventory row (no game reach) | Feature, ModuleCategory, ModuleId
- `systems.settings` | P4-T03 | inventory core, no game reach | TimeFormat
- `systems.turboparticles` | P4-T03 | inventory core, no game reach | AsyncParticleTicker
- `systems.waypoint` | P4-T03 | inventory core, no game reach | Waypoint, WaypointType
- `updater` | P4-T03 | inventory core, no game reach | UpdateCheckResult
- `updater.verify` | P4-T03 | 0 inventory core, 2 with no inventory row (no game reach) | StagedJarVerifier, VersionRange

## Core test files (P4 with their subject)

- `common.culling.CullSnapshotBuffersStressTest` | P4-T01 | no game reach; tests its core subject
- `common.setting.SettingRoundTripTest` | P4-T01 | no game reach; tests its core subject
- `gui.core.input.UiInputRouterTest` | P4-T02 | no game reach; tests its core subject
- `gui.layout.SelfLaidOutNodeTest` | P4-T02 | no game reach; tests its core subject
- `systems.config.ConfigUnknownDataTest` | P4-T01 | no game reach; tests its core subject
- `systems.modules.ModuleIdGoldenTest` | P4-T03 | no game reach; tests its core subject
- `systems.turboparticles.AsyncParticleTickerStressTest` | P4-T03 | no game reach; tests its core subject
- `updater.verify.StagedJarVerifierTest` | P4-T03 | no game reach; tests its core subject

## Already in core/ (no move)

`common.math` (2), `platform` (2), `platform.capability` (4), `platform.client` (10), `platform.environment` (6), `platform.gui` (12), `platform.hud` (6), `platform.input` (8)

## Stays in versions/26.3 (reclassified from core: reaches game)

Reason is the game-reaching chain: first hop to the game-side class, then the root that names a game type. Fixing these needs a seam change in the root (see Notes); none is small enough to make here.

- `client.AlumiteClient` | names a game type directly
- `client.AlumiteRuntime` | reaches game via AlumiteRuntime
- `client.DevtoolsEntrypoint` | reaches game via DevtoolsEntrypoint
- `common.culling.CullGameState` | names a game type directly
- `common.culling.CullThreadLifecycle` | reaches game via CullThreadLifecycle
- `common.culling.CullThreadLifecycleTest` | reaches game via CullThreadLifecycleTest
- `common.math.VanillaMathParityTest` | names a game type directly
- `gui.components.BackButton` | reaches game via BackButton
- `gui.components.CloseButton` | reaches game via CloseButton
- `gui.components.ColorPickerController` | reaches game via ColorPickerPopupNode > ColorPickerController
- `gui.core.overlay.UiOverlays` | reaches game via UiOverlays
- `gui.node.control.CheckboxNode` | names a game type directly
- `gui.node.display.TextureNode` | reaches game via TextureNode
- `gui.node.popup.ColorPickerPopupNode` | reaches game via ColorPickerPopupNode
- `gui.screens.impl.hudeditor.HudEditorBackdropNode` | reaches game via HudEditorPointerSession > HudEditorBackdropNode
- `gui.screens.impl.hudeditor.HudEditorChrome` | reaches game via HudEditorChrome
- `gui.screens.impl.hudeditor.HudEditorPanelNode` | reaches game via HudEditorPanelNode
- `gui.screens.impl.hudeditor.HudEditorPointerSession` | reaches game via HudEditorPointerSession
- `gui.screens.impl.hudeditor.HudEditorScreen` | reaches game via HudEditorScreen
- `gui.screens.impl.hudeditor.HudScaleHandleNode` | reaches game via HudScaleHandleNode
- `gui.screens.impl.screenshot.ScreenshotScreen` | reaches game via ScreenshotScreen
- `gui.screens.impl.screenshot.ScreenshotViewerScreen` | reaches game via ScreenshotViewerScreen
- `gui.screens.impl.settings.GlobalSettingsTab` | reaches game via ColorPickerPopupNode > ColorPickerController > GlobalSettingsTab
- `gui.screens.impl.settings.ModSettingsScreen` | reaches game via ModSettingsScreen
- `gui.screens.impl.settings.ModuleDetailTab` | reaches game via ModuleDetailTab
- `gui.screens.impl.settings.ModuleGridTab` | reaches game via TextureNode > ModuleGridTab
- `gui.screens.impl.settings.ProfilesTab` | reaches game via ProfilesTab
- `gui.screens.impl.settings.SettingsState` | reaches game via AdventureText > ModuleRestriction > Module > SettingsState
- `gui.screens.impl.settings.SettingsTabContext` | reaches game via ColorPickerPopupNode > ColorPickerController > SettingsTabContext
- `gui.screens.impl.waypoint.CreateEditWaypointScreen` | names a game type directly
- `gui.screens.impl.waypoint.WaypointsScreen` | names a game type directly
- `gui.toast.Toast` | reaches game via ToastManager > Toast
- `gui.toast.ToastManager` | reaches game via ToastManager
- `gui.toast.ToastNode` | reaches game via ToastNode
- `mixin.gui.GuiRendererMixin` | names a game type directly
- `platform.capability.MinecraftShaderPackStatus` | names a game type directly
- `platform.chat.MinecraftChatDecorator` | names a game type directly
- `platform.chat.MinecraftChatHistoryText` | names a game type directly
- `platform.chat.MinecraftChatLog` | names a game type directly
- `platform.client.MinecraftCameraControl` | names a game type directly
- `platform.client.MinecraftClientView` | names a game type directly
- `platform.client.MinecraftMainThread` | names a game type directly
- `platform.client.MinecraftPlayerActions` | names a game type directly
- `platform.client.MinecraftPlayerInfoListener` | names a game type directly
- `platform.client.MinecraftPlayerView` | names a game type directly
- `platform.client.MinecraftSessionService` | names a game type directly
- `platform.client.MinecraftSoundControl` | names a game type directly
- `platform.client.MinecraftWorldIdentity` | names a game type directly
- `platform.environment.MinecraftDesktop` | names a game type directly
- `platform.environment.MinecraftResourceProbe` | names a game type directly
- `platform.environment.MinecraftResourceReload` | names a game type directly
- `platform.gui.AdventureText` | reaches game via AdventureText
- `platform.gui.ItemIcons` | names a game type directly
- `platform.gui.MinecraftAsset` | names a game type directly
- `platform.gui.MinecraftGuiAssets` | reaches game via MinecraftGuiAssets
- `platform.gui.MinecraftTextLine` | names a game type directly
- `platform.gui.MinecraftTranslator` | names a game type directly
- `platform.gui.MinecraftWindowMetrics` | names a game type directly
- `platform.gui.ScreenContext` | reaches game via ToastManager > ScreenContext
- `platform.gui.Screens` | reaches game via ToastManager > ScreenContext > UiScreen > Screens
- `platform.gui.UiScreen` | reaches game via ToastManager > ScreenContext > UiScreen
- `platform.gui.screen.GuiScreens` | names a game type directly
- `platform.gui.screen.HostScreen` | names a game type directly
- `platform.hud.MinecraftBossBarView` | names a game type directly
- `platform.hud.MinecraftEquipmentView` | names a game type directly
- `platform.hud.MinecraftSidebarView` | names a game type directly
- `platform.hud.MinecraftStatusEffectView` | names a game type directly
- `platform.hud.MinecraftTargetProbe` | names a game type directly
- `platform.hud.MinecraftTpsSampler` | names a game type directly
- `platform.input.MinecraftInput` | names a game type directly
- `platform.input.MinecraftInputTest` | names a game type directly
- `platform.input.MinecraftTextInput` | names a game type directly
- `renderer.geometry.DottedOutlineGeometry` | names a game type directly
- `renderer.geometry.FrameGeometry` | names a game type directly
- `renderer.geometry.GlyphRunGeometry` | names a game type directly
- `renderer.geometry.RoundedRectGeometry` | names a game type directly
- `renderer.pipeline.FascinatedUiPipelines` | names a game type directly
- `renderer.state.GuiVertexOutputTest` | names a game type directly
- `renderer.text.MinecraftTextService` | names a game type directly
- `renderer.world.FascinatedWorldRenderTypes` | names a game type directly
- `systems.config.ConfigFixtureTest` | names a game type directly
- `systems.config.ModConfig` | reaches game via ModuleRegistry > ProfileRepository > ModConfig
- `systems.config.impl.config.ConfigRepository` | reaches game via ScreenshotScreen > Settings > ConfigRepository
- `systems.config.impl.profiles.ProfileRepository` | reaches game via ModuleRegistry > ProfileRepository
- `systems.config.impl.profiles.ProfileUnknownDataTest` | names a game type directly
- `systems.events.InteractionEventRegistrar` | names a game type directly
- `systems.events.ScreenEventRegistrar` | names a game type directly
- `systems.events.WaypointEventRegistrar` | names a game type directly
- `systems.hud.HudHostModule` | reaches game via HudHostModule
- `systems.hud.HudManager` | reaches game via HudManager
- `systems.hud.HudWidgetAppearanceBuilders` | reaches game via HudHostModule > HudWidgetAppearanceBuilders
- `systems.hud.ModuleHudState` | reaches game via ModuleHudState
- `systems.hud.editor.HudEditorSnap` | reaches game via HudEditorSnap
- `systems.hud.layout.HudPanelMerger` | reaches game via HudPanelMerger
- `systems.hud.node.HudLayerNode` | reaches game via HudLayerNode
- `systems.hud.node.HudPanelNode` | reaches game via HudPanelNode
- `systems.hud.panel.HudComposeContext` | reaches game via HudComposeContext
- `systems.hud.panel.HudPanel` | names a game type directly
- `systems.hud.panel.MiniMessageHudPanel` | reaches game via MiniMessageHudPanel
- `systems.modules.Module` | reaches game via AdventureText > ModuleRestriction > Module
- `systems.modules.ModuleIcons` | reaches game via AdventureText > ModuleRestriction > Module > ModuleIcons
- `systems.modules.ModuleRegistry` | reaches game via ModuleRegistry
- `systems.modules.ModuleRestriction` | reaches game via AdventureText > ModuleRestriction
- `systems.modules.impl.armor.ArmorModule` | reaches game via ArmorModule
- `systems.modules.impl.armor.hud.ArmorHudPanel` | reaches game via ArmorHudPanel
- `systems.modules.impl.blur.BlurModule` | reaches game via AdventureText > ModuleRestriction > Module > BlurModule
- `systems.modules.impl.bossbar.BossbarModule` | reaches game via BossbarModule
- `systems.modules.impl.bossbar.hud.BossbarHudPanel` | reaches game via BossbarHudPanel
- `systems.modules.impl.clock.ClockWidget` | reaches game via ClockWidget
- `systems.modules.impl.clock.hud.ClockHudPanel` | reaches game via HudHostModule > ClockHudPanel
- `systems.modules.impl.coordinates.CoordinatesWidget` | reaches game via CoordinatesWidget
- `systems.modules.impl.coordinates.hud.CoordinatesHudPanel` | reaches game via CoordinatesHudPanel
- `systems.modules.impl.cps.CpsWidget` | reaches game via CpsWidget
- `systems.modules.impl.cps.MouseClickRateTracker` | names a game type directly
- `systems.modules.impl.cps.hud.CpsHudPanel` | reaches game via CpsHudPanel
- `systems.modules.impl.days.DaysCounterWidget` | reaches game via DaysCounterWidget
- `systems.modules.impl.days.hud.DaysHudPanel` | reaches game via HudHostModule > DaysHudPanel
- `systems.modules.impl.fogcustomizer.FogCustomizerModule` | reaches game via AdventureText > ModuleRestriction > Module > FogCustomizerModule
- `systems.modules.impl.fps.FpsWidget` | reaches game via FpsWidget
- `systems.modules.impl.fps.hud.FpsHudPanel` | reaches game via HudHostModule > FpsHudPanel
- `systems.modules.impl.fullbright.FullbrightModule` | reaches game via AdventureText > ModuleRestriction > Module > FullbrightModule
- `systems.modules.impl.hurtcam.HurtcamModule` | reaches game via AdventureText > ModuleRestriction > Module > HurtcamModule
- `systems.modules.impl.hypixel.HypixelModule` | reaches game via AdventureText > ModuleRestriction > HypixelModule
- `systems.modules.impl.hypixel.feature.AutoGG` | reaches game via AdventureText > ModuleRestriction > HypixelModule > AutoGG
- `systems.modules.impl.inventorytweaks.InventoryMouseGestures` | names a game type directly
- `systems.modules.impl.inventorytweaks.InventoryTweaksModule` | reaches game via InventoryTweaksModule
- `systems.modules.impl.mcutils.hud.McUtilsHudPanel` | reaches game via McUtilsHudPanel
- `systems.modules.impl.memory.MemoryWidget` | reaches game via MemoryWidget
- `systems.modules.impl.memory.hud.MemoryHudPanel` | reaches game via HudHostModule > MemoryHudPanel
- `systems.modules.impl.movement.hud.MovementHudPanel` | reaches game via MovementHudPanel
- `systems.modules.impl.ping.PingWidget` | reaches game via PingWidget
- `systems.modules.impl.ping.hud.PingHudPanel` | reaches game via HudHostModule > PingHudPanel
- `systems.modules.impl.reach.ReachWidget` | reaches game via ReachWidget
- `systems.modules.impl.reach.hud.ReachHudPanel` | reaches game via HudHostModule > ReachHudPanel
- `systems.modules.impl.scoreboard.ScoreboardModule` | reaches game via ScoreboardModule
- `systems.modules.impl.scoreboard.hud.ScoreboardHudPanel` | reaches game via ScoreboardHudPanel
- `systems.modules.impl.speed.SpeedWidget` | reaches game via SpeedWidget
- `systems.modules.impl.speed.hud.SpeedHudPanel` | reaches game via HudHostModule > SpeedHudPanel
- `systems.modules.impl.statuseffects.StatusEffectsModule` | reaches game via StatusEffectsModule
- `systems.modules.impl.statuseffects.hud.StatusEffectsHudPanel` | reaches game via StatusEffectsHudPanel
- `systems.modules.impl.systemcpu.SystemCpuUsageWidget` | reaches game via SystemCpuUsageWidget
- `systems.modules.impl.systemcpu.hud.SystemCpuUsageHudPanel` | reaches game via HudHostModule > SystemCpuUsageHudPanel
- `systems.modules.impl.tab.TabModule` | reaches game via AdventureText > TabModule
- `systems.modules.impl.timechanger.TimeChangerModule` | reaches game via ScreenshotScreen > Settings > TimeChangerModule
- `systems.modules.impl.titles.TitlesModule` | reaches game via AdventureText > ModuleRestriction > Module > TitlesModule
- `systems.modules.impl.tps.hud.TpsHudPanel` | reaches game via HudHostModule > TpsHudPanel
- `systems.modules.impl.wawla.hud.WawlaHudPanel` | reaches game via WawlaHudPanel
- `systems.modules.impl.worldsize.WorldSizeModule` | names a game type directly
- `systems.screenshot.Screenshot` | reaches game via Screenshot
- `systems.screenshot.ScreenshotManager` | reaches game via ScreenshotManager
- `systems.settings.Settings` | reaches game via ScreenshotScreen > Settings
- `systems.texture.MinecraftTextureSink` | names a game type directly
- `systems.texture.NativeDecodedImage` | names a game type directly
- `systems.turboparticles.TurboParticles` | reaches game via TurboParticles
- `systems.turboweather.TurboWeather` | reaches game via ScreenshotScreen > Settings > TurboWeather
- `systems.waypoint.WaypointFixtureTest` | names a game type directly
- `systems.waypoint.WaypointUnknownDataTest` | names a game type directly
- `updater.UpdaterStagingTest` | reaches game via UpdaterStagingTest

## Split files (core + mc)

The file stays whole until P4 cuts the game half. Reach is reported for the whole file, not the core half.

- `Constants` | P4-T03 | cut game half to mc/common; reach now=False | no game reach
- `api.AlumiteAuthManager` | P4-T01 | cut game half to mc/common; reach now=False | no game reach
- `common.culling.AbstractCullTask` | P4-T01 | cut game half to mc/common; reach now=True | reaches game
- `common.util.PlayerUtils` | P4-T01 | cut game half to mc/common; reach now=True | reaches game
- `gui.core.overlay.UiOverlay` | P4-T02 | cut game half to mc/common; reach now=True | reaches game
- `gui.screens.impl.ActionsOverlay` | P4-T02 | cut game half to mc/common; reach now=True | reaches game
- `renderer.Renderer2D` | P4-T02 | cut game half to mc/draw-extractor; reach now=True | reaches game
- `systems.chat.ChatHistory` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.blockoutline.BlockOutlineModule` | P4-T03 | cut game half to mc/level-context; reach now=True | reaches game
- `systems.modules.impl.chat.ChatModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.containerpreview.ContainerPreviewModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.freelook.FreelookModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.itemtooltip.ItemTooltipModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.mcutils.McUtilsModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.movement.MovementModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.music.MusicModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.particlefilter.ParticleFilterModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.soundfilter.SoundFilterModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.tps.TpsWidget` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.vibrancy.VibrancyModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.wawla.WawlaWidget` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.waypoint.WaypointsModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.modules.impl.zoom.ZoomModule` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.texture.TextureManager` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.turboentities.TurboEntities` | P4-T03 | cut game half to mc/common; reach now=True | reaches game
- `systems.waypoint.WaypointRepository` | P4-T03 | cut game half to mc/common; reach now=False | no game reach
- `updater.Updater` | P4-T03 | cut game half to mc/common; reach now=True | reaches game

## mc/ directories and devtools (no core move)

- **mc** (3, P4-T04 unless noted): AbstractContainerScreenAccess, GuiSpriteBlitInvoker, ItemStackMixin
- **mc/chat-source** (2, P4-T04 unless noted): ChatComponentAccess, ChatComponentMixin
- **mc/common** (61, P4-T04 unless noted): AtmosphericFogModifierMixin, AutoSwapTool, BeehiveExtension, BossHealthOverlayEventsAccessor, ChatSearch, ClientPacketListenerDeathMixin, ClientPlayerEntityMixin, ClientUtils, ComparatorExtension, ComposterExtension, ConnectionMixin, CropGrowthExtension, CullableMixin, CulledParticleIterator, DaylightDetectorExtension, FarmlandExtension, FrustumAccess, GlyphAtlas, GuiBounds, HealthExtension, InventoryItemBreakMixin, ItemStackSizeCalculator, JoinMultiplayerScreenMixin, KeybindsWrapper, LegacyMusicFeature, LevelMixin, LivingEntityRendererMixin, MinecraftMixin, ModUiTextures, ModelPartChildrenMixin, MouseHandlerMixin, MultiPlayerGameModeAccess, MultiPlayerGameModeMixin, MusicManagerMixin, NetherWartExtension, OcclusionProvider, OptionsMixin, PacketReceiveEvent, PacketSendEvent, ParticleCullTask, ParticleGroupAccessor, PlayerEntityMixin, QuadParticleGroupCullMixin, QuickMove, RedstoneWireExtension, RepeaterExtension, ScreenshotMixin, ScrollMove, SculkSensorExtension, SingleQuadParticleMixin, SlotClickAction, SoundEngineMixin, SweetBerryExtension, TargetExtension, VillagerProfessionLayerIdentifierMixin, WaterFogModifierMixin, WawlaBlockExtension, WawlaEntityExtension, WindowMixin, WorldBoxFaces, WorldSelectionListMixin
- **mc/common + versions/26.3** (5, P4-T04 unless noted): DottedOutlineRenderState, FrameRenderState, GlyphRunRenderState, MeshRenderer, RoundedRectRenderState
- **mc/debug-entry-register** (1, P4-T04 unless noted): DebugScreenEntriesInvokerMixin
- **mc/devtools** (81, P4-T04 unless noted): BigScoreboardPerfScene, BlockModelCachePerfTest, BlockOutlineRenderPerfTest, CalibrationPerfTest, CameraPerfScene, ChatDuplicateStackPerfTest, ChatFloodPerfScene, ChatSearchPerfTest, ClientTickDispatchPerfTest, ConfigLoadProfilePerfTest, ConfigWriteChangedProfilePerfTest, ConfigWriteProfilePerfTest, ContainerPreviewPerfTest, CullCorrectnessPerfTest, EntitiesPerfScene, EntityCullPassPerfTest, EntitySnapshotPublishPerfTest, EventDispatchPerfTest, FlythroughPerfScene, HeavyLoadPerfScene, HudOverlaysPerfScene, HudPanelMergerPerfTest, HudPanelPerfTest, HudRenderPerfTest, IdlePerfScene, InteractPerfScene, InventoryPerfScene, ItemTooltipPerfTest, KeybindsPerfScene, MiniMessageCacheChurnPerfTest, MiniMessageParsePerfTest, ModuleLookupPerfTest, ModuleTogglePerfTest, MouseHandlerPerfInvoker, MouseHandlerScreenshotMixin, PacketFloodPerfScene, ParticleCullPassPerfTest, ParticleFilterPerfTest, ParticlesPerfScene, PerfAggregate, PerfAllocationProfiler, PerfAutoRun, PerfClientOptions, PerfCommand, PerfComparison, PerfCoverage, PerfDevtools, PerfGcSnapshot, PerfIds, PerfJvmSnapshot, PerfOut, PerfProperties, PerfRecorder, PerfReport, PerfReportStore, PerfResult, PerfRunner, PerfScenario, PerfScene, PerfSceneContext, PerfSceneRegistry, PerfScreenshots, PerfSparkProfiler, PerfSuite, PerfTest, PerfTestRegistry, PerfWorldScenario, ScoreboardSidebarPerfTest, ScreenFramePerfTest, ScreenOpenPerfTest, ScreenPerfScene, SoundFilterPlayPerfTest, SoundsPerfScene, StatusEffectsRenderPerfTest, TextWidthCacheChurnPerfTest, TitleRenderPerfTest, TurboOffPerfScene, TurboWorldPerfScene, WaterPerfScene, WaypointLookupPerfTest, WorstCasePerfScene
- **mc/draw-extractor** (9, P4-T04 unless noted): AlumiteDebugScreenEntry, ClientContainerPreviewTooltip, HudElementRegistrar, HudFrameProfiler, HudModuleWidgetsElement, TextCaches, TextVariant, VanillaTextRenderer, WaypointLabelHudElement
- **mc/frame-extract** (1, P4-T04 unless noted): GameRendererMixin
- **mc/gui-render-state** (7, P4-T04 unless noted): GlyphRenderStateMixin, GuiGraphicsExtractorTooltipInvoker, GuiItemRenderStateAlpha, GuiItemRenderStateMixin, GuiRenderStateMixin, ScreenMixin, WorldListEntryMixin
- **mc/hud-class** (2, P4-T04 unless noted): GuiScoreDisplayOrderAccessor, HudMixin
- **mc/level-extractor** (8, P4-T04 unless noted): BlockEntityRenderDispatcherMixin, BlockModelCache, BlockModelRenderStateCopy, BlockModelRenderStateMixin, BlockOutlineMixin, LevelRendererMixin, ParticleLightCoordsMixin, WeatherEffectRendererMixin
- **mc/level-partial-tick** (6, P4-T04 unless noted): ClientClockInstanceMixin, ClientLevelMixin, EntitiesCullTask, EntityRenderDispatcherMixin, EntityRendererAccess, EntityRendererMixin
- **mc/map-render** (1, P4-T04 unless noted): MapRendererBackCullingMixin
- **mc/render-submit** (7, P4-T04 unless noted): BlockDisplayRendererMixin, CameraMixin, ItemFrameBackCullingMixin, LightmapRenderStateExtractorMixin, ParticleEngineAccess, ParticleEngineMixin, SignBackCullingMixin
- **mc/renderpearl** (3, P4-T04 unless noted): GlobalSettingsUniformMixin, HeldItemRendererMixin, TextureSetupMixin
- **mc/screen-extract** (4, P4-T04 unless noted): AbstractContainerScreenMixin, ChatScreenMixin, PauseScreenMixin, PlayerTabOverlayMixin
- **mc/world-clock** (1, P4-T04 unless noted): ClientClockManagerMixin

## Notes

- **Small fixes made (both core-destined, both now clean):** `systems/settings/Settings.java` replaces `Util.getPlatform() != Util.OS.OSX` with a `MAC_OS` constant read from `os.name` (the replacement T03 names for the updater). `api/internal/AlumiteHttpClient.java` replaces `GsonHelper.getAsString` with a private `stringMember` helper; a non-primitive error member now yields the fallback instead of throwing. `api/Alumite.java` and `AlumiteHttpClient` no longer reach game types; `Settings` still does through `ScreenshotScreen`.
- **Not fixed; reclassified to `versions/26.3` (158 files, listed above).** The roots are seams, not leftovers:
  - Game types used directly by core-destined code: `Ease` (`CheckboxNode`, pure easing; no 26.3 copy checked), `Minecraft.getInstance()`/`LocalPlayer` (`WaypointsScreen`, `CreateEditWaypointScreen`, `MouseClickRateTracker`, `WorldSizeModule`; need `Platform` injection, D24), `Profiler`/`ProfilerFiller` (`HudPanel.frameNode`; the profiler scope belongs to the caller per D24, and the caller is in versions).
  - `ModUiTextures` (mc/common) is the most-used root: 13 core-destined dependents. It needs the `GuiAssets`/`TextureRef` contract behind it.
  - Unmatched contracts still in `versions/26.3` (`platform/gui/ScreenContext`, `UiScreen`, `Screens`, `AdventureText`, `MinecraftAsset`) and `common/culling/CullGameState` reach game types. Moving them to core needs their game-side imports removed first.
  - `TextureManager`, `UiOverlay`, `AbstractCullTask` (split files) and several module classes depend on game-side hosts.
- **Inventory drift.** `02-class-inventory.md` lists 12 rows with no file in the tree (`AlumiteMod`, `Client`, `DataGenerator`, `RootScreen`, `WidgetScreen`, four mixins, `HudInputSignature`, and the `IListener`/`LambdaListener` rows whose package is `meteordevelopment.orbit.listeners` in the tree). 129 tree files have no inventory row (mostly P3 contracts under `platform/`); these were classified by rule (game-reaching → stays; otherwise core, by package). `verifyMixins` checks 68 mixins; the facts line says 69.
- **P4 task rule.** `common.*`, `event`, `api`, `systems.config`, `platform.{gui,client,environment,input,capability,chat}` and `orbit` → P4-T01. `gui`, `systems.hud`, `renderer`, `platform.hud` → P4-T02. Other core → P4-T03. `mc/*`, `mixin*`, devtools → P4-T04.
- **Cycle meter after this task:** `python3 -I scripts/dependency-cycle.py` still reports a 10-class SCC; files naming game packages went 193 → 191. The accept condition is not what the meter measures, so the meter still fails.
- **Scratch:** walk and classification scripts live in the scratch directory, outside the repo.
- **Smoke:** `TMPDIR=$TMPDIR/t16/smoke-tmp scripts/smoke.sh --target 26.3` passed (hidden screen; log in the scratch directory).
