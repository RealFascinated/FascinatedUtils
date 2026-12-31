package cc.fascinated.fascinatedutils.mixin.levelpartialtick.timechanger;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.timechanger.TimeChangerModule;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientClockManager.ClientClockInstance.class)
public class ClientClockInstanceMixin {

    @Inject(method = "totalTicks", at = @At("HEAD"), cancellable = true)
    private void alumite$onTotalTicks(CallbackInfoReturnable<Long> cir) {
        ModuleRegistry.INSTANCE.getModule(TimeChangerModule.class).ifPresent(timeChangerModule -> {
            if (timeChangerModule.isEnabled()) {
                cir.setReturnValue(timeChangerModule.getWorldTime().getValue().longValue());
            }
        });
    }
}
