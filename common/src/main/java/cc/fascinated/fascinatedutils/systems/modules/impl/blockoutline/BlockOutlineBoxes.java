package cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.events.WorldBoxSink;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import lombok.experimental.UtilityClass;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * The game-independent part of the block color fill: whether it is enabled and the box it covers for the targeted block.
 * Each game version draws the box through its own render context.
 */
@UtilityClass
public class BlockOutlineBoxes {
    private static final PerfProbe.Section RENDER_SECTION = PerfProbe.INSTANCE.section("blockoutline.render");

    /**
     * Whether the block color fill is enabled, so the targeted block's box should be submitted.
     *
     * @return true when the module and its block color setting are both enabled
     */
    public static boolean isFillEnabled() {
        Optional<BlockOutlineModule> moduleOptional = ModuleRegistry.INSTANCE.getModule(BlockOutlineModule.class);
        return moduleOptional.isPresent() && moduleOptional.get().isEnabled() && moduleOptional.get().getShowBlockColor().isEnabled();
    }

    /**
     * Works out the block color box for the targeted block, relative to the camera, and hands it to the sink. Callers
     * check {@link #isFillEnabled()} first.
     *
     * @param blockPos  the position of the targeted block
     * @param bounds    the outline shape bounds of the targeted block, relative to the block
     * @param cameraPos the position of the camera the box is made relative to
     * @param sink      the game version's submission of the box
     */
    public static void submitBlockBox(BlockPos blockPos, AABB bounds, Vec3 cameraPos, WorldBoxSink sink) {
        long start = RENDER_SECTION.begin();
        try {
            BlockOutlineModule module = ModuleRegistry.INSTANCE.getModule(BlockOutlineModule.class).orElseThrow();

            float minX = (float) (bounds.minX + blockPos.getX() - cameraPos.x);
            float minY = (float) (bounds.minY + blockPos.getY() - cameraPos.y);
            float minZ = (float) (bounds.minZ + blockPos.getZ() - cameraPos.z);
            float maxX = (float) (bounds.maxX + blockPos.getX() - cameraPos.x);
            float maxY = (float) (bounds.maxY + blockPos.getY() - cameraPos.y);
            float maxZ = (float) (bounds.maxZ + blockPos.getZ() - cameraPos.z);

            sink.submit(minX, minY, minZ, maxX, maxY, maxZ, module.getBlockColor().getResolvedArgb(), true);
        } finally {
            RENDER_SECTION.end(start);
        }
    }
}
