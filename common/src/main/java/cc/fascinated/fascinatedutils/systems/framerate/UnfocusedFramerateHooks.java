package cc.fascinated.fascinatedutils.systems.framerate;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;

/**
 * Limits the framerate while the game window is in the background. The framerate limit mixin only hooks the vanilla
 * limit and delegates here.
 */
public class UnfocusedFramerateHooks {
    /**
     * Applies the unfocused limit to the limit vanilla chose, never raising it.
     *
     * @param vanillaLimit the limit vanilla chose for this frame
     * @return the lower of the two limits while the cap applies, otherwise the vanilla limit
     */
    public int capFramerateLimit(int vanillaLimit) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isWindowActive() || isLoading(minecraft)) {
            return vanillaLimit;
        }
        Settings settings = AlumiteRuntime.INSTANCE.getSettings();
        if (!settings.getUnfocusedFpsCap().isEnabled()) {
            return vanillaLimit;
        }
        return Math.min(vanillaLimit, settings.getUnfocusedFpsLimit().getValue().intValue());
    }

    /**
     * Whether the game is in a menu without a world, or loading one. Loading handles packets, main-thread tasks and
     * chunk uploads once per frame, so a low limit would slow it down.
     *
     * @param minecraft the running client
     * @return true while no world is ready to play
     */
    private boolean isLoading(Minecraft minecraft) {
        return minecraft.level == null || ClientAccess.hasOverlay() || GuiScreens.currentScreen() instanceof LevelLoadingScreen;
    }
}
