package cc.fascinated.fascinatedutils.renderer.state.shape;

import cc.fascinated.fascinatedutils.renderer.state.GuiBounds;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import cc.fascinated.fascinatedutils.renderer.geometry.shape.FrameGeometry;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * A square-cornered rectangular border drawn as up to four non-overlapping quads in one element, so translucent borders
 * never double-blend at the corners.
 */
public class FrameRenderState extends FrameGeometry implements GuiElementRenderState {
    @Nullable
    private final ScreenRectangle scissorArea;
    @Nullable
    private final ScreenRectangle bounds;

    /**
     * Creates a border.
     *
     * @param pose        immutable pose copy; shared between elements, never mutated
     * @param left        local left edge of the outer rectangle
     * @param top         local top edge of the outer rectangle
     * @param right       local right edge of the outer rectangle
     * @param bottom      local bottom edge of the outer rectangle
     * @param thickness   border thickness in local units, at least one
     * @param color       packed ARGB color
     * @param scissorArea active scissor in screen space, or null
     */
    public FrameRenderState(Matrix3x2fc pose, int left, int top, int right, int bottom, int thickness, int color, @Nullable ScreenRectangle scissorArea) {
        super(pose, left, top, right, bottom, thickness, color);
        this.scissorArea = scissorArea;
        this.bounds = GuiBounds.of(pose, left, top, right, bottom, scissorArea);
    }

    @Nullable
    @Override
    public ScreenRectangle bounds() {
        return bounds;
    }

    @Override
    public RenderPipeline pipeline() {
        return RenderPipelines.GUI;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Nullable
    @Override
    public ScreenRectangle scissorArea() {
        return scissorArea;
    }

    /**
     * Writes this frame's vertices. Declared here, not inherited from the geometry base, so the remapped 1.21.11 jar
     * binds the interface method to an implementation; an inherited method keeps its unmapped name and the call fails.
     *
     * @param buffer the target vertex buffer
     */
    @Override
    public void buildVertices(VertexConsumer buffer) {
        super.buildVertices(buffer);
    }
}
