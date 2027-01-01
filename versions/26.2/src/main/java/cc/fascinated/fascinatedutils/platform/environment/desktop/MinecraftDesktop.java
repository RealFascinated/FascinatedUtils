package cc.fascinated.fascinatedutils.platform.environment.desktop;

import net.minecraft.util.Util;

import java.nio.file.Path;

/**
 * Opens a path through the {@code Util} platform helper of Minecraft 1.21.11 through 26.2.
 */
public class MinecraftDesktop extends AbstractMinecraftDesktop {
    @Override
    protected void openNativePath(Path directory) {
        Util.getPlatform().openPath(directory);
    }
}
