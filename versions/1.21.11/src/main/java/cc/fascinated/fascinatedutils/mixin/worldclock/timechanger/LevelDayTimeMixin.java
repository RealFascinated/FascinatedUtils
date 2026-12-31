package cc.fascinated.fascinatedutils.mixin.worldclock.timechanger;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.timechanger.TimeChangerModule;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Overrides the day time of the client level while the time changer is enabled. 1.21.11 has no client clock manager,
 * so the environment, sky and timeline all read the level's day time through {@link Level#getDayTime()}.
 * The hook is on {@link Level} because {@code getDayTime} is not declared on {@link ClientLevel}; the instance check
 * keeps integrated server levels on their real time.
 */
@Mixin(Level.class)
public class LevelDayTimeMixin {

    /**
     * Returns the time changer's world time for client levels while the module is enabled.
     *
     * @param callbackInfo mixin callback whose return value is the day time in ticks
     */
    @Inject(method = "getDayTime", at = @At("HEAD"), cancellable = true)
    private void alumite$onGetDayTime(CallbackInfoReturnable<Long> callbackInfo) {
        if (!((Object) this instanceof ClientLevel)) {
            return;
        }
        ModuleRegistry.INSTANCE.getModule(TimeChangerModule.class).ifPresent(timeChangerModule -> {
            if (timeChangerModule.isEnabled()) {
                callbackInfo.setReturnValue(timeChangerModule.getWorldTime().getValue().longValue());
            }
        });
    }
}
