package cc.fascinated.fascinatedutils.platform.environment.desktop;

import java.nio.file.Path;

/**
 * Opens folders with the operating system's file manager. The vanilla helper that does it moved between versions, so each
 * version supplies that one call through {@link #openNativePath(Path)}.
 */
public abstract class AbstractMinecraftDesktop implements Desktop {
    @Override
    public void openFolder(Path directory) {
        openNativePath(directory);
    }

    /**
     * Opens a path with the operating system's file manager through the vanilla helper of this version.
     *
     * @param directory the folder to open
     */
    protected abstract void openNativePath(Path directory);
}
