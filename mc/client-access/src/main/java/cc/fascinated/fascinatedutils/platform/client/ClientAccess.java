package cc.fascinated.fascinatedutils.platform.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Reads client state through the accessors of Minecraft 26.2 and later. The 26.1.2 variant in
 * {@code mc/client-access-minecraft} exposes the same methods, so shared code calls this class and never the vanilla
 * accessors that moved.
 */
public class ClientAccess {
    /**
     * Returns the camera that the world is currently rendered from.
     *
     * @return the main camera
     */
    public static Camera mainCamera() {
        return Minecraft.getInstance().gameRenderer.mainCamera();
    }

    /**
     * Whether a loading or progress overlay currently covers the game.
     *
     * @return true while an overlay is shown
     */
    public static boolean hasOverlay() {
        return Minecraft.getInstance().gui.overlay() != null;
    }

    /**
     * Returns the preset that a flat world is created with, which spans every dimension on this version.
     *
     * @return the flat world preset key
     */
    public static ResourceKey<WorldPreset> flatWorldPreset() {
        return WorldPresets.FLAT_ALL_DIMENSIONS;
    }
}
