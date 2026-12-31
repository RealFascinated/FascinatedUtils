package cc.fascinated.fascinatedutils.mixin.renderpearl.blur;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.blur.BlurModule;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;

/**
 * Writes the 26.2 global settings uniform in the layout {@code globals.glsl} declares, with a float blur radius.
 * The layout is the one the shared shaders read, not vanilla 26.2's, so the whole buffer is written here.
 */
@Mixin(GlobalSettingsUniform.class)
public abstract class GlobalSettingsUniformMixin {
    // std140 size of the Globals block in globals.glsl: 0 ivec3, 12 float, 16 vec3, 28 float, 32 vec2, 40 float, 44 int.
    private static final int GLOBALS_BLOCK_SIZE = 48;

    @Shadow
    private GpuBuffer buffer;

    /**
     * Replaces the vanilla UBO write so {@code MenuBlurRadius} is a {@code float}, which lets the blur shader receive
     * fractional values for smooth animation. When the Blur module is active the value is {@code progress * strength};
     * otherwise it is the vanilla integer radius as a float.
     *
     * @param width the framebuffer width
     * @param height the framebuffer height
     * @param glintAlpha the glint alpha
     * @param gameTime the game time in ticks
     * @param deltaTracker the frame's delta tracker, used for the sub-tick time
     * @param menuBlurRadius the vanilla menu blur radius
     * @param camera the main camera whose position is written
     * @param useRgss whether RGSS anti-aliasing is enabled
     * @param callbackInfo mixin callback
     */
    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void alumite$writeFloatBlurRadius(int width, int height, double glintAlpha, long gameTime, DeltaTracker deltaTracker, int menuBlurRadius, Camera camera, boolean useRgss, CallbackInfo callbackInfo) {
        Vec3 cameraPos = camera.position();
        BlurModule module = ModuleRegistry.INSTANCE.getModule(BlurModule.class).orElse(null);
        float floatRadius = (module != null && module.isEnabled()) ? module.getBlurStrength().getValue().floatValue() * module.getProgress() : (float) menuBlurRadius;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            int cameraX = Mth.floor(cameraPos.x);
            int cameraY = Mth.floor(cameraPos.y);
            int cameraZ = Mth.floor(cameraPos.z);
            float sceneTime = ((float) (gameTime % 24000L) + deltaTracker.getGameTimeDeltaPartialTick(false)) / 24000.0f;
            // Std140Builder pads a vec3 to 16 bytes and then 4 more, which puts GameTime at 32 instead of the 28 that
            // globals.glsl's std140 block expects, so the fields are written at their std140 offsets directly.
            ByteBuffer data = stack.malloc(GLOBALS_BLOCK_SIZE);
            data.putInt(0, cameraX).putInt(4, cameraY).putInt(8, cameraZ);
            data.putFloat(12, (float) glintAlpha);
            data.putFloat(16, (float) ((double) cameraX - cameraPos.x)).putFloat(20, (float) ((double) cameraY - cameraPos.y)).putFloat(24, (float) ((double) cameraZ - cameraPos.z));
            data.putFloat(28, sceneTime);
            data.putFloat(32, width).putFloat(36, height);
            data.putFloat(40, floatRadius);
            data.putInt(44, useRgss ? 1 : 0);
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.buffer.slice(), data);
        }
        RenderSystem.setGlobalSettingsUniform(this.buffer);
        callbackInfo.cancel();
    }
}
