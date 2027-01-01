package cc.fascinated.fascinatedutils.platform.gui.screen;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import lombok.Getter;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Version-independent part of the host screen that adapts a mod screen to the native screen lifecycle. Each version
 * extends it to add the draw context binding and the vanilla screen switch.
 */
public abstract class AbstractHostScreen extends Screen {
    @Getter
    private final UiScreen uiScreen;
    @Getter
    private final @Nullable Screen previousScreen;
    private final UiScale scale;
    private final MinecraftInput input;
    private final Renderer2D canvas;
    private final AlumiteGuiRenderer renderer;

    /**
     * Creates the host for one mod screen.
     *
     * @param uiScreen the mod screen hosted by this native screen
     * @param title the native title shown by the screen
     * @param previousScreen the native screen to return to when this screen closes
     * @param scale the mapping from native pointer coordinates to UI coordinates
     * @param input the input translator for pointer and keyboard events
     * @param textService the text service used by the canvas
     */
    protected AbstractHostScreen(UiScreen uiScreen, Component title, @Nullable Screen previousScreen, UiScale scale, MinecraftInput input, MinecraftTextService textService) {
        super(title);
        this.uiScreen = uiScreen;
        this.previousScreen = previousScreen;
        this.scale = scale;
        this.input = input;
        this.canvas = new Renderer2D(textService);
        this.renderer = new AlumiteGuiRenderer(canvas, true, textService);
    }

    /**
     * Returns the canvas whose draw context the version subclass rebinds before painting.
     *
     * @return the canvas used by this screen
     */
    protected final Renderer2D canvas() {
        return canvas;
    }

    /**
     * Paints the hosted mod screen onto the already bound canvas.
     *
     * @param deltaSeconds the elapsed real time in seconds
     */
    protected final void paintUi(float deltaSeconds) {
        renderer.rebind(canvas, true);
        uiScreen.render(renderer, deltaSeconds);
    }

    @Override
    protected void init() {
        uiScreen.onOpen();
    }

    @Override
    public void tick() {
        uiScreen.tick();
    }

    @Override
    public boolean isPauseScreen() {
        return uiScreen.pausesGame();
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public void removed() {
        super.removed();
        uiScreen.removed();
    }

    private float canvasPointerX() {
        return uiScreen.usesHudCanvas() ? scale.uiPointerX() : scale.screenPointerX();
    }

    private float canvasPointerY() {
        return uiScreen.usesHudCanvas() ? scale.uiPointerY() : scale.screenPointerY();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        float pointerX = canvasPointerX();
        float pointerY = canvasPointerY();
        boolean routed = uiScreen.dispatch(input.pointerPress(pointerX, pointerY, event.button()));
        return routed || super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        float pointerX = canvasPointerX();
        float pointerY = canvasPointerY();
        boolean routed = uiScreen.dispatch(input.pointerRelease(pointerX, pointerY, event.button()));
        return routed || super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        float pointerX = canvasPointerX();
        float pointerY = canvasPointerY();
        boolean routed = uiScreen.dispatch(new UiEvent.PointerMove(pointerX, pointerY));
        return routed || super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        boolean routed = uiScreen.dispatch(new UiEvent.PointerScroll(canvasPointerX(), canvasPointerY(), (float) verticalAmount));
        return routed || super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return uiScreen.dispatch(input.keyPress(event)) || super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int codePoint = event.codepoint();
        return (codePoint >= 0 && uiScreen.dispatch(new UiEvent.CharType(codePoint))) || super.charTyped(event);
    }
}
