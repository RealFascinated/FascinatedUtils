package cc.fascinated.fascinatedutils.mixin.common.movement;

import cc.fascinated.fascinatedutils.platform.client.camera.MinecraftFlightSpeed;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerEntityMixin {

    @Inject(method = "getFlyingSpeed", at = @At("RETURN"), cancellable = true)
    private void alumite$modifyCreativeSprintFlightSpeed(CallbackInfoReturnable<Float> cir) {
        Player self = (Player) (Object) this;
        float vanilla = cir.getReturnValue();
        float scaled = MinecraftFlightSpeed.scaleFlyingSpeed(self, vanilla);
        if (scaled != vanilla) {
            cir.setReturnValue(scaled);
        }
    }
}
