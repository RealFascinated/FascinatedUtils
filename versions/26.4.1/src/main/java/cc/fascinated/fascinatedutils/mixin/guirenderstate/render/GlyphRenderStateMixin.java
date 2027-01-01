package cc.fascinated.fascinatedutils.mixin.guirenderstate.render;

import cc.fascinated.fascinatedutils.renderer.text.render.SharedGlyphState;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Stops every GUI glyph from creating its own pose matrix and texture setup each frame. The hooks are optional, as they
 * only save garbage and another mod may replace these methods.
 */
@Mixin(GlyphRenderState.class)
public class GlyphRenderStateMixin {
    @Unique
    private static final SharedGlyphState ALUMITE$SHARED_STATE = new SharedGlyphState();

    @Redirect(method = "buildVertices", at = @At(value = "NEW", target = "Lorg/joml/Matrix4f;", remap = false), require = 0)
    private Matrix4f alumite$reusePoseMatrix() {
        return ALUMITE$SHARED_STATE.identityMatrix();
    }

    @Redirect(method = "textureSetup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/TextureSetup;singleTextureWithLightmap(Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;)Lnet/minecraft/client/gui/render/TextureSetup;"), require = 0)
    private TextureSetup alumite$reuseTextureSetup(GpuTextureView texture, GpuSampler sampler) {
        TextureSetup shared = ALUMITE$SHARED_STATE.findTextureSetup(texture, sampler, Minecraft.getInstance().gameRenderer.lightmap());
        return shared != null ? shared : ALUMITE$SHARED_STATE.remember(TextureSetup.singleTextureWithLightmap(texture, sampler));
    }
}
