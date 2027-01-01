package cc.fascinated.fascinatedutils.mixin.worldclock.timechanger;

import cc.fascinated.fascinatedutils.systems.modules.impl.timechanger.TimeChangerWorldTime;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops the client clock from advancing while the time changer is enabled, so the world time set by the module holds.
 */
@Mixin(ClientClockManager.class)
public class ClientClockManagerMixin {
    @Unique
    private static final TimeChangerWorldTime ALUMITE$TIME_CHANGER = new TimeChangerWorldTime();

    @Shadow
    private long lastTickGameTime;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void alumite$onTick(long gameTime, CallbackInfo callbackInfo) {
        if (ALUMITE$TIME_CHANGER.freezesClientClock()) {
            this.lastTickGameTime = gameTime;
            callbackInfo.cancel();
        }
    }
}
