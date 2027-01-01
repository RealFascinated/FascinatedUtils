package cc.fascinated.fascinatedutils.renderer.state.shape;

import cc.fascinated.fascinatedutils.renderer.pipeline.FascinatedUiPipelines;

import cc.fascinated.fascinatedutils.renderer.state.GuiBounds;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import cc.fascinated.fascinatedutils.renderer.geometry.shape.RoundedRectGeometry;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * A rounded rectangle, filled or as an outer ring, whose shape parameters are written into the vertex data laid out by
 * {@link FascinatedUiPipelines#ROUNDED_RECT_FORMAT}. All instances share one pipeline and texture setup so they batch.
 */
public class RoundedRectRenderState extends RoundedRectGeometry implements GuiElementRenderState {
    private final RenderPipeline pipeline;
    private final TextureSetup textureSetup;
    @Nullable
    private final ScreenRectangle scissorArea;
    @Nullable
    private final ScreenRectangle bounds;

    /**
     * Creates a rounded rectangle.
     *
     * @param pipeline     {@link FascinatedUiPipelines#ROUNDED_RECT} or {@link FascinatedUiPipelines#ROUNDED_RECT_TEXTURED}
     * @param textureSetup texture setup matching the pipeline
     * @param pose         immutable pose copy; shared between elements, never mutated
     * @param left         local left edge of the shape
     * @param top          local top edge of the shape
     * @param right        local right edge of the shape
     * @param bottom       local bottom edge of the shape
     * @param colorTop     packed ARGB at the top vertices
     * @param colorBottom  packed ARGB at the bottom vertices
     * @param cornerRadius corner radius in local units
     * @param cornerMask   which corners are rounded, see {@code RectCornerRoundMask}
     * @param ringStroke   ring thickness in local units, or 0 for a solid fill
     * @param scissorArea  active scissor in screen space, or null
     */
    public RoundedRectRenderState(RenderPipeline pipeline, TextureSetup textureSetup, Matrix3x2fc pose, float left, float top, float right, float bottom, int colorTop, int colorBottom, float cornerRadius, int cornerMask, float ringStroke, @Nullable ScreenRectangle scissorArea) {
        this(pipeline, textureSetup, pose, left, top, right, bottom, colorTop, colorBottom, cornerRadius, cornerMask, ringStroke, 0f, 0f, 1f, 1f, scissorArea);
    }

    /**
     * Creates a rounded rectangle that samples a sub-rectangle of its texture. The corner mask and ring stroke are
     * ignored by {@link FascinatedUiPipelines#ROUNDED_RECT_TEXTURED}, which always fills with all corners rounded.
     *
     * @param pipeline     {@link FascinatedUiPipelines#ROUNDED_RECT} or {@link FascinatedUiPipelines#ROUNDED_RECT_TEXTURED}
     * @param textureSetup texture setup matching the pipeline
     * @param pose         immutable pose copy; shared between elements, never mutated
     * @param left         local left edge of the shape
     * @param top          local top edge of the shape
     * @param right        local right edge of the shape
     * @param bottom       local bottom edge of the shape
     * @param colorTop     packed ARGB at the top vertices
     * @param colorBottom  packed ARGB at the bottom vertices
     * @param cornerRadius corner radius in local units
     * @param cornerMask   which corners are rounded, see {@code RectCornerRoundMask}
     * @param ringStroke   ring thickness in local units, or 0 for a solid fill
     * @param textureU0    texture u at the left edge, 0 to 1 across the full texture
     * @param textureV0    texture v at the top edge
     * @param textureU1    texture u at the right edge
     * @param textureV1    texture v at the bottom edge
     * @param scissorArea  active scissor in screen space, or null
     */
    public RoundedRectRenderState(RenderPipeline pipeline, TextureSetup textureSetup, Matrix3x2fc pose, float left, float top, float right, float bottom, int colorTop, int colorBottom, float cornerRadius, int cornerMask, float ringStroke, float textureU0, float textureV0, float textureU1, float textureV1, @Nullable ScreenRectangle scissorArea) {
        super(pose, left, top, right, bottom, colorTop, colorBottom, cornerRadius, cornerMask, ringStroke, textureU0, textureV0, textureU1, textureV1);
        this.pipeline = pipeline;
        this.textureSetup = textureSetup;
        this.scissorArea = scissorArea;
        this.bounds = GuiBounds.of(pose, left, top, right, bottom, scissorArea);
    }

    @Nullable
    @Override
    public ScreenRectangle bounds() {
        return bounds;
    }

    @Override
    protected boolean isTextured() {
        return pipeline == FascinatedUiPipelines.ROUNDED_RECT_TEXTURED;
    }

    @Override
    public RenderPipeline pipeline() {
        return pipeline;
    }

    @Override
    public TextureSetup textureSetup() {
        return textureSetup;
    }

    @Nullable
    @Override
    public ScreenRectangle scissorArea() {
        return scissorArea;
    }

    /**
     * Writes this shape's vertices. Declared here, not inherited from the geometry base, so the remapped 1.21.11 jar
     * binds the interface method to an implementation; an inherited method keeps its unmapped name and the call fails.
     *
     * @param buffer the target vertex buffer
     */
    @Override
    public void buildVertices(VertexConsumer buffer) {
        super.buildVertices(buffer);
    }
}
