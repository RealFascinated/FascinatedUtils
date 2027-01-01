package cc.fascinated.fascinatedutils.mixin.rendersubmit.turboentities;

import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.systems.turboentities.SignBackCulling;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips sign text whose face points away from the camera on 1.21.11, where the face normal comes from the pose stack.
 */
@Mixin(AbstractSignRenderer.class)
public class SignBackCullingMixin {
    @Unique
    private static final SignBackCulling ALUMITE$SIGN_CULLING = new SignBackCulling();

    // Sign text is submitted on the render thread only, so one scratch vector avoids an allocation per sign face.
    @Unique
    private static final Vector4f NORMAL_SCRATCH = new Vector4f();

    @Inject(method = "submitSignText", at = @At("HEAD"), cancellable = true)
    private void alumite$cullSignText(SignRenderState state, PoseStack poseStack, SubmitNodeCollector nodeCollector, boolean isFront, CallbackInfo info) {
        if (!ALUMITE$SIGN_CULLING.isEnabled()) {
            return;
        }

        // The back face text is turned 180 degrees around Y, so its face normal points down the sign's negative Z.
        Vector4f normal = NORMAL_SCRATCH.set(0f, 0f, isFront ? 1f : -1f, 0f);
        poseStack.last().pose().transform(normal);

        if (ALUMITE$SIGN_CULLING.cullsSignFace(normal, state.blockPos, ClientAccess.mainCamera().position())) {
            info.cancel();
        }
    }
}
