package cc.fascinated.fascinatedutils.mixin.rendersubmit.turboentities;

import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignRenderer.class)
public class SignBackCullingMixin {
    @Unique
    private static final double FACING_EPSILON = 0.0;

    // Sign text is submitted on the render thread only, so one scratch vector avoids an allocation per sign face.
    @Unique
    private static final Vector4f NORMAL_SCRATCH = new Vector4f();

    /**
     * Skips submitting sign text whose face points away from the camera.
     *
     * @param renderState the sign render state being submitted
     * @param poseStack the pose of the sign block before its text transform
     * @param nodeCollector the collector the text would be submitted to, unused
     * @param isFront true for the front face, false for the back face
     * @param callbackInfo the callback info used to skip the text
     */
    @Inject(method = "submitSignText", at = @At("HEAD"), cancellable = true)
    private void alumite$cullSignText(SignRenderState renderState, PoseStack poseStack, SubmitNodeCollector nodeCollector, boolean isFront, CallbackInfo callbackInfo) {
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled()) {
            return;
        }

        // The back face text is turned 180 degrees around Y, so its face normal points down the sign's negative Z.
        Vector4f normal = NORMAL_SCRATCH.set(0f, 0f, isFront ? 1f : -1f, 0f);
        poseStack.last().pose().transform(normal);

        Vec3 cameraPos = ClientAccess.mainCamera().position();
        double toCameraX = cameraPos.x - renderState.blockPos.getX() - 0.5;
        double toCameraY = cameraPos.y - renderState.blockPos.getY() - 0.5;
        double toCameraZ = cameraPos.z - renderState.blockPos.getZ() - 0.5;

        double dot = toCameraX * normal.x() + toCameraY * normal.y() + toCameraZ * normal.z();
        if (AlumiteRuntime.INSTANCE.getTurboEntities().signCounters.cullIfFacingAway(dot, FACING_EPSILON)) {
            callbackInfo.cancel();
        }
    }
}
