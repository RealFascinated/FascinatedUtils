package cc.fascinated.fascinatedutils.gui.screens.impl;

import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlays;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiCanvas;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.core.compose.UiHost;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.screens.impl.screenshot.ScreenshotScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.ModSettingsScreen;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.systems.settings.Settings;

import java.util.List;

/**
 * Button panel drawn over the pause menu that opens the mod settings, the HUD editor and the screenshot browser. It is
 * not a screen: the pause menu forwards its render and mouse events here.
 */
public class ActionsOverlay {

    private static final int BUTTON_WIDTH = 178;
    private static final int BUTTON_HEIGHT = 38;
    private static final int BUTTON_GAP = 6;
    private static final int BUTTON_RADIUS = UiMetrics.RADIUS;
    private static final int BUTTON_PADDING = 14;
    private static final int ICON_SIZE = 16;
    private static final int RIGHT_MARGIN = 6;

    private final List<Action> actions;
    private final Translator translator;
    private final UiScale uiScale;
    private final UiOverlays uiOverlays;

    /**
     * Creates the pause menu button panel. It is drawn by the pause screen mixin and opens the mod settings, the HUD
     * editor and screenshots.
     *
     * @param screenContext the screen host the screens open on
     * @param translator    the translator for button labels
     * @param buildInfo     the build details the mod settings screen shows
     * @param uiScale       the canvas scale and window the pointer and screen size are read from
     * @param uiOverlays    the overlay registry that supplies the text service
     * @param hudManager    the HUD whose editor the second button opens
     * @param settings      the global settings the mod settings screen shows
     */
    public ActionsOverlay(ScreenContext screenContext, Translator translator, BuildInfo buildInfo, UiScale uiScale,
                          UiOverlays uiOverlays, HudManager hudManager, Settings settings) {
        this.translator = translator;
        this.uiScale = uiScale;
        this.uiOverlays = uiOverlays;
        this.actions = List.of(
                new Action(
                        "mods",
                        "alumite.actions.mods",
                        ModUiTextures.SETTINGS.texture(),
                        () -> screenContext.screens().open(new ModSettingsScreen(screenContext, translator, buildInfo, null, hudManager, settings))
                ),
                new Action(
                        "hud-editor",
                        "alumite.actions.hud_editor",
                        ModUiTextures.SETTINGS.texture(),
                        hudManager::openEditor
                ),
                new Action(
                        "screenshots",
                        "alumite.actions.screenshots",
                        ModUiTextures.PHOTO.texture(),
                        () -> screenContext.screens().open(new ScreenshotScreen(screenContext, translator))
                )
        );
        host.setComposer(overlayHost -> composeRoot());
    }

    private final UiHost host = new UiHost();
    private AlumiteGuiRenderer renderer;
    private long lastRenderNanos;

    private UiNode composeRoot() {
        PositionedNode<?> rootNode = new PositionedNode<>().full();
        rootNode.setNodeId("title-root");

        int groupHeight = BUTTON_HEIGHT * actions.size() + BUTTON_GAP * (actions.size() - 1);
        PositionedNode<?> group = new PositionedNode<>()
                .size(BUTTON_WIDTH, groupHeight)
                .right(RIGHT_MARGIN).alignY(0.5f)
                .columnGap(BUTTON_GAP);
        for (Action action : actions) {
            group.addChild(composeButton(action));
        }
        rootNode.addChild(group);
        return rootNode;
    }

    /**
     * Builds one button as its own glass frame with a ghost button inside, so the button brightens over the frame on
     * hover and focus while the frame keeps the panel fill and border.
     *
     * @param action the action the button shows and runs
     * @return the framed button
     */
    private RectNode composeButton(Action action) {
        RectNode frame = new RectNode()
                .setFillResolver(UiTheme::panelFill)
                .setBorderResolver(UiTheme::panelBorder)
                .setCornerRadius(BUTTON_RADIUS)
                .setBackdrop(true)
                .size(BUTTON_WIDTH, BUTTON_HEIGHT);
        ButtonNode node = new ButtonNode(() -> translator.translate(action.translationKey()))
                .setVariant(ButtonNode.ButtonVariant.GHOST)
                .setLeftIcon(action.icon())
                .setRightIcon(ModUiTextures.CHEVRON_RIGHT.texture())
                .setIconSize(ICON_SIZE)
                .setHorizontalPadding(BUTTON_PADDING)
                .setCornerRadius(BUTTON_RADIUS)
                .setOnPress(action.onClick())
                .full();
        node.setNodeId(action.id());
        frame.addChild(node);
        return frame;
    }

    /**
     * Lays out, hover-tracks and draws the overlay for one frame.
     *
     * @param canvas the bound canvas of the pause screen being drawn
     */
    public void render(GuiCanvas canvas) {
        float uiWidth = uiScale.screenWidth();
        float uiHeight = uiScale.screenHeight();
        float pointerX = uiScale.screenPointerX();
        float pointerY = uiScale.screenPointerY();

        if (renderer == null) {
            renderer = new AlumiteGuiRenderer(canvas, true, uiOverlays.getTextService());
        }
        renderer.rebind(canvas, true);
        renderer.beginFrame(uiWidth, uiHeight, uiScale.getWindow().guiScaledWidth(), uiScale.getWindow().guiScaledHeight());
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
     * @param press the pointer press, already placed in screen coordinates
     * @return true when the overlay consumed the press
     */
    public boolean mouseClicked(UiEvent.PointerPress press) {
        return host.dispatch(press);
    }

    /**
     * Releases the pressed button, which activates it when the pointer is still over it.
     *
     * @param release the pointer release, already placed in screen coordinates
     * @return true when the overlay consumed the release
     */
    public boolean mouseReleased(UiEvent.PointerRelease release) {
        return host.dispatch(release);
    }

    private record Action(String id, String translationKey, TextureRef icon, Runnable onClick) {}
}
