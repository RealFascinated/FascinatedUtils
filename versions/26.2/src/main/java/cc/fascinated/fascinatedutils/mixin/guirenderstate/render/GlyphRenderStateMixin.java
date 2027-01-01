package cc.fascinated.fascinatedutils.mixin.guirenderstate.render;

import cc.fascinated.fascinatedutils.renderer.text.render.GlyphPoseCache;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import org.joml.Matrix3x2fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlyphRenderState.class)
public abstract class GlyphRenderStateMixin {
    @Unique
    private static final GlyphPoseCache ALUMITE$POSE_CACHE = new GlyphPoseCache();

    @Shadow
    public abstract Matrix3x2fc pose();

    @Shadow
    public abstract TextRenderable renderable();

    @Inject(method = "buildVertices", at = @At("HEAD"), cancellable = true)
    private void alumite$buildWithSharedMatrix(VertexConsumer vertexConsumer, CallbackInfo info) {
        renderable().render(ALUMITE$POSE_CACHE.matrixFor(pose()), vertexConsumer, 15728880, true);
        info.cancel();
    }
}
