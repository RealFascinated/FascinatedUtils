package cc.fascinated.fascinatedutils.common.util;

import cc.fascinated.fascinatedutils.platform.input.MinecraftInput;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.movement.MovementModule;
import lombok.experimental.UtilityClass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

@UtilityClass
public class PlayerUtils {

    /**
     * Applies the client flight speed modifier when the local creative or
     * spectator player is flying and holding the sprint key.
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

    public static void runCommand(String command) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        player.connection.sendCommand(command);
    }

    public static void sendMessage(String message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        player.connection.sendChat(message);
    }
}
