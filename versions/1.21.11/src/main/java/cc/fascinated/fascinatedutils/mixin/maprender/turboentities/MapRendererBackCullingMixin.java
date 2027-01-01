package cc.fascinated.fascinatedutils.mixin.maprender.turboentities;

import cc.fascinated.fascinatedutils.systems.turboentities.MapBackCulling;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.MapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MapRenderer.class)
public class MapRendererBackCullingMixin {
    @Unique
    private static final MapBackCulling ALUMITE$MAP_BACK_CULLING = new MapBackCulling();

    @Inject(method = "render*", at = @At("HEAD"), cancellable = true)
    private void alumite$cullBack(MapRenderState mapRenderState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, boolean showOnlyFrame, int lightCoords, CallbackInfo info) {
        if (ALUMITE$MAP_BACK_CULLING.cullsMapBack(poseStack, showOnlyFrame)) {
            info.cancel();
        }
    }
}
