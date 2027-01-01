package cc.fascinated.fascinatedutils.debug.integration.helpers.gui;

import cc.fascinated.fascinatedutils.debug.integration.run.steps.SceneSteps;
import cc.fascinated.fascinatedutils.debug.integration.run.version.IntegrationVersionCalls;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.platform.gui.screen.HostScreen;
import cc.fascinated.fascinatedutils.platform.gui.screen.UiScreen;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

@RequiredArgsConstructor
public class ScreenDriver {
    private final SceneSteps steps;
    private final ClientInput input;
    private Screen expected;
    private Class<? extends Screen> replacement;
    private boolean rendered;

    public void open(Screen screen) {
        GuiScreens.setCurrentScreen(screen);
        track(screen);
    }

    public void allowReplacement(Class<? extends Screen> screenType) {
        replacement = screenType;
    }

    private void track(Screen screen) {
        expected = screen;
        rendered = false;
        IntegrationVersionCalls.INSTANCE.onScreenFrame(screen, () -> rendered = expected == screen);
    }

    /**
     * Queues a key press, waits for the requested mod screen to render, then dismisses it through Escape.
     *
     * @param mappingName the registered Minecraft key mapping
     * @param screenType the mod screen the binding should open
     */
    public void checkBinding(String mappingName, Class<? extends UiScreen> screenType) {
        steps.run(() -> input.press(mappingName));
        steps.await(screenType.getSimpleName() + " via " + mappingName, () -> {
            Screen current = GuiScreens.currentScreen();
            if (current == null) {
                return false;
            }
            if (!(current instanceof HostScreen host) || !screenType.isInstance(host.getUiScreen())) {
                throw new AssertionError("Expected " + screenType.getSimpleName() + " via " + mappingName + ", got " + current);
            }
            track(current);
            return true;
        });
        steps.await(screenType.getSimpleName() + " to render", () -> rendered);
        steps.run(() -> {
            if (!expected.keyPressed(IntegrationVersionCalls.INSTANCE.escapeKey()) || GuiScreens.currentScreen() != null) {
                throw new AssertionError("Escape did not dismiss " + screenType.getSimpleName());
            }
            expected = null;
        });
    }

    public EditBox focusTextField(String translationKey) {
        Component label = Component.translatable(translationKey);
        EditBox field = expected.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast)
                .filter(box -> box.getMessage().equals(label)).findFirst()
                .orElseThrow(() -> new AssertionError("Missing text field " + translationKey));
        input.click(expected, field.getX() + 2, field.getY() + 2);
        if (!field.isFocused()) {
            throw new AssertionError("Click did not focus " + translationKey);
        }
        return field;
    }

    public boolean ownsScreen() {
        return expected != null;
    }

    public void verifyScreen() {
        Screen current = GuiScreens.currentScreen();
        if (replacement != null && replacement.isInstance(current)) {
            track(current);
            replacement = null;
        }
        if (expected != null && current != expected) {
            throw new AssertionError("Screen closed or changed unexpectedly: " + expected.getClass().getSimpleName());
        }
    }

    public void verifyFrame() {
        if (expected != null && !rendered) {
            throw new AssertionError("No frame rendered for " + expected.getClass().getSimpleName());
        }
    }

    public void close() {
        if (expected != null) {
            expected = null;
            GuiScreens.setCurrentScreen(null);
        }
    }
}
