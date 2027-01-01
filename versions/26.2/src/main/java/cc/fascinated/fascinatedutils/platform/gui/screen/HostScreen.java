package cc.fascinated.fascinatedutils.platform.gui.screen;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.platform.gui.text.AdventureText;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.jspecify.annotations.Nullable;

/**
 * Adapts a mod screen to the native screen lifecycle and translates its input and rendering.
 */
public class HostScreen extends Screen {
    @Getter
    private final UiScreen uiScreen;
    @Getter
    private final @Nullable Screen previousScreen;
    private final UiScale scale;
    private final MinecraftInput input;
    private final Renderer2D canvas;
    private final AlumiteGuiRenderer renderer;

    HostScreen(UiScreen uiScreen, @Nullable Screen previousScreen, UiScale scale, MinecraftInput input, MinecraftTextService textService) {
        super(((MinecraftTextLine) AdventureText.line(uiScreen.title())).getContents());
        this.uiScreen = uiScreen;
        this.previousScreen = previousScreen;
        this.scale = scale;
        this.input = input;
        this.canvas = new Renderer2D(textService);
        this.renderer = new AlumiteGuiRenderer(canvas, true, textService);
    }

    static void setCurrent(Minecraft minecraft, @Nullable Screen screen) {
        minecraft.gui.setScreen(screen);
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
    protected void extractMenuBackground(GuiGraphicsExtractor graphics) {
        // Replaces vanilla's dark overlay so only Alumite's own panels tint the view. Something must still be drawn here:
        // the game skips the blur when its stratum is empty, and Alumite's panels are drawn in a later pass.
        graphics.fill(0, 0, width, height, 0);
    }

    @Override
    public void removed() {
        super.removed();
        uiScreen.removed();
    }

    /**
     * Paints the screen into the game renderer's overlay pass.
     *
     * @param graphics the bound native draw context
     * @param deltaSeconds the elapsed real time in seconds
     */
    public void renderCustom(GuiGraphicsExtractor graphics, float deltaSeconds) {
        canvas.rebind(graphics);
        renderer.rebind(canvas, true);
        uiScreen.render(renderer, deltaSeconds);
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
