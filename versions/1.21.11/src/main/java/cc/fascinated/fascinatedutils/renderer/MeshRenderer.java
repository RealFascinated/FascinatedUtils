package cc.fascinated.fascinatedutils.renderer;

import cc.fascinated.fascinatedutils.renderer.pipeline.FascinatedUiPipelines;
import cc.fascinated.fascinatedutils.renderer.state.shape.RoundedRectRenderState;
import cc.fascinated.fascinatedutils.renderer.state.GlyphRunRenderState;
import cc.fascinated.fascinatedutils.renderer.state.shape.FrameRenderState;
import cc.fascinated.fascinatedutils.renderer.state.shape.DottedOutlineRenderState;
import cc.fascinated.fascinatedutils.gui.render.RectCornerRoundMask;
import cc.fascinated.fascinatedutils.mixin.guirenderstate.gui.state.GuiGraphicsRenderStateAccessor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.gui.render.state.ColoredRectangleRenderState;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import org.joml.Matrix3x2f;

/**
 * Submits GUI geometry straight into the active {@code GuiRenderState} for the 26.3 draw context.
 */
public class MeshRenderer extends AbstractMeshRenderer {
    private GuiGraphics graphics;

    /**
     * Points the renderer at a different draw context and forgets the cached pose.
     *
     * @param graphics the new draw context
     */
    public void rebind(GuiGraphics graphics) {
        this.graphics = graphics;
        clearSharedPose();
    }

    @Override
    public ScreenRectangle scissor() {
        return graphics.scissorStack.peek();
    }

    @Override
    protected Matrix3x2f livePose() {
        return graphics.pose();
    }

    /**
     * Submits an already built element.
     *
     * @param element the element to add at the current paint position
     */
    public void submit(GuiElementRenderState element) {
        ((GuiGraphicsRenderStateAccessor) graphics).alumite$guiRenderState().submitGuiElement(element);
    }

    @Override
    protected void submitColoredRect(int left, int top, int right, int bottom, int colorTop, int colorBottom) {
        submit(new ColoredRectangleRenderState(RenderPipelines.GUI, TextureSetup.noTexture(), pose(), left, top, right, bottom, colorTop, colorBottom, scissor()));
    }

    @Override
    protected void submitFrame(int left, int top, int right, int bottom, int thickness, int color) {
        submit(new FrameRenderState(pose(), left, top, right, bottom, thickness, color, scissor()));
    }

    @Override
    protected void submitDottedOutline(int width, int height, int dotSize, int step, int color) {
        submit(new DottedOutlineRenderState(pose(), width, height, dotSize, step, color, scissor()));
    }

    @Override
    protected void submitRoundedRect(int left, int top, int right, int bottom, int colorTop, int colorBottom, float cornerRadius, int cornerMask, float ringStroke) {
        submit(new RoundedRectRenderState(FascinatedUiPipelines.ROUNDED_RECT, TextureSetup.noTexture(), pose(), left, top, right, bottom, colorTop, colorBottom, cornerRadius, cornerMask, ringStroke, scissor()));
    }

    @Override
    protected void submitRoundedTexturedRect(TextureSetup textureSetup, int left, int top, int right, int bottom, float cornerRadius, int tint, float textureU0, float textureV0, float textureU1, float textureV1) {
        submit(new RoundedRectRenderState(FascinatedUiPipelines.ROUNDED_RECT_TEXTURED, textureSetup, pose(), left, top, right, bottom, tint, tint, cornerRadius, RectCornerRoundMask.ALL, 0f, textureU0, textureV0, textureU1, textureV1, scissor()));
    }

    @Override
    protected void submitBlit(TextureSetup textureSetup, int left, int top, int right, int bottom, int tint) {
        submit(new BlitRenderState(RenderPipelines.GUI_TEXTURED, textureSetup, pose(), left, top, right, bottom, 0f, 1f, 0f, 1f, tint, scissor()));
    }

    @Override
    protected void submitGlyphRun(TextureSetup textureSetup, float[] glyphs, int glyphCount, int color) {
        submit(new GlyphRunRenderState(textureSetup, pose(), glyphs, glyphCount, color, scissor()));
    }
}
