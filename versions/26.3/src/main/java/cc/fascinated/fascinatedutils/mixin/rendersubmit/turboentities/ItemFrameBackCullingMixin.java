package cc.fascinated.fascinatedutils.mixin.rendersubmit.turboentities;

import cc.fascinated.fascinatedutils.systems.turboentities.ItemFrameBackCulling;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFrameRenderer.class)
public class ItemFrameBackCullingMixin {
    @Unique
    private static final ItemFrameBackCulling ALUMITE$ITEM_FRAME_CULLING = new ItemFrameBackCulling();

    @Inject(method = "submit*", at = @At("HEAD"), cancellable = true)
    private void alumite$cullBack(ItemFrameRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera, CallbackInfo info) {
        if (ALUMITE$ITEM_FRAME_CULLING.cullsItemFrame(state.direction, state.x, state.y, state.z, camera.pos)) {
            info.cancel();
        }
    }
}
