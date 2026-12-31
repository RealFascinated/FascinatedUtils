package cc.fascinated.fascinatedutils.mixin.levelpartialtick.timechanger;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.timechanger.TimeChangerModule;
import net.minecraft.client.ClientClockManager;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Overrides the total ticks of every client clock on 26.2. The clock instance has no total-ticks method on this
 * version, so the manager's getter is the one place the value is read.
 */
@Mixin(ClientClockManager.class)
public class ClientClockInstanceMixin {

    /**
     * Returns the time changer's world time while the module is enabled.
     *
     * @param definition the clock being read
     * @param callbackInfo mixin callback whose return value is the total ticks
     */
    @Inject(method = "getTotalTicks", at = @At("HEAD"), cancellable = true)
    private void alumite$onTotalTicks(Holder<WorldClock> definition, CallbackInfoReturnable<Long> callbackInfo) {
        ModuleRegistry.INSTANCE.getModule(TimeChangerModule.class).ifPresent(timeChangerModule -> {
            if (timeChangerModule.isEnabled()) {
                callbackInfo.setReturnValue(timeChangerModule.getWorldTime().getValue().longValue());
            }
        });
    }
}
