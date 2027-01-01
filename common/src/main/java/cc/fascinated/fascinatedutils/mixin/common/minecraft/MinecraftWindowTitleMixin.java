package cc.fascinated.fascinatedutils.mixin.common.minecraft;

import cc.fascinated.fascinatedutils.platform.window.WindowTitle;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public class MinecraftWindowTitleMixin {
    /**
     * Prefixes the vanilla window title with the mod name and version.
     *
     * @param vanillaTitle the title vanilla built
     * @return the title the window shows
     */
    @ModifyReturnValue(method = "createTitle", at = @At("RETURN"))
    private String alumite$windowTitle(String vanillaTitle) {
        return WindowTitle.INSTANCE.apply(vanillaTitle);
    }
}
