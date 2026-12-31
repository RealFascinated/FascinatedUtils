package cc.fascinated.fascinatedutils.platform.gui.screen;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.platform.input.text.TextInput;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Screen navigation for Minecraft 1.21.11, which keeps the current screen on the Minecraft instance.
 */
public class GuiScreens extends AbstractGuiScreens {
    public GuiScreens(UiScale scale, MinecraftInput input, MinecraftTextService textService, TextInput textInput) {
        super(scale, input, textService, textInput);
    }

    /**
     * Returns the screen the game currently shows, whether it is a mod screen or a vanilla one.
     *
     * @return the current screen, or null when the game shows none
     */
    public static Screen currentScreen() {
        return Minecraft.getInstance().screen;
    }

    /**
     * Shows a vanilla screen, or closes the current one when given null.
     *
     * @param screen the screen to show, or null to close the current screen
     */
    public static void setCurrentScreen(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    @Override
    protected Screen visibleScreen() {
        return currentScreen();
    }
}
