package cc.fascinated.fascinatedutils.platform.environment.desktop;

import com.mojang.blaze3d.Blaze3D;

import java.nio.file.Path;

/**
 * Opens folders with the operating system's file manager through the vanilla helper.
 */
public class MinecraftDesktop implements Desktop {

    @Override
    public void openFolder(Path directory) {
        Blaze3D.openPath(directory);
    }
}
