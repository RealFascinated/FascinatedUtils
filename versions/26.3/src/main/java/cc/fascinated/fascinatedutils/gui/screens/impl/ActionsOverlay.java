package cc.fascinated.fascinatedutils.gui.screens.impl;

import cc.fascinated.fascinatedutils.platform.gui.ScreenContext;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlays;
import cc.fascinated.fascinatedutils.platform.input.MinecraftInput;
import cc.fascinated.fascinatedutils.platform.gui.TextureRef;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.components.PanelCard;
import cc.fascinated.fascinatedutils.gui.layout.PositionedNode;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.core.UiHost;
import cc.fascinated.fascinatedutils.gui.core.UiNode;
import cc.fascinated.fascinatedutils.gui.core.UiScale;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.CardNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.screens.impl.screenshot.ScreenshotScreen;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.List;

/**
 * Button panel drawn over the pause menu that opens the HUD editor and the screenshot browser. It is not a screen: the
 * pause menu forwards its render and mouse events here.
 */
public class ActionsOverlay {

    private static final int BUTTON_WIDTH = 112;
    private static final int BUTTON_HEIGHT = UiMetrics.CONTROL_HEIGHT;
    private static final int PANEL_PADDING = 3;
    private static final int BUTTON_GAP = 2;
    private static final int RIGHT_MARGIN = 6;

    private final List<Action> actions;
    private final Translator translator;
    private final MinecraftInput input;
    private final UiScale uiScale;
    private final UiOverlays uiOverlays;

    /**
     * Creates the pause menu button panel. It is drawn by the pause screen mixin and opens the HUD editor and screenshots.
     *
     * @param screenContext the screen host the screenshot browser opens on
     * @param translator    the translator for button labels
     * @param input         the pointer input the buttons are pressed through
     * @param uiScale       the canvas scale the pointer is read on
     * @param uiOverlays    the overlay registry that supplies the text service
     * @param hudManager    the HUD whose editor the first button opens
     */
    public ActionsOverlay(ScreenContext screenContext, Translator translator, MinecraftInput input, UiScale uiScale,
                          UiOverlays uiOverlays, HudManager hudManager) {
        this.translator = translator;
        this.input = input;
        this.uiScale = uiScale;
        this.uiOverlays = uiOverlays;
        this.actions = List.of(
                new Action(
                        "hud-editor",
                        "alumite.actions.hud_editor",
                        ModUiTextures.SETTINGS.texture(),
                        hudManager::openEditor
                ),
                new Action(
                        "screenshots",
                        "alumite.actions.screenshots",
                        ModUiTextures.IMAGE.texture(),
                        () -> screenContext.screens().open(new ScreenshotScreen(screenContext, translator))
                )
        );
        host.setComposer(overlayHost -> composeRoot());
    }

    private final UiHost host = new UiHost();
    private Renderer2D canvas;
    private AlumiteGuiRenderer renderer;
    private long lastRenderNanos;

    private UiNode composeRoot() {
        PositionedNode<?> rootNode = new PositionedNode<>().full();
        rootNode.setNodeId("title-root");

        int groupHeight = BUTTON_HEIGHT * actions.size() + BUTTON_GAP * (actions.size() - 1) + 2 * PANEL_PADDING;
        CardNode panel = new PanelCard()
                .size(BUTTON_WIDTH + 2 * PANEL_PADDING, groupHeight)
                .right(RIGHT_MARGIN).alignY(0.5f);
        panel.setContents(group -> {
            group.margin(PANEL_PADDING);
            group.columnGap(BUTTON_GAP);
            for (Action action : actions) {
                ButtonNode node = new ButtonNode(() -> translator.translate(action.translationKey()));
                node.setNodeId(action.id());
                node.size(BUTTON_WIDTH, BUTTON_HEIGHT);
                node.setLeftIcon(action.icon());
                node.setLeftAlignLabel(true);
                node.setVariant(ButtonNode.ButtonVariant.GHOST);
                node.setOnPress(action.onClick());
                group.addChild(node);
            }
        });
        rootNode.addChild(panel);
        return rootNode;
    }

    /**
     * Lays out, hover-tracks and draws the overlay for one frame.
     *
     * @param graphics the graphics extractor of the pause screen being drawn
     */
    public void render(GuiGraphicsExtractor graphics) {
        float uiWidth = uiScale.screenWidth();
        float uiHeight = uiScale.screenHeight();
        float pointerX = uiScale.screenPointerX();
        float pointerY = uiScale.screenPointerY();

        if (renderer == null) {
            canvas = new Renderer2D(uiOverlays.getTextService());
            renderer = new AlumiteGuiRenderer(canvas, true, uiOverlays.getTextService());
        }
        canvas.rebind(graphics);
        renderer.rebind(canvas, true);
        Window window = Minecraft.getInstance().getWindow();
        renderer.beginFrame(uiWidth, uiHeight, window.getGuiScaledWidth(), window.getGuiScaledHeight());
        host.layout(0, 0, Math.round(uiWidth), Math.round(uiHeight), renderer);
        host.dispatch(new UiEvent.PointerMove(pointerX, pointerY));
        long now = System.nanoTime();
        float deltaSeconds = lastRenderNanos == 0L ? 0f : Math.min((now - lastRenderNanos) / 1_000_000_000f, 0.1f);
        lastRenderNanos = now;
        host.render(renderer, deltaSeconds);
        renderer.endFrame();
    }

    /**
     * Presses the button under the pointer.
     *
     * @param event the mouse press
     * @return true when the overlay consumed the press
     */
    public boolean mouseClicked(MouseButtonEvent event) {
        float pointerX = uiScale.screenPointerX();
        float pointerY = uiScale.screenPointerY();
        return host.dispatch(input.pointerPress(pointerX, pointerY, event.button()));
    }

    /**
     * Releases the pressed button, which activates it when the pointer is still over it.
     *
     * @param event the mouse release
     * @return true when the overlay consumed the release
     */
    public boolean mouseReleased(MouseButtonEvent event) {
        float pointerX = uiScale.screenPointerX();
        float pointerY = uiScale.screenPointerY();
        return host.dispatch(input.pointerRelease(pointerX, pointerY, event.button()));
    }

    private record Action(String id, String translationKey, TextureRef icon, Runnable onClick) {}
}
