package cc.fascinated.fascinatedutils.mixin.rendersubmit.turboentities;

import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.systems.turboentities.SignBackCulling;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.world.level.block.entity.SignText;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignRenderer.class)
public class SignBackCullingMixin {
    @Unique
    private static final SignBackCulling ALUMITE$SIGN_CULLING = new SignBackCulling();

    // Sign text is submitted on the render thread only, so one scratch vector avoids an allocation per sign face.
    @Unique
    private static final Vector4f NORMAL_SCRATCH = new Vector4f();

    @Inject(method = "submitSignText", at = @At("HEAD"), cancellable = true)
    private void alumite$cullSignText(SignRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, SignText signText, CallbackInfo info) {
        if (!ALUMITE$SIGN_CULLING.isEnabled()) {
            return;
        }

        Transformation faceTransform = signText == state.frontText ? state.transformations.frontText() : state.transformations.backText();
        Vector4f normal = NORMAL_SCRATCH.set(0f, 0f, 1f, 0f);
        faceTransform.getMatrix().transform(normal);

        if (ALUMITE$SIGN_CULLING.cullsSignFace(normal, state.blockPos, ClientAccess.mainCamera().position())) {
            info.cancel();
        }
    }
}
