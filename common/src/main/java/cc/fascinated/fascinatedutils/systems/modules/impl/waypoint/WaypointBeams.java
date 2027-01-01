package cc.fascinated.fascinatedutils.systems.modules.impl.waypoint;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.events.WorldBoxSink;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.waypoint.Waypoint;
import lombok.experimental.UtilityClass;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * The game-independent part of the waypoint beams: which waypoints get a beam and the box each beam covers. Each game
 * version draws the boxes through its own render context.
 */
@UtilityClass
public class WaypointBeams {
    private static final PerfProbe.Section BEAMS = PerfProbe.INSTANCE.section("waypoints.beams");
    private static final int BEAM_TOP_Y = 320;
    private static final int BEAM_MAX_DISTANCE = 1000;
    private static final int BEAM_MAX_ALPHA = 160;
    private static final double BEAM_ALPHA_RAMP_DISTANCE = 100.0;

    /**
     * Works out one beam per visible waypoint in the current dimension, fading with distance from the player, and hands
     * each beam's box to the sink.
     *
     * @param cameraPos the position of the camera the beams are made relative to
     * @param sink      the game version's submission of each beam
     */
    public static void submitBeams(Vec3 cameraPos, WorldBoxSink sink) {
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

                sink.submit(minX, minY, minZ, maxX, maxY, maxZ, beamArgb, false);
            }
        } finally {
            BEAMS.end(start);
        }
    }
}
