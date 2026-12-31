package cc.fascinated.fascinatedutils.mixin.levelpartialtick.timechanger;

import cc.fascinated.fascinatedutils.systems.modules.impl.timechanger.TimeChangerWorldTime;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Overrides the total ticks of every client clock while the time changer is enabled.
 */
@Mixin(ClientClockManager.ClientClockInstance.class)
public class ClientClockInstanceMixin {
    @Unique
    private static final TimeChangerWorldTime ALUMITE$TIME_CHANGER = new TimeChangerWorldTime();

    @Inject(method = "totalTicks", at = @At("HEAD"), cancellable = true)
    private void alumite$onTotalTicks(CallbackInfoReturnable<Long> callbackInfo) {
        ALUMITE$TIME_CHANGER.overrideTotalTicks(callbackInfo);
    }
}
