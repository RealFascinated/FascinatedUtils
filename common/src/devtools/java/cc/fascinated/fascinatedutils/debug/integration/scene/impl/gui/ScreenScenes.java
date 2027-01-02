package cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.gui.screens.impl.screenshot.ScreenshotScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.ModSettingsScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.SettingsTabType;
import cc.fascinated.fascinatedutils.gui.screens.impl.waypoint.CreateEditWaypointScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.waypoint.WaypointsScreen;
import cc.fascinated.fascinatedutils.platform.client.player.MinecraftPlayerActions;
import cc.fascinated.fascinatedutils.platform.client.player.MinecraftPlayerView;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.armor.ArmorModule;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

import java.util.List;

@RequiredArgsConstructor
public class ScreenScenes {
    private final BuildInfo buildInfo;
    private final Translator translator;
    private final ScreenContext screenContext;
    private final GuiScreens guiScreens;
    private final AlumiteRuntime runtime = AlumiteRuntime.INSTANCE;

    public List<ScreenScene> scenes() {
        return List.of(
                new ScreenScene("pause", "Vanilla pause menu with the mod's buttons and actions overlay", () -> new PauseScreen(true)),
                settings("settings", "Mod settings screen", SettingsTabType.MODULES, null),
                settings("settings_detail", "Module settings page", SettingsTabType.MODULES, ArmorModule.class),
                settings("settings_profiles", "Profiles tab", SettingsTabType.PROFILES, null),
                settings("settings_global", "Global settings tab", SettingsTabType.SETTINGS, null),
                new ScreenScene("disconnect", "Vanilla disconnect screen with a non-English reason, so a translation re-lays it out", () -> new DisconnectedScreen(
                        new TitleScreen(), Component.literal("Disconnected"), Component.literal("Integrationstest: Verbindung vom Server getrennt"))),
                new ScreenScene("hud_editor", "HUD editor with every panel", () -> {
                    runtime.getHudManager().markEditModeActive();
                    return guiScreens.hostStandalone(runtime.getHudManager().createEditorScreen());
                }, () -> runtime.getHudManager().clearEditModeAfterEditorRemoved()),
                new ScreenScene("screenshots", "Screenshot gallery", () -> guiScreens.hostStandalone(new ScreenshotScreen(screenContext, translator))),
                new ChatScene(),
                new ScreenScene("waypoints", "Waypoint list", () -> guiScreens.hostStandalone(new WaypointsScreen(
                        screenContext, translator, runtime.getWaypointRepository(), new MinecraftPlayerView(), new MinecraftPlayerActions()))),
                new ScreenScene("waypoint_edit", "Create waypoint form", () -> guiScreens.hostStandalone(new CreateEditWaypointScreen(
                        screenContext, translator, runtime.getWaypointRepository(), new MinecraftPlayerView(), CreateEditWaypointScreen.Type.CREATE, null))),
                new ScreenScene("select_world", "Vanilla world list with world sizes", () -> new SelectWorldScreen(new TitleScreen())).atTitleMenu(),
                new ScreenScene("title", "Vanilla title screen with the mod's additions", TitleScreen::new).atTitleMenu()
        );
    }

    private ScreenScene settings(String name, String description, SettingsTabType tab, Class<? extends Module> moduleType) {
        return new ScreenScene(name, description, () -> {
            Module module = moduleType == null ? null : ModuleRegistry.INSTANCE.getModule(moduleType).orElseThrow();
            ModSettingsScreen.rememberTab(tab);
            return guiScreens.hostStandalone(new ModSettingsScreen(screenContext, translator, buildInfo, module, runtime.getHudManager(), runtime.getSettings()));
        });
    }
}
