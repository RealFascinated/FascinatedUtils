package cc.fascinated.fascinatedutils.renderer.world;

import lombok.experimental.UtilityClass;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.api.v0.IrisProgram;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

@UtilityClass
public class FascinatedWorldRenderTypes {

    private static final RenderPipeline WORLD_BEAM_PIPELINE = RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.GLOBALS).withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withVertexShader("core/position_color").withFragmentShader("core/position_color").withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR).withPrimitiveTopology(PrimitiveTopology.QUADS).withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)).withCull(false).withLocation(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, "pipeline/world_beam")).build();

    /**
     * Iris-compatible replacement for {@code RenderTypes.debugFilledBox()}.
     *
     * <p>Uses a mod-namespaced pipeline so Iris does not attempt to override it with its own
     * shader programs, avoiding the "Missing program minecraft:pipeline/debug_filled_box"
     * error when shaders are active.
     */
    public static final RenderType WORLD_BEAM = RenderType.create("alumite_world_beam", RenderSetup.builder(WORLD_BEAM_PIPELINE).sortOnUpload().setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup());

    /**
     * Registers {@link #WORLD_BEAM_PIPELINE} with Iris so it is included in the override list
     * when a shader pack is active. No-op if Iris is not loaded.
     */
    public static void registerWithIris() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            return;
        }
        IrisApi.getInstance().assignPipeline(WORLD_BEAM_PIPELINE, IrisProgram.BASIC);
    }
}
