package cc.fascinated.fascinatedutils.systems.hud;

import org.jspecify.annotations.Nullable;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiCanvas;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.hud.layout.HudPanelMerger;

import cc.fascinated.fascinatedutils.systems.hud.layout.HudLayoutCanvas;

import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;

import cc.fascinated.fascinatedutils.debug.perf.PerfMode;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStartedEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlay;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlays;
import cc.fascinated.fascinatedutils.gui.core.state.UiStateStore;
import cc.fascinated.fascinatedutils.gui.screens.impl.hudeditor.HudEditorScreen;
import cc.fascinated.fascinatedutils.systems.config.ModConfig;
import cc.fascinated.fascinatedutils.systems.hud.node.HudLayerNode;
import cc.fascinated.fascinatedutils.systems.hud.node.HudPanelNode;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import lombok.Getter;
import meteordevelopment.orbit.EventHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class HudManager {
    private final BuildInfo buildInfo;
    private final BooleanSupplier updateAvailable;
    private final UiScale uiScale;
    private final Settings settings;
    private final Consumer<String> profilerPush;
    private final Runnable profilerPop;

    private static final PerfProbe.Section RENDER_SECTION = PerfProbe.INSTANCE.section("hud.render");

    private final List<HudPanel> widgets = new ArrayList<>();
    private final List<HudPanel> widgetsView = Collections.unmodifiableList(widgets);
    private final HudPanelMerger panelMerger;
    private final HudLayerNode layer;
    private final List<HudPanelNode> frameNodes = new ArrayList<>();
    private final UiOverlay overlay;
    private float frameDeltaSeconds;
    @Getter
    private boolean editMode;
    private boolean initialized;
    @Getter
    // Layout fingerprint taken when the editor opens, so closing it only writes the profile if something changed.
    private long editSessionSignature;

    private final ScreenContext screenContext;
    private final Translator translator;
    // The open editor, so leaving edit mode can close it.
    private @Nullable HudEditorScreen editorScreen;

    /**
     * Creates the HUD and subscribes it to lifecycle events. Its overlay is registered on the HUD layer order.
     *
     * @param screenContext   the screen host the editor opens on
     * @param translator      the translator for panel and editor text
     * @param buildInfo       the mod build details shown by the settings screen
     * @param updateAvailable reports whether a newer Alumite release is available
     * @param uiScale         the canvas scale the HUD is laid out on
     * @param uiOverlays      the overlay registry the HUD draws through
     * @param settings        the global settings, which decide whether panels merge
     * @param profilerPush    opens a profiler scope with the given name, one per panel drawn
     * @param profilerPop     closes the profiler scope opened by {@code profilerPush}
     */
    public HudManager(ScreenContext screenContext, Translator translator, BuildInfo buildInfo, BooleanSupplier updateAvailable,
                      UiScale uiScale, UiOverlays uiOverlays, Settings settings, Consumer<String> profilerPush, Runnable profilerPop) {
        this.screenContext = screenContext;
        this.translator = translator;
        this.buildInfo = buildInfo;
        this.updateAvailable = updateAvailable;
        this.uiScale = uiScale;
        this.settings = settings;
        this.profilerPush = profilerPush;
        this.profilerPop = profilerPop;
        this.panelMerger = new HudPanelMerger(settings);
        this.layer = new HudLayerNode(panelMerger);
        this.overlay = uiOverlays.register(new UiOverlay(uiOverlays, this::composeHud).recomposeEveryFrame(true), UiOverlays.ORDER_HUD);
        FascinatedEventBus.INSTANCE.subscribe(this);
    }

    /**
     * Creates the HUD editor without showing it.
     *
     * @return a new, unopened editor screen
     */
    public HudEditorScreen createEditorScreen() {
        return new HudEditorScreen(screenContext, translator, buildInfo, updateAvailable, this, uiScale, settings);
    }

    /**
     * Opens the HUD editor over the current screen. The editor marks edit mode active when it opens.
     */
    public void openEditor() {
        editorScreen = createEditorScreen();
        screenContext.screens().open(editorScreen);
    }

    public void init() {
        if (initialized) {
            return;
        }
        widgets.addAll(ModuleRegistry.INSTANCE.getHudPanels());
        initialized = true;
    }

    /**
     * Draws the HUD through its overlay: composes every visible panel's node subtree, lays the panels out and
     * anchors them, merges touching panels and draws, all in one pass over the HUD canvas. The caller decides
     * whether the HUD is visible this frame, so this method only draws what it is given.
     *
     * @param canvas       the canvas to draw the HUD onto
     * @param canvasWidth  HUD canvas width in UI pixels
     * @param canvasHeight HUD canvas height in UI pixels
     * @param deltaSeconds real seconds since the previous frame
     * @return the nanoseconds spent drawing, for the HUD render profiler
     */
    public long renderHud(GuiCanvas canvas, float canvasWidth, float canvasHeight, float deltaSeconds) {
        long renderStart = System.nanoTime();
        long renderAllocStart = PerfProbe.INSTANCE.beginAllocation();
        frameDeltaSeconds = deltaSeconds;
        overlay.render(canvas, canvasWidth, canvasHeight, 0f, 0f, deltaSeconds);
        long renderNanos = System.nanoTime() - renderStart;
        RENDER_SECTION.record(renderNanos);
        RENDER_SECTION.endAllocation(renderAllocStart);
        return renderNanos;
    }

    /**
     * Brings the HUD tree up to date. Every visible panel returns its node, which is only composed again when its
     * inputs changed, and the layer is only touched when the set or order of nodes differs from last frame. The
     * same layer is returned every frame, so while nothing changed the host neither reconciles nor lays out anew.
     */
    private UiNode composeHud(UiStateStore stateStore) {
        float canvasWidth = HudLayoutCanvas.width(uiScale);
        float canvasHeight = HudLayoutCanvas.height(uiScale);
        frameNodes.clear();
        for (int widgetIndex = 0; widgetIndex < widgets.size(); widgetIndex++) {
            HudPanel widget = widgets.get(widgetIndex);
            if (!widget.shouldRenderHudPanel()) {
                widget.discardComposedNode();
                continue;
            }
            HudPanelNode panelNode = widget.frameNode(frameDeltaSeconds, canvasWidth, canvasHeight, profilerPush, profilerPop);
            if (panelNode != null) {
                frameNodes.add(panelNode);
            }
        }
        if (!layerMatchesFrame()) {
            List<UiNode> staleNodes = new ArrayList<>(layer.childrenView());
            for (UiNode staleNode : staleNodes) {
                layer.removeChild(staleNode);
            }
            for (HudPanelNode panelNode : frameNodes) {
                layer.addChild(panelNode);
            }
        }
        return layer;
    }

    private boolean layerMatchesFrame() {
        List<UiNode> children = layer.childrenView();
        if (children.size() != frameNodes.size()) {
            return false;
        }
        for (int nodeIndex = 0; nodeIndex < frameNodes.size(); nodeIndex++) {
            if (children.get(nodeIndex) != frameNodes.get(nodeIndex)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Lists the HUD panels that want to render this frame. Allocates a new list, so it is meant for the
     * perf tests that need a stable snapshot ({@code HudPanelMergerPerfTest}), not for per-frame code.
     *
     * @return a new list of the visible panels
     */
    public List<HudPanel> visibleWidgets() {
        return widgets.stream().filter(HudPanel::shouldRenderHudPanel).toList();
    }

    public void setEditMode(boolean editMode) {
        if (this.editMode == editMode) {
            return;
        }
        this.editMode = editMode;
        if (editMode) {
            editSessionSignature = layoutSignature();
            openEditor();
        }
        else {
            saveIfEditorChangedLayout();
            if (editorScreen != null) {
                screenContext.screens().close(editorScreen);
            }
        }
    }

    /**
     * Marks edit mode as active without opening a new screen. Use this when the editor screen is
     * already being shown (e.g. re-using a parent {@link HudEditorScreen} instance after returning from
     * mod settings).
     */
    public void markEditModeActive() {
        if (!this.editMode) {
            editSessionSignature = layoutSignature();
        }
        this.editMode = true;
    }

    public void clearEditModeAfterEditorRemoved() {
        editorScreen = null;
        if (!this.editMode) {
            return;
        }
        this.editMode = false;
        saveIfEditorChangedLayout();
    }

    /**
     * Lists every registered HUD panel.
     *
     * @return an unmodifiable live view of the panels
     */
    public List<HudPanel> getWidgets() {
        return widgetsView;
    }

    /**
     * Fingerprints what the HUD editor can change: each panel's layout state and its host's enabled flag.
     */
    private long layoutSignature() {
        long signature = widgets.size();
        for (HudPanel widget : widgets) {
            ModuleHudState state = widget.getHudState();
            signature = signature * 31L + Float.floatToIntBits(state.getScale());
            signature = signature * 31L + state.getHudAnchor().ordinal();
            signature = signature * 31L + Float.floatToIntBits(state.getAnchorOffsetX());
            signature = signature * 31L + Float.floatToIntBits(state.getAnchorOffsetY());
            signature = signature * 31L + (state.isBottomAnchorRightAligned() ? 1L : 0L);
            signature = signature * 31L + (widget.hudHostModule().isUserEnabled() ? 1L : 0L);
        }
        return signature;
    }

    private void saveIfEditorChangedLayout() {
        long signature = layoutSignature();
        if (signature != editSessionSignature) {
            editSessionSignature = signature;
            saveAll();
        }
    }

    /**
     * Writes the active profile to disk immediately. Call sparingly: it is synchronous file IO.
     */
    public void saveAll() {
        ModConfig.profiles().saveActiveProfile();
    }

    public void loadAll() {
        ModConfig.profiles().loadActiveProfile();
    }

    @EventHandler
    private void alumite$onClientStarted(ClientStartedEvent event) {
        loadAll();
    }

    @EventHandler
    private void alumite$onClientStopping(ClientStoppingEvent event) {
        if (PerfMode.isWorldScenario()) {
            return;
        }
        saveAll();
    }
}
