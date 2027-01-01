package cc.fascinated.fascinatedutils.platform.gui.screen;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.platform.input.text.Clipboard;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.platform.input.text.TextInput;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Mod and native screen navigation shared by every Minecraft version. Each version's {@code GuiScreens} extends this
 * class, reads the screen the game shows through {@link #visibleScreen}, and keeps the static accessors other code calls.
 */
public abstract class AbstractGuiScreens implements Screens, TextInput {
    private final UiScale scale;
    private final MinecraftInput input;
    private final MinecraftTextService textService;
    private final TextInput textInput;

    /**
     * Creates the navigation for one client.
     *
     * @param scale the UI scale that hosted mod screens are laid out with
     * @param input the vanilla input translator used by hosted mod screens
     * @param textService the text service used by hosted mod screens
     * @param textInput the text input and clipboard access
     */
    protected AbstractGuiScreens(UiScale scale, MinecraftInput input, MinecraftTextService textService, TextInput textInput) {
        this.scale = scale;
        this.input = input;
        this.textService = textService;
        this.textInput = textInput;
    }

    @Override
    public void open(UiScreen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        if (screen.retainsPreviousScreen()) {
            openNative(new HostScreen(screen, visibleScreen(), scale, input, textService));
        } else {
            openNative(hostStandalone(screen));
        }
    }

    @Override
    public void close(UiScreen screen) {
        if (visibleScreen() instanceof HostScreen host && host.getUiScreen() == screen) {
            if (screen.retainsPreviousScreen() && host.getPreviousScreen() != null) {
                openNative(host.getPreviousScreen());
            } else {
                closeNative();
            }
        }
    }

    @Override
    public boolean isOpen(Class<? extends UiScreen> type) {
        return visibleScreen() instanceof HostScreen host && type.isInstance(host.getUiScreen());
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

    /**
     * Returns the screen the game currently shows, whether it is a mod screen or a vanilla one.
     *
     * @return the current screen, or null when the game shows none
     */
    protected abstract Screen visibleScreen();
}
