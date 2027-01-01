package cc.fascinated.fascinatedutils.platform.environment.desktop;

import java.nio.file.Path;

/**
 * Opens local directories in the system file manager.
 */
public interface Desktop {
    /**
     * Opens a directory.
     *
     * @param directory the directory to open
     */
    void openFolder(Path directory);
}
