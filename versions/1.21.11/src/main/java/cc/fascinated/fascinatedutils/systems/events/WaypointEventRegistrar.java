package cc.fascinated.fascinatedutils.systems.events;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.renderer.world.FascinatedWorldRenderTypes;
import cc.fascinated.fascinatedutils.renderer.world.WorldBoxFaces;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.waypoint.WaypointsModule;
import cc.fascinated.fascinatedutils.systems.waypoint.Waypoint;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Submits the beams of visible waypoints into the level's submit collection, so they draw with the other world geometry.
 */
public class WaypointEventRegistrar {
    private static final PerfProbe.Section BEAMS = PerfProbe.INSTANCE.section("waypoints.beams");
    private static final int BEAM_TOP_Y = 320;
    private static final int BEAM_MAX_DISTANCE = 1000;
    private static final int BEAM_MAX_ALPHA = 160;
    private static final double BEAM_ALPHA_RAMP_DISTANCE = 100.0;

    /**
     * Subscribes the beam submission to the level's collect-submits stage.
     */
    public void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(this::renderWaypointBeams);
    }

    /**
     * Submits one beam per visible waypoint in the current dimension, fading with distance from the player.
     *
     * @param context the level render context of this frame
     */
    private void renderWaypointBeams(WorldRenderContext context) {
        long start = BEAMS.begin();
        try {
            Optional<WaypointsModule> opt = ModuleRegistry.INSTANCE.getModule(WaypointsModule.class);
            if (opt.isEmpty() || !opt.get().isEnabled() || !opt.get().getShowBeam().isEnabled()) {
                return;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null || minecraft.player == null) {
                return;
            }

            String dimension = minecraft.level.dimension().identifier().toString();
            List<Waypoint> waypoints = AlumiteRuntime.INSTANCE.getWaypointRepository().getForCurrentWorldKey();
            if (waypoints.isEmpty()) {
                return;
            }

            Vec3 cameraPos = context.gameRenderer().getMainCamera().position();
            double playerX = minecraft.player.getX();
            double playerZ = minecraft.player.getZ();

            for (Waypoint waypoint : waypoints) {
                if (!waypoint.isVisible() || !waypoint.isShowBeam() || !waypoint.getDimension().equals(dimension)) {
                    continue;
                }

                double beamDistX = playerX - waypoint.getX();
                double beamDistZ = playerZ - waypoint.getZ();
                double beamDist = Math.sqrt(beamDistX * beamDistX + beamDistZ * beamDistZ);
                if (beamDist <= 0 || beamDist > BEAM_MAX_DISTANCE) {
                    continue;
                }
                int beamAlpha = (int) Math.min(BEAM_MAX_ALPHA, BEAM_MAX_ALPHA * (beamDist / BEAM_ALPHA_RAMP_DISTANCE));
                if (beamAlpha <= 0) {
                    continue;
                }

                int argb = waypoint.getColor().getResolvedArgb();
                int beamArgb = (beamAlpha << 24) | (argb & 0xFFFFFF);

                float halfW = (float) Math.max(0.15, beamDist * 0.001);
                float wx = (float) (waypoint.getX() - cameraPos.x);
                float wz = (float) (waypoint.getZ() - cameraPos.z);
                float minX = wx - halfW;
                float maxX = wx + halfW;
                float minZ = wz - halfW;
                float maxZ = wz + halfW;
                float minY = (float) (waypoint.getY() - cameraPos.y);
                float maxY = (float) (BEAM_TOP_Y - cameraPos.y);

                VertexConsumer beamConsumer = context.consumers().getBuffer(FascinatedWorldRenderTypes.WORLD_BEAM);
                WorldBoxFaces.emitBoxFaces(beamConsumer, context.matrices().last(), minX, minY, minZ, maxX, maxY, maxZ, beamArgb, false);
            }
        } finally {
            BEAMS.end(start);
        }
    }
}
