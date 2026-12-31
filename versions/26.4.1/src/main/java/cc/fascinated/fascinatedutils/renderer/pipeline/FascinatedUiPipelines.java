package cc.fascinated.fascinatedutils.renderer.pipeline;

import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import lombok.experimental.UtilityClass;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

/**
 * Pipelines and vertex formats for the mod's custom GUI shapes on 26.4.1. Plain fills, gradients and glyph quads use the
 * vanilla {@link GuiPipeline#DEFAULT} and {@link GuiPipeline#TEXTURED} pipelines so they batch with vanilla elements;
 * only rounded rectangles need a custom shader. The custom pipelines are wrapped in {@link GuiPipeline} because the
 * GUI render state only accepts that type on 26.4.1.
 */
@UtilityClass
public class FascinatedUiPipelines {
    /**
     * Vertex layout of the rounded-rect shader. Every shape parameter travels in the vertex data so all rounded
     * rectangles share one pipeline and one texture setup and therefore one batch:
     * <ul>
     *     <li>{@code Position.z}: corner radius in local units (full float precision)</li>
     *     <li>{@code UV0}: vertex offset from the shape centre in local units</li>
     *     <li>{@code UV1}: shape half size in 1/8 local unit steps</li>
     *     <li>{@code UV2}: x is the corner mask, y is the ring stroke in 1/64 local unit steps</li>
     * </ul>
     */
    public static final VertexFormat ROUNDED_RECT_FORMAT = VertexFormat.builder(0).addAttribute(DefaultVertexFormat.POSITION_SEMANTIC_NAME, GpuFormat.RGB32_FLOAT).addAttribute(DefaultVertexFormat.UV0_SEMANTIC_NAME, GpuFormat.RG32_FLOAT).addAttribute(DefaultVertexFormat.COLOR_SEMANTIC_NAME, GpuFormat.RGBA8_UNORM).addAttribute(DefaultVertexFormat.UV1_SEMANTIC_NAME, GpuFormat.RG16_SINT).addAttribute(DefaultVertexFormat.UV2_SEMANTIC_NAME, GpuFormat.RG16_SINT).build();

    /**
     * Rounded fill or ring with per-vertex color (solid or vertical gradient).
     */
    public static final GuiPipeline ROUNDED_RECT = GuiPipeline.of(() -> register("pipeline/rounded_rect", false));

    /**
     * Rounded fill that also multiplies in {@code Sampler0}, sampled across the shape.
     */
    public static final GuiPipeline ROUNDED_RECT_TEXTURED = GuiPipeline.of(() -> register("pipeline/rounded_rect_textured", true));

    /**
     * Builds one rounded-rect render pipeline. Called lazily by {@link GuiPipeline} the first time it is drawn.
     *
     * @param pipelinePath the path under the mod namespace that names the pipeline
     * @param textured     whether the pipeline samples {@code Sampler0} across the shape
     * @return the built render pipeline
     */
    private static RenderPipeline register(String pipelinePath, boolean textured) {
        RenderPipeline.Builder builder = RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withLocation(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, pipelinePath)).withVertexShader(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, "core/fui_rounded_rect")).withFragmentShader(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, "core/fui_rounded_rect")).withVertexBinding(0, ROUNDED_RECT_FORMAT).withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(false).withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
        if (textured) {
            builder.withShaderDefine("TEXTURED").withBindGroupLayout(BindGroupLayouts.SAMPLER0);
        }
        return builder.build();
    }
}
