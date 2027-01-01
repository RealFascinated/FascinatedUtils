package cc.fascinated.fascinatedutils.renderer.state.shape;

import cc.fascinated.fascinatedutils.renderer.state.GuiBounds;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import cc.fascinated.fascinatedutils.renderer.geometry.shape.DottedOutlineGeometry;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * A dotted rectangle outline as one GUI element that emits every dot quad, instead of one element per dot.
 *
 * <p>The GUI render state checks each added element against the others in its layer, so hundreds of single-dot
 * elements per outline made adding them cost grow with the square of the dot count.
 */
public class DottedOutlineRenderState extends DottedOutlineGeometry implements GuiElementRenderState {
    @Nullable
    private final ScreenRectangle scissorArea;
    @Nullable
    private final ScreenRectangle bounds;

    /**
     * Creates the outline state.
     *
     * @param pose        immutable pose copy; the outline spans from the local origin
     * @param width       outline width in local units
     * @param height      outline height in local units
     * @param dotSize     side length of each dot in local units, at least one
     * @param step        distance between the starts of neighbouring dots in local units, at least one
     * @param color       packed ARGB dot color
     * @param scissorArea active scissor in screen space, or null
     */
    public DottedOutlineRenderState(Matrix3x2fc pose, int width, int height, int dotSize, int step, int color, @Nullable ScreenRectangle scissorArea) {
        super(pose, width, height, dotSize, step, color);
        this.scissorArea = scissorArea;
        this.bounds = GuiBounds.of(pose, 0f, 0f, width, height, scissorArea);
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
     * Writes this outline's vertices. Declared here, not inherited from the geometry base, so the remapped 1.21.11 jar
     * binds the interface method to an implementation; an inherited method keeps its unmapped name and the call fails.
     *
     * @param buffer the target vertex buffer
     */
    @Override
    public void buildVertices(VertexConsumer buffer) {
        super.buildVertices(buffer);
    }
}
