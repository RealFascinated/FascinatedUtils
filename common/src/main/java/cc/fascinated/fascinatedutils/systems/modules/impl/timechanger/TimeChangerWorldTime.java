package cc.fascinated.fascinatedutils.systems.modules.impl.timechanger;

import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Feeds the time changer's world time into the reads that vanilla makes of the client clock. The clock hooks differ per
 * game version, but each hook hands its callback here so the override is written once.
 */
public class TimeChangerWorldTime {

    /**
     * Sets a clock read's return value to the time changer's world time while the module is enabled.
     *
     * @param callbackInfo the callback of the clock read, whose return value is the total ticks
     */
    public void overrideTotalTicks(CallbackInfoReturnable<Long> callbackInfo) {
        Optional<TimeChangerModule> timeChangerModule = ModuleRegistry.INSTANCE.getModule(TimeChangerModule.class).filter(Module::isEnabled);
        if (timeChangerModule.isPresent()) {
            callbackInfo.setReturnValue(timeChangerModule.get().getWorldTime().getValue().longValue());
        }
    }

    /**
     * Overrides a level's day time while the time changer is enabled. Integrated server levels keep their real time, so only
     * client levels are overridden.
     *
     * @param level the level whose day time is read
     * @param callbackInfo the callback of the day time read, whose return value is the day time in ticks
     */
    public void overrideDayTime(Level level, CallbackInfoReturnable<Long> callbackInfo) {
        if (level instanceof ClientLevel) {
            overrideTotalTicks(callbackInfo);
        }
    }

    /**
     * Returns whether the time changer is freezing the client clock, which stops vanilla from advancing it.
     *
     * @return true while the time changer module is enabled
     */
    public boolean freezesClientClock() {
        return ModuleRegistry.INSTANCE.getModule(TimeChangerModule.class).filter(Module::isEnabled).isPresent();
    }
}
