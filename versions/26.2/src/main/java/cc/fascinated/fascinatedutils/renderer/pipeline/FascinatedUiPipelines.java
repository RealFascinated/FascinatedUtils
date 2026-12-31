package cc.fascinated.fascinatedutils.renderer.pipeline;

import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import lombok.experimental.UtilityClass;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

/**
 * Pipelines and vertex formats for the mod's custom GUI shapes. Plain fills, gradients and glyph quads use the vanilla
 * {@code RenderPipelines.GUI} and {@code RenderPipelines.GUI_TEXTURED} pipelines so they batch with vanilla elements;
 * only rounded rectangles need a custom shader.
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
     * Shader define that selects the 26.2 {@code DynamicTransforms} block order in the rounded-rect shader, where the
     * color modulator sits before the texture matrix.
     */
    private static final String LEGACY_DYNAMIC_TRANSFORMS_DEFINE = "FUI_DYNAMIC_TRANSFORMS_LEGACY_ORDER";

    /**
     * Rounded fill or ring with per-vertex color (solid or vertical gradient).
     */
    public static final RenderPipeline ROUNDED_RECT = register("pipeline/rounded_rect", false);

    /**
     * Rounded fill that also multiplies in {@code Sampler0}, sampled across the shape.
     */
    public static final RenderPipeline ROUNDED_RECT_TEXTURED = register("pipeline/rounded_rect_textured", true);

    private static RenderPipeline register(String pipelinePath, boolean textured) {
        RenderPipeline.Builder builder = RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withLocation(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, pipelinePath)).withVertexShader(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, "core/fui_rounded_rect")).withFragmentShader(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, "core/fui_rounded_rect")).withVertexBinding(0, ROUNDED_RECT_FORMAT).withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(false).withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).withShaderDefine(LEGACY_DYNAMIC_TRANSFORMS_DEFINE);
        if (textured) {
            builder.withShaderDefine("TEXTURED").withBindGroupLayout(BindGroupLayouts.SAMPLER0);
        }
        return builder.build();
    }
}
