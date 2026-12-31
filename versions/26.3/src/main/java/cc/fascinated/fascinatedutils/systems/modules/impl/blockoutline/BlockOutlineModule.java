package cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.ColorSetting;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.renderer.world.FascinatedWorldRenderTypes;
import cc.fascinated.fascinatedutils.renderer.world.WorldBoxFaces;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import lombok.Getter;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

@Getter
public class BlockOutlineModule extends Module {
    private static final PerfProbe.Section RENDER_SECTION = PerfProbe.INSTANCE.section("blockoutline.render");

    private final ColorSetting outlineColor = ColorSetting.builder().id("outline_color").defaultValue(new SettingColor(255, 255, 255, 255)).build();

    private final BooleanSetting showOutline = BooleanSetting.builder().id("show_outline").defaultValue(true).build();

    private final ColorSetting blockColor = ColorSetting.builder().id("block_color").defaultValue(new SettingColor(255, 255, 255, 80)).build();

    private final BooleanSetting showBlockColor = BooleanSetting.builder().id("show_block_color").defaultValue(false).build();

    public BlockOutlineModule(Translator translator) {
        super(translator, ModuleId.BLOCK_OUTLINE, "Block Outline", ModuleCategory.GENERAL);
        showOutline.addSubSetting(outlineColor);
        showBlockColor.addSubSetting(blockColor);
        addSetting(showOutline);
        addSetting(showBlockColor);
        addSetting(outlineColor);
        addSetting(blockColor);
    }

    /**
     * Fills the outline shape with the block color as the vanilla outline is about to be submitted.
     *
     * @param context      the render context of the current level pass
     * @param outlineState the outline being submitted, or {@code null} when no block is targeted
     * @return {@code true} so the vanilla outline still submits
     */
    public static boolean onBeforeBlockOutline(LevelRenderContext context, @Nullable BlockOutlineRenderState outlineState) {
        if (outlineState != null) {
            submitBlockBox(context, outlineState);
        }
        return true;
    }

    private static void submitBlockBox(LevelRenderContext context, BlockOutlineRenderState outlineState) {
        long start = RENDER_SECTION.begin();
        try {
            Optional<BlockOutlineModule> moduleOptional = ModuleRegistry.INSTANCE.getModule(BlockOutlineModule.class);
            if (moduleOptional.isEmpty() || !moduleOptional.get().isEnabled() || !moduleOptional.get().getShowBlockColor().isEnabled()) {
                return;
            }

            BlockOutlineModule module = moduleOptional.get();
            Vec3 cameraPos = context.levelState().cameraRenderState.pos;
            BlockPos blockPos = outlineState.pos();
            AABB bounds = outlineState.shape().bounds();

            float minX = (float) (bounds.minX + blockPos.getX() - cameraPos.x);
            float minY = (float) (bounds.minY + blockPos.getY() - cameraPos.y);
            float minZ = (float) (bounds.minZ + blockPos.getZ() - cameraPos.z);
            float maxX = (float) (bounds.maxX + blockPos.getX() - cameraPos.x);
            float maxY = (float) (bounds.maxY + blockPos.getY() - cameraPos.y);
            float maxZ = (float) (bounds.maxZ + blockPos.getZ() - cameraPos.z);

            int argb = module.getBlockColor().getResolvedArgb();

            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), FascinatedWorldRenderTypes.WORLD_BEAM, (pose, consumer) -> WorldBoxFaces.emitBoxFaces(consumer, pose, minX, minY, minZ, maxX, maxY, maxZ, argb, true));
        } finally {
            RENDER_SECTION.end(start);
        }
    }
}
