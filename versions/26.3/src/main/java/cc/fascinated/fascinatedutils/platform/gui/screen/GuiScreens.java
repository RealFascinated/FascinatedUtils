package cc.fascinated.fascinatedutils.platform.gui.screen;

import cc.fascinated.fascinatedutils.gui.core.UiScale;
import cc.fascinated.fascinatedutils.platform.gui.Screens;
import cc.fascinated.fascinatedutils.platform.gui.UiScreen;
import cc.fascinated.fascinatedutils.platform.input.Clipboard;
import cc.fascinated.fascinatedutils.platform.input.MinecraftInput;
import cc.fascinated.fascinatedutils.platform.input.TextInput;
import cc.fascinated.fascinatedutils.renderer.text.MinecraftTextService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Implements mod and native screen navigation for versions that own the current screen in Gui.
 */
public class GuiScreens implements Screens, TextInput {
    private final UiScale scale;
    private final MinecraftInput input;
    private final MinecraftTextService textService;
    private final TextInput textInput;

    public GuiScreens(UiScale scale, MinecraftInput input, MinecraftTextService textService, TextInput textInput) {
        this.scale = scale;
        this.input = input;
        this.textService = textService;
        this.textInput = textInput;
    }

    @Override
    public void open(UiScreen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        if (screen.retainsPreviousScreen()) {
            openNative(new HostScreen(screen, minecraft.gui.screen(), scale, input, textService));
        } else {
            openNative(hostStandalone(screen));
        }
    }

    @Override
    public void close(UiScreen screen) {
        if (Minecraft.getInstance().gui.screen() instanceof HostScreen host && host.getUiScreen() == screen) {
            if (screen.retainsPreviousScreen() && host.getPreviousScreen() != null) {
                openNative(host.getPreviousScreen());
            } else {
                closeNative();
            }
        }
    }

    @Override
    public boolean isOpen(Class<? extends UiScreen> type) {
        return Minecraft.getInstance().gui.screen() instanceof HostScreen host && type.isInstance(host.getUiScreen());
    }

    @Override
    public void setTextInputActive(Object owner, boolean active) {
        textInput.setTextInputActive(owner, active);
    }

    @Override
    public Clipboard clipboard() {
        return textInput.clipboard();
    }

    @Override
    public boolean isShortcutDown(int modifiers) {
        return textInput.isShortcutDown(modifiers);
    }

    /**
     * Creates a host without a return destination for perf scenes and tests that open mod screens outside game navigation.
     *
     * @param screen the mod screen under measurement
     * @return a new standalone host
     */
    public HostScreen hostStandalone(UiScreen screen) {
        return new HostScreen(screen, null, scale, input, textService);
    }

    public void openNative(Screen screen) {
        HostScreen.setCurrent(Minecraft.getInstance(), screen);
    }

    public void closeNative() {
        HostScreen.setCurrent(Minecraft.getInstance(), null);
    }
}
