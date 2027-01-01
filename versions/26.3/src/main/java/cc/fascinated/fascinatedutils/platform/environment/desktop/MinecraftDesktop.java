package cc.fascinated.fascinatedutils.platform.environment.desktop;

import com.mojang.blaze3d.Blaze3D;

import java.nio.file.Path;

/**
 * Opens a path through the {@code Blaze3D} helper of Minecraft 26.3 and later.
 */
public class MinecraftDesktop extends AbstractMinecraftDesktop {
    @Override
    protected void openNativePath(Path directory) {
        Blaze3D.openPath(directory);
    }
}
