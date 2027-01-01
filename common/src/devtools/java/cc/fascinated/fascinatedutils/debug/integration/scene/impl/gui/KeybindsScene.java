package cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui;

import cc.fascinated.fascinatedutils.debug.integration.helpers.gui.ScreenDriver;
import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import cc.fascinated.fascinatedutils.gui.screens.impl.hudeditor.HudEditorScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.screenshot.ScreenshotScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.waypoint.WaypointsScreen;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.platform.input.binding.InputBinding;
import cc.fascinated.fascinatedutils.systems.config.ModConfig;
import cc.fascinated.fascinatedutils.systems.config.impl.profiles.ProfileRepository;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.waypoint.WaypointsModule;
import net.minecraft.client.KeyMapping;

import java.util.UUID;

public class KeybindsScene extends Scene {
    public static final String ID = "keybinds";
    private static final String WAYPOINTS_KEY = "key.alumite.waypoints_keybind";
    private static final InputBinding REBOUND = new InputBinding("key.keyboard.f8");

    public KeybindsScene() {
        super(ID, "Open and dismiss bound screens, then use a rebound waypoint key across profiles");
    }

    @Override
    public void setup(SceneContext context) {
        ScreenDriver screens = context.getScreens();
        screens.checkBinding("key.alumite.settings_keybind", HudEditorScreen.class);
        screens.checkBinding("key.alumite.screenshots_keybind", ScreenshotScreen.class);

        ProfileRepository profiles = ModConfig.profiles();
        UUID originalProfile = profiles.getActiveProfileId().orElseThrow();
        WaypointsModule waypoints = ModuleRegistry.INSTANCE.getModule(WaypointsModule.class).orElseThrow();
        InputBinding originalBinding = new InputBinding(KeyMapping.get(WAYPOINTS_KEY).saveString());
        context.getSteps().run(() -> {
            context.onCleanup(() -> waypoints.getWaypointsKeybind().applyBinding(originalBinding));
            waypoints.getWaypointsKeybind().applyBinding(REBOUND);
            context.onCleanup(() -> {
                if (!profiles.getActiveProfileId().orElseThrow().equals(originalProfile)) {
                    profiles.switchActiveProfile(originalProfile);
                }
            });
            switchProfile(profiles.createProfile("Integration").getProfileId());
            context.getInput().press(WAYPOINTS_KEY);
        });
        context.getSteps().run(() -> {
            if (GuiScreens.currentScreen() != null || waypoints.isEnabled()) {
                throw new AssertionError("Waypoints was active in the fresh profile");
            }
            switchProfile(originalProfile);
        });
        screens.checkBinding(WAYPOINTS_KEY, WaypointsScreen.class);
    }

    private void switchProfile(UUID profileId) {
        if (!ModConfig.profiles().switchActiveProfile(profileId)) {
            throw new AssertionError("Failed to switch to profile " + profileId);
        }
        if (!KeyMapping.get(WAYPOINTS_KEY).saveString().equals(REBOUND.name())) {
            throw new AssertionError("Switching profiles reset the global waypoint key");
        }
    }
}
