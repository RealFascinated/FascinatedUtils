package cc.fascinated.fascinatedutils.platform.environment;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Describes the filesystem locations of the running installation.
 *
 * @param gameDirectory the game directory
 * @param dataDirectory the mod data directory
 * @param jarPath the installed mod jar path when available
 */
public record ModInstall(Path gameDirectory, Path dataDirectory, Optional<Path> jarPath) {
}
