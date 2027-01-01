package cc.fascinated.fascinatedutils.renderer.backdrop;

import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps the backdrop post chain's external target ids to frame graph handles: the frame's main target it reads and the
 * backdrop target it writes. Each id must be one the backdrop JSON references.
 */
public class BackdropTargets implements PostChain.TargetBundle {
    /**
     * Id of the frame's main target, which the backdrop chain samples as its input.
     */
    public static final Identifier MAIN_TARGET_ID = Identifier.withDefaultNamespace("main");

    /**
     * Id of the blurred output target that panels sample.
     */
    public static final Identifier BACKDROP_TARGET_ID = Identifier.fromNamespaceAndPath("alumite", "backdrop");

    private final Map<Identifier, ResourceHandle<RenderTarget>> handles = new HashMap<>();

    /**
     * Binds the two external targets of the backdrop chain.
     *
     * @param frame        the frame graph the chain is added to
     * @param mainTarget   the frame's main target
     * @param backdropTarget the target the blurred backdrop is written to
     */
    public BackdropTargets(FrameGraphBuilder frame, RenderTarget mainTarget, RenderTarget backdropTarget) {
        this.handles.put(MAIN_TARGET_ID, frame.importExternal(MAIN_TARGET_ID.toString(), mainTarget));
        this.handles.put(BACKDROP_TARGET_ID, frame.importExternal(BACKDROP_TARGET_ID.toString(), backdropTarget));
    }

    @Override
    public void replace(Identifier id, ResourceHandle<RenderTarget> handle) {
        this.handles.put(id, handle);
    }

    @Override
    public ResourceHandle<RenderTarget> get(Identifier id) {
        return this.handles.get(id);
    }
}
