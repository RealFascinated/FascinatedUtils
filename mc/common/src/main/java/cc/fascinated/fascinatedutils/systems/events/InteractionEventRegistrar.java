package cc.fascinated.fascinatedutils.systems.events;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.reach.ReachWidget;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * Records the distance of every entity the local player attacks or uses, for the reach widget.
 */
public class InteractionEventRegistrar {

    /**
     * Subscribes the reach recording to entity attack and use. Both listeners pass, so vanilla still handles the action.
     */
    public void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            recordReach(player, entity);
            return InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            recordReach(player, entity);
            return InteractionResult.PASS;
        });
    }

    /**
     * @param player the local player performing the action
     * @param entity the entity the action targets
     */
    private static void recordReach(Player player, Entity entity) {
        Optional<ReachWidget> optionalWidget = ModuleRegistry.INSTANCE.getModule(ReachWidget.class);
        if (optionalWidget.isPresent()) {
            ReachWidget widget = optionalWidget.get();
            if (widget.isEnabled()) {
                widget.recordEntityReach(player.distanceTo(entity));
            }
        }
    }
}
