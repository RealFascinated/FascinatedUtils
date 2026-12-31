package cc.fascinated.fascinatedutils.debug.perf.tests.hud;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.debug.perf.core.registry.PerfTest;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.gui.HudOverlaysPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.entity.IdlePerfScene;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlay;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.gui.core.state.UiStateStore;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.systems.hud.layout.HudLayoutCanvas;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.hud.layout.HudPanelMerger;
import cc.fascinated.fascinatedutils.systems.hud.node.HudLayerNode;
import cc.fascinated.fascinatedutils.systems.hud.node.HudPanelNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

import java.util.List;

/**
 * One HUD panel's compose, layout and draw, exactly as {@link HudManager} runs it each frame (a one-panel HUD overlay
 * recomposed every frame), into an offscreen render state.
 * One instance is registered per panel so each panel's time and allocation are reported on their own.
 */
public class HudPanelPerfTest extends PerfTest {
    private static final float DELTA_SECONDS = 1f / 20f;

    private final String panelId;
    private final GuiRenderState renderState = new GuiRenderState();
    private final HudPanelMerger panelMerger = new HudPanelMerger(AlumiteRuntime.INSTANCE.getSettings());
    private GuiGraphicsExtractor graphics;
    private Renderer2D canvas;
    private UiOverlay overlay;
    private HudPanel panel;
    private int drawn;

    public HudPanelPerfTest(String panelId) {
        super("hud.panel." + panelId, "Prepare and draw of the " + panelId + " HUD panel into an offscreen GuiRenderState", 50, 2_000);
        this.panelId = panelId;
    }

    @Override
    public void setup() {
        panel = AlumiteRuntime.INSTANCE.getHudManager().getWidgets().stream().filter(widget -> widget.getId().equals(panelId)).findFirst().orElse(null);
        graphics = new GuiGraphicsExtractor(Minecraft.getInstance(), renderState, 0, 0);
        canvas = new Renderer2D(AlumiteRuntime.INSTANCE.getTextService());
        overlay = new UiOverlay(AlumiteRuntime.INSTANCE.getUiOverlays(), this::composePanel).recomposeEveryFrame(true);
    }

    private UiNode composePanel(UiStateStore stateStore) {
        HudLayerNode layer = new HudLayerNode(panelMerger);
        HudPanelNode panelNode = panel.composeNode(DELTA_SECONDS, false, true, HudLayoutCanvas.width(AlumiteRuntime.INSTANCE.getUiScale()), HudLayoutCanvas.height(AlumiteRuntime.INSTANCE.getUiScale()));
        if (panelNode != null) {
            layer.addChild(panelNode);
            drawn++;
        }
        return layer;
    }

    @Override
    public void runOnce() {
        if (panel == null) {
            return;
        }
        renderState.reset();
        canvas.rebind(graphics);
        overlay.render(canvas, HudLayoutCanvas.width(AlumiteRuntime.INSTANCE.getUiScale()), HudLayoutCanvas.height(AlumiteRuntime.INSTANCE.getUiScale()), 0f, 0f, DELTA_SECONDS);
    }

    @Override
    public void teardown() {
        renderState.reset();
        overlay.dispose();
        overlay = null;
        graphics = null;
        canvas = null;
        panel = null;
    }

    @Override
    public List<String> sceneIds() {
        return List.of(IdlePerfScene.ID, HudOverlaysPerfScene.ID, "big_scoreboard");
    }
}
