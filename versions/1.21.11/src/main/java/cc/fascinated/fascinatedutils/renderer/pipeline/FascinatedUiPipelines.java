package cc.fascinated.fascinatedutils.renderer.pipeline;

import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import lombok.experimental.UtilityClass;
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
    public static final VertexFormat ROUNDED_RECT_FORMAT = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("UV0", VertexFormatElement.UV0)
            .add("Color", VertexFormatElement.COLOR)
            .add("UV1", VertexFormatElement.UV1)
            .add("UV2", VertexFormatElement.UV2)
            .build();

    /**
     * Shader define that selects the pre-26.2 {@code DynamicTransforms} block order (color modulator before the texture
     * matrix) in the rounded-rect shader.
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

    /**
     * Builds a rounded-rect pipeline with translucent blending and no culling.
     *
     * @param pipelinePath the pipeline path under the mod namespace
     * @param textured     whether the pipeline samples {@code Sampler0}
     * @return the built pipeline
     */
    private static RenderPipeline register(String pipelinePath, boolean textured) {
        // Declares the same uniform blocks as vanilla's private MATRICES_PROJECTION_SNIPPET; without them the
        // projection never reaches the shader and every rounded shape is discarded.
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withLocation(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, pipelinePath))
                .withVertexShader(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, "core/fui_rounded_rect"))
                .withFragmentShader(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, "core/fui_rounded_rect"))
                .withVertexFormat(ROUNDED_RECT_FORMAT, VertexFormat.Mode.QUADS)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withCull(false)
                .withBlend(BlendFunction.TRANSLUCENT)
                .withShaderDefine(LEGACY_DYNAMIC_TRANSFORMS_DEFINE);
        if (textured) {
            builder.withShaderDefine("TEXTURED").withSampler("Sampler0");
        }
        return builder.build();
    }
}
