package cc.fascinated.fascinatedutils.client.runtime;

import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import net.minecraft.resources.Identifier;

/**
 * The parts of the client bootstrap that differ between Minecraft versions. Each version's entrypoint implements this
 * interface and passes itself to {@link AlumiteBootstrap}.
 */
public interface VersionHooks {
    /**
     * Returns the platform capabilities of this game version.
     *
     * @return the capabilities that gate settings and features on this version
     */
    PlatformCapabilities capabilities();

    /**
     * Registers a resource reload listener that runs the given work on the apply executor after each resource reload.
     *
     * @param listenerId the identifier the listener is registered under
     * @param reload     the work to run after the reload has been applied
     */
    void registerReloadListener(Identifier listenerId, Runnable reload);

    /**
     * Registers the world render hooks: the block outline submitter and, where this version supports it, the Iris world
     * render types.
     */
    void registerWorldRender();
}
