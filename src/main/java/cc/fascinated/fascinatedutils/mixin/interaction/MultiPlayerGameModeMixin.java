package cc.fascinated.fascinatedutils.mixin.interaction;

import cc.fascinated.fascinatedutils.mixininterface.MultiPlayerGameModeAccess;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.reach.ReachWidget;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin implements MultiPlayerGameModeAccess {
    @Shadow
    private BlockPos destroyBlockPos;

    @Inject(method = "attack", at = @At("HEAD"))
    private void alumite$recordAttackReach(Player player, Entity entity, CallbackInfo ci) {
        alumite$recordReach(player, entity);
    }

    @Inject(method = "interact", at = @At("HEAD"))
    private void alumite$recordInteractReach(Player player, Entity entity, EntityHitResult hitResult, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        alumite$recordReach(player, entity);
    }

    @Unique
    private void alumite$recordReach(Player player, Entity entity) {
        Optional<ReachWidget> optionalWidget = ModuleRegistry.INSTANCE.getModule(ReachWidget.class);
        if (optionalWidget.isPresent()) {
            ReachWidget widget = optionalWidget.get();
            if (widget.isEnabled()) {
                widget.recordEntityReach(player.distanceTo(entity));
            }
        }
    }

    @Override
    public BlockPos alumite$getCurrentBreakingPos() {
        return destroyBlockPos;
    }
}
