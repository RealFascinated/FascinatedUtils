package cc.fascinated.fascinatedutils.platform.environment.desktop;

import net.minecraft.util.Util;

import java.nio.file.Path;

/**
 * Opens folders with the operating system's file manager through the vanilla helper.
 */
public class MinecraftDesktop implements Desktop {

    @Override
    public void openFolder(Path directory) {
        Util.getPlatform().openPath(directory);
    }
}
