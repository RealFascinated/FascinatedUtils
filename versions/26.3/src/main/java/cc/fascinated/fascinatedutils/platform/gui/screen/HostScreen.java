package cc.fascinated.fascinatedutils.platform.gui.screen;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.platform.gui.text.AdventureText;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/**
 * Adapts a mod screen to the native screen lifecycle and translates its input and rendering.
 */
public class HostScreen extends AbstractHostScreen {

    HostScreen(UiScreen uiScreen, @Nullable Screen previousScreen, UiScale scale, MinecraftInput input, MinecraftTextService textService) {
        super(uiScreen, ((MinecraftTextLine) AdventureText.line(uiScreen.title())).getContents(), previousScreen, scale, input, textService);
    }

    static void setCurrent(Minecraft minecraft, @Nullable Screen screen) {
        minecraft.gui.setScreen(screen);
    }

    /**
     * Paints the screen into the game renderer's overlay pass.
     *
     * @param graphics the bound native draw context
     * @param deltaSeconds the elapsed real time in seconds
     */
    public void renderCustom(GuiGraphicsExtractor graphics, float deltaSeconds) {
        canvas().rebind(graphics);
        paintUi(deltaSeconds);
    }
}
