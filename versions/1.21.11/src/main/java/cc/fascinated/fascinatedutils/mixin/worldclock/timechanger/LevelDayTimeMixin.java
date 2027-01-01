package cc.fascinated.fascinatedutils.mixin.worldclock.timechanger;

import cc.fascinated.fascinatedutils.systems.modules.impl.timechanger.TimeChangerWorldTime;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Overrides the day time of the client level while the time changer is enabled. 1.21.11 has no client clock manager,
 * so the environment, sky and timeline all read the level's day time through {@link Level#getDayTime()}.
 * The hook is on {@link Level} because {@code getDayTime} is not declared on {@link net.minecraft.client.multiplayer.ClientLevel}.
 */
@Mixin(Level.class)
public class LevelDayTimeMixin {
    @Unique
    private static final TimeChangerWorldTime ALUMITE$TIME_CHANGER = new TimeChangerWorldTime();

    @Inject(method = "getDayTime", at = @At("HEAD"), cancellable = true)
    private void alumite$onGetDayTime(CallbackInfoReturnable<Long> callbackInfo) {
        ALUMITE$TIME_CHANGER.overrideDayTime((Level) (Object) this, callbackInfo);
    }
}
