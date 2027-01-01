package cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui;

import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.Supplier;

/**
 * Keeps one screen open over the world for the scene. One instance per screen, registered in
 * {@code SceneRegistry}.
 */
public class ScreenScene extends Scene {
    public static final String ID_PREFIX = "screen.";
    private final Supplier<Screen> screenFactory;
    private final Runnable onClose;
    private boolean titleMenu;

    public ScreenScene(String name, String description, Supplier<Screen> screenFactory, Runnable onClose) {
        super(ID_PREFIX + name, description);
        this.screenFactory = screenFactory;
        this.onClose = onClose;
    }

    public ScreenScene(String name, String description, Supplier<Screen> screenFactory) {
        this(name, description, screenFactory, () -> {
        });
    }

    ScreenScene atTitleMenu() {
        titleMenu = true;
        return this;
    }

    @Override
    public boolean requiresTitleMenu() {
        return titleMenu;
    }

    @Override
    public void setup(SceneContext context) {
        context.getScreens().open(screenFactory.get());
    }

    @Override
    public void teardown(SceneContext context) {
        onClose.run();
    }
}
