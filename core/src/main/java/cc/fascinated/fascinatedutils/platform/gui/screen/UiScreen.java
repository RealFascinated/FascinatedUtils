package cc.fascinated.fascinatedutils.platform.gui.screen;

import cc.fascinated.fascinatedutils.gui.core.compose.UiHost;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.core.state.UiStateStore;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.text.TextInput;
import net.kyori.adventure.text.Component;

/**
 * Hosts a mod screen's composed content and handles its platform-independent lifecycle and events.
 */
public abstract class UiScreen {
    private final UiHost host = new UiHost();
    private boolean initialized;

    protected final ScreenContext context;
    protected final Screens screens;
    protected final UiScale scale;
    protected final TextInput textInput;
    protected final UiStateStore stateStore = host.stateStore();

    protected UiScreen(ScreenContext context) {
        this.context = context;
        this.screens = context.screens();
        this.scale = context.scale();
        this.textInput = context.textInput();
    }

    public abstract String titleKey();

    public Component title() {
        return Component.translatable(titleKey());
    }

    protected abstract UiNode composeContent();

    protected boolean recomposesEveryFrame() {
        return false;
    }

    public boolean usesHudCanvas() {
        return false;
    }

    public boolean pausesGame() {
        return false;
    }

    /**
     * Indicates whether opening this screen saves the current screen for a later return.
     *
     * @return whether to retain the previous screen
     */
    public boolean retainsPreviousScreen() {
        return true;
    }

    public void onOpen() {}

    public void tick() {}

    private void ensureInitialized() {
        if (initialized) {
            return;
        }

        host.setComposer(state -> {
            UiNode content = composeContent();
            if (content == null) {
                throw new IllegalStateException(getClass().getSimpleName() + ".composeContent() returned null");
            }
            PositionedNode<?> root = new PositionedNode<>().full();
            root.addChild(content);
            return root;
        });
        host.setRecomposeEveryFrame(recomposesEveryFrame());
        initialized = true;
    }

    public void render(AlumiteGuiRenderer renderer, float deltaSeconds) {
        ensureInitialized();
        float width = usesHudCanvas() ? scale.uiWidth() : scale.screenWidth();
        float height = usesHudCanvas() ? scale.uiHeight() : scale.screenHeight();
        float pointerX = usesHudCanvas() ? scale.uiPointerX() : scale.screenPointerX();
        float pointerY = usesHudCanvas() ? scale.uiPointerY() : scale.screenPointerY();
        WindowMetrics window = scale.getWindow();
        renderer.beginFrame(width, height, window.guiScaledWidth(), window.guiScaledHeight());
        host.layout(0, 0, Math.round(width), Math.round(height), renderer);
        host.dispatch(new UiEvent.PointerMove(pointerX, pointerY));
        host.render(renderer, deltaSeconds);
        renderer.endFrame();
    }

    public boolean dispatch(UiEvent event) {
        ensureInitialized();
        if (host.dispatch(event)) {
            return true;
        }
        if (event instanceof UiEvent.KeyPress press && press.key() == Key.ESCAPE) {
            onEscape(screens);
            return true;
        }
        return false;
    }

    public void onEscape(Screens screens) {
        screens.close(this);
    }

    public void onClose() {}

    /**
     * Unmounts the composed tree whenever the host is removed, including when a child screen opens over it. Scroll
     * offsets and state values are kept so returning to this screen restores them; a screen that is really closed is
     * discarded along with its state.
     */
    public void removed() {
        onClose();
        host.suspend();
        initialized = false;
    }
}
