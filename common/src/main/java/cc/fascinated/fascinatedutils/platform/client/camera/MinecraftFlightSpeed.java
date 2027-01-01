package cc.fascinated.fascinatedutils.platform.client.camera;

import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.movement.MovementModule;
import lombok.experimental.UtilityClass;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * Applies the Movement module's flight speed boost to the vanilla flying speed. Only the mixins that hook vanilla flight call
 * it, because the vanilla speed value is read from inside the game's own flight code.
 */
@UtilityClass
public class MinecraftFlightSpeed {

    /**
     * Applies the client flight speed modifier when the local creative or spectator player is flying and holding the sprint key.
     *
     * @param player the player whose flight speed is being read
     * @param vanillaSpeed the flying speed the game would use
     * @return the boosted speed, or {@code vanillaSpeed} when the boost does not apply
     */
    public static float scaleFlyingSpeed(Player player, float vanillaSpeed) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (player != minecraftClient.player) {
            return vanillaSpeed;
        }
        if (!player.getAbilities().flying || player.isPassenger()) {
            return vanillaSpeed;
        }
        if ((!player.isCreative() && !player.isSpectator()) || !MinecraftInput.isSprintPhysicallyHeld(minecraftClient)) {
            return vanillaSpeed;
        }
        Optional<MovementModule> movementOptional = ModuleRegistry.INSTANCE.getModule(MovementModule.class);
        if (movementOptional.isEmpty()) {
            return vanillaSpeed;
        }
        MovementModule module = movementOptional.get();
        if (!module.isEnabled()) {
            return vanillaSpeed;
        }
        if (module.getEnableFlightSpeedModifier().isDisabled()) {
            return vanillaSpeed;
        }
        return vanillaSpeed * module.getFlightSpeedModifier().getValue().floatValue();
    }
}
