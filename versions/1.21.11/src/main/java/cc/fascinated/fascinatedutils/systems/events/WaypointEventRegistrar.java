package cc.fascinated.fascinatedutils.systems.events;

import cc.fascinated.fascinatedutils.renderer.world.FascinatedWorldRenderTypes;
import cc.fascinated.fascinatedutils.renderer.world.WorldBoxFaces;
import cc.fascinated.fascinatedutils.systems.modules.impl.waypoint.WaypointBeams;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import org.jspecify.annotations.Nullable;

/**
 * Submits the waypoint beams into the world render pass. The beam boxes come from {@link WaypointBeams}; this class
 * only binds them to the game's render context.
 */
public class WaypointEventRegistrar {
    private final WorldBoxSink beamSink = this::submitBeam;
    private @Nullable WorldRenderContext beamContext;

    /**
     * Subscribes the beam submission to the world render pass.
     */
    public void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(this::renderWaypointBeams);
    }

    /**
     * Submits one beam per visible waypoint, using the render context of the current pass.
     *
     * @param context the render context of this frame
     */
    private void renderWaypointBeams(WorldRenderContext context) {
        beamContext = context;
        WaypointBeams.submitBeams(beamContext.gameRenderer().getMainCamera().position(), beamSink);
        beamContext = null;
    }

    /**
     * Submits one beam box through the render context of the current pass.
     *
     * @param minX        the minimum x corner, relative to the camera
     * @param minY        the minimum y corner, relative to the camera
     * @param minZ        the minimum z corner, relative to the camera
     * @param maxX        the maximum x corner, relative to the camera
     * @param maxY        the maximum y corner, relative to the camera
     * @param maxZ        the maximum z corner, relative to the camera
     * @param beamArgb    the color of the beam faces
     * @param includeCaps whether the top and bottom faces are drawn
     */
    private void submitBeam(float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int beamArgb, boolean includeCaps) {
        WorldBoxFaces.emitBoxFaces(beamContext.consumers().getBuffer(FascinatedWorldRenderTypes.WORLD_BEAM), beamContext.matrices().last(), minX, minY, minZ, maxX, maxY, maxZ, beamArgb, includeCaps);
    }
}
