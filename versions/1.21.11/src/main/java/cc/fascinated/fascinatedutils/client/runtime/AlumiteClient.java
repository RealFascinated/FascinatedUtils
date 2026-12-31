package cc.fascinated.fascinatedutils.client.runtime;

import cc.fascinated.fascinatedutils.platform.capability.Minecraft1211PlatformCapabilities;
import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import cc.fascinated.fascinatedutils.renderer.world.FascinatedWorldRenderTypes;
import cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline.BlockOutlineSubmitter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

/**
 * Fabric client entrypoint for the 1.21.11 target. Fabric Loader constructs it; the shared {@link AlumiteBootstrap} does the
 * work and calls back into this class for the parts that differ between game versions.
 */
public class AlumiteClient implements ClientModInitializer, VersionHooks {
    /**
     * Starts the shared client bootstrap with this version's hooks.
     */
    @Override
    public void onInitializeClient() {
        new AlumiteBootstrap(this).initialize();
    }

    /**
     * Returns the capabilities of the 1.21.11 game version.
     *
     * @return the capabilities that gate settings and features on this version
     */
    @Override
    public PlatformCapabilities capabilities() {
        return new Minecraft1211PlatformCapabilities();
    }

    /**
     * Registers the reload listener as an after-vanilla reloader, so it runs once the game's own reloaders have applied.
     *
     * @param listenerId the identifier the listener is registered under
     * @param reload     the work to run after the reload has been applied
     */
    @Override
    public void registerReloadListener(Identifier listenerId, Runnable reload) {
        ResourceLoader resourceLoader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        resourceLoader.registerReloader(listenerId, (sharedState, prepareExecutor, barrier, applyExecutor) -> barrier.wait(null).thenRunAsync(reload, applyExecutor));
        resourceLoader.addReloaderOrdering(ResourceReloaderKeys.AFTER_VANILLA, listenerId);
    }

    /**
     * Registers the Iris world render pipeline and the block outline submitter on the world render events of this game version.
     */
    @Override
    public void registerWorldRender() {
        FascinatedWorldRenderTypes.registerWithIris();
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register(BlockOutlineSubmitter::onBeforeBlockOutline);
    }
}
