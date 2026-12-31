package cc.fascinated.fascinatedutils.client.runtime;

import cc.fascinated.fascinatedutils.platform.capability.MinecraftPlatformCapabilities;
import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import cc.fascinated.fascinatedutils.renderer.world.FascinatedWorldRenderTypes;
import cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline.BlockOutlineSubmitter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

/**
 * Fabric client entrypoint for the 26.x targets. Fabric Loader constructs it; the shared {@link AlumiteBootstrap} does the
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
     * Returns the capabilities of the 26.x game versions.
     *
     * @return the capabilities that gate settings and features on these versions
     */
    @Override
    public PlatformCapabilities capabilities() {
        return new MinecraftPlatformCapabilities();
    }

    /**
     * Registers the reload listener under the font and language reloaders, so it runs after both have applied.
     *
     * @param listenerId the identifier the listener is registered under
     * @param reload     the work to run after the reload has been applied
     */
    @Override
    public void registerReloadListener(Identifier listenerId, Runnable reload) {
        ResourceLoader resourceLoader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        resourceLoader.registerReloadListener(listenerId, (sharedState, prepareExecutor, barrier, applyExecutor) -> barrier.wait(null).thenRunAsync(reload, applyExecutor));
        resourceLoader.addListenerOrdering(ResourceReloaderKeys.Client.FONTS, listenerId);
        resourceLoader.addListenerOrdering(ResourceReloaderKeys.Client.LANGUAGES, listenerId);
    }

    /**
     * Registers the Iris world render types and the block outline submitter for the 26.x game versions.
     */
    @Override
    public void registerWorldRender() {
        FascinatedWorldRenderTypes.registerWithIris();
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register(BlockOutlineSubmitter::onBeforeBlockOutline);
    }
}
