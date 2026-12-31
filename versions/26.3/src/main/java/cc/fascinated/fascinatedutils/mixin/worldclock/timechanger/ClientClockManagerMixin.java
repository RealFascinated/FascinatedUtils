package cc.fascinated.fascinatedutils.mixin.worldclock.timechanger;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.timechanger.TimeChangerModule;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientClockManager.class)
public class ClientClockManagerMixin {

    @Shadow
    private long lastTickGameTime;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void alumite$onTick(long gameTime, CallbackInfo ci) {
        ModuleRegistry.INSTANCE.getModule(TimeChangerModule.class).ifPresent(timeChangerModule -> {
            if (timeChangerModule.isEnabled()) {
                this.lastTickGameTime = gameTime;
                ci.cancel();
            }
        });
    }
}
