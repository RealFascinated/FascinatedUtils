package cc.fascinated.fascinatedutils.renderer.backdrop;

import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/**
 * Blurred copy of the frame behind the glass panels. Panels request it while they are submitted; the GUI overlay pass
 * then renders the backdrop chain once from the frame drawn so far, before the queued panels draw. The target is half the
 * GUI size, so the blur radius in its texels is the same number of GUI units at every GUI scale.
 */
public class BackdropBlur {
    /**
     * Shared instance used by the GUI renderer and the overlay pass.
     */
    public static final BackdropBlur INSTANCE = new BackdropBlur();

    /**
     * Post chain that downsamples, blurs and desaturates the frame into {@link BackdropTargets#BACKDROP_TARGET_ID}.
     */
    private static final Identifier POST_EFFECT_ID = Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, "backdrop");

    /**
     * Divisor from GUI units to backdrop texels; the target is half the GUI size.
     */
    private static final int GUI_UNITS_PER_TEXEL = 2;

    private RenderTarget target;
    private @Nullable PostChain requestedChain;

    /**
     * Marks the backdrop as needed this frame and sizes its target to the current GUI size. Called while a panel is
     * submitted, before {@link #renderIfRequested} runs. When the blur cannot run, the target holds no image and must not
     * be drawn.
     *
     * @return whether the backdrop will be rendered this frame
     */
    public boolean request() {
        requestedChain = Minecraft.getInstance().getShaderManager()
            .getPostChain(POST_EFFECT_ID, Set.of(BackdropTargets.MAIN_TARGET_ID, BackdropTargets.BACKDROP_TARGET_ID));
        if (requestedChain == null) {
            return false;
        }
        Window window = Minecraft.getInstance().getWindow();
        int width = halfGuiSize(window.getGuiScaledWidth());
        int height = halfGuiSize(window.getGuiScaledHeight());
        if (target == null) {
            target = BackdropTargetFactory.create(width, height);
        }
        else if (target.width != width || target.height != height) {
            target.resize(width, height);
        }
        return true;
    }

    /**
     * Renders the backdrop chain if a panel requested it this frame, then clears the request. Must run after the frame's
     * world and vanilla GUI are drawn and before the queued panels are drawn.
     *
     * @param mainTarget       the frame's main render target
     * @param allocator        the allocator the frame graph runs with
     */
    public void renderIfRequested(RenderTarget mainTarget, GraphicsResourceAllocator allocator) {
        if (requestedChain == null) {
            return;
        }
        FrameGraphBuilder frame = new FrameGraphBuilder();
        requestedChain.addToFrame(frame, target.width, target.height, new BackdropTargets(frame, mainTarget, target));
        requestedChain = null;
        frame.execute(allocator);
    }

    /**
     * Texture setup that samples the blurred backdrop with linear filtering and edge clamping. Only valid after
     * {@link #request()} returned {@code true} this frame.
     *
     * @return a texture setup for the backdrop target
     */
    public TextureSetup textureSetup() {
        return BackdropTargetFactory.textureSetup(target);
    }

    /**
     * Converts a GUI size to the backdrop target size, rounding up so the target covers the whole GUI.
     *
     * @param guiSize the GUI size in GUI units
     * @return the target size in texels, at least one
     */
    private static int halfGuiSize(int guiSize) {
        return Math.max(1, (guiSize + GUI_UNITS_PER_TEXEL - 1) / GUI_UNITS_PER_TEXEL);
    }
}
